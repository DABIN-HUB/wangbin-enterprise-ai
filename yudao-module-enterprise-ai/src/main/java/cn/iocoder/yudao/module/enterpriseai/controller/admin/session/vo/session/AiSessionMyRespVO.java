package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

/** Restricted sessions omit all agent/model identifiers, editable metadata and real titles. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiSessionMyRespVO(Long id, Long agentId, String title, Boolean pinned, LocalDateTime pinnedTime,
                                 Long revision, Long modelId, LocalDateTime createTime, LocalDateTime updateTime,
                                 AccessStatus accessStatus, boolean canSend, boolean canUpdate, boolean canDelete) {
    public enum AccessStatus { AVAILABLE, RESTRICTED }
}
