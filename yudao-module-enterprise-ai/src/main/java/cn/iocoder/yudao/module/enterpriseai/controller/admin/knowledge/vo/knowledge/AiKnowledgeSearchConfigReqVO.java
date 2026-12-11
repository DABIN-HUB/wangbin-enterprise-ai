package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record AiKnowledgeSearchConfigReqVO(@NotNull @Positive Long id, @NotNull @PositiveOrZero Long revision,
        @NotNull RagflowRetrievalConfig retrievalConfig) {}
