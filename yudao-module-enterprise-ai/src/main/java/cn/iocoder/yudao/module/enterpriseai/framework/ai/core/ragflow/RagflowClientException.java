package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

/** Fixed messages; never retain an upstream exception, URI, key or response text. */
public final class RagflowClientException extends RuntimeException {
    public enum Kind { INVALID_REQUEST, HTTP_REJECTED, BUSINESS_REJECTED, TIMEOUT, TRANSPORT, MALFORMED_RESPONSE, LIMIT_EXCEEDED }
    private final Kind kind;
    private final boolean writeOutcomeUnknown;
    public RagflowClientException(Kind kind, boolean writeOutcomeUnknown) {
        super("RAGFlow " + kind.name());
        this.kind = kind;
        this.writeOutcomeUnknown = writeOutcomeUnknown;
    }
    public Kind getKind() { return kind; }
    public boolean isWriteOutcomeUnknown() { return writeOutcomeUnknown; }
}
