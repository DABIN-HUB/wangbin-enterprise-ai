package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import jakarta.validation.constraints.*;

public record AiKnowledgeStatusReqVO(@NotNull @Positive Long id, @NotNull @Min(0) @Max(1) Integer status,
                                     @NotNull @PositiveOrZero Long revision) {}
