package cn.iocoder.yudao.module.enterpriseai.tool;

import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Per accepted round, bounded internal receipt sink. No request arguments, summaries, data or exception text retained. */
public final class AiToolCallbackRecorder {
    public record Receipt(String code, AiToolResult.Status status, long elapsedMs,
                          List<AiEvidence> evidenceRefs, AiToolResult.ErrorCode errorCode) {
        public Receipt { evidenceRefs = List.copyOf(evidenceRefs); }
    }
    private final List<Receipt> receipts = new ArrayList<>();
    private final AtomicLong rejectedOverLimit = new AtomicLong();
    public synchronized void record(String code, long elapsedMs, AiToolResult result) {
        if (receipts.size() < AiToolContext.MAX_CALLS) receipts.add(new Receipt(code, result.status(), elapsedMs,
                result.evidenceRefs(), result.errorCode()));
    }
    public void recordOverLimit() { rejectedOverLimit.getAndUpdate(n -> n == Long.MAX_VALUE ? n : n + 1); }
    public long rejectedOverLimit() { return rejectedOverLimit.get(); }
    public synchronized List<Receipt> receipts() { return List.copyOf(receipts); }
}
