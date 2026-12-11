package cn.iocoder.yudao.module.enterpriseai.service.agent;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiResourceTypeEnum;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiSubjectTypeEnum;
import cn.iocoder.yudao.module.enterpriseai.enums.session.AiAnswerModeEnum;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.MANAGE;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum.*;

@Service("enterpriseAiAgentKnowledgeService")
@Validated
public class AiAgentKnowledgeServiceImpl implements AiAgentKnowledgeService {
    private static final int ENABLED = 0, DISABLED = 1;
    private static final RagflowRetrievalConfig EMPTY_OVERRIDE = new RagflowRetrievalConfig(null, null, null, null, null, null);

    @Resource private AiAccessPolicyService policy;
    @Resource private AiResourceGrantService grants;
    @Resource private AiAgentMapper agents;
    @Resource private AiAgentKnowledgeMapper relations;
    @Resource private AiKnowledgeMapper knowledge;
    @Resource private AiRagflowConfigMapper configs;
    @Resource private AiAgentKnowledgeEligibility eligibility;
    @Resource private PlatformTransactionManager transactionManager;

    private AiAccessContext authorize(String permission) {
        AiAccessContext actor = policy.context();
        policy.requireFunction(actor, permission);
        return actor;
    }

    private boolean hasFunction(AiAccessContext actor, String permission) {
        try { policy.requireFunction(actor, permission); return true; }
        catch (ServiceException ex) { return false; }
    }

    private static boolean writableRevision(Long revision) {
        return revision != null && revision >= 0 && revision < Long.MAX_VALUE;
    }

    private static void checkRevision(AiAgentDO row, Long revision) {
        if (!writableRevision(revision) || !Objects.equals(row.getRevision(), revision)) throw exception(AGENT_REVISION_CONFLICT);
    }

    private static boolean active(AiAgentKnowledgeDO row) {
        return Objects.equals(row.getStatus(), ENABLED);
    }

