package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.tool;
import jakarta.validation.constraints.*;
public record AiToolUpdateReqVO(@NotNull @Positive Long id, @NotNull @Min(0) @Max(1) Integer status,
        @Size(max = 500) String description, @Min(100) @Max(60000) Integer timeoutMs,
        @NotNull @PositiveOrZero Long revision) {}
