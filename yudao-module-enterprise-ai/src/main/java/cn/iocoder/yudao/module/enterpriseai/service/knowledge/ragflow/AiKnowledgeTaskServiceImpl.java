package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.task.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.AiAgentKnowledgeMapper;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.ragflow.RagflowConfigService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;
import static cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.AiKnowledgeTaskHandler.*;

@Service("enterpriseAiKnowledgeTaskService")
public class AiKnowledgeTaskServiceImpl implements AiKnowledgeTaskService, SmartInitializingSingleton {
    private static final int POLL_SECONDS = 30;
    private static final int MAX_OBSERVATIONS = 2880; // per automatic observation round (at least 24h at 30s intervals)
    private static final int FILE_WAIT_MINUTES = 10;
    private static final long JOB_BUDGET_MS = 420_000L;
    private static final String READY = "READY";
    private static final String UNKNOWN_SYNC = "UNKNOWN";
    private static final String FAILED_SYNC = "FAILED";
    @Value("${yudao.tenant.enable:true}") private boolean tenantEnabled;
    @Resource private AiKnowledgeTaskMapper tasks;
    @Resource private AiKnowledgeMapper knowledgeMapper;
    @Resource private AiKnowledgeDocumentMapper documentMapper;
    @Resource private AiAgentKnowledgeMapper agentKnowledgeMapper;
    @Resource private AiRagflowConfigMapper configs;
    @Resource private AiAccessPolicyService policy;
    @Resource private RagflowConfigService configService;
    @Resource private RagflowClient client;
    @Resource private RagflowSettings settings;
    @Resource private PlatformTransactionManager transactionManager;
    @Resource private ObjectProvider<AiKnowledgeTaskHandler> operationHandlers;
    private final Map<AiKnowledgeTaskOperation, AiKnowledgeTaskHandler> handlers = new EnumMap<>(AiKnowledgeTaskOperation.class);

    @Override
    public void afterSingletonsInstantiated() {
        operationHandlers.orderedStream().forEach(handler -> {
            if (handler.operation() == null || handlers.putIfAbsent(handler.operation(), handler) != null) {
                throw new IllegalStateException("Duplicate or invalid RAGFlow task handler");
            }
        });
    }

    private Long tenant() {
        if (!tenantEnabled) return 0L;
        Long id = TenantContextHolder.getTenantId();
        if (id == null || id <= 0 || TenantContextHolder.isIgnore()) throw exception(RESOURCE_ACCESS_DENIED);
        return id;
    }

    private AiAccessContext actor(Long userId, Long tenant) {
        AiAccessContext context = policy.context(userId);
        if (!Objects.equals(context.getTenantId(), tenant)) throw exception(RESOURCE_ACCESS_DENIED);
        return context;
    }

    private static boolean positive(Long value) { return value != null && value > 0; }
    private static boolean revision(Long value) { return value != null && value >= 0; }
    private static boolean remoteId(String value) { return value != null && value.matches("[A-Za-z0-9_-]{1,128}"); }
    private static boolean digest(String value) { return value != null && value.matches("[0-9a-f]{64}"); }

    private static void validate(Request request) {
        if (request == null || !positive(request.knowledgeId()) || !positive(request.configId())
                || !revision(request.configRevision()) || !revision(request.targetRevision()) || request.operation() == null
                || request.requestKey() == null || !request.requestKey().matches("[A-Za-z0-9_-]{1,64}")
                || request.metadata() == null || request.operation() == CLEANUP_REPLACED_DOCUMENT) throw exception(RESOURCE_NOT_AVAILABLE);
        AiKnowledgeTaskMeta meta = request.metadata();
        if (meta.embeddingChange() != null && (request.operation() != UPDATE_DATASET || !meta.embeddingChange())) {
            throw exception(RESOURCE_NOT_AVAILABLE);
        }
        if (!validChunkMeta(request.operation(),meta)) throw exception(RESOURCE_NOT_AVAILABLE);
        if (request.operation().document() ? !positive(request.documentId()) || !revision(meta.knowledgeRevision())
                || meta.documentVersion() == null || meta.documentVersion() <= 0
                : request.documentId() != null || meta.knowledgeRevision() != null || meta.documentVersion() != null) {
            throw exception(RESOURCE_NOT_AVAILABLE);
        }
        if (request.operation().file() ? meta.fileSize() == null || meta.fileSize() <= 0 || meta.fileSize() > 128L * 1024 * 1024 || !digest(meta.fileSha256()) || meta.autoParse() == null
                : meta.fileSize() != null || meta.fileSha256() != null || meta.autoParse() != null) {
            throw exception(RESOURCE_NOT_AVAILABLE);
        }
    }

    private static boolean validChunkMeta(AiKnowledgeTaskOperation op,AiKnowledgeTaskMeta meta) {
        if (!op.chunk()) return meta.chunkIds()==null && meta.chunkAvailable()==null && meta.chunkDigest()==null;
        var ids=meta.chunkIds();
        return ids!=null && ids.size()<=20 && ids.stream().allMatch(AiKnowledgeTaskServiceImpl::remoteId)
                && new HashSet<>(ids).size()==ids.size()
                && (op==CREATE_CHUNK?ids.isEmpty():op==UPDATE_CHUNK_STATUS?!ids.isEmpty():ids.size()==1)
                && (op==UPDATE_CHUNK_STATUS?meta.chunkAvailable()!=null:meta.chunkAvailable()==null)
                && (op.chunkContent()?digest(meta.chunkDigest()):meta.chunkDigest()==null);
    }

    private TransactionTemplate transaction() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    private static void outsideTransaction() {
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(SYNC_FAILED);
    }

    private AiKnowledgeDO knowledge(Long tenant, Long id, boolean lock) {
        if (id == null) return null;
        return knowledgeMapper.selectOne(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", tenant).eq("id", id)
                .last(lock ? "FOR UPDATE" : ""));
    }

    private AiKnowledgeDocumentDO document(Long tenant, Long knowledgeId, Long id, boolean lock) {
        if (id == null) return null;
        return documentMapper.selectOne(new QueryWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", tenant)
                .eq("id", id).eq("knowledge_id", knowledgeId).last(lock ? "FOR UPDATE" : ""));
    }

    /** All coordinator mutations acquire rows in this order, even for an obsolete/missing target. */
    private record Locked(AiRagflowConfigDO config, AiKnowledgeDO knowledge, AiKnowledgeDocumentDO document, AiKnowledgeTaskDO task) {}

    private Locked lock(Long tenant, AiKnowledgeTaskDO hint) {
        AiRagflowConfigDO config = configs.lockConfig(tenant);
        AiKnowledgeDO knowledge = knowledge(tenant, hint.getKnowledgeId(), true);
        AiKnowledgeDocumentDO document = document(tenant, hint.getKnowledgeId(), hint.getDocumentId(), true);
        AiKnowledgeTaskDO task = tasks.lock(tenant, hint.getId());
        if (task == null || !Objects.equals(task.getKnowledgeId(), hint.getKnowledgeId())
                || !Objects.equals(task.getDocumentId(), hint.getDocumentId()) || !Objects.equals(task.getConfigId(), hint.getConfigId())) {
            return null;
        }
        return new Locked(config, knowledge, document, task);
    }

    private void authorize(AiAccessContext actor, AiKnowledgeDO knowledge, AiKnowledgeTaskOperation operation) {
        if (knowledge == null || !Objects.equals(knowledge.getTenantId(), actor.getTenantId())) throw exception(RESOURCE_ACCESS_DENIED);
        policy.requireFunction(actor, operation.permission());
        policy.requireKnowledge(actor, knowledge.getId(), operation.action());
        // Use the current locked owner too, not just a potentially earlier authorization snapshot.
        policy.requireManagementScope(actor, knowledge.getOwnerDeptId(), knowledge.getUserId());
    }

