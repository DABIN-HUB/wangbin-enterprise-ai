package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message;

import com.fasterxml.jackson.annotation.JsonInclude;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionMessagePart;
import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiSessionMessageRespVO(Long id, Long sessionId, String role, Integer status,
        Long parentMessageId, Integer attemptNo, Boolean activeAnswer, LocalDateTime createTime,
        AccessStatus accessStatus, List<AiSessionMessagePart> parts, List<SourceVO> sources) {
    public enum AccessStatus { AVAILABLE, RESTRICTED }
}
