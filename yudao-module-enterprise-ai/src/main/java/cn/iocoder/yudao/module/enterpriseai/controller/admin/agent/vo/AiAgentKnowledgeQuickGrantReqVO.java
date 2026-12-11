package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

/** The only action of this endpoint is RETRIEVE. No implicit subjects or actions. */
public record AiAgentKnowledgeQuickGrantReqVO(@NotNull @Positive Long agentId, @NotNull @PositiveOrZero Long revision,
        @NotEmpty @Size(max = 20) List<@NotNull @Positive Long> knowledgeIds,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Subject> subjects) {
    // Keep this command strict even when the shared JSON mapper ignores unknown properties.
    @JsonAnySetter
    public void rejectUnknown(String name, Object value) {
        throw new IllegalArgumentException("快捷授权请求包含不支持的字段");
    }

    public record Subject(@NotBlank @Pattern(regexp = "TENANT|DEPT|ROLE|USER") String subjectType,
                          @NotNull @PositiveOrZero Long subjectId, @NotNull Boolean includeChildren,
                          LocalDateTime expireTime) {
        @JsonAnySetter
        public void rejectUnknown(String name, Object value) {
            throw new IllegalArgumentException("快捷授权主体包含不支持的字段");
        }
    }
}
