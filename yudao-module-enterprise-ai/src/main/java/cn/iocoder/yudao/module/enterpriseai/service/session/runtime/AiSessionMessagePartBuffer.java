package cn.iocoder.yudao.module.enterpriseai.service.session.runtime;

import java.util.function.BiConsumer;

/** One bounded text part. Batch size is bounded even for providers returning the entire answer at once. */
public final class AiSessionMessagePartBuffer {
    private final StringBuilder text = new StringBuilder(), pending = new StringBuilder();
    private final BiConsumer<String,String> sink;
    private long next = System.nanoTime() + 250_000_000L;
    public AiSessionMessagePartBuffer(BiConsumer<String,String> sink) { this.sink = sink; }
    public void accept(String value) {
        if (value == null || value.isEmpty()) return;
        if ((long)text.length()+pending.length()+value.length() > 65536) throw new IllegalStateException("Answer too large");
        for (int i=0;i<value.length();i++) {
            char c=value.charAt(i);
            if (Character.isISOControl(c) && c!='\n' && c!='\r' && c!='\t') continue;
            pending.append(c);
            if (pending.length()>=2047 && !Character.isHighSurrogate(c)) flush();
        }
        if (System.nanoTime()>=next && !pending.isEmpty() && !Character.isHighSurrogate(pending.charAt(pending.length()-1))) flush();
    }
    /** Timed provider batches may end between UTF-16 code units; keep that suffix until the next batch. */
    public void flushReady() {
        if (!pending.isEmpty() && !Character.isHighSurrogate(pending.charAt(pending.length()-1))) flush();
    }
    public void flush() {
        if (pending.isEmpty()) return;
        String batch=pending.toString();
        if (batch.codePoints().anyMatch(c->c>=Character.MIN_SURROGATE && c<=Character.MAX_SURROGATE))
            throw new IllegalStateException("Invalid answer text");
        text.append(batch); sink.accept(text.toString(),batch); pending.setLength(0); next=System.nanoTime()+250_000_000L;
    }
}
