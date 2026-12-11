package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback;

import java.time.LocalDateTime;

/** Current employee's active evaluation only. */
public record AiSessionMessageFeedbackMyRespVO(Long messageId, String feedbackType, String comment, LocalDateTime updateTime) {
    @Override public String toString() { return "AiSessionMessageFeedbackMyRespVO[messageId=" + messageId + "]"; }
}
