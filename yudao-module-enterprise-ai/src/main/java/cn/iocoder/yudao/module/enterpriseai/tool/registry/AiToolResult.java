package cn.iocoder.yudao.module.enterpriseai.tool.registry;

import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;
import tools.jackson.databind.JsonNode;
import java.util.List;
import java.util.Objects;

/** Internal structured read result, never a public message VO. The provider validates all successful evidence. */
public record AiToolResult(Status status, String summary, JsonNode data, List<AiEvidence> evidenceRefs, ErrorCode errorCode) {
    public enum Status { SUCCESS, PARTIAL, NO_MATCH, FAILED, DENIED, CANCELLED, TIMEOUT, LIMIT }
    public enum ErrorCode { INVALID_ARGUMENTS, ACCESS_DENIED, INVALID_RESULT, READ_FAILED, CANCELLED, TIMEOUT, CALL_LIMIT, BUSY }
    public AiToolResult {
        Objects.requireNonNull(status);
        evidenceRefs = List.copyOf(evidenceRefs);
    }
    public static AiToolResult failure(Status status, ErrorCode error) {
        return new AiToolResult(status, null, null, List.of(), Objects.requireNonNull(error));
    }
}
