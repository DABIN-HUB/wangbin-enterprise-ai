package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.task;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AiKnowledgeTaskRetryReqVO(@NotNull @Positive Long id) {}
