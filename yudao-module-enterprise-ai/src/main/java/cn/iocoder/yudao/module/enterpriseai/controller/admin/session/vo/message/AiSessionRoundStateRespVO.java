package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Current owned-round metadata only, independent of stream connectivity and evidence availability. */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record AiSessionRoundStateRespVO(Long sessionId, Long activeMessageId, boolean canSend, RequestReceipt request,
                                        Long regeneratableMessageId) {
    /** Null request means no matching accepted attempt was visible at this snapshot, not proof of non-submission. */
    public record RequestReceipt(Long sessionId, Long userMessageId, Long messageId, int status) {}
}
