package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import cn.iocoder.yudao.module.enterpriseai.enums.session.AiAnswerModeEnum;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import jakarta.validation.constraints.*;
import java.util.List;

/** Complete management save. Null optional fields clear persisted overrides. */
public record AiAgentSaveReqVO(@Positive Long id, @Size(max = 64) String code,
        @NotBlank @Size(max = 64) String name, @Size(max = 1024) String avatar,
        @Size(max = 500) String description, @Size(max = 64) String category,
        @NotNull @PositiveOrZero Integer sort, @Positive Long ownerDeptId,
        @NotNull @Positive Long providerId, @NotNull @Positive Long modelId,
        @Size(max = 16000) String systemPrompt, @Size(max = 500) String welcomeMessage,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 200) String> presetQuestions,
        Double temperature, @Min(1) @Max(32768) Integer maxTokens,
        @Min(1) @Max(200) Integer contextMaxMessages, @Min(1) @Max(131072) Integer contextTokenBudget,
        @NotNull AiAnswerModeEnum answerMode, @NotNull Boolean knowledgeEnabled,
        RagflowRetrievalConfig retrievalConfig, @NotNull Boolean toolEnabled,
        @Min(0) @Max(1) Integer status, @PositiveOrZero Long revision) {}
