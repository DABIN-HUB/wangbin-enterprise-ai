package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;
import jakarta.validation.constraints.*;
import java.util.List;
public record AiAgentToolSaveReqVO(@NotNull @Positive Long agentId, @NotNull @Size(max = 100) List<@NotNull @Positive Long> toolIds,
        @NotNull @PositiveOrZero Long revision) {}
