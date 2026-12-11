package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session;

import jakarta.validation.constraints.*;

public record AiSessionUpdateReqVO(@NotNull @Positive Long id, @NotNull @PositiveOrZero Long revision,
                                   String title, Boolean pinned) {}
