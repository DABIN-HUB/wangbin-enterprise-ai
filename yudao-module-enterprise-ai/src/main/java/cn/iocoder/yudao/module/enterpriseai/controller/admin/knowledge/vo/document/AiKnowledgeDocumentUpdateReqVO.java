package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import jakarta.validation.constraints.*;
import java.util.Map;

public record AiKnowledgeDocumentUpdateReqVO(@NotNull @Positive Long id, @NotBlank @Size(max = 255) String name,
        @NotNull @Size(max = 100) Map<String, Object> metadata, @NotNull @Min(0) @Max(1) Integer status,
        @Size(max = 64) String parserType, @Size(max = 3) Map<String, Object> parserConfig,
        @NotNull @PositiveOrZero Long revision) {}
