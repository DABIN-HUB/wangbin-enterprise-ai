package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

/** Explicit full replacement; an empty list closes all enabled relationships. */
public record AiAgentKnowledgeSaveReqVO(@NotNull @Positive Long agentId, @NotNull @PositiveOrZero Long revision,
        @NotNull @Size(max = 100) List<@NotNull @Valid Binding> bindings) {
    public record Binding(@NotNull @Positive Long knowledgeId, @NotNull @PositiveOrZero Integer sort,
                          RagflowRetrievalConfig retrievalConfig, @NotNull @Min(0) @Max(1) Integer status) {}
}