    private Map<Long, AiKnowledgeDO> visibleKnowledge(AiAccessContext actor, Set<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return knowledge.selectList(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", actor.getTenantId()).in("id", ids))
                .stream().collect(Collectors.toMap(AiKnowledgeDO::getId, row -> row));
    }

    private static Set<Long> intersection(Set<Long> ids, Set<Long> allowed) {
        Set<Long> result = new HashSet<>(ids);
        result.retainAll(allowed);
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public AiAgentKnowledgeListRespVO list(Long agentId) {
        AiAccessContext actor = authorize(AGENT_QUERY);
        AiAgentDO agent = policy.requireAgent(actor, agentId, MANAGE);
        Long tenant = actor.getTenantId();
        List<AiAgentKnowledgeDO> rows = relations.bindings(tenant, agentId, false);
        Set<Long> ids = rows.stream().map(AiAgentKnowledgeDO::getKnowledgeId).collect(Collectors.toSet());
        Set<Long> bindIds = intersection(ids, policy.listKnowledgeIds(actor, BIND));
        Map<Long, AiKnowledgeDO> visible = visibleKnowledge(actor, bindIds);
        AiRagflowConfigDO config = configs.summary(tenant);
        boolean update = hasFunction(actor, AGENT_UPDATE) && writableRevision(agent.getRevision());
        boolean complete = rows.stream().filter(AiAgentKnowledgeServiceImpl::active)
                .allMatch(row -> visible.containsKey(row.getKnowledgeId()));
        List<AiAgentKnowledgeListRespVO.Binding> bindings = new ArrayList<>();
        for (AiAgentKnowledgeDO row : rows.stream().sorted(Comparator.comparing(AiAgentKnowledgeDO::getSort)
                .thenComparing(AiAgentKnowledgeDO::getKnowledgeId)).toList()) {
            AiKnowledgeDO kb = visible.get(row.getKnowledgeId());
            if (kb == null) continue;
            bindings.add(new AiAgentKnowledgeListRespVO.Binding(kb.getId(), kb.getName(), row.getStatus(),
                    kb.getStatus(), kb.getSyncStatus(), row.getSort(), row.getRetrievalConfig(), eligibility.available(config, kb)));
        }
        List<AiAgentKnowledgeListRespVO.GrantableKnowledge> options = new ArrayList<>();
        if (update && hasFunction(actor, KNOWLEDGE_GRANT)) {
            Set<Long> activeIds = rows.stream().filter(AiAgentKnowledgeServiceImpl::active)
                    .map(AiAgentKnowledgeDO::getKnowledgeId).collect(Collectors.toSet());
            Set<Long> grantIds = intersection(intersection(activeIds, policy.listKnowledgeIds(actor, GRANT)),
                    policy.listKnowledgeIds(actor, RETRIEVE));
            Map<Long, AiKnowledgeDO> grantable = visibleKnowledge(actor, grantIds);
            for (AiAgentKnowledgeDO row : rows) {
                AiKnowledgeDO kb = grantable.get(row.getKnowledgeId());
                if (active(row) && eligibility.eligible(config, kb, agent.getRagflowRetrievalConfig(), row.getRetrievalConfig())) {
                    options.add(new AiAgentKnowledgeListRespVO.GrantableKnowledge(kb.getId(), kb.getName()));
                }
            }
        }
        String reason = !update ? "无权修改或助手版本不可修改" : !complete ? "没有完整绑定管理权限" : null;
        return new AiAgentKnowledgeListRespVO(agentId, agent.getRevision(), reason == null, reason, bindings, options);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiAgentKnowledgeBindableRespVO> bindableList(Long agentId) {
        AiAccessContext actor = authorize(AGENT_QUERY);
        policy.requireAgent(actor, agentId, MANAGE);
        AiRagflowConfigDO config = configs.summary(actor.getTenantId());
        return visibleKnowledge(actor, policy.listKnowledgeIds(actor, BIND)).values().stream()
                .sorted(Comparator.comparing(AiKnowledgeDO::getId)).map(kb -> {
                    boolean available = eligibility.available(config, kb);
                    return new AiAgentKnowledgeBindableRespVO(kb.getId(), kb.getName(), kb.getStatus(), kb.getSyncStatus(),
                            available, available ? null : "知识库已停用或同步、配置不可用");
                }).toList();
    }

    private void transaction(Runnable work) {
        // Do not inherit a caller's earlier authorization snapshot or allow a partial independent grant commit.
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(AGENT_REVISION_CONFLICT);
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        try { tx.executeWithoutResult(status -> work.run()); }
        catch (DuplicateKeyException | ConcurrencyFailureException ex) { throw exception(AGENT_REVISION_CONFLICT); }
    }

    private Map<Long, AiKnowledgeDO> lockKnowledge(Long tenant, Set<Long> ids) {
        // Both T11 lifecycle and T17 publication acquire the config before these exact rows.
        Map<Long, AiKnowledgeDO> result = new LinkedHashMap<>();
        for (Long id : new TreeSet<>(ids)) {
            AiKnowledgeDO kb = knowledge.selectOne(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", tenant)
                    .eq("id", id).last("FOR UPDATE"));
            if (kb == null) throw exception(RESOURCE_ACCESS_DENIED);
            result.put(id, kb);
        }
        return result;
    }

    private AiAccessContext lockedActor(AiAccessContext initial) {
        AiAccessContext current = authorize(AGENT_UPDATE);
        if (!Objects.equals(current.getTenantId(), initial.getTenantId())
                || !Objects.equals(current.getUserId(), initial.getUserId())) throw exception(RESOURCE_ACCESS_DENIED);
        return current;
    }

    private AiAgentDO lockAgent(AiAccessContext initial, Long id, Long revision) {
        AiAgentDO agent = agents.lockAgent(initial.getTenantId(), id);
        AiAccessContext current = lockedActor(initial);
        if (agent == null) throw exception(RESOURCE_ACCESS_DENIED);
        policy.requireAgent(current, id, MANAGE);
        policy.requireManagementScope(current, agent.getOwnerDeptId(), agent.getUserId());
        checkRevision(agent, revision);
        return agent;
    }

    private static RagflowRetrievalConfig normalize(RagflowRetrievalConfig override) {
        return EMPTY_OVERRIDE.equals(override) ? null : override;
    }

    private static boolean same(AiAgentKnowledgeDO existing, AiAgentKnowledgeSaveReqVO.Binding item) {
        return existing != null && Objects.equals(existing.getStatus(), item.status())
                && Objects.equals(existing.getSort(), item.sort())
                && Objects.equals(existing.getRetrievalConfig(), normalize(item.retrievalConfig()));
    }

    @Override
    public void save(AiAgentKnowledgeSaveReqVO req) {
        AiAccessContext initial = authorize(AGENT_UPDATE);
        AiAgentDO hint = policy.requireAgent(initial, req.agentId(), MANAGE);
        checkRevision(hint, req.revision());
        Long tenant = initial.getTenantId();
        Map<Long, AiAgentKnowledgeSaveReqVO.Binding> desired = new LinkedHashMap<>();
        for (AiAgentKnowledgeSaveReqVO.Binding item : req.bindings()) {
            if (desired.putIfAbsent(item.knowledgeId(), item) != null) throw exception(AGENT_CONFIG_INVALID);
        }
        List<AiAgentKnowledgeDO> activeHint = relations.activeBindings(tenant, req.agentId(), false);
        Set<Long> ids = new TreeSet<>(desired.keySet());
        activeHint.forEach(row -> ids.add(row.getKnowledgeId()));
        // Reject hidden active relations without disclosing which one. Inactive unsubmitted history is untouched.
        if (!policy.listKnowledgeIds(initial, BIND).containsAll(ids)) throw exception(RESOURCE_ACCESS_DENIED);
        transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(tenant);
            Map<Long, AiKnowledgeDO> locked = lockKnowledge(tenant, ids);
            AiAgentDO agent = lockAgent(initial, req.agentId(), req.revision());
            AiAccessContext actor = lockedActor(initial);
            if (!activeHint.equals(relations.activeBindings(tenant, req.agentId(), true))) throw exception(AGENT_REVISION_CONFLICT);
            for (Long id : ids) policy.requireKnowledge(actor, id, BIND);
            List<AiAgentKnowledgeDO> current = relations.bindings(tenant, req.agentId(), true);
            Map<Long, AiAgentKnowledgeDO> existing = current.stream()
                    .collect(Collectors.toMap(AiAgentKnowledgeDO::getKnowledgeId, row -> row));
            boolean qualified = false;
            // Validate the entire intended active set before changing any row.
            for (AiAgentKnowledgeSaveReqVO.Binding item : desired.values()) {
                AiKnowledgeDO kb = locked.get(item.knowledgeId());
                AiAgentKnowledgeDO previous = existing.get(item.knowledgeId());
                RagflowRetrievalConfig override = normalize(item.retrievalConfig());
                boolean changed = !same(previous, item);
                boolean enabled = Objects.equals(item.status(), ENABLED);
                if (enabled) {
                    boolean available = eligibility.available(config, kb);
                    boolean valid = eligibility.validOverlay(kb, agent.getRagflowRetrievalConfig(), override);
                    if (changed && !available) throw exception(RESOURCE_NOT_AVAILABLE);
                    if (!valid) throw exception(RETRIEVAL_CONFIG_INVALID);
                    qualified |= available;
                } else if (override != null && (previous == null || !Objects.equals(previous.getRetrievalConfig(), override))) {
                    // Pure closure is always possible even if existing configuration is no longer usable.
                    if (!eligibility.validOverlay(kb, agent.getRagflowRetrievalConfig(), override)) throw exception(RETRIEVAL_CONFIG_INVALID);
                }
            }
            if (Objects.equals(agent.getStatus(), ENABLED) && AiAnswerModeEnum.KNOWLEDGE_ONLY.name().equals(agent.getAnswerMode())
                    && (!Boolean.TRUE.equals(agent.getKnowledgeEnabled()) || !qualified)) throw exception(AGENT_PUBLISH_NOT_AVAILABLE);
            LocalDateTime now = LocalDateTime.now();
            String user = actor.getUserId().toString();
            boolean changed = false;
            for (AiAgentKnowledgeDO row : current) {
                if (active(row) && !desired.containsKey(row.getKnowledgeId())) {
                    if (relations.update(null, relationWrite(row).set("status", DISABLED)
                            .set("updater", user).set("update_time", now)) != 1) throw exception(AGENT_REVISION_CONFLICT);
                    changed = true;
                }
            }
            for (AiAgentKnowledgeSaveReqVO.Binding item : desired.values()) {
                AiAgentKnowledgeDO previous = existing.get(item.knowledgeId());
                if (same(previous, item)) continue;
                AiAgentKnowledgeDO row = new AiAgentKnowledgeDO();
                row.setSort(item.sort()); row.setStatus(item.status()); row.setRetrievalConfig(normalize(item.retrievalConfig()));
                row.setUpdater(user); row.setUpdateTime(now);
                if (previous == null) {
                    row.setTenantId(tenant); row.setAgentId(agent.getId()); row.setKnowledgeId(item.knowledgeId());
                    row.setCreator(user);
                    if (relations.insert(row) != 1) throw exception(AGENT_REVISION_CONFLICT);
                } else if (relations.update(row, relationWrite(previous)) != 1) throw exception(AGENT_REVISION_CONFLICT);
                changed = true;
            }
            if (changed && agents.update(null, new UpdateWrapper<AiAgentDO>().eq("tenant_id", tenant).eq("id", agent.getId())
                    .eq("revision", req.revision()).set("revision", req.revision() + 1)
                    .set("updater", user).set("update_time", now)) != 1) throw exception(AGENT_REVISION_CONFLICT);
        });
    }

    private UpdateWrapper<AiAgentKnowledgeDO> relationWrite(AiAgentKnowledgeDO row) {
        return new UpdateWrapper<AiAgentKnowledgeDO>().eq("tenant_id", row.getTenantId()).eq("id", row.getId())
                .eq("agent_id", row.getAgentId()).eq("knowledge_id", row.getKnowledgeId());
    }

    @Override
    public void quickGrant(AiAgentKnowledgeQuickGrantReqVO req) {
        AiAccessContext initial = authorize(AGENT_UPDATE);
        policy.requireFunction(initial, KNOWLEDGE_GRANT);
        checkRevision(policy.requireAgent(initial, req.agentId(), MANAGE), req.revision());
        Long tenant = initial.getTenantId();
        Set<Long> ids = new TreeSet<>(req.knowledgeIds());
        if (ids.size() != req.knowledgeIds().size()) throw exception(AGENT_CONFIG_INVALID);
        List<AiResourceGrantService.GrantItem> items = req.subjects().stream().map(subject ->
                new AiResourceGrantService.GrantItem(AiSubjectTypeEnum.valueOf(subject.subjectType()), subject.subjectId(),
                        subject.includeChildren(), RETRIEVE.name(), subject.expireTime())).toList();
        // Fast rejection is not authorization: all gates repeat under the locked current snapshot.
        Set<Long> activeIds = relations.activeBindings(tenant, req.agentId(), false).stream()
                .map(AiAgentKnowledgeDO::getKnowledgeId).collect(Collectors.toSet());
        if (!activeIds.containsAll(ids) || !policy.listKnowledgeIds(initial, GRANT).containsAll(ids)
                || !policy.listKnowledgeIds(initial, RETRIEVE).containsAll(ids)) throw exception(RESOURCE_ACCESS_DENIED);
        transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(tenant);
            Map<Long, AiKnowledgeDO> locked = lockKnowledge(tenant, ids);
            AiAgentDO agent = lockAgent(initial, req.agentId(), req.revision());
            AiAccessContext actor = lockedActor(initial);
            policy.requireFunction(actor, KNOWLEDGE_GRANT);
            Map<Long, AiAgentKnowledgeDO> active = relations.activeBindings(tenant, agent.getId(), true).stream()
                    .collect(Collectors.toMap(AiAgentKnowledgeDO::getKnowledgeId, row -> row));
            for (Long id : ids) {
                AiAgentKnowledgeDO binding = active.get(id);
                if (binding == null || !eligibility.eligible(config, locked.get(id), agent.getRagflowRetrievalConfig(), binding.getRetrievalConfig())) {
                    throw exception(RESOURCE_ACCESS_DENIED);
                }
                // T04 is authoritative for GRANT, delegation, scope, subject type/ID, expiry and deletion intent.
                grants.validateSave(actor, AiResourceTypeEnum.KNOWLEDGE, id, items);
            }
            // These calls join the existing READ_COMMITTED transaction; an exception rolls back every selected library.
            for (Long id : ids) grants.save(actor, AiResourceTypeEnum.KNOWLEDGE, id, items);
        });
    }
}
