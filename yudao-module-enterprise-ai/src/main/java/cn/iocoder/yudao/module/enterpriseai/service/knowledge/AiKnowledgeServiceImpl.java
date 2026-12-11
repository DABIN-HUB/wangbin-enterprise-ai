package cn.iocoder.yudao.module.enterpriseai.service.knowledge;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.datapermission.core.util.DataPermissionUtils;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission.AiKnowledgeAclMapper;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.ragflow.RagflowConfigService;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum.*;

@Service("enterpriseAiKnowledgeService")
@Validated
@Slf4j
public class AiKnowledgeServiceImpl implements AiKnowledgeService {
    private static final RagflowRetrievalConfig DEFAULT_RETRIEVAL = new RagflowRetrievalConfig(8,
            new BigDecimal("0.3"), new BigDecimal("0.7"), 64, null, 8000);
    @Resource private AiKnowledgeMapper mapper;
    @Resource private AiRagflowConfigMapper configs;
    @Resource private AiKnowledgeTaskMapper tasks;
    @Resource private AiKnowledgeDocumentMapper documents;
    @Resource private AiAgentKnowledgeMapper bindings;
    @Resource private AiAgentMapper agents;
    @Resource private AiKnowledgeAclMapper acls;
    @Resource private AiAccessPolicyService policy;
    @Resource private AiResourceGrantService grants;
    @Resource private RagflowConfigService configService;
    @Resource private RagflowSettings settings;
    @Resource private AiKnowledgeTaskService taskService;
    @Resource private DeptApi deptApi;
    @Resource private AdminUserApi userApi;
    @Resource private PlatformTransactionManager transactionManager;

    private AiAccessContext authorize(String permission) {
        AiAccessContext actor = policy.context();
        policy.requireFunction(actor, permission);
        return actor;
    }

    private <T> T transaction(Supplier<T> work) {
        // dispatch() requires an actual committed business intent, not an outer transaction.
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(TASK_CONFLICT);
        try {
            return new TransactionTemplate(transactionManager).execute(tx -> work.get());
        } catch (org.springframework.dao.DuplicateKeyException | org.springframework.dao.ConcurrencyFailureException ex) {
            throw exception(TASK_CONFLICT);
        }
    }

    private void dispatch(Long taskId) {
        if (taskId == null) return;
        try {
            taskService.dispatch(taskId, null);
        } catch (RuntimeException ex) {
            // Local acceptance already committed; durable task recovery must decide the actual result.
            log.warn("Accepted knowledge task {} could not finish dispatch ({})", taskId, ex.getClass().getSimpleName());
        }
    }

    private boolean available(AiRagflowConfigDO config) {
        if (config == null || !Objects.equals(config.getStatus(), 0) || !Boolean.TRUE.equals(config.getHasKey())
                || !RagflowApiVersion.VERSION.equals(config.getApiVersion()) || config.getRevision() == null) return false;
        try {
            settings.requireAllowedUrl(config.getBaseUrl());
            RagflowSettings.validateTimeouts(config.getConnectTimeoutMs(), config.getReadTimeoutMs());
            return true;
        } catch (ServiceException ex) { return false; }
    }

    private void requireConfig(AiAccessContext actor, AiRagflowConfigDO config) {
        if (!available(config)) throw exception(CONFIG_NOT_EXISTS);
        configService.lockForReference(actor, config.getId(), config.getRevision());
    }

    private static boolean mapped(AiKnowledgeDO row, AiRagflowConfigDO config) {
        return row.getRagflowDatasetId() != null && row.getRagflowDatasetId().matches("[A-Za-z0-9_-]{1,128}")
                && config != null && Objects.equals(row.getRagflowConfigId(), config.getId())
                && config.getRemoteOwnerId() != null && config.getRemoteOwnerId().matches("[A-Za-z0-9_-]{1,128}");
    }

    private Long ownerDept(AiAccessContext actor, Long department, Long owner) {
        if (department != null) {
            DeptRespDTO dept = DataPermissionUtils.executeIgnore(() -> deptApi.getDept(department));
            if (dept == null || !Objects.equals(dept.getStatus(), 0)) throw exception(RESOURCE_ACCESS_DENIED);
        }
        policy.requireManagementScope(actor, department, owner);
        return department;
    }

