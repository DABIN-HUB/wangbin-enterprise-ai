package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AiSessionCreateReqVO(@NotNull @Positive Long agentId) {}