    private static boolean sameRequest(AiKnowledgeTaskDO task, Request request) {
        return task.getOperation() == request.operation() && Objects.equals(task.getKnowledgeId(), request.knowledgeId())
                && Objects.equals(task.getDocumentId(), request.documentId()) && Objects.equals(task.getConfigId(), request.configId())
                && Objects.equals(task.getConfigRevision(), request.configRevision()) && Objects.equals(task.getTargetRevision(), request.targetRevision())
                && Objects.equals(task.getRequestMeta(), request.metadata());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public Long enqueue(AiAccessContext context, Request request) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) throw exception(SYNC_FAILED);
        validate(request);
        Long tenant = tenant();
        if (context == null || !Objects.equals(tenant, context.getTenantId())) throw exception(RESOURCE_ACCESS_DENIED);
        // Re-acquire in the caller's business transaction. No credentials are read by the row lock.
        AiRagflowConfigDO config = configs.lockConfig(tenant);
        AiKnowledgeDO knowledge = knowledge(tenant, request.knowledgeId(), true);
        AiKnowledgeDocumentDO document = document(tenant, request.knowledgeId(), request.documentId(), true);
        AiAccessContext user = actor(context.getUserId(), tenant);
        authorize(user, knowledge, request.operation());
        if (Boolean.TRUE.equals(request.metadata().autoParse())) authorize(user, knowledge, START_PARSE);
        AiKnowledgeTaskDO existing = tasks.lockRequest(tenant, request.requestKey());
        if (existing != null) {
            if (!sameRequest(existing, request)) throw exception(REQUEST_DUPLICATE);
            return existing.getId();
        }
        configService.lockForReference(user, request.configId(), request.configRevision());
        AiKnowledgeTaskDO task = new AiKnowledgeTaskDO();
        task.setTenantId(tenant); task.setKnowledgeId(request.knowledgeId()); task.setDocumentId(request.documentId());
        task.setConfigId(request.configId()); task.setConfigRevision(request.configRevision()); task.setTargetRevision(request.targetRevision());
        task.setOperation(request.operation()); task.setRequestKey(request.requestKey()); task.setRequestMeta(request.metadata());
        task.setActorUserId(user.getUserId()); task.setCreator(user.getUserId().toString());
        task.setRemoteDatasetId(knowledge.getRagflowDatasetId());
        task.setRemoteDocumentId(document == null ? null : document.getRagflowDocumentId());
        task.setTaskStatus(PENDING); task.setRetryCount(0);
        task.setNextRunTime(request.operation().file() || request.operation().chunkContent() ? LocalDateTime.now().plusMinutes(FILE_WAIT_MINUTES) : LocalDateTime.now());
        Locked target = new Locked(config, knowledge, document, task);
        if (embeddingChange(task) && documentMapper.hasDocuments(tenant, task.getKnowledgeId())) throw exception(EMBEDDING_CHANGE_NOT_ALLOWED);
        if (!current(target) || deletionBlocked(target, true) || tasks.hasActive(tenant, task.getKnowledgeId(), null, true)
                || tasks.hasTargetRevision(tenant, task.getKnowledgeId(), task.getDocumentId(), task.getTargetRevision())) {
            throw exception(TASK_CONFLICT);
        }
        if (tasks.insert(task) != 1) throw exception(TASK_CONFLICT);
        projectSync(target, "PENDING", null);
        return task.getId();
    }

    private boolean configCurrent(Locked target) {
        AiRagflowConfigDO c = target.config(); AiKnowledgeTaskDO t = target.task();
        if (c == null || !Objects.equals(c.getTenantId(), t.getTenantId()) || !Objects.equals(c.getId(), t.getConfigId())
                || !Objects.equals(c.getRevision(), t.getConfigRevision()) || !Objects.equals(c.getStatus(), 0)
                || !Boolean.TRUE.equals(c.getHasKey()) || !RagflowApiVersion.VERSION.equals(c.getApiVersion())) return false;
        try {
            settings.requireAllowedUrl(c.getBaseUrl());
            RagflowSettings.validateTimeouts(c.getConnectTimeoutMs(), c.getReadTimeoutMs());
            return true;
        } catch (ServiceException ex) { return false; }
    }

    /** Check full persisted target, not a name or a caller-supplied remote identifier. */
    private static boolean resourceCurrent(Locked target) {
        AiKnowledgeTaskDO t = target.task(); AiKnowledgeDO k = target.knowledge(); AiKnowledgeDocumentDO doc = target.document();
        if (k == null || t.getOperation() == null || t.getRequestMeta() == null || !Objects.equals(k.getTenantId(), t.getTenantId())
                || !Objects.equals(k.getId(), t.getKnowledgeId()) || !Objects.equals(k.getRagflowConfigId(), t.getConfigId())
                || !Objects.equals(k.getRagflowDatasetId(), t.getRemoteDatasetId())) return false;
        if (t.getRequestMeta().embeddingChange() != null && (t.getOperation() != UPDATE_DATASET || !t.getRequestMeta().embeddingChange())) return false;
        if (!validChunkMeta(t.getOperation(),t.getRequestMeta()) || t.getOperation().chunk() &&
                (t.getRequestMeta().documentVersion()==null || t.getRequestMeta().documentVersion()<=0 || t.getRequestMeta().documentVersion()==Integer.MAX_VALUE)) return false;
        if (t.getOperation() == CREATE_DATASET) {
            if (t.getRemoteDatasetId() != null) return false;
        } else if (!remoteId(t.getRemoteDatasetId())) return false;
        if (t.getOperation() == DELETE_DATASET && (!Objects.equals(k.getStatus(), 1)
                || !Set.of("DELETING", FAILED_SYNC, UNKNOWN_SYNC).contains(k.getSyncStatus()))) return false;
        if (!t.getOperation().document()) return t.getDocumentId() == null && t.getRemoteDocumentId() == null
                && Objects.equals(k.getRevision(), t.getTargetRevision());
        return doc != null && READY.equals(k.getSyncStatus()) && Objects.equals(doc.getTenantId(), t.getTenantId())
                && Objects.equals(doc.getKnowledgeId(), t.getKnowledgeId()) && Objects.equals(doc.getId(), t.getDocumentId())
                && Objects.equals(k.getRevision(), t.getRequestMeta().knowledgeRevision())
                && Objects.equals(doc.getRevision(), t.getTargetRevision()) && Objects.equals(doc.getVersion(),
                        t.getOperation().chunk() && t.getTaskStatus()==SUCCESS ? Math.incrementExact(t.getRequestMeta().documentVersion()) : t.getRequestMeta().documentVersion())
                && (t.getOperation()!=DELETE_DOCUMENT || Objects.equals(doc.getStatus(),1) && Set.of("PENDING","SYNCING","FAILED","UNKNOWN","DELETING").contains(doc.getSyncStatus()))
                && Objects.equals(doc.getRagflowDocumentId(), t.getRemoteDocumentId())
                && (t.getOperation() == UPLOAD_DOCUMENT ? t.getRemoteDocumentId() == null : remoteId(t.getRemoteDocumentId()));
    }

    private boolean current(Locked target) {
        return configCurrent(target) && resourceCurrent(target) && stageCurrent(target)
                && (target.task().getOperation() == CREATE_DATASET || remoteId(target.config().getRemoteOwnerId()));
    }

    /** A continuation can only act on the successful immediate predecessor in this exact document lifecycle. */
    private boolean stageCurrent(Locked target) {
        AiKnowledgeTaskDO t = target.task();
        if (t.getSourceTaskId() == null) return t.getOperation() != CLEANUP_REPLACED_DOCUMENT;
        AiKnowledgeTaskDO prior = tasks.find(t.getTenantId(), t.getSourceTaskId());
        if (prior == null || prior.getTaskStatus() != SUCCESS || !Objects.equals(prior.getKnowledgeId(), t.getKnowledgeId())
                || !Objects.equals(prior.getDocumentId(), t.getDocumentId()) || !Objects.equals(prior.getConfigId(), t.getConfigId())
                || !Objects.equals(prior.getConfigRevision(), t.getConfigRevision()) || !Objects.equals(prior.getRemoteDatasetId(), t.getRemoteDatasetId())
                || prior.getRequestMeta() == null || !Objects.equals(prior.getRequestMeta().knowledgeRevision(), t.getRequestMeta().knowledgeRevision())
                || prior.getTargetRevision() == null || prior.getTargetRevision() == Long.MAX_VALUE
                || prior.getTargetRevision() + 1 != t.getTargetRevision()) return false;
        String mapped = prior.getOperation().file() ? prior.getResultDocumentId() : prior.getRemoteDocumentId();
        int version = prior.getRequestMeta().documentVersion();
        if (prior.getOperation() == REPLACE_DOCUMENT) version = Math.incrementExact(version);
        if (!remoteId(mapped) || !Objects.equals(mapped, t.getRemoteDocumentId()) || version != t.getRequestMeta().documentVersion()) return false;
        return switch (t.getOperation()) {
            case CLEANUP_REPLACED_DOCUMENT -> prior.getOperation() == REPLACE_DOCUMENT && remoteId(prior.getRemoteDocumentId())
                    && !Objects.equals(prior.getRemoteDocumentId(), mapped)
                    && Objects.equals(prior.getRequestMeta().autoParse(), t.getRequestMeta().autoParse());
            case UPDATE_DOCUMENT -> prior.getOperation() == CLEANUP_REPLACED_DOCUMENT
                    && Objects.equals(prior.getRequestMeta().autoParse(), t.getRequestMeta().autoParse());
            case START_PARSE -> (prior.getOperation() == UPLOAD_DOCUMENT || prior.getOperation() == UPDATE_DOCUMENT)
                    && Boolean.TRUE.equals(prior.getRequestMeta().autoParse());
            default -> false;
        };
    }

    private boolean deletionBlocked(Locked target, boolean lock) {
        AiKnowledgeTaskDO task = target.task();
        return task.getOperation().document() ? tasks.hasDeleteIntent(task.getTenantId(), task.getKnowledgeId(), lock)
                : task.getOperation() == DELETE_DATASET && (agentKnowledgeMapper.hasActiveBinding(task.getTenantId(), task.getKnowledgeId(), lock)
                || documentMapper.hasUnresolvedParse(task.getTenantId(), task.getKnowledgeId(), lock)
                || tasks.hasParseObservation(task.getTenantId(), task.getKnowledgeId(), lock)
                || tasks.deletedHistory(task.getTenantId(), task.getKnowledgeId(), lock) != null);
    }

    private UpdateWrapper<AiKnowledgeTaskDO> stateGuard(AiKnowledgeTaskDO task) {
        var update = new UpdateWrapper<AiKnowledgeTaskDO>().eq("tenant_id", task.getTenantId()).eq("id", task.getId())
                .eq("task_status", task.getTaskStatus().name()).eq("target_revision", task.getTargetRevision())
                .eq("config_revision", task.getConfigRevision());
        return task.getLeaseToken() == null ? update.isNull("lease_token") : update.eq("lease_token", task.getLeaseToken());
    }

    private void update(AiKnowledgeTaskDO task, UpdateWrapper<AiKnowledgeTaskDO> update) {
        if (tasks.update(null, update) != 1) throw exception(TASK_CONFLICT);
    }

    private void transition(AiKnowledgeTaskDO task, AiKnowledgeTaskStatus status, String code, String message, LocalDateTime next) {
        update(task, stateGuard(task).set("task_status", status.name()).set("lease_token", null).set("lease_until", null)
                .set("next_run_time", next).set("error_code", code).set("error_message", message)
                .set("finish_time", status == PENDING || status == RUNNING ? null : LocalDateTime.now()));
    }

    private void projectSync(Locked target, String status, String error) {
        if (!resourceCurrent(target)) return;
        AiKnowledgeTaskDO t = target.task();
        if (t.getOperation().document()) {
            var q = new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", t.getTenantId()).eq("id", t.getDocumentId())
                    .eq("knowledge_id", t.getKnowledgeId()).eq("revision", t.getTargetRevision())
                    .eq("version", t.getRequestMeta().documentVersion()).set("sync_status", status).set("sync_error", error);
            if (t.getOperation().parse()) {
                q.set("parse_status", UNKNOWN_SYNC.equals(status) || FAILED_SYNC.equals(status) && t.getOperation() == STOP_PARSE
                        ? "UNKNOWN" : FAILED_SYNC.equals(status) ? "FAILED" : "QUEUED")
                        .set("parse_message", error);
                if (t.getOperation() != STOP_PARSE && "PENDING".equals(status)) q.set("parse_progress", BigDecimal.ZERO);
            }
            if (documentMapper.update(null, q) != 1) throw exception(TASK_CONFLICT);
        } else {
            // Preserve the business deletion intent while work is pending.
            String projection = t.getOperation() == DELETE_DATASET && ("PENDING".equals(status) || "SYNCING".equals(status)) ? "DELETING" : status;
            if (knowledgeMapper.update(null, new UpdateWrapper<AiKnowledgeDO>().eq("tenant_id", t.getTenantId()).eq("id", t.getKnowledgeId())
                    .eq("revision", t.getTargetRevision()).set("sync_status", projection).set("sync_error", error)) != 1) throw exception(TASK_CONFLICT);
        }
    }

    private void fail(Locked target, AiKnowledgeTaskStatus status, String code, String message) {
        // A stale completion may change only its own task, never the newer resource.
        if (current(target)) projectSync(target, status == UNKNOWN ? UNKNOWN_SYNC : FAILED_SYNC, message);
        transition(target.task(), status, code, message, null);
    }

    private enum Mode { WRITE, RECONCILE, OBSERVE }
    private record Claim(Long tenant, Long id, String token, Mode mode, Execution execution,
                         AiKnowledgeTaskHandler handler, String remoteOwnerId, long deadline) {}

    private static boolean due(AiKnowledgeTaskDO task, LocalDateTime now) {
        return task.getNextRunTime() != null && !task.getNextRunTime().isAfter(now);
    }
    private static boolean leased(AiKnowledgeTaskDO task, LocalDateTime now) {
        return task.getLeaseToken() != null && task.getLeaseUntil() != null && task.getLeaseUntil().isAfter(now);
    }
    private static boolean knownMapping(AiKnowledgeTaskDO task) {
        // For replacement the old ID cannot prove a new upload. No read adoption for file/create operations.
        return task.getOperation() != null && !task.getOperation().file() && remoteId(task.getRemoteDatasetId())
                && (!task.getOperation().document() || remoteId(task.getRemoteDocumentId()));
    }
    private boolean canReconcile(AiKnowledgeTaskDO task) {
        var handler = handlers.get(task.getOperation());
        return knownMapping(task) && handler != null && (task.getOperation().parse()
                ? task.getParseBaseline() != null : handler.supportsReconciliation());
    }
    private static long ioBudget(RagflowConnection c) { return (long) c.connectTimeoutMs() + c.readTimeoutMs(); }
    private static boolean embeddingChange(AiKnowledgeTaskDO task) {
        return task.getOperation() == UPDATE_DATASET && task.getRequestMeta() != null
                && Boolean.TRUE.equals(task.getRequestMeta().embeddingChange());
    }
    private static boolean embeddingPreflight(Mode mode, AiKnowledgeTaskDO task) { return mode == Mode.WRITE && embeddingChange(task); }
    private static long ioBudget(RagflowConnection c, Mode mode, AiKnowledgeTaskDO task) {
        return ioBudget(c) + (embeddingPreflight(mode, task) ? ioBudget(RagflowDatasetService.embeddingPreflightConnection(c))
                : mode == Mode.WRITE && task.getOperation().parse() ? ioBudget(c)
                : mode==Mode.WRITE && task.getOperation().chunk() && !task.getRequestMeta().chunkIds().isEmpty()
                    ? RagflowChunkService.PROOF_PAGES * ioBudget(RagflowChunkService.proofConnection(c)) : 0);
    }
    private static boolean enoughTime(long deadline, long millis) {
        return deadline == Long.MAX_VALUE || deadline - System.nanoTime() > TimeUnit.MILLISECONDS.toNanos(millis);
    }

    private Claim claim(Long tenant, AiKnowledgeTaskDO hint, Upload upload, Mode mode, long deadline) {
        return transaction().execute(tx -> {
            Locked locked = lock(tenant, hint);
            if (locked == null) return null;
            AiKnowledgeTaskDO task = locked.task(); LocalDateTime now = LocalDateTime.now();
            AiKnowledgeTaskStatus expected = switch (mode) { case WRITE -> PENDING; case RECONCILE -> UNKNOWN; case OBSERVE -> SUCCESS; };
            if (task.getTaskStatus() != expected || leased(task, now)) return null;
            boolean file = task.getOperation() != null && task.getOperation().file();
            if (!due(task, now) && !(mode == Mode.WRITE && (file || task.getOperation()!=null && task.getOperation().chunkContent()) && upload != null)) return null;
            if (!current(locked)) {
                if (mode == Mode.WRITE) fail(locked, CANCELLED, "STALE_TARGET", "任务目标或配置已变更，未发送远端请求");
                else if (mode == Mode.OBSERVE) suspendObservation(locked,"STALE_TARGET","任务目标或配置已变更，停止核对");
                else stopRead(task, "STALE_TARGET", "任务目标或配置已变更，停止核对");
                return null;
            }
            if (mode == Mode.OBSERVE && observationCount(task) >= MAX_OBSERVATIONS) {
                suspendObservation(locked,"OBSERVATION_LIMIT","解析观测达到本轮上限，请由管理员继续核对"); return null;
            }
            if (tasks.hasActive(tenant, task.getKnowledgeId(), task.getId(), true)) {
                if (mode == Mode.OBSERVE) rescheduleObservation(locked, "RESOURCE_BUSY", "同库存在未完成任务，稍后核对",false);
                else if (mode != Mode.WRITE) rescheduleRead(task, "RESOURCE_BUSY", "同库存在未完成任务，稍后核对");
                return null;
            }
            if (mode == Mode.WRITE && task.getOperation().parse() && !parseWriteEligible(locked)) {
                fail(locked, FAILED, "PARSE_TARGET_UNAVAILABLE", "解析目标已停用或状态不可用，未发送远端请求"); return null;
            }
            if (mode == Mode.WRITE && deletionBlocked(locked, true)) {
                fail(locked, FAILED, "DELETE_BLOCKED", "当前不可删除，请检查关联、任务和配置"); return null;
            }
            AiKnowledgeTaskHandler handler = handlers.get(task.getOperation());
            if (mode == Mode.WRITE && handler == null) {
                fail(locked, FAILED, "HANDLER_UNAVAILABLE", "该操作处理器尚未注册"); return null;
            }
            if (mode == Mode.RECONCILE && !canReconcile(task)) {
                stopRead(task, "PROOF_UNAVAILABLE", "缺少可验证的远端结果，需管理员核对"); return null;
            }
            if (mode == Mode.OBSERVE && (!(task.getOperation().parse() || task.getOperation().chunk() && Boolean.TRUE.equals(task.getChunkCountPending())) || !knownMapping(task))) {
                stopRead(task, "OBSERVATION_UNAVAILABLE", "缺少解析观测目标"); return null;
            }
            if (mode == Mode.WRITE && file && upload == null) {
                fail(locked, FAILED, "FILE_REQUIRED", "请重新选择文件并提交业务操作"); return null;
            }
            if (mode==Mode.WRITE && task.getOperation().chunkContent() && (upload==null || upload.chunk()==null)) {
                fail(locked,FAILED,"CONTENT_REQUIRED","请重新输入分段内容并提交业务操作"); return null;
            }
            if (mode == Mode.WRITE && upload != null && (task.getOperation().chunkContent()
                    ? upload.chunk()==null || !Objects.equals(task.getRequestMeta().chunkDigest(),upload.chunk().digest())
                    : !file || upload.chunk()!=null || upload.stream() == null
                    || !Objects.equals(task.getRequestMeta().fileSize(), upload.length())
                    || !Objects.equals(task.getRequestMeta().fileSha256(), upload.sha256()))) throw exception(TASK_CONFLICT);
            if (mode==Mode.WRITE && task.getOperation().chunk() && !chunkWriteEligible(locked,true)) {
                fail(locked,FAILED,"CHUNK_TARGET_UNAVAILABLE","分段目标已停用或状态不可用，未发送远端请求"); return null;
            }
            Long loginUser = SecurityFrameworkUtils.getLoginUserId();
            if (loginUser != null && !Objects.equals(loginUser, task.getActorUserId())) throw exception(RESOURCE_ACCESS_DENIED);
            AiAccessContext user;
            RagflowConnection connection;
            try {
                user = actor(task.getActorUserId(), tenant);
                if (mode == Mode.WRITE || task.getOperation().parse() || task.getOperation().chunk()) authorize(user, locked.knowledge(), task.getOperation());
                connection = configService.resolve(user, task.getConfigId(), task.getConfigRevision());
            } catch (ServiceException ex) {
                if (mode == Mode.WRITE) fail(locked, FAILED, "ACTOR_OR_CONFIG_UNAVAILABLE", "操作身份、授权或配置不可用，未发送远端请求");
                else if (mode == Mode.OBSERVE) suspendObservation(locked, "ACTOR_OR_CONFIG_UNAVAILABLE", "核对身份或配置不可用，请由有权管理者处理");
                else stopRead(task, "ACTOR_OR_CONFIG_UNAVAILABLE", "核对身份或配置不可用，请由有权管理者处理");
                return null;
            }
            if (embeddingPreflight(mode, task) && (documentMapper.hasDocuments(tenant, task.getKnowledgeId())
                    || tasks.hasParseObservation(tenant, task.getKnowledgeId())
                    || !RagflowParserConfigService.validEmbedding(locked.knowledge().getRagflowEmbeddingModel()))) {
                fail(locked, FAILED, "EMBEDDING_CHANGE_NOT_ALLOWED", "仅已确认的空知识库可更换 Embedding，未发送远端写请求");
                return null;
            }
            long budget = ioBudget(connection, mode, task);
            if (!enoughTime(deadline, budget + 1000)) return null;
            // Reads on UNKNOWN/SUCCESS keep their status; a crashed read never becomes a write.
            String token = UUID.randomUUID().toString();
            LocalDateTime leaseUntil = LocalDateTime.now().plusSeconds((budget + 999) / 1000 + 30);
            if (mode == Mode.WRITE) projectSync(locked, "SYNCING", null);
            var q = stateGuard(task).set("lease_token", token).set("lease_until", leaseUntil);
            if (mode == Mode.WRITE) q.set("task_status", RUNNING.name()).set("finish_time", null).set("error_code", null).set("error_message", null);
            if (mode == Mode.OBSERVE) q.set("observation_count",observationCount(task)+1);
            update(task, q);
            task.setTaskStatus(mode == Mode.WRITE ? RUNNING : expected); task.setLeaseToken(token); task.setLeaseUntil(leaseUntil);
            return new Claim(tenant, task.getId(), token, mode, new Execution(new Target(user, task, locked.knowledge(), locked.document()), connection),
                    handler, locked.config().getRemoteOwnerId(), deadline);
        });
    }

    private void stopRead(AiKnowledgeTaskDO task, String code, String message) {
        update(task, stateGuard(task).set("lease_until", null).set("lease_token", null).set("next_run_time", null)
                .set("error_code", code).set("error_message", message));
    }
    private void rescheduleRead(AiKnowledgeTaskDO task, String code, String message) {
        update(task, stateGuard(task).set("lease_until", null).set("lease_token", null)
                .set("next_run_time", LocalDateTime.now().plusSeconds(POLL_SECONDS)).set("error_code", code).set("error_message", message));
    }

    private Locked owned(Claim claim) {
        Locked locked = lock(claim.tenant(), claim.execution().target().task());
        if (locked == null || !Objects.equals(locked.task().getLeaseToken(), claim.token())) return null;
        AiKnowledgeTaskStatus expected = switch (claim.mode()) { case WRITE -> RUNNING; case RECONCILE -> UNKNOWN; case OBSERVE -> SUCCESS; };
        if (locked.task().getTaskStatus() != expected) return null;
        boolean current = current(locked);
        if (!leased(locked.task(), LocalDateTime.now()) || !current) {
            if (claim.mode() == Mode.WRITE) fail(locked, UNKNOWN, "RESULT_UNCERTAIN", "租约、任务目标或配置已变更，远端结果需核对");
            else if (current && claim.mode() == Mode.OBSERVE) rescheduleObservation(locked,"STALE_OBSERVATION","核对租约已过期，将重新读取",false);
            else if (current) rescheduleRead(locked.task(), "STALE_OBSERVATION", "核对租约已过期，将重新读取");
            else if (claim.mode() == Mode.OBSERVE) suspendObservation(locked,"STALE_TARGET","核对目标已变更");
            else stopRead(locked.task(), "STALE_TARGET", "核对目标已变更");
            return null;
        }
        return locked;
    }

    private static void validResult(Locked locked, Result result) {
        AiKnowledgeTaskDO task = locked.task();
        if (result == null) throw exception(SYNC_UNKNOWN);
        switch (task.getOperation()) {
            case CREATE_DATASET -> {
                RagflowDatasetDTO dataset = result.dataset();
                if (dataset == null || result.document() != null || !remoteId(dataset.id()) || !"me".equals(dataset.permission())
                        || !remoteId(dataset.tenantId()) || locked.config().getRemoteOwnerId() != null
                        && !Objects.equals(locked.config().getRemoteOwnerId(), dataset.tenantId())) throw exception(SYNC_UNKNOWN);
            }
            case UPLOAD_DOCUMENT, REPLACE_DOCUMENT, UPDATE_DOCUMENT -> {
                RagflowDocumentDTO doc = result.document();
                if (doc == null || result.dataset() != null || !remoteId(doc.id()) || !Objects.equals(doc.datasetId(), task.getRemoteDatasetId())
                        || (task.getOperation() == UPDATE_DOCUMENT ? !Objects.equals(doc.id(), task.getRemoteDocumentId())
                        : Objects.equals(doc.id(), task.getRemoteDocumentId()))) throw exception(SYNC_UNKNOWN);
            }
            default -> { if (result.dataset() != null || result.document() != null) throw exception(SYNC_UNKNOWN); }
        }
    }

    /** Only invoked after proven write ACK or operation-specific reconciliation proof, in the same result transaction. */
    private void commit(Locked locked, Claim claim, Result result) {
        AiKnowledgeTaskDO task = locked.task();
        validResult(locked, result);
        // A proven file/stage ACK must be recorded even if the actor lost access during HTTP.
        // The next durable stage is independently authorized before its own write.
        AiAccessContext user = task.getOperation().document() ? claim.execution().target().actor() : actor(task.getActorUserId(), task.getTenantId());
        if (task.getOperation() == CREATE_DATASET) {
            configService.bindOwner(user, task.getConfigId(), task.getConfigRevision(), result.dataset().id(), result.dataset());
        }
        claim.handler().commit(new Target(user, task, locked.knowledge(), locked.document()), result);
        // Enforce the post-commit mapping contract before the task can become SUCCESS.
        AiKnowledgeDO k = knowledge(task.getTenantId(), task.getKnowledgeId(), true);
        AiKnowledgeDocumentDO doc = document(task.getTenantId(), task.getKnowledgeId(), task.getDocumentId(), true);
        if (task.getOperation() == DELETE_DATASET) {
            if (k != null) throw exception(SYNC_UNKNOWN);
        } else {
            String expectedDataset = task.getOperation() == CREATE_DATASET ? result.dataset().id() : task.getRemoteDatasetId();
            if (k == null || !Objects.equals(k.getRagflowConfigId(), task.getConfigId()) || !Objects.equals(k.getRagflowDatasetId(), expectedDataset)) {
                throw exception(SYNC_UNKNOWN);
            }
            if (!task.getOperation().document()) {
                if (!Objects.equals(k.getRevision(), task.getTargetRevision())) throw exception(SYNC_UNKNOWN);
                if (knowledgeMapper.update(null, new UpdateWrapper<AiKnowledgeDO>().eq("tenant_id", task.getTenantId()).eq("id", k.getId())
                        .eq("revision", task.getTargetRevision()).set("sync_status", READY).set("sync_error", null)) != 1) throw exception(TASK_CONFLICT);
            } else if (task.getOperation() == DELETE_DOCUMENT) {
                if (doc != null) throw exception(SYNC_UNKNOWN);
            } else {
                String expectedDoc = result.document() == null ? task.getRemoteDocumentId() : result.document().id();
                // Replacement advances the content version only when the new exact mapping commits.
                int expectedVersion = task.getOperation() == REPLACE_DOCUMENT || task.getOperation().chunk()
                        ? Math.incrementExact(task.getRequestMeta().documentVersion()) : task.getRequestMeta().documentVersion();
                if (!Objects.equals(k.getRevision(), task.getRequestMeta().knowledgeRevision()) || doc == null
                        || !Objects.equals(doc.getRagflowDocumentId(), expectedDoc) || !Objects.equals(doc.getRevision(), task.getTargetRevision())
                        || !Objects.equals(doc.getVersion(), expectedVersion)) throw exception(SYNC_UNKNOWN);
                var q = new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", task.getTenantId()).eq("id", doc.getId())
                        .eq("revision", task.getTargetRevision()).eq("version", expectedVersion)
                        .set("sync_status", task.getOperation().chunk()?"SYNCING":READY).set("sync_error", null);
                if (task.getOperation().parse()) {
                    q.set("parse_status", "QUEUED").set("parse_message", null);
                    if (task.getOperation() != STOP_PARSE) q.set("parse_progress", BigDecimal.ZERO);
                } else if (task.getOperation().file()) {
                    q.set("parse_status", "PENDING").set("parse_progress", BigDecimal.ZERO).set("parse_message", null).set("chunk_count", 0);
                }
                if (documentMapper.update(null, q) != 1) throw exception(TASK_CONFLICT);
            }
        }
        if (task.getOperation().file()) {
            update(task, stateGuard(task).set("result_document_id", result.document().id()));
            task.setResultDocumentId(result.document().id());
        }
        if(task.getOperation().chunk()) update(task,stateGuard(task).set("chunk_count_pending",true).set("observation_count",0));
        transition(task, SUCCESS, null, null, task.getOperation().parse() || task.getOperation().chunk() ? LocalDateTime.now() : null);
        continueDocument(locked, doc);
    }

    /** Same result transaction: no gap where replacement could become READY without the next durable intent. */
    private void continueDocument(Locked locked, AiKnowledgeDocumentDO doc) {
        AiKnowledgeTaskDO prior = locked.task();
        boolean autoParse = Boolean.TRUE.equals(prior.getRequestMeta().autoParse());
        AiKnowledgeTaskOperation operation = switch (prior.getOperation()) {
            case REPLACE_DOCUMENT -> CLEANUP_REPLACED_DOCUMENT;
            case CLEANUP_REPLACED_DOCUMENT -> UPDATE_DOCUMENT;
            case UPLOAD_DOCUMENT, UPDATE_DOCUMENT -> autoParse ? START_PARSE : null;
            default -> null;
        };
        if (operation == null) return;
        if (doc == null || tasks.hasActive(prior.getTenantId(), prior.getKnowledgeId(), prior.getId(), true)) throw exception(TASK_CONFLICT);
        long revision = Math.incrementExact(doc.getRevision());
        if (tasks.hasTargetRevision(prior.getTenantId(), prior.getKnowledgeId(), doc.getId(), revision)) throw exception(TASK_CONFLICT);
        var pending = new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", prior.getTenantId())
                .eq("id", doc.getId()).eq("revision", doc.getRevision()).eq("version", doc.getVersion())
                .set("revision", revision).set("sync_status", "PENDING").set("sync_error", null);
        if (operation == START_PARSE) pending.set("parse_status", "QUEUED").set("parse_progress",BigDecimal.ZERO)
                .set("parse_message",null).set("chunk_count",0);
        if (documentMapper.update(null,pending) != 1) throw exception(TASK_CONFLICT);
        AiKnowledgeTaskDO next = new AiKnowledgeTaskDO();
        next.setTenantId(prior.getTenantId()); next.setKnowledgeId(prior.getKnowledgeId()); next.setDocumentId(doc.getId());
        next.setConfigId(prior.getConfigId()); next.setConfigRevision(prior.getConfigRevision()); next.setTargetRevision(revision);
        next.setOperation(operation); next.setRequestKey(UUID.randomUUID().toString()); next.setSourceTaskId(prior.getId());
        next.setRequestMeta(new AiKnowledgeTaskMeta(prior.getRequestMeta().knowledgeRevision(), doc.getVersion(), null, null,
                operation == START_PARSE ? null : autoParse));
        next.setActorUserId(prior.getActorUserId()); next.setCreator(prior.getActorUserId().toString());
        next.setRemoteDatasetId(prior.getRemoteDatasetId()); next.setRemoteDocumentId(doc.getRagflowDocumentId());
        next.setTaskStatus(PENDING); next.setRetryCount(0); next.setNextRunTime(LocalDateTime.now());
        if (tasks.insert(next) != 1) throw exception(TASK_CONFLICT);
    }

    private Observation observe(Claim claim) {
        AiKnowledgeTaskDO t = claim.execution().target().task(); RagflowConnection connection = claim.execution().connection();
        if (!knownMapping(t)) throw exception(SYNC_UNKNOWN);
        if(t.getOperation().chunk()) {
            var page=RagflowChunkService.page(client,connection,t.getRemoteDatasetId(),t.getRemoteDocumentId(),1,1);
            return new Observation(null,null,Math.toIntExact(page.total()));
        }
        if (t.getOperation().document()) {
            var page = client.listDocuments(connection, t.getRemoteDatasetId(), t.getRemoteDocumentId(), 1, 1);
            var rows = page.rows();
            if (rows.size() != 1) return new Observation(null, null);
            RagflowDocumentDTO doc = rows.getFirst();
            if (!Objects.equals(doc.id(), t.getRemoteDocumentId()) || !Objects.equals(doc.datasetId(), t.getRemoteDatasetId())) throw exception(SYNC_UNKNOWN);
            return new Observation(null, doc);
        }
        var rows = client.listDatasets(connection, t.getRemoteDatasetId(), 1, 1).rows();
        if (rows.size() != 1) return new Observation(null, null);
        RagflowDatasetDTO dataset = rows.getFirst();
        if (!Objects.equals(dataset.id(), t.getRemoteDatasetId()) || !"me".equals(dataset.permission()) || !remoteId(dataset.tenantId())) throw exception(SYNC_UNKNOWN);
        return new Observation(dataset, null);
    }

    private boolean chunkWriteEligible(Locked target,boolean lock) {
        var d=target.document(); var t=target.task();
        return d!=null && Objects.equals(d.getStatus(),0) && Objects.equals(target.knowledge().getStatus(),0)
                && "SUCCESS".equals(d.getParseStatus()) && Set.of("PENDING","SYNCING","FAILED").contains(d.getSyncStatus())
                && d.getVersion()!=null && d.getVersion()<Integer.MAX_VALUE
                && d.getPendingName()==null && d.getPendingFileSize()==null && d.getPendingFileType()==null && d.getPendingMimeType()==null
                && !tasks.hasDocumentObservation(t.getTenantId(),t.getKnowledgeId(),t.getDocumentId(),lock);
    }

    /** No write until all supplied IDs are proved in the pinned document and current authorization is rechecked. */
    private boolean prepareChunkWrite(Claim claim) {
        var t=claim.execution().target().task(); var c=claim.execution().connection();
        try {
            RagflowChunkService.prove(client,c,t.getRemoteDatasetId(),t.getRemoteDocumentId(),t.getRequestMeta().chunkIds());
        } catch(RuntimeException ex) { preflightFailure(claim,"CHUNK_SCOPE_UNVERIFIED"); return false; }
        try {
            return Boolean.TRUE.equals(transaction().execute(tx->{
                Locked locked=lock(claim.tenant(),t);
                if(locked==null || locked.task().getTaskStatus()!=RUNNING || !Objects.equals(locked.task().getLeaseToken(),claim.token())) return false;
                var actual=locked.task();
                if(!current(locked) || !Objects.equals(actual.getRequestMeta(),t.getRequestMeta())
                        || !Objects.equals(actual.getActorUserId(),t.getActorUserId()) || !Objects.equals(locked.config().getRemoteOwnerId(),claim.remoteOwnerId())) throw exception(TASK_CONFLICT);
                var user=actor(t.getActorUserId(),t.getTenantId()); authorize(user,locked.knowledge(),t.getOperation());
                configService.lockForReference(user,t.getConfigId(),t.getConfigRevision());
                if(!chunkWriteEligible(locked,true) || deletionBlocked(locked,true) || tasks.hasActive(t.getTenantId(),t.getKnowledgeId(),t.getId(),true)) throw exception(TASK_CONFLICT);
                if(!leased(actual,LocalDateTime.now()) || !actual.getLeaseUntil().isAfter(LocalDateTime.now().plusSeconds((ioBudget(c)+999)/1000)) || !enoughTime(claim.deadline(),ioBudget(c)+1000)) throw exception(TASK_CONFLICT);
                return true;
            }));
        } catch(RuntimeException ex) { preflightFailure(claim,"CHUNK_TARGET_UNAVAILABLE"); return false; }
    }

    private static boolean parseWriteEligible(Locked target) {
        var task = target.task(); var doc = target.document();
        return doc != null && (task.getOperation() == STOP_PARSE
                || Objects.equals(target.knowledge().getStatus(),0) && Objects.equals(doc.getStatus(),0))
                && doc.getSyncStatus() != null && Set.of("PENDING", "SYNCING", FAILED_SYNC).contains(doc.getSyncStatus());
    }

    private String parseState(String remote) {
        if (remote == null) return "UNKNOWN";
        return switch (remote) {
            case "DONE", "SUCCESS" -> "SUCCESS";
            case "FAIL", "FAILED" -> "FAILED";
            case "CANCEL", "CANCELLED" -> "CANCELLED";
            case "SCHEDULE", "QUEUED" -> "QUEUED";
            case "UNSTART", "PENDING" -> "PENDING";
            case "RUNNING" -> "RUNNING";
            default -> "UNKNOWN";
        };
    }

    private static boolean activeParse(String state) { return "QUEUED".equals(state) || "RUNNING".equals(state); }
    private static boolean terminalParse(String state) { return Set.of("SUCCESS","FAILED","CANCELLED").contains(state); }

    /** Old DONE on the same mapping is not evidence of the newly accepted version. */
    private boolean terminalProven(AiKnowledgeTaskDO task, String status) {
        if (Boolean.TRUE.equals(task.getParseRunProven())) return true;
        String baseline = task.getParseBaseline();
        if (baseline == null || "UNKNOWN".equals(baseline) || baseline.equals(status)) return false;
        if (task.getOperation() == STOP_PARSE) {
            // A stop may finish as cancellation, failure or completion, but never adopt old DONE.
            return "CANCELLED".equals(status) || activeParse(baseline);
        }
        return "FRESH_PENDING".equals(baseline) || terminalParse(baseline);
    }

    private String verifiedObservation(AiKnowledgeTaskDO task, RagflowDocumentDTO doc) {
        String status = doc == null ? "UNKNOWN" : parseState(doc.parseStatus());
        if (doc == null || "PENDING".equals(status)) return "UNKNOWN";
        BigDecimal progress = doc.progress(); Integer count = doc.chunkCount();
        boolean fraction = progress != null && progress.signum() >= 0 && progress.compareTo(BigDecimal.ONE) <= 0;
        // FAIL can carry upstream negative progress; retain its terminal state but never project an invalid fraction.
        if ("SUCCESS".equals(status) && (!fraction || progress.compareTo(BigDecimal.ONE) != 0 || count == null || count < 0)) return "UNKNOWN";
        if (activeParse(status) && !fraction) return "UNKNOWN";
        if (terminalParse(status) && !terminalProven(task,status)) return "UNKNOWN";
        return status;
    }

    private UpdateWrapper<AiKnowledgeDocumentDO> observationGuard(AiKnowledgeTaskDO t) {
        return new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", t.getTenantId()).eq("id", t.getDocumentId())
                .eq("knowledge_id", t.getKnowledgeId()).eq("revision", t.getTargetRevision()).eq("version", t.getRequestMeta().documentVersion())
                .eq("ragflow_document_id", t.getRemoteDocumentId()).eq("sync_status", READY);
    }

    private void suspendObservation(Locked locked,String code,String message) {
        if(locked.task().getOperation().chunk()) {
            stopRead(locked.task(),code,message); return;
        }
        if (resourceCurrent(locked) && READY.equals(locked.document().getSyncStatus())) {
            if (documentMapper.update(null,observationGuard(locked.task()).set("parse_status","UNKNOWN").set("parse_message",message)) != 1)
                throw exception(TASK_CONFLICT);
        }
        stopRead(locked.task(),code,message);
    }

    private static int observationCount(AiKnowledgeTaskDO task) {
        return task.getObservationCount() == null ? 0 : Math.max(0,task.getObservationCount());
    }

    private void rescheduleObservation(Locked locked,String code,String message,boolean seenActive) {
        var t = locked.task();
        // Charge at lease claim, including a crashed read. A busy, unclaimed observation also consumes one slot.
        int count = observationCount(t) + (t.getLeaseToken() == null ? 1 : 0);
        var q = stateGuard(t).set("observation_count",Math.min(MAX_OBSERVATIONS,count));
        if (seenActive) q.set("parse_run_proven",true);
        if (count >= MAX_OBSERVATIONS) {
            if (seenActive || observationCount(t) < MAX_OBSERVATIONS) update(t,q);
            suspendObservation(locked,"OBSERVATION_LIMIT","解析观测达到本轮上限，请由管理员继续核对");
            return;
        }
        update(t,q.set("lease_until",null).set("lease_token",null).set("next_run_time",LocalDateTime.now().plusSeconds(POLL_SECONDS))
                .set("error_code",code).set("error_message",message));
    }

    private void projectObservation(Locked locked, Observation observation) {
        AiKnowledgeTaskDO t = locked.task();
        if(t.getOperation().chunk()) {
            if(!Boolean.TRUE.equals(t.getChunkCountPending())) throw exception(TASK_CONFLICT);
            if(observation.chunkCount()==null || observation.chunkCount()<0) {
                rescheduleObservation(locked,"CHUNK_COUNT_UNVERIFIED","写入已确认，分段总数尚未核对",false); return;
            }
            var d=locked.document();
            if(!Objects.equals(d.getStatus(),0) || !Objects.equals(locked.knowledge().getStatus(),0) || !"SUCCESS".equals(d.getParseStatus())) throw exception(TASK_CONFLICT);
            if(documentMapper.update(null,new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id",t.getTenantId()).eq("knowledge_id",t.getKnowledgeId())
                    .eq("id",t.getDocumentId()).eq("revision",t.getTargetRevision()).eq("version",d.getVersion()).eq("ragflow_document_id",t.getRemoteDocumentId())
                    .set("chunk_count",observation.chunkCount()).set("sync_status",READY).set("sync_error",null))!=1) throw exception(TASK_CONFLICT);
            update(t,stateGuard(t).set("chunk_count_pending",false));
            stopRead(t,null,null); return;
        }
        RagflowDocumentDTO doc = observation.document();
        String status = verifiedObservation(t,doc);
        BigDecimal progress = doc == null ? null : doc.progress(); Integer count = doc == null ? null : doc.chunkCount();
        String message = switch (status) { case "FAILED" -> "远端解析失败"; case "UNKNOWN" -> "当前解析代次或状态无法确认"; default -> null; };
        var q = observationGuard(t).set("parse_status", status).set("parse_message", message);
        if (!"UNKNOWN".equals(status)) {
            if ("SUCCESS".equals(status)) q.set("parse_progress", new BigDecimal("100.00"));
            else if (progress != null && progress.signum() >= 0 && progress.compareTo(BigDecimal.ONE) <= 0)
                q.set("parse_progress", progress.movePointRight(2).setScale(2, RoundingMode.HALF_UP));
            if (count != null && count >= 0) q.set("chunk_count", count);
        }
        if (documentMapper.update(null, q) != 1) throw exception(TASK_CONFLICT);
        if (terminalParse(status)) stopRead(t, null, null);
        else rescheduleObservation(locked, "UNKNOWN".equals(status) ? "OBSERVATION_UNVERIFIED" : null, message,activeParse(status));
    }

    /** Read-only preflight and persisted baseline before the single remote parse write. */
    private boolean prepareParseWrite(Claim claim) {
        AiKnowledgeTaskDO task = claim.execution().target().task();
        long budget = ioBudget(claim.execution().connection());
        try {
            if (task.getLeaseUntil().isAfter(LocalDateTime.now().plusSeconds((2*budget+999)/1000))
                    && enoughTime(claim.deadline(),2*budget+1000)) {
                RagflowDocumentDTO doc = observe(claim).document();
                String baseline = doc == null ? "UNKNOWN" : parseState(doc.parseStatus());
                if (!"UNKNOWN".equals(baseline) && (task.getOperation() == STOP_PARSE || !activeParse(baseline))) {
                    boolean accepted = Boolean.TRUE.equals(transaction().execute(tx -> {
                        Locked locked = lock(claim.tenant(),task);
                        if (locked == null || locked.task().getTaskStatus() != RUNNING || !Objects.equals(locked.task().getLeaseToken(),claim.token())
                                || !current(locked) || !parseWriteEligible(locked) || deletionBlocked(locked,true)
                                || tasks.hasActive(claim.tenant(),task.getKnowledgeId(),task.getId(),true)
                                || !Objects.equals(locked.config().getRemoteOwnerId(),claim.remoteOwnerId())
                                || !locked.task().getLeaseUntil().isAfter(LocalDateTime.now().plusSeconds((budget+999)/1000))
                                || !enoughTime(claim.deadline(),budget+1000)) return false;
                        AiAccessContext user = actor(task.getActorUserId(),claim.tenant());
                        authorize(user,locked.knowledge(),task.getOperation());
                        configService.lockForReference(user,task.getConfigId(),task.getConfigRevision());
                        boolean seen = task.getOperation() == STOP_PARSE && (Boolean.TRUE.equals(locked.task().getParseRunProven())
                                || activeParse(baseline) || stoppedPredecessorProvesRun(locked,doc));
                        String evidence = task.getOperation() != STOP_PARSE && "PENDING".equals(baseline) && tasks.freshParseMapping(locked.task())
                                ? "FRESH_PENDING" : baseline;
                        update(locked.task(),stateGuard(locked.task()).set("parse_baseline",evidence).set("parse_run_proven",seen));
                        return true;
                    }));
                    if (accepted && task.getLeaseUntil().isAfter(LocalDateTime.now().plusSeconds((budget+999)/1000))
                            && enoughTime(claim.deadline(),budget+1000)) return true;
                }
            }
        } catch (RuntimeException ex) { /* The write has definitely not started. */ }
        transaction().executeWithoutResult(tx -> {
            Locked locked = lock(claim.tenant(),task);
            if (locked != null && locked.task().getTaskStatus() == RUNNING && Objects.equals(locked.task().getLeaseToken(),claim.token()))
                fail(locked,FAILED,"PARSE_PREFLIGHT_REJECTED","无法确认解析目标、状态或任务归属，未发送远端写请求");
        });
        return false;
    }

    /** The stop preflight may already see a terminal state of the confirmed predecessor's run. */
    private boolean stoppedPredecessorProvesRun(Locked locked,RagflowDocumentDTO doc) {
        var t = locked.task();
        if (t.getTargetRevision() == null || t.getTargetRevision() <= 0) return false;
        var prior = tasks.documentIntent(t.getTenantId(),t.getKnowledgeId(),t.getDocumentId(),t.getTargetRevision()-1,true);
        if (prior == null || prior.getTaskStatus() != SUCCESS || prior.getOperation() != START_PARSE && prior.getOperation() != REPARSE_DOCUMENT
                || prior.getRequestMeta() == null || t.getRequestMeta() == null
                || !Objects.equals(prior.getRequestMeta().documentVersion(),t.getRequestMeta().documentVersion())
                || !Objects.equals(prior.getRequestMeta().knowledgeRevision(),t.getRequestMeta().knowledgeRevision())
                || !Objects.equals(prior.getConfigId(),t.getConfigId()) || !Objects.equals(prior.getConfigRevision(),t.getConfigRevision())
                || !Objects.equals(prior.getRemoteDatasetId(),t.getRemoteDatasetId()) || !Objects.equals(prior.getRemoteDocumentId(),t.getRemoteDocumentId())) return false;
        return terminalParse(verifiedObservation(prior,doc));
    }

    /** UNKNOWN writes are only reconciled with a verified state transition, never replayed. */
    private Result reconcileParse(Locked locked,Observation observation) {
        var task = locked.task();
        String status = verifiedObservation(task,observation.document());
        if (task.getOperation() == STOP_PARSE) {
            // Mere natural completion is not proof of a stop write.
            return "CANCELLED".equals(status) && !"CANCELLED".equals(task.getParseBaseline()) ? Result.ack() : null;
        }
        if (activeParse(status)) {
            update(task,stateGuard(task).set("parse_run_proven",true));
            return Result.ack();
        }
        return terminalParse(status) ? Result.ack() : null;
    }

    /** Runs only after the read-only empty-library proof, before the single side-effecting PUT. */
    private boolean allowEmbeddingWrite(Claim claim) {
        return Boolean.TRUE.equals(transaction().execute(tx -> {
            Locked locked = lock(claim.tenant(), claim.execution().target().task());
            if (locked == null || locked.task().getTaskStatus() != RUNNING || !Objects.equals(locked.task().getLeaseToken(), claim.token())) return false;
            AiKnowledgeTaskDO task = locked.task();
            long budget = ioBudget(claim.execution().connection());
            if (!current(locked) || !embeddingChange(task) || !Objects.equals(task.getRequestMeta(), claim.execution().target().task().getRequestMeta())
                    || !Objects.equals(locked.config().getRemoteOwnerId(), claim.remoteOwnerId())
                    || !leased(task, LocalDateTime.now()) || !task.getLeaseUntil().isAfter(LocalDateTime.now().plusSeconds((budget + 999) / 1000))
                    || !enoughTime(claim.deadline(), budget + 1000)
                    || tasks.hasActive(claim.tenant(), task.getKnowledgeId(), task.getId(), true)
                    || tasks.hasParseObservation(claim.tenant(), task.getKnowledgeId())
                    || documentMapper.hasDocuments(claim.tenant(), task.getKnowledgeId())
                    || !Objects.equals(locked.knowledge().getRagflowEmbeddingModel(), claim.execution().target().knowledge().getRagflowEmbeddingModel())) return false;
            AiAccessContext user = actor(task.getActorUserId(), claim.tenant());
            if (!Objects.equals(user.getUserId(), claim.execution().target().actor().getUserId())) return false;
            authorize(user, locked.knowledge(), UPDATE_DATASET);
            configService.lockForReference(user, task.getConfigId(), task.getConfigRevision());
            return true;
        }));
    }

    /** The write has not started; don't use owned(), whose expired-write branch deliberately records UNKNOWN. */
    private void preflightFailure(Claim claim, String code) {
        transaction().executeWithoutResult(tx -> {
            Locked locked = lock(claim.tenant(), claim.execution().target().task());
            if (locked != null && locked.task().getTaskStatus() == RUNNING && Objects.equals(locked.task().getLeaseToken(), claim.token())) {
                fail(locked, FAILED, code, locked.task().getOperation().chunk()?"无法确认分段归属、授权或任务租约，未发送远端写请求":"无法确认空库、授权或任务归属，未发送远端写请求；如有文档请新建库并重新导入");
            }
        });
    }

    private boolean prepareEmbeddingWrite(Claim claim) {
        AiKnowledgeTaskDO task = claim.execution().target().task();
        long budget = ioBudget(claim.execution().connection(), claim.mode(), task);
        LocalDateTime now = LocalDateTime.now();
        try {
            if (leased(task, now) && task.getLeaseUntil().isAfter(now.plusSeconds((budget + 999) / 1000))
                    && enoughTime(claim.deadline(), budget + 1000)) {
                claim.handler().preflight(claim.execution(), claim.remoteOwnerId());
                if (allowEmbeddingWrite(claim)) return true;
            }
        } catch (RuntimeException ex) {
            // No PUT has been invoked, including read timeout, malformed response or authorization failure.
        }
        preflightFailure(claim, "EMBEDDING_PREFLIGHT_REJECTED");
        return false;
    }

    private void execute(Claim claim, Upload upload) {
        if (claim == null) return;
        outsideTransaction();
        boolean preflight = embeddingPreflight(claim.mode(), claim.execution().target().task());
        if (preflight) {
            if (!prepareEmbeddingWrite(claim)) return;
            // Authorization/lock acquisition itself may have consumed the remaining job or lease budget.
            AiKnowledgeTaskDO task = claim.execution().target().task();
            long budget = ioBudget(claim.execution().connection());
            if (!leased(task, LocalDateTime.now()) || !task.getLeaseUntil().isAfter(LocalDateTime.now().plusSeconds((budget + 999) / 1000))
                    || !enoughTime(claim.deadline(), budget + 1000)) {
                preflightFailure(claim, "LEASE_BUDGET_LOST");
                return;
            }
        }
        if (claim.mode() == Mode.WRITE && claim.execution().target().task().getOperation().parse() && !prepareParseWrite(claim)) return;
        if (claim.mode() == Mode.WRITE && claim.execution().target().task().getOperation().chunk() && !prepareChunkWrite(claim)) return;
        Result result = null; Observation observation = null;
        try {
            AiKnowledgeTaskDO task = claim.execution().target().task();
            LocalDateTime now = LocalDateTime.now();
            if (!leased(task, now)) {
                if (preflight || claim.mode()==Mode.WRITE && task.getOperation().chunk()) { preflightFailure(claim, "LEASE_BUDGET_LOST"); return; }
                throw exception(SYNC_UNKNOWN);
            }
            if (!task.getLeaseUntil().isAfter(now.plusSeconds((ioBudget(claim.execution().connection()) + 999) / 1000))) {
                // The HTTP call has not started. Never initiate it without a full remaining lease budget.
                if (preflight) preflightFailure(claim, "LEASE_BUDGET_LOST");
                else completeFailure(claim, false, "LEASE_BUDGET_LOST");
                return;
            }
            if (claim.mode() == Mode.WRITE) result = claim.handler().write(claim.execution(), upload);
            else observation = observe(claim);
        } catch (RagflowClientException ex) {
            completeFailure(claim, ex.isWriteOutcomeUnknown(), ex.getKind().name()); return;
        } catch (RuntimeException ex) {
            completeFailure(claim, true, "REMOTE_RESULT_UNVERIFIED"); return;
        }
        Result writeResult = result; Observation readResult = observation;
        try {
            transaction().executeWithoutResult(tx -> {
                Locked locked = owned(claim);
                if (locked == null) return;
                if (claim.mode() == Mode.WRITE) commit(locked, claim, writeResult);
                else {
                    // Recheck valid persisted actor for observations, but never use this read to issue a new write.
                    AiAccessContext user = actor(locked.task().getActorUserId(), claim.tenant());
                    if (locked.task().getOperation().parse() || locked.task().getOperation().chunk()) authorize(user,locked.knowledge(),locked.task().getOperation());
                    if (claim.mode() == Mode.OBSERVE) projectObservation(locked, readResult);
                    else {
                        boolean exact = readResult.document() != null || readResult.dataset() != null
                                && Objects.equals(readResult.dataset().tenantId(), locked.config().getRemoteOwnerId());
                        Result proof = exact ? (locked.task().getOperation().parse() ? reconcileParse(locked,readResult)
                                : claim.handler().reconcile(new Target(user, locked.task(), locked.knowledge(), locked.document()), readResult)) : null;
                        if (proof == null) stopRead(locked.task(), "PROOF_UNAVAILABLE", "已核对绑定目标，仍无法确认该操作结果");
                        else {
                            commit(locked, claim, proof);
                            if (locked.task().getOperation().parse()) {
                                Locked acknowledged = lock(claim.tenant(),locked.task());
                                if (acknowledged == null || acknowledged.task().getTaskStatus() != SUCCESS || !current(acknowledged)) throw exception(TASK_CONFLICT);
                                projectObservation(acknowledged,readResult);
                            }
                        }
                    }
                }
            });
        } catch (RuntimeException ex) {
            // A successful remote response followed by local rollback is still ambiguous, not a retryable rejection.
            completeFailure(claim, true, "LOCAL_RESULT_UNVERIFIED");
        }
    }

    private void completeFailure(Claim claim, boolean unknown, String code) {
        transaction().executeWithoutResult(tx -> {
            Locked locked = owned(claim);
            if (locked == null) return;
            if (claim.mode() == Mode.WRITE) fail(locked, unknown ? UNKNOWN : FAILED, code,
                    unknown ? "远端操作结果未知，请先核对" : "远端操作已拒绝，未确认成功");
            else if (claim.mode() == Mode.RECONCILE) stopRead(locked.task(), code, "远端核对失败，未重新发送写操作");
            else {
                projectObservation(locked, new Observation(null, null));
            }
        });
    }

    @Override
    public AiKnowledgeTaskStatus dispatch(Long id, Upload upload) {
        outsideTransaction(); Long tenant = tenant();
        if (!positive(id)) throw exception(RESOURCE_NOT_AVAILABLE);
        AiKnowledgeTaskDO hint = tasks.find(tenant, id);
        if (hint == null) throw exception(RESOURCE_NOT_AVAILABLE);
        // Synchronous entry is internal but must still belong to the persisted actor and authorized target.
        AiAccessContext user = actor(hint.getActorUserId(), tenant);
        authorize(user, knowledge(tenant, hint.getKnowledgeId(), false), hint.getOperation());
        execute(claim(tenant, hint, upload, Mode.WRITE, Long.MAX_VALUE), upload);
        AiKnowledgeTaskDO result = tasks.find(tenant, id);
        if (result == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return result.getTaskStatus();
    }

    private void expire(Long tenant, AiKnowledgeTaskDO hint) {
        transaction().executeWithoutResult(tx -> {
            Locked locked = lock(tenant, hint);
            if (locked != null && locked.task().getTaskStatus() == RUNNING && !leased(locked.task(), LocalDateTime.now())) {
                fail(locked, UNKNOWN, "LEASE_EXPIRED", "执行租约已过期，远端结果未知，不会自动重发");
            }
        });
    }

    @Override
    public String sync() {
        outsideTransaction(); Long tenant = tenant(); long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(JOB_BUDGET_MS);
        int attempted = 0, errors = 0;
        for (AiKnowledgeTaskDO task : tasks.expiredWrites(tenant, LocalDateTime.now())) {
            if (!enoughTime(deadline, 1000)) break;
            try { expire(tenant, task); attempted++; } catch (RuntimeException ex) { errors++; }
        }
        // Cap each class, then dispatch by oldest due time. Even a long observation cannot
        // permanently take priority over an older waiting write (or vice versa).
        LocalDateTime now = LocalDateTime.now();
        List<AiKnowledgeTaskDO> batch = new ArrayList<>();
        batch.addAll(tasks.due(tenant, PENDING, now));
        batch.addAll(tasks.due(tenant, UNKNOWN, now));
        batch.addAll(tasks.due(tenant, SUCCESS, now));
        batch.sort(Comparator.comparing(AiKnowledgeTaskDO::getNextRunTime).thenComparing(AiKnowledgeTaskDO::getId));
        for (AiKnowledgeTaskDO candidate : batch) {
            if (!enoughTime(deadline, 1000)) break;
            Mode mode = switch (candidate.getTaskStatus()) { case PENDING -> Mode.WRITE; case UNKNOWN -> Mode.RECONCILE; default -> Mode.OBSERVE; };
            try {
                Claim claim = claim(tenant, candidate, null, mode, deadline);
                if (claim != null) { execute(claim, null); attempted++; }
            } catch (RuntimeException ex) { errors++; } // Never expose raw database/remote errors to Quartz logs.
        }
        return "RAGFlow task sync: processed=" + attempted + ", errors=" + errors;
    }

    private boolean canView(AiAccessContext user, Long knowledgeId, AiKnowledgeActionEnum action, String permission) {
        try { policy.requireFunction(user, permission); return policy.canKnowledge(user, knowledgeId, action); }
        catch (ServiceException ex) { return false; }
    }
    private boolean canOperate(AiAccessContext user, AiKnowledgeDO knowledge, AiKnowledgeTaskOperation operation) {
        try { authorize(user, knowledge, operation); return true; }
        catch (ServiceException ex) { return false; }
    }
    private String retryMode(Locked target, boolean hasOtherActive) {
        AiKnowledgeTaskDO task = target.task();
        if (!current(target) || hasOtherActive || task.getRetryCount() == null || task.getRetryCount() == Integer.MAX_VALUE
                || task.getOperation().file() || leased(task, LocalDateTime.now())) return null;
        if(task.getTaskStatus()==SUCCESS && task.getOperation().chunk() && Boolean.TRUE.equals(task.getChunkCountPending()) && task.getNextRunTime()==null) return "OBSERVE";
        if(task.getOperation().chunkContent()) return null;
        if (task.getTaskStatus() == FAILED && handlers.containsKey(task.getOperation()) && !deletionBlocked(target, false)
                && (!task.getOperation().parse() || parseWriteEligible(target)) && (!task.getOperation().chunk() || chunkWriteEligible(target,false))) return "WRITE";
        if (task.getTaskStatus() == SUCCESS && task.getOperation().parse() && knownMapping(task)
                && task.getNextRunTime() == null && READY.equals(target.document().getSyncStatus())
                && Set.of("QUEUED","RUNNING","UNKNOWN","PENDING").contains(target.document().getParseStatus())) return "OBSERVE";
        if (task.getTaskStatus() == UNKNOWN && task.getNextRunTime() == null && canReconcile(task)) return "RECONCILE";
        return null;
    }

    @Override
    public PageResult<AiKnowledgeTaskRespVO> page(AiKnowledgeTaskPageReqVO request) {
        AiAccessContext user = policy.context(); Long tenant = tenant();
        if (!Objects.equals(user.getTenantId(), tenant) || request == null || !positive(request.getKnowledgeId())
                || request.getDocumentId() != null && !positive(request.getDocumentId()) || request.getPageNo() == null || request.getPageNo() < 1
                || request.getPageSize() == null || request.getPageSize() < 1 || request.getPageSize() > 200) throw exception(RESOURCE_ACCESS_DENIED);
        Long id = request.getKnowledgeId();
        boolean library = request.getDocumentId() == null && canView(user, id, AiKnowledgeActionEnum.MANAGE, KNOWLEDGE_QUERY);
        boolean documents = canView(user, id, AiKnowledgeActionEnum.DOC_MANAGE, KNOWLEDGE_DOCUMENT_QUERY);
        boolean chunks = request.getDocumentId()!=null && canView(user,id,AiKnowledgeActionEnum.DOC_MANAGE,KNOWLEDGE_CHUNK_QUERY);
        if (!library && !documents && !chunks) throw exception(RESOURCE_ACCESS_DENIED);
        // Scope is part of the SQL before count/pagination, not post-page filtering.
        var q = tasks.tenant(tenant).eq("knowledge_id", id).eq(request.getDocumentId() != null, "document_id", request.getDocumentId())
                .eq(request.getStatus() != null, "task_status", request.getStatus() == null ? null : request.getStatus().name());
        if (!library) q.isNotNull("document_id");
        if (!documents && !chunks) q.isNull("document_id");
        if(!documents && chunks) q.in("operation",CREATE_CHUNK.name(),UPDATE_CHUNK.name(),DELETE_CHUNK.name(),UPDATE_CHUNK_STATUS.name());
        PageResult<AiKnowledgeTaskDO> page = tasks.selectPage(request, q.orderByDesc("id"));
        AiKnowledgeDO knowledge = knowledge(tenant, id, false); AiRagflowConfigDO config = configs.summary(tenant);
        Map<AiKnowledgeTaskOperation, Boolean> permissions = new EnumMap<>(AiKnowledgeTaskOperation.class);
        List<AiKnowledgeTaskRespVO> result = new ArrayList<>(page.getList().size());
        for (AiKnowledgeTaskDO task : page.getList()) {
            String mode = null;
            if ((task.getTaskStatus() == FAILED || task.getTaskStatus() == UNKNOWN || task.getTaskStatus() == SUCCESS && task.getOperation() != null && (task.getOperation().parse() || task.getOperation().chunk())) && task.getOperation() != null
                    && permissions.computeIfAbsent(task.getOperation(), op -> canOperate(user, knowledge, op))) {
                mode = retryMode(new Locked(config, knowledge, document(tenant, id, task.getDocumentId(), false), task),
                        tasks.hasActive(tenant, id, task.getId(), false));
            }
            result.add(new AiKnowledgeTaskRespVO(task.getId(), task.getKnowledgeId(), task.getDocumentId(), task.getOperation(), task.getTaskStatus(),
                    task.getRetryCount(), task.getNextRunTime(), task.getFinishTime(), task.getCreateTime(), task.getErrorCode(), task.getErrorMessage(), mode != null, mode,Boolean.TRUE.equals(task.getChunkCountPending())));
        }
        return new PageResult<>(result, page.getTotal());
    }

    @Override
    public void retry(Long id) {
        outsideTransaction(); Long tenant = tenant(); AiAccessContext current = policy.context();
        if (!positive(id) || !Objects.equals(current.getTenantId(), tenant)) throw exception(RESOURCE_ACCESS_DENIED);
        AiKnowledgeTaskDO hint = tasks.find(tenant, id);
        if (hint == null) throw exception(RESOURCE_ACCESS_DENIED);
        transaction().executeWithoutResult(tx -> {
            Locked locked = lock(tenant, hint);
            if (locked == null) throw exception(RESOURCE_ACCESS_DENIED);
            AiKnowledgeTaskDO task = locked.task(); AiAccessContext user = actor(current.getUserId(), tenant);
            authorize(user, locked.knowledge(), task.getOperation());
            String mode = retryMode(locked, tasks.hasActive(tenant, task.getKnowledgeId(), task.getId(), true));
            if (mode == null || deletionBlocked(locked, true)) throw exception(TASK_CONFLICT);
            // Validate config and actor again before accepting. File tasks never take this pathway.
            configService.lockForReference(user, task.getConfigId(), task.getConfigRevision());
            var q = stateGuard(task).set("actor_user_id", user.getUserId()).set("retry_count", task.getRetryCount() + 1)
                    .set("next_run_time", LocalDateTime.now()).set("lease_token", null).set("lease_until", null);
            if ("WRITE".equals(mode)) {
                if (embeddingChange(task) && (documentMapper.hasDocuments(tenant, task.getKnowledgeId())
                        || tasks.hasParseObservation(tenant, task.getKnowledgeId()))) throw exception(EMBEDDING_CHANGE_NOT_ALLOWED);
                q.set("task_status", PENDING.name()).set("finish_time", null).set("error_code", null).set("error_message", null);
                projectSync(locked, "PENDING", null);
                if (task.getOperation().parse()) {
                    q.set("parse_baseline",null).set("observation_count",0);
                    if (task.getOperation() != STOP_PARSE) q.set("parse_run_proven",false);
                }
            } else if ("OBSERVE".equals(mode)) {
                q.set("observation_count",0).set("error_code",null).set("error_message",null);
            }
            update(task, q);
        });
    }
}
