package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message;

/** Internal committed admission receipt. No message body, source or remote mapping is exposed. */
public record AiSessionMessageAccepted(Long sessionId, Long userMessageId, Long messageId,
                                       int status, boolean created) {}
