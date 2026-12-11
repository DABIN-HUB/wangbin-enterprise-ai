package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

public record AiKnowledgeSaveReqVO(@Positive Long id, @PositiveOrZero Long revision,
        @NotBlank @Size(max = 100) String name, @Size(max = 500) String description,
        @Size(max = 512) String avatar, @Positive Long ownerDeptId, @Size(max = 64) String category,
        @NotNull @Size(max = 100) List<@NotBlank @Size(max = 64) String> tags,
        @NotBlank @Size(max = 255) String embeddingModel, @NotBlank String parserType,
        Map<String, Object> parserConfig, RagflowRetrievalConfig retrievalConfig,
        @NotNull @Min(0) @Max(1) Integer status) {}
