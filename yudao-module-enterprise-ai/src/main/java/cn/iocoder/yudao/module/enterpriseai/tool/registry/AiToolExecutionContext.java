package cn.iocoder.yudao.module.enterpriseai.tool.registry;

import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import java.time.Instant;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Created only by trusted runtime/round code, never decoded from tool input. */
public record AiToolExecutionContext(AiAccessContext actor, Long agentId, Long sessionId, Long messageId,
        Long agentRevision, Instant deadline, BooleanSupplier cancellation) {
    public AiToolExecutionContext {
        Objects.requireNonNull(actor); Objects.requireNonNull(deadline); Objects.requireNonNull(cancellation);
        if (agentId == null || agentId <= 0 || sessionId == null || sessionId <= 0 || messageId == null || messageId <= 0
                || agentRevision == null || agentRevision < 0 || actor.getUserId() == null || actor.getUserId() <= 0
                || actor.getTenantId() == null || actor.getTenantId() < 0) throw new IllegalArgumentException("Invalid trusted tool round");
    }
    public Long tenantId() { return actor.getTenantId(); }
    public Long userId() { return actor.getUserId(); }
    public boolean cancelled() { return Thread.currentThread().isInterrupted() || cancellation.getAsBoolean(); }
    public boolean expired() { return !Instant.now().isBefore(deadline); }
    public boolean stopped() { return cancelled() || expired(); }
    public AiToolExecutionContext withActorAndDeadline(AiAccessContext current, Instant limit) {
        if (!Objects.equals(current.getUserId(), userId()) || !Objects.equals(current.getTenantId(), tenantId()))
            throw new IllegalArgumentException("Mismatched trusted tool actor");
        return new AiToolExecutionContext(current, agentId, sessionId, messageId, agentRevision,
                deadline.isBefore(limit) ? deadline : limit, cancellation);
    }
}