    private static RagflowRetrievalConfig retrieval(RagflowRetrievalConfig config) {
        if (config == null) return DEFAULT_RETRIEVAL;
        if (!config.complete()) throw exception(RETRIEVAL_CONFIG_INVALID);
        return config;
    }

    private static AiKnowledgeDO values(AiKnowledgeSaveReqVO request) {
        if (!RagflowParserConfigService.validEmbedding(request.embeddingModel())) {
            throw exception(KNOWLEDGE_CONFIG_INVALID);
        }
        Map<String, Object> parser;
        try { parser = RagflowParserConfigService.validate(request.parserType(), request.parserConfig()); }
        catch (RagflowClientException ex) { throw exception(KNOWLEDGE_CONFIG_INVALID); }
        AiKnowledgeDO row = new AiKnowledgeDO();
        row.setName(request.name().strip());
        row.setDescription(request.description()); row.setAvatar(request.avatar()); row.setCategory(request.category());
        row.setTags(List.copyOf(request.tags())); row.setRagflowEmbeddingModel(request.embeddingModel());
        row.setRagflowParserType(request.parserType()); row.setRagflowParserConfig(parser);
        row.setRagflowRetrievalConfig(retrieval(request.retrievalConfig()));
        return row;
    }

    private Long enqueue(AiAccessContext actor, AiRagflowConfigDO config, AiKnowledgeDO row, AiKnowledgeTaskOperation operation, boolean embeddingChange) {
        return taskService.enqueue(actor, new AiKnowledgeTaskService.Request(row.getId(), null, config.getId(), config.getRevision(),
                row.getRevision(), operation, UUID.randomUUID().toString(), AiKnowledgeTaskMeta.dataset(embeddingChange)));
    }

    private record Accepted(Long knowledgeId, Long taskId) {}

