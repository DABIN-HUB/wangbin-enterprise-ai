package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import jakarta.validation.constraints.*;

public record AiAgentStatusReqVO(@NotNull @Positive Long id, @NotNull @Min(0) @Max(1) Integer status,
                                 @NotNull @PositiveOrZero Long revision) {}
