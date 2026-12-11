package cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations;
import java.time.LocalDateTime;
import java.util.Set;

/** Constructed by the application service only; no client-supplied scope. */
public record AiOpsQuery(Long tenantId, Long actorId, boolean all, boolean self, Set<Long> deptIds,
        LocalDateTime start, LocalDateTime end, Long agentId, Long modelId, Long userId, Long ownerDeptId,
        Integer status, String requestId, Long sessionId, String type, long offset, int limit) {}