    @Override public Long create(AiKnowledgeSaveReqVO request) {
        AiAccessContext initial = authorize(KNOWLEDGE_CREATE);
        if (request.id() != null || request.revision() != null) throw exception(KNOWLEDGE_CONFIG_INVALID);
        AiKnowledgeDO row = values(request);
        Accepted accepted = transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(initial.getTenantId());
            AiAccessContext actor = authorize(KNOWLEDGE_CREATE);
            requireConfig(actor, config);
            Long dept = request.ownerDeptId() == null ? actor.getDeptId() : request.ownerDeptId();
            row.setOwnerDeptId(ownerDept(actor, dept, actor.getUserId()));
            row.setUserId(actor.getUserId()); row.setCreator(actor.getUserId().toString()); row.setTenantId(actor.getTenantId());
            row.setRagflowConfigId(config.getId()); row.setStatus(request.status()); row.setSyncStatus("PENDING");
            row.setRevision(0L); row.setDocumentCount(0); row.setChunkCount(0);
            if (mapper.insert(row) != 1) throw exception(TASK_CONFLICT);
            grants.initializeKnowledgeOwner(actor, row.getId());
            return new Accepted(row.getId(), enqueue(actor, config, row, CREATE_DATASET, false));
        });
        dispatch(accepted.taskId());
        return accepted.knowledgeId();
    }

    private AiKnowledgeDO lockKnowledge(Long tenant, Long id) {
        AiKnowledgeDO row = mapper.selectOne(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", tenant).eq("id", id).last("FOR UPDATE"));
        if (row == null) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }

    private AiAccessContext authorizeLocked(AiKnowledgeDO row, Long revision) {
        AiAccessContext actor = authorize(KNOWLEDGE_UPDATE);
        policy.requireKnowledge(actor, row.getId(), MANAGE);
        policy.requireManagementScope(actor, row.getOwnerDeptId(), row.getUserId());
        if (!Objects.equals(row.getRevision(), revision)) throw exception(TASK_CONFLICT);
        return actor;
    }

    private boolean busy(AiKnowledgeDO row) { return tasks.hasActive(row.getTenantId(), row.getId(), null, true); }

    private boolean revisionBusy(AiKnowledgeDO row) {
        return busy(row) || tasks.hasParseObservation(row.getTenantId(), row.getId())
                || documents.hasUnresolvedParse(row.getTenantId(), row.getId())
                || tasks.currentFailedDocumentWrite(row.getTenantId(), row.getId()) != null;
    }

    @Override public void update(AiKnowledgeSaveReqVO request) {
        AiAccessContext initial = authorize(KNOWLEDGE_UPDATE);
        if (request.id() == null || request.revision() == null || request.revision() == Long.MAX_VALUE) throw exception(TASK_CONFLICT);
        AiKnowledgeDO desired = values(request);
        Long task = transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(initial.getTenantId());
            AiKnowledgeDO current = lockKnowledge(initial.getTenantId(), request.id());
            AiAccessContext actor = authorizeLocked(current, request.revision());
            boolean failed = "FAILED".equals(current.getSyncStatus());
            if ((!"READY".equals(current.getSyncStatus()) && !failed) || !mapped(current, config) || revisionBusy(current)) throw exception(TASK_CONFLICT);
            if (!Objects.equals(current.getStatus(), request.status())) throw exception(KNOWLEDGE_CONFIG_INVALID);
            // A known failed update still owns the desired model, even when the submitted value is unchanged.
            AiKnowledgeTaskDO previous = failed ? tasks.failedDatasetUpdate(actor.getTenantId(), current.getId(), current.getRevision()) : null;
            if (failed && (previous == null || previous.getRequestMeta() == null)) throw exception(TASK_CONFLICT);
            boolean retainedEmbedding = previous != null && Boolean.TRUE.equals(previous.getRequestMeta().embeddingChange());
            boolean changedEmbedding = !Objects.equals(current.getRagflowEmbeddingModel(), request.embeddingModel());
            boolean embeddingChange = retainedEmbedding || changedEmbedding;
            if (embeddingChange && (failed && !retainedEmbedding || documents.hasDocuments(actor.getTenantId(), current.getId()))) {
                throw exception(EMBEDDING_CHANGE_NOT_ALLOWED);
            }
            Long dept = ownerDept(actor, request.ownerDeptId(), current.getUserId());
            boolean remote = failed || embeddingChange || !Objects.equals(current.getName(), desired.getName())
                    || !Objects.equals(current.getRagflowParserType(), desired.getRagflowParserType())
                    || !Objects.equals(current.getRagflowParserConfig(), desired.getRagflowParserConfig());
            if (remote) requireConfig(actor, config);
            desired.setId(current.getId()); desired.setRevision(current.getRevision() + 1);
            // Use entity metadata for the JSON type handlers, explicit wrapper sets for nullable business columns.
            desired.setDescription(null); desired.setAvatar(null); desired.setCategory(null);
            if (mapper.update(desired, new UpdateWrapper<AiKnowledgeDO>().eq("tenant_id", actor.getTenantId())
                    .eq("id", current.getId()).eq("revision", current.getRevision())
                    .set("description", request.description()).set("avatar", request.avatar()).set("category", request.category())
                    .set("owner_dept_id", dept)) != 1) throw exception(TASK_CONFLICT);
            if (!remote) return null;
            Long id = enqueue(actor, config, desired, UPDATE_DATASET, embeddingChange);
            tasks.cancelSupersededDatasetFailures(actor.getTenantId(), desired.getId(), desired.getRevision());
            return id;
        });
        dispatch(task);
    }

    @Override public void updateSearchConfig(AiKnowledgeSearchConfigReqVO request) {
        AiAccessContext initial = authorize(KNOWLEDGE_UPDATE);
        if (request.revision() == Long.MAX_VALUE) throw exception(TASK_CONFLICT);
        if (request.retrievalConfig() == null || !request.retrievalConfig().complete()) throw exception(RETRIEVAL_CONFIG_INVALID);
        transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(initial.getTenantId());
            AiKnowledgeDO row = lockKnowledge(initial.getTenantId(), request.id());
            AiAccessContext actor = authorizeLocked(row, request.revision());
            if (!"READY".equals(row.getSyncStatus()) || !mapped(row, config) || revisionBusy(row)) throw exception(TASK_CONFLICT);
            AiKnowledgeDO desired = new AiKnowledgeDO();
            desired.setRagflowRetrievalConfig(request.retrievalConfig());
            desired.setRevision(row.getRevision() + 1);
            if (mapper.update(desired, new UpdateWrapper<AiKnowledgeDO>().eq("tenant_id", actor.getTenantId())
                    .eq("id", row.getId()).eq("revision", row.getRevision())) != 1) throw exception(TASK_CONFLICT);
            return null;
        });
    }

    @Override public AiKnowledgeParserOptionsRespVO parserOptions() {
        AiAccessContext actor = policy.context();
        policy.requireAnyFunction(actor, KNOWLEDGE_QUERY, KNOWLEDGE_CREATE, KNOWLEDGE_UPDATE);
        return new AiKnowledgeParserOptionsRespVO(RagflowApiVersion.VERSION, RagflowApiVersion.PARSERS, DEFAULT_RETRIEVAL,
                new AiKnowledgeParserOptionsRespVO.ParserFields(new AiKnowledgeParserOptionsRespVO.General(
                        RagflowParserConfigService.GENERAL_COMPONENT,
                        new AiKnowledgeParserOptionsRespVO.Range(RagflowParserConfigService.CHUNK_MIN, RagflowParserConfigService.CHUNK_MAX),
                        new AiKnowledgeParserOptionsRespVO.Delimiters(RagflowParserConfigService.DELIMITERS_MAX, RagflowParserConfigService.DELIMITER_LENGTH_MAX),
                        new AiKnowledgeParserOptionsRespVO.ParentChild(true, RagflowParserConfigService.DELIMITER_LENGTH_MAX))),
                new AiKnowledgeParserOptionsRespVO.Limits(RagflowRetrievalConfig.TOP_K_MIN, RagflowRetrievalConfig.TOP_K_MAX,
                        RagflowRetrievalConfig.CANDIDATE_MAX, RagflowRetrievalConfig.MAX_EVIDENCE_CHARS, RagflowRetrievalConfig.RERANK_MODEL_MAX_LENGTH),
                "model@factory", "CONFIGURED_ID");
    }

    @Override public void updateStatus(AiKnowledgeStatusReqVO request) {
        AiAccessContext initial = authorize(KNOWLEDGE_UPDATE);
        transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(initial.getTenantId());
            AiKnowledgeDO row = lockKnowledge(initial.getTenantId(), request.id());
            AiAccessContext actor = authorizeLocked(row, request.revision());
            if (request.status() == 0) {
                if (!"READY".equals(row.getSyncStatus()) || !mapped(row, config) || busy(row)) throw exception(TASK_CONFLICT);
                requireConfig(actor, config);
            }
            if (!Objects.equals(row.getStatus(), request.status()) && mapper.update(null, new UpdateWrapper<AiKnowledgeDO>()
                    .eq("tenant_id", actor.getTenantId()).eq("id", row.getId()).eq("revision", row.getRevision())
                    .set("status", request.status())) != 1) throw exception(TASK_CONFLICT);
            return null;
        });
    }

    private static final Set<String> KNOWN_CREATE_FAILURES = Set.of("HANDLER_UNAVAILABLE", "ACTOR_OR_CONFIG_UNAVAILABLE",
            "LEASE_BUDGET_LOST", "INVALID_REQUEST", "BUSINESS_REJECTED");

    /** Never infer non-creation from a missing mapping alone. Inspect the entire retained create history. */
    private boolean neverCreated(AiKnowledgeDO row, boolean lock) {
        Long tenant = row.getTenantId(), id = row.getId();
        if (row.getRagflowDatasetId() != null || !"FAILED".equals(row.getSyncStatus())
                || documents.historicalDocument(tenant, id, lock) != null) return false;
        List<AiKnowledgeTaskDO> history = tasks.history(tenant, id, lock);
        return !history.isEmpty() && history.stream().allMatch(task -> task.getOperation() == CREATE_DATASET
                && task.getDocumentId() == null && task.getRemoteDatasetId() == null && task.getRemoteDocumentId() == null
                && Objects.equals(task.getConfigId(), row.getRagflowConfigId())
                && Objects.equals(task.getTargetRevision(), row.getRevision()) && AiKnowledgeTaskMeta.dataset().equals(task.getRequestMeta())
                && task.getTaskStatus() == AiKnowledgeTaskStatus.FAILED && task.getFinishTime() != null
                && task.getLeaseToken() == null && task.getLeaseUntil() == null && task.getNextRunTime() == null
                && task.getErrorCode() != null && KNOWN_CREATE_FAILURES.contains(task.getErrorCode()));
    }

    private boolean deletionAllowed(AiKnowledgeDO row, AiRagflowConfigDO config, boolean lock) {
        Long tenant = row.getTenantId(), id = row.getId();
        if (row.getRevision() == null || row.getRevision() < 0 || row.getRevision() == Long.MAX_VALUE
                || bindings.hasActiveBinding(tenant, id, lock) || documents.hasUnresolvedParse(tenant, id, lock)
                || tasks.hasActive(tenant, id, null, lock) || tasks.hasParseObservation(tenant, id, lock)
                || tasks.hasDeleteIntent(tenant, id, lock) || tasks.deletedHistory(tenant, id, lock) != null) return false;
        if (row.getRagflowDatasetId() == null) return neverCreated(row, lock);
        if (!mapped(row, config) || !available(config)) return false;
        if ("READY".equals(row.getSyncStatus())) return true;
        if (!"FAILED".equals(row.getSyncStatus())) return false;
        AiKnowledgeTaskDO failed = tasks.failedDatasetUpdate(tenant, id, row.getRevision(), lock);
        return failed != null && Objects.equals(failed.getConfigId(), row.getRagflowConfigId())
                && Objects.equals(failed.getRemoteDatasetId(), row.getRagflowDatasetId());
    }

    @Override public void delete(Long id, Long revision) {
        AiAccessContext initial = authorize(KNOWLEDGE_DELETE);
        if (id == null || id <= 0 || revision == null || revision < 0) throw exception(TASK_CONFLICT);
        Long taskId = transaction(() -> {
            AiRagflowConfigDO config = configs.lockConfig(initial.getTenantId());
            AiKnowledgeDO row = lockKnowledge(initial.getTenantId(), id);
            AiAccessContext actor = authorize(KNOWLEDGE_DELETE);
            policy.requireKnowledge(actor, id, MANAGE);
            policy.requireManagementScope(actor, row.getOwnerDeptId(), row.getUserId());
            if (!Objects.equals(row.getRevision(), revision) || !deletionAllowed(row, config, true)) throw exception(TASK_CONFLICT);
            boolean localOnly = row.getRagflowDatasetId() == null;
            if (!localOnly) requireConfig(actor, config);
            if (mapper.update(null, new UpdateWrapper<AiKnowledgeDO>().eq("tenant_id", actor.getTenantId())
                    .eq("id", id).eq("revision", revision).set("status", 1).set("sync_status", "DELETING")
                    .set("revision", revision + 1).set("sync_error", null)) != 1) throw exception(TASK_CONFLICT);
            row.setRevision(revision + 1);
            if (!localOnly) return enqueue(actor, config, row, DELETE_DATASET, false);
            // No remote call or synthetic DELETE task: preserve the rejected create task as terminal history.
            int retired = tasks.update(null, new UpdateWrapper<AiKnowledgeTaskDO>().eq("tenant_id", actor.getTenantId())
                    .eq("knowledge_id", id).eq("operation", CREATE_DATASET.name()).eq("task_status", "FAILED")
                    .set("task_status", "CANCELLED"));
            if (retired < 1) throw exception(TASK_CONFLICT);
            bindings.closeBindings(actor.getTenantId(), id);
            acls.closeGrants(actor.getTenantId(), id);
            if (mapper.delete(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", actor.getTenantId()).eq("id", id)
                    .eq("revision", revision + 1).eq("status", 1)) != 1) throw exception(TASK_CONFLICT);
            return null;
        });
        dispatch(taskId);
    }

    private boolean hasFunction(AiAccessContext actor, String permission) {
        try { policy.requireFunction(actor, permission); return true; }
        catch (ServiceException ex) { return false; }
    }

    @Override public AiKnowledgeAgentsRespVO agents(Long knowledgeId) {
        AiAccessContext actor = authorize(KNOWLEDGE_QUERY);
        AiKnowledgeDO row = policy.requireKnowledge(actor, knowledgeId, MANAGE);
        Set<Long> manageable = hasFunction(actor, AGENT_QUERY) ? policy.listAgentIds(actor, AiAgentActionEnum.MANAGE) : Set.of();
        Set<Long> usable = hasFunction(actor, AGENT_USE) ? policy.listAgentIds(actor, AiAgentActionEnum.USE) : Set.of();
        Set<Long> visible = new HashSet<>(manageable);
        visible.addAll(usable);
        List<AiKnowledgeAgentsRespVO.Agent> list = new ArrayList<>();
        if (!visible.isEmpty()) {
            List<AiAgentKnowledgeDO> relations = bindings.selectList(new QueryWrapper<AiAgentKnowledgeDO>()
                    .select("agent_id", "status").eq("tenant_id", actor.getTenantId()).eq("knowledge_id", knowledgeId)
                    .in("agent_id", visible).orderByAsc("sort", "id"));
            Set<Long> related = relations.stream().map(AiAgentKnowledgeDO::getAgentId).collect(Collectors.toSet());
            if (!related.isEmpty()) {
                Map<Long, AiAgentDO> rows = agents.selectList(new QueryWrapper<AiAgentDO>().select("id", "name", "avatar", "status")
                        .eq("tenant_id", actor.getTenantId()).in("id", related)).stream()
                        .collect(Collectors.toMap(AiAgentDO::getId, a -> a));
                for (AiAgentKnowledgeDO relation : relations) {
                    AiAgentDO agent = rows.get(relation.getAgentId());
                    if (agent != null && (manageable.contains(agent.getId()) || Objects.equals(agent.getStatus(), 0))) {
                        list.add(new AiKnowledgeAgentsRespVO.Agent(agent.getId(), agent.getName(), agent.getAvatar(), agent.getStatus(), relation.getStatus()));
                    }
                }
            }
        }
        boolean allowed = hasFunction(actor, KNOWLEDGE_DELETE) && deletionAllowed(row, configs.summary(actor.getTenantId()), false);
        return new AiKnowledgeAgentsRespVO(List.copyOf(list), allowed);
    }

    private Map<Long, AiKnowledgeStatisticsRespVO> statistics(AiAccessContext actor, Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return documents.statistics(actor.getTenantId(), ids).stream()
                .collect(Collectors.toMap(AiKnowledgeStatisticsRespVO::knowledgeId, s -> s));
    }

    @Override public AiKnowledgeStatisticsRespVO statistics(Long knowledgeId) {
        AiAccessContext actor = authorize(KNOWLEDGE_QUERY);
        AiKnowledgeDO row = policy.requireKnowledge(actor, knowledgeId, MANAGE);
        return statistics(actor, List.of(row.getId())).getOrDefault(row.getId(), AiKnowledgeStatisticsRespVO.empty(row.getId()));
    }

    private QueryWrapper<AiKnowledgeDO> scoped(AiAccessContext actor, Set<Long> ids) {
        return new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", actor.getTenantId()).in("id", ids);
    }

    @Override public PageResult<AiKnowledgeRespVO> page(AiKnowledgePageReqVO request, boolean mine) {
        AiAccessContext actor = authorize(KNOWLEDGE_QUERY);
        Set<Long> ids = policy.listKnowledgeIds(actor, MANAGE);
        if (ids.isEmpty()) return new PageResult<>(List.of(), 0L);
        PageResult<AiKnowledgeDO> rows = mapper.selectPage(request, scoped(actor, ids)
                .eq(mine, "user_id", actor.getUserId())
                .like(request.getName() != null && !request.getName().isBlank(), "name", request.getName())
                .eq(request.getCategory() != null && !request.getCategory().isBlank(), "category", request.getCategory())
                .eq(request.getOwnerDeptId() != null, "owner_dept_id", request.getOwnerDeptId())
                .eq(request.getStatus() != null, "status", request.getStatus())
                .eq(request.getSyncStatus() != null, "sync_status", request.getSyncStatus()).orderByDesc("id"));
        return new PageResult<>(project(actor, rows.getList()), rows.getTotal());
    }

    @Override public AiKnowledgeRespVO get(Long id) {
        AiAccessContext actor = authorize(KNOWLEDGE_QUERY);
        AiKnowledgeDO row = policy.requireKnowledge(actor, id, MANAGE);
        return project(actor, List.of(row)).getFirst();
    }

    @Override public List<AiKnowledgeSimpleRespVO> simpleList() {
        AiAccessContext actor = authorize(KNOWLEDGE_QUERY);
        Set<Long> ids = policy.listKnowledgeIds(actor, MANAGE);
        if (ids.isEmpty()) return List.of();
        return mapper.selectList(scoped(actor, ids).orderByDesc("id")).stream().map(row -> new AiKnowledgeSimpleRespVO(
                row.getId(), row.getName(), row.getStatus(), row.getSyncStatus(), policy.knowledgeCapabilities(actor, row.getId()))).toList();
    }

    @Override public List<AiKnowledgeDocumentAccessRespVO> documentSimpleList() {
        AiAccessContext actor = authorize(KNOWLEDGE_DOCUMENT_QUERY);
        Set<Long> managed = policy.listKnowledgeIds(actor, DOC_MANAGE);
        Set<Long> readable = policy.listKnowledgeIds(actor, READ_SOURCE);
        Set<Long> downloadable = hasFunction(actor, KNOWLEDGE_DOCUMENT_DOWNLOAD)
                ? policy.listKnowledgeIds(actor, DOWNLOAD) : Set.of();
        Set<Long> ids = new HashSet<>(managed);
        ids.addAll(readable);
        ids.addAll(downloadable);
        if (ids.isEmpty()) return List.of();

        AiRagflowConfigDO config = configs.summary(actor.getTenantId());
        boolean usableConfig = available(config);
        List<AiKnowledgeDocumentAccessRespVO> result = new ArrayList<>();
        for (AiKnowledgeDO row : mapper.documentAccessCandidates(actor.getTenantId(), ids)) {
            Long id = row.getId();
            // Failed deletion is still an accepted intent. Cleanup belongs to management/tasks, not the document directory.
            if (!mapped(row, config) || "DELETING".equals(row.getSyncStatus())
                    || tasks.hasDeleteIntent(actor.getTenantId(), id, false)) continue;
            Set<String> capabilities = new LinkedHashSet<>();
            if (managed.contains(id)) capabilities.add(DOC_MANAGE.name());
            // Use rights are independent of management and require a currently usable local mapping/configuration.
            if (usableConfig && Objects.equals(row.getStatus(), 0) && "READY".equals(row.getSyncStatus())) {
                if (readable.contains(id)) capabilities.add(READ_SOURCE.name());
                if (downloadable.contains(id)) capabilities.add(DOWNLOAD.name());
            }
            if (!capabilities.isEmpty()) result.add(new AiKnowledgeDocumentAccessRespVO(
                    id, row.getName(), row.getStatus(), row.getSyncStatus(), Set.copyOf(capabilities)));
        }
        return List.copyOf(result);
    }

    private List<AiKnowledgeRespVO> project(AiAccessContext actor, List<AiKnowledgeDO> rows) {
        Set<Long> departments = rows.stream().map(AiKnowledgeDO::getOwnerDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> users = rows.stream().map(AiKnowledgeDO::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        // Only resolve names for already authorized rows; keep the system API's existing visibility restrictions.
        Map<Long, DeptRespDTO> deptMap = deptApi.getDeptMap(departments);
        Map<Long, AdminUserRespDTO> userMap = userApi.getUserMap(users);
        AiRagflowConfigDO config = configs.summary(actor.getTenantId());
        boolean available = available(config);
        Map<Long, AiKnowledgeStatisticsRespVO> statistics = statistics(actor, rows.stream().map(AiKnowledgeDO::getId).toList());
        return rows.stream().map(row -> {
            AiKnowledgeStatisticsRespVO counts = statistics.getOrDefault(row.getId(), AiKnowledgeStatisticsRespVO.empty(row.getId()));
            DeptRespDTO dept = row.getOwnerDeptId() == null ? null : deptMap.get(row.getOwnerDeptId());
            AdminUserRespDTO user = userMap.get(row.getUserId());
            return new AiKnowledgeRespVO(row.getId(), row.getName(), row.getDescription(), row.getAvatar(), row.getOwnerDeptId(),
                    dept == null ? null : dept.getName(), row.getUserId(), user == null ? null : user.getNickname(), row.getCategory(),
                    row.getTags(), row.getRagflowEmbeddingModel(), row.getRagflowParserType(), row.getRagflowParserConfig(), row.getRagflowRetrievalConfig(),
                    row.getStatus(), row.getSyncStatus(), row.getSyncError(), row.getRevision(), counts.documentCount(), counts.chunkCount(),
                    policy.knowledgeCapabilities(actor, row.getId()), available && Objects.equals(config.getId(), row.getRagflowConfigId()),
                    row.getCreateTime(), row.getUpdateTime());
        }).toList();
    }

    @Override public AiKnowledgeCreateOptionsRespVO createOptions() {
        AiAccessContext actor = policy.context(); policy.requireAnyFunction(actor, KNOWLEDGE_CREATE, KNOWLEDGE_UPDATE);
        return new AiKnowledgeCreateOptionsRespVO(RagflowApiVersion.VERSION, RagflowApiVersion.PARSERS,
                DEFAULT_RETRIEVAL, available(configs.summary(actor.getTenantId())), actor.getDeptId());
    }
}
