package cn.iocoder.yudao.module.enterpriseai.service.agent;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.datapermission.core.util.DataPermissionUtils;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission.AiAgentAclMapper;
import cn.iocoder.yudao.module.enterpriseai.enums.session.AiAnswerModeEnum;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import cn.iocoder.yudao.module.enterpriseai.service.model.AiModelService;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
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

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.MANAGE;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.GRANT;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.USE;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings.PLATFORM;

@Service("enterpriseAiAgentService")
@Validated
public class AiAgentServiceImpl implements AiAgentService {
    private static final int ENABLED = 0, DISABLED = 1, DEFAULT_CONTEXT_MESSAGES = 20;
    private static final RagflowRetrievalConfig NO_RETRIEVAL_OVERRIDE =
            new RagflowRetrievalConfig(null, null, null, null, null, null);

    @Resource private AiAgentMapper mapper;
    @Resource private AiAgentKnowledgeMapper knowledgeBindings;
    @Resource private AiKnowledgeMapper knowledgeMapper;
    @Resource private AiRagflowConfigMapper ragflowConfigs;
    @Resource private AiAgentKnowledgeEligibility knowledgeEligibility;
    @Resource private AiAgentToolMapper toolBindings;
    @Resource private AiAgentAclMapper acls;
    @Resource private AiModelMapper models;
    @Resource private AiModelProviderMapper providers;
    @Resource private AiModelService modelService;
    @Resource private AiAccessPolicyService policy;
    @Resource private AiResourceGrantService grants;
    @Resource private DeptApi deptApi;
    @Resource private AdminUserApi userApi;
    @Resource private PlatformTransactionManager transactionManager;

    private AiAccessContext authorize(String permission) {
        AiAccessContext actor = policy.context();
        policy.requireFunction(actor, permission);
        return actor;
    }

    private <T> T transaction(Supplier<T> work) {
        // A preflight authorization outside the write transaction must not become the locked authorization snapshot.
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(AGENT_REVISION_CONFLICT);
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        try {
            return template.execute(tx -> work.get());
        } catch (DuplicateKeyException | ConcurrencyFailureException ex) {
            throw exception(AGENT_REVISION_CONFLICT);
        }
    }

    private Long ownerDept(AiAccessContext actor, Long department, Long owner) {
        if (department != null) {
            DeptRespDTO dept = DataPermissionUtils.executeIgnore(() -> deptApi.getDept(department));
            if (dept == null || !Objects.equals(dept.getStatus(), ENABLED)) throw exception(RESOURCE_ACCESS_DENIED);
        }
        policy.requireManagementScope(actor, department, owner);
        return department;
    }

    private static String safeAvatar(String avatar) {
        if (avatar == null || avatar.isBlank()) return null;
        // No inline scripts, protocol-relative URLs, credentials, control characters or backslash variants.
        // This is display metadata only: the server never fetches the address.
        if (avatar.codePoints().anyMatch(c -> Character.isISOControl(c) || c == '\\')) throw exception(AGENT_CONFIG_INVALID);
        URI uri;
        try { uri = URI.create(avatar); }
        catch (IllegalArgumentException ex) { throw exception(AGENT_CONFIG_INVALID); }
        String path = uri.getPath();
        if (path == null || path.codePoints().anyMatch(c -> Character.isISOControl(c) || c == '\\')) {
            throw exception(AGENT_CONFIG_INVALID);
        }
        if (uri.isAbsolute()) {
            if ((!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null) throw exception(AGENT_CONFIG_INVALID);
        } else if (uri.getAuthority() != null || avatar.startsWith("//") || path.startsWith("//") || path.isBlank()
                || Arrays.stream(path.split("/")).anyMatch(segment -> ".".equals(segment) || "..".equals(segment))) {
            throw exception(AGENT_CONFIG_INVALID);
        }
        return avatar;
    }

    private static AiAgentDO values(AiAgentSaveReqVO req) {
        if (req.temperature() != null && (!Double.isFinite(req.temperature()) || req.temperature() < 0 || req.temperature() > 2)) {
            throw exception(AGENT_CONFIG_INVALID);
        }
        if (req.answerMode() == AiAnswerModeEnum.KNOWLEDGE_ONLY && !Boolean.TRUE.equals(req.knowledgeEnabled())) {
            throw exception(AGENT_CONFIG_INVALID);
        }
        AiAgentDO row = new AiAgentDO();
        row.setName(req.name().strip());
        row.setAvatar(safeAvatar(req.avatar()));
        row.setDescription(req.description());
        row.setCategory(req.category());
        row.setSort(req.sort());
        row.setProviderId(req.providerId());
        row.setModelId(req.modelId());
        row.setSystemPrompt(req.systemPrompt());
        row.setWelcomeMessage(req.welcomeMessage());
        row.setPresetQuestions(List.copyOf(req.presetQuestions()));
        row.setTemperature(req.temperature());
        row.setMaxTokens(req.maxTokens());
        row.setContextMaxMessages(req.contextMaxMessages() == null ? DEFAULT_CONTEXT_MESSAGES : req.contextMaxMessages());
        row.setContextTokenBudget(req.contextTokenBudget());
        row.setAnswerMode(req.answerMode().name());
        row.setKnowledgeEnabled(req.knowledgeEnabled());
        row.setRagflowRetrievalConfig(NO_RETRIEVAL_OVERRIDE.equals(req.retrievalConfig()) ? null : req.retrievalConfig());
        row.setToolEnabled(req.toolEnabled());
        return row;
    }

    private static boolean parametersFit(AiAgentDO row, AiModelDO model) {
        Integer output = row.getMaxTokens(), modelMax = model.getMaxTokens();
        Integer budget = row.getContextTokenBudget(), limit = model.getContextTokenLimit();
        Double modelTemperature = model.getTemperature();
        if (modelTemperature != null && (!Double.isFinite(modelTemperature) || modelTemperature < 0 || modelTemperature > 2)) return false;
        if (output != null && (output <= 0 || output > 32768 || (modelMax != null && output > modelMax))) return false;
        if (budget != null && (budget <= 0 || budget > 131072)) return false;
        if (modelMax != null && (modelMax <= 0 || (limit != null && modelMax > limit)) || limit != null && limit <= 0) return false;
        // If output is inherited, use only the actual configured model maximum (if known).
        // Null budget/limit remains unknown; T24 must resolve its own bounded execution budget.
        Integer effectiveOutput = output != null ? output : modelMax;
        return limit == null || ((effectiveOutput == null || effectiveOutput <= limit)
                && (budget == null || (long) budget + (effectiveOutput == null ? 0 : effectiveOutput) <= limit));
    }

    private void validateModel(AiAgentDO row, AiModelDO model) {
        if (!Objects.equals(row.getProviderId(), model.getProviderId())) throw exception(AGENT_CONFIG_INVALID);
        if (Boolean.TRUE.equals(row.getToolEnabled()) && !Boolean.TRUE.equals(model.getSupportsTools())) {
            throw exception(MODEL_CAPABILITY_NOT_SUPPORTED);
        }
        if (!parametersFit(row, model)) throw exception(AGENT_CONFIG_INVALID);
    }

    private static boolean knowledgeOnly(AiAgentDO row) {
        return AiAnswerModeEnum.KNOWLEDGE_ONLY.name().equals(row.getAnswerMode());
    }

    private static boolean strategyValid(AiAgentDO row) {
        Double temperature = row.getTemperature();
        Integer messages = row.getContextMaxMessages();
        return Arrays.stream(AiAnswerModeEnum.values()).anyMatch(mode -> mode.name().equals(row.getAnswerMode()))
                && row.getKnowledgeEnabled() != null && row.getToolEnabled() != null
                && (!knowledgeOnly(row) || Boolean.TRUE.equals(row.getKnowledgeEnabled()))
                && (temperature == null || (Double.isFinite(temperature) && temperature >= 0 && temperature <= 2))
                && messages != null && messages >= 1 && messages <= 200;
    }

    private record KnowledgeSnapshot(List<AiAgentKnowledgeDO> bindings, boolean eligible) {}

    /** Publication validates configuration existence, not the publisher's or employee's RETRIEVE rights.
     * Before a mutation, lock config and each referenced knowledge row in stable ID order, never after agent. */
    private KnowledgeSnapshot knowledgeSnapshot(Long tenant, Long agent, RagflowRetrievalConfig retrieval, boolean lock) {
        AiRagflowConfigDO config = lock ? ragflowConfigs.lockConfig(tenant) : ragflowConfigs.summary(tenant);
        List<AiAgentKnowledgeDO> bindings = knowledgeBindings.activeBindings(tenant, agent, false);
        boolean eligible = false;
        for (AiAgentKnowledgeDO binding : bindings) {
            Long id = binding.getKnowledgeId();
            if (id == null) continue;
            AiKnowledgeDO kb = knowledgeMapper.selectOne(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", tenant)
                    .eq("id", id).last(lock ? "FOR UPDATE" : ""));
            if (knowledgeEligibility.eligible(config, kb, retrieval, binding.getRetrievalConfig())) {
                eligible = true;
                if (!lock) break;
            }
        }
        return new KnowledgeSnapshot(bindings, eligible);
    }

    private void requirePublication(AiAgentDO row, AiModelDO model, KnowledgeSnapshot snapshot, AiAgentDO current) {
        validateModel(row, model);
        if (!strategyValid(row)) throw exception(AGENT_CONFIG_INVALID);
        if (knowledgeOnly(row)) {
            // Use a distinct current locking query, not a possibly cached pre-lock relationship read.
            if (snapshot == null || !snapshot.bindings().equals(knowledgeBindings.activeBindings(current.getTenantId(), current.getId(), true))) {
                throw exception(AGENT_REVISION_CONFLICT);
            }
            if (!snapshot.eligible()) throw exception(AGENT_PUBLISH_NOT_AVAILABLE);
        }
    }

    private AiAgentDO lockAuthorized(Long tenant, Long id, String permission, Long revision) {
        AiAgentDO current = mapper.lockAgent(tenant, id);
        AiAccessContext actor = authorize(permission);
        if (current == null || !Objects.equals(tenant, actor.getTenantId())) throw exception(RESOURCE_ACCESS_DENIED);
        // All T03 grant writes share this row lock. This is the first resource/ACL read in the write transaction.
        policy.requireAgent(actor, id, MANAGE);
        policy.requireManagementScope(actor, current.getOwnerDeptId(), current.getUserId());
        if (!Objects.equals(current.getRevision(), revision) || !writableRevision(revision)) throw exception(AGENT_REVISION_CONFLICT);
        return current;
    }

    private static boolean writableRevision(Long revision) {
        return revision != null && revision >= 0 && revision < Long.MAX_VALUE;
    }

    @Override
    public Long create(AiAgentSaveReqVO req) {
        AiAccessContext initial = authorize(AGENT_CREATE);
        if (req.id() != null || req.revision() != null || (req.code() != null && !req.code().isBlank())) {
            throw exception(AGENT_CONFIG_INVALID);
        }
        if (req.status() != null && !Objects.equals(req.status(), DISABLED)) throw exception(AGENT_PUBLISH_NOT_AVAILABLE);
        AiAgentDO row = values(req);
        return transaction(() -> {
            validateModel(row, modelService.lockForAgentBinding(row.getModelId()));
            AiAccessContext actor = authorize(AGENT_CREATE);
            if (!Objects.equals(initial.getTenantId(), actor.getTenantId()) || !Objects.equals(initial.getUserId(), actor.getUserId())) {
                throw exception(RESOURCE_ACCESS_DENIED);
            }
            // create-options supplies the current default department; explicit null is a legitimate unassigned owner.
            row.setOwnerDeptId(ownerDept(actor, req.ownerDeptId(), actor.getUserId()));
            row.setTenantId(actor.getTenantId());
            row.setUserId(actor.getUserId());
            row.setCreator(actor.getUserId().toString());
            row.setCode(UUID.randomUUID().toString());
            row.setStatus(DISABLED);
            row.setRevision(0L);
            if (mapper.insert(row) != 1 || row.getId() == null) throw exception(AGENT_REVISION_CONFLICT);
            grants.initializeAgentOwner(actor, row.getId());
            return row.getId();
        });
    }

    @Override
    public void update(AiAgentSaveReqVO req) {
        AiAccessContext initial = authorize(AGENT_UPDATE);
        if (req.id() == null || !writableRevision(req.revision())) throw exception(AGENT_REVISION_CONFLICT);
        AiAgentDO hint = policy.requireAgent(initial, req.id(), MANAGE);
        AiAgentDO row = values(req);
        if (!Objects.equals(hint.getRevision(), req.revision())) throw exception(AGENT_REVISION_CONFLICT);
        transaction(() -> {
            // Provider -> model -> agent. Never acquire the model lock while holding an agent row lock.
            AiModelDO model = modelService.lockForAgentBinding(row.getModelId());
            validateModel(row, model);
            KnowledgeSnapshot snapshot = Objects.equals(hint.getStatus(), ENABLED) && knowledgeOnly(row)
                    ? knowledgeSnapshot(initial.getTenantId(), req.id(), row.getRagflowRetrievalConfig(), true) : null;
            AiAgentDO current = lockAuthorized(initial.getTenantId(), req.id(), AGENT_UPDATE, req.revision());
            if ((req.code() != null && !Objects.equals(req.code(), current.getCode()))
                    || (req.status() != null && !Objects.equals(req.status(), current.getStatus()))) throw exception(AGENT_CONFIG_INVALID);
            if (Objects.equals(current.getStatus(), ENABLED)) {
                requirePublication(row, model, snapshot, current);
            }
            AiAccessContext actor = authorize(AGENT_UPDATE);
            row.setOwnerDeptId(ownerDept(actor, req.ownerDeptId(), current.getUserId()));
            row.setRevision(current.getRevision() + 1);
            row.setUpdater(actor.getUserId().toString());
            row.setUpdateTime(LocalDateTime.now());
            // Full editable-field replacement. DO ALWAYS strategies include nullable overrides and the JSON type handler.
            // No code, userId, creator, tenantId or status supplied in this entity update.
            if (mapper.update(row, writeQuery(current)) != 1) throw exception(AGENT_REVISION_CONFLICT);
            return null;
        });
    }

    private UpdateWrapper<AiAgentDO> writeQuery(AiAgentDO current) {
        return new UpdateWrapper<AiAgentDO>().eq("tenant_id", current.getTenantId()).eq("id", current.getId())
                .eq("revision", current.getRevision());
    }

    @Override
    public void updateStatus(AiAgentStatusReqVO req) {
        AiAccessContext initial = authorize(AGENT_UPDATE);
        AiAgentDO hint = policy.requireAgent(initial, req.id(), MANAGE);
        if (!Objects.equals(hint.getRevision(), req.revision())) throw exception(AGENT_REVISION_CONFLICT);
        transaction(() -> {
            boolean publish = Objects.equals(req.status(), ENABLED);
            AiModelDO model = publish ? modelService.lockForAgentBinding(hint.getModelId()) : null;
            KnowledgeSnapshot snapshot = publish && knowledgeOnly(hint)
                    ? knowledgeSnapshot(initial.getTenantId(), req.id(), hint.getRagflowRetrievalConfig(), true) : null;
            AiAgentDO current = lockAuthorized(initial.getTenantId(), req.id(), AGENT_UPDATE, req.revision());
            if (publish) {
                if (!Objects.equals(hint.getModelId(), current.getModelId()) || !Objects.equals(hint.getProviderId(), current.getProviderId())
                        || !Objects.equals(hint.getRevision(), current.getRevision())) throw exception(AGENT_REVISION_CONFLICT);
                requirePublication(current, model, snapshot, current);
            }
            if (!Objects.equals(current.getStatus(), req.status()) && mapper.update(null, writeQuery(current)
                    .set("status", req.status()).set("revision", current.getRevision() + 1)
                    .set("updater", initial.getUserId().toString()).set("update_time", LocalDateTime.now())) != 1) {
                throw exception(AGENT_REVISION_CONFLICT);
            }
            return null;
        });
    }


    private <T> void close(BaseMapperX<T> rows, AiAgentDO agent, Long actorId, LocalDateTime now) {
        rows.update(null, new UpdateWrapper<T>().eq("tenant_id", agent.getTenantId()).eq("agent_id", agent.getId())
                .eq("status", ENABLED).set("status", DISABLED).set("updater", actorId.toString()).set("update_time", now));
    }

    @Override
    public void delete(Long id, Long revision) {
        AiAccessContext initial = authorize(AGENT_DELETE);
        policy.requireAgent(initial, id, MANAGE);
        transaction(() -> {
            AiAgentDO current = lockAuthorized(initial.getTenantId(), id, AGENT_DELETE, revision);
            LocalDateTime now = LocalDateTime.now();
            // Persist the lifecycle fence before closing relationships. T24 must reject prior accepted revisions.
            if (mapper.update(null, writeQuery(current).set("status", DISABLED)
                    .set("revision", revision + 1).set("updater", initial.getUserId().toString()).set("update_time", now)) != 1) {
                throw exception(AGENT_REVISION_CONFLICT);
            }
            // Only the local relationships for this agent; no cascade to shared knowledge, tools or models.
            close(acls, current, initial.getUserId(), now);
            close(knowledgeBindings, current, initial.getUserId(), now);
            close(toolBindings, current, initial.getUserId(), now);
            if (mapper.delete(new QueryWrapper<AiAgentDO>().eq("tenant_id", current.getTenantId()).eq("id", id)
                    .eq("revision", revision + 1).eq("status", DISABLED)) != 1) throw exception(AGENT_REVISION_CONFLICT);
            return null;
        });
    }

    @Override
    @Transactional(readOnly = true)
    public AiAgentRespVO get(Long id) {
        AiAccessContext actor = authorize(AGENT_QUERY);
        return project(actor, List.of(policy.requireAgent(actor, id, MANAGE))).getFirst();
    }

    private QueryWrapper<AiAgentDO> scoped(AiAccessContext actor, Set<Long> ids) {
        return new QueryWrapper<AiAgentDO>().eq("tenant_id", actor.getTenantId()).in("id", ids).orderByAsc("sort", "id");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AiAgentRespVO> page(AiAgentPageReqVO req, boolean mine) {
        AiAccessContext actor = authorize(AGENT_QUERY);
        Set<Long> ids = policy.listAgentIds(actor, MANAGE);
        if (ids.isEmpty()) return PageResult.empty();
        PageResult<AiAgentDO> page = mapper.selectPage(req, scoped(actor, ids).eq(mine, "user_id", actor.getUserId())
                .like(req.getName() != null && !req.getName().isBlank(), "name", req.getName())
                .eq(req.getCategory() != null && !req.getCategory().isBlank(), "category", req.getCategory())
                .eq(req.getOwnerDeptId() != null, "owner_dept_id", req.getOwnerDeptId())
                .eq(req.getStatus() != null, "status", req.getStatus()));
        return new PageResult<>(project(actor, page.getList()), page.getTotal());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiAgentSimpleRespVO> simpleList() {
        AiAccessContext actor = authorize(AGENT_QUERY);
        Set<Long> ids = policy.listAgentIds(actor, MANAGE);
        if (ids.isEmpty()) return List.of();
        return mapper.selectList(scoped(actor, ids).select("id", "name", "avatar", "status"))
                .stream().map(row -> new AiAgentSimpleRespVO(row.getId(), row.getName(), row.getAvatar(),
                        row.getStatus(), policy.agentCapabilities(actor, row.getId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiAgentUseRespVO> myList() {
        AiAccessContext actor = authorize(AGENT_USE);
        Set<Long> ids = policy.listAgentIds(actor, USE);
        if (ids.isEmpty()) return List.of();
        List<AiAgentDO> rows = mapper.selectList(scoped(actor, ids).eq("status", ENABLED)
                .select("id", "tenant_id", "name", "avatar", "description", "category", "welcome_message", "preset_questions",
                        "answer_mode", "provider_id", "model_id", "temperature", "max_tokens", "context_max_messages",
                        "context_token_budget", "knowledge_enabled", "tool_enabled", "ragflow_retrieval_config"));
        Map<Long, AiModelDO> modelMap = modelMetadata(actor, rows);
        Map<Long, AiModelProviderDO> providerMap = providerMetadata(actor, rows);
        return rows.stream().filter(row -> publicationReason(row,
                        unavailableReason(row, modelMap.get(row.getModelId()), providerMap.get(row.getProviderId()))) == null)
                .map(row -> new AiAgentUseRespVO(row.getId(), row.getName(), row.getAvatar(), row.getDescription(),
                        row.getCategory(), row.getWelcomeMessage(), row.getPresetQuestions() == null ? List.of() : row.getPresetQuestions(),
                        row.getAnswerMode(), modelMap.get(row.getModelId()).getName())).toList();
    }

    @Override
    public AiModelDO usableModel(AiAccessContext actor, AiAgentDO agent) {
        policy.requireFunction(actor, AGENT_USE);
        if (agent == null || !Objects.equals(actor.getTenantId(), agent.getTenantId())
                || !Objects.equals(agent.getStatus(), ENABLED) || !writableRevision(agent.getRevision())) return null;
        AiAgentDO current = policy.requireAgent(actor, agent.getId(), USE);
        if (!Objects.equals(agent.getRevision(), current.getRevision())) return null;
        if (current.getModelId() == null || current.getProviderId() == null) return null;
        AiModelDO model = modelMetadata(actor, List.of(current)).get(current.getModelId());
        AiModelProviderDO provider = providerMetadata(actor, List.of(current)).get(current.getProviderId());
        return publicationReason(current, unavailableReason(current, model, provider)) == null ? model : null;
    }

    private boolean hasFunction(AiAccessContext actor, String permission) {
        try { policy.requireFunction(actor, permission); return true; }
        catch (ServiceException ex) { return false; }
    }

    private static String unavailableReason(AiAgentDO agent, AiModelDO model, AiModelProviderDO provider) {
        if (model == null || !Objects.equals(agent.getProviderId(), model.getProviderId())) return "模型缺失或绑定不匹配";
        if (!Objects.equals(model.getStatus(), ENABLED)) return "模型已停用";
        if (provider == null || !Objects.equals(provider.getStatus(), ENABLED) || !PLATFORM.equals(provider.getPlatform())) {
            return "模型供应商不可用";
        }
        if (!Objects.equals(model.getType(), 1) || !PLATFORM.equals(model.getPlatform()) || model.getModel() == null
                || model.getModel().isBlank() || model.getInputModalities() == null || !model.getInputModalities().contains("TEXT")
                || !Boolean.TRUE.equals(model.getSupportsStreaming())) return "模型不支持文本流式对话";
        if (Boolean.TRUE.equals(agent.getToolEnabled()) && !Boolean.TRUE.equals(model.getSupportsTools())) return "模型不支持 Tools";
        if (!parametersFit(agent, model)) return "模型或助手参数配置不合法";
        return null;
    }

    private String publicationReason(AiAgentDO row, String modelReason) {
        if (modelReason != null) return modelReason;
        if (!strategyValid(row)) return "助手回答策略或参数不合法";
        if (knowledgeOnly(row) && !knowledgeSnapshot(row.getTenantId(), row.getId(), row.getRagflowRetrievalConfig(), false).eligible()) {
            return "知识库限定模式需要至少一个已启用、就绪且检索配置有效的知识库绑定";
        }
        return null;
    }

    private Map<Long, AiModelDO> modelMetadata(AiAccessContext actor, List<AiAgentDO> rows) {
        Set<Long> ids = rows.stream().map(AiAgentDO::getModelId).filter(Objects::nonNull).collect(Collectors.toSet());
        return ids.isEmpty() ? Collections.emptyMap() : models.selectList(new QueryWrapper<AiModelDO>()
                .select("id", "provider_id", "name", "model", "platform", "type", "status", "supports_streaming", "supports_tools",
                        "input_modalities", "context_token_limit", "max_tokens", "temperature", "revision")
                .eq("tenant_id", actor.getTenantId()).in("id", ids)).stream()
                .collect(Collectors.toMap(AiModelDO::getId, row -> row));
    }

    private Map<Long, AiModelProviderDO> providerMetadata(AiAccessContext actor, List<AiAgentDO> rows) {
        Set<Long> ids = rows.stream().map(AiAgentDO::getProviderId).filter(Objects::nonNull).collect(Collectors.toSet());
        return ids.isEmpty() ? Collections.emptyMap() : providers.selectList(new QueryWrapper<AiModelProviderDO>()
                .select("id", "name", "status", "platform").eq("tenant_id", actor.getTenantId()).in("id", ids)).stream()
                .collect(Collectors.toMap(AiModelProviderDO::getId, row -> row));
    }

    private List<AiAgentRespVO> project(AiAccessContext actor, List<AiAgentDO> rows) {
        if (rows.isEmpty()) return List.of();
        Set<Long> deptIds = rows.stream().map(AiAgentDO::getOwnerDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = rows.stream().map(AiAgentDO::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, DeptRespDTO> deptMap = deptIds.isEmpty() ? Map.of() : deptApi.getDeptMap(deptIds);
        Map<Long, AdminUserRespDTO> userMap = userIds.isEmpty() ? Map.of() : userApi.getUserMap(userIds);
        // Read only non-secret model/provider metadata for already authorized agents; no model management permission needed.
        Map<Long, AiModelDO> modelMap = modelMetadata(actor, rows);
        Map<Long, AiModelProviderDO> providerMap = providerMetadata(actor, rows);
        boolean update = hasFunction(actor, AGENT_UPDATE), delete = hasFunction(actor, AGENT_DELETE);
        boolean grant = hasFunction(actor, AGENT_GRANT);
        return rows.stream().map(row -> {
            DeptRespDTO dept = row.getOwnerDeptId() == null ? null : deptMap.get(row.getOwnerDeptId());
            AdminUserRespDTO user = row.getUserId() == null ? null : userMap.get(row.getUserId());
            AiModelDO model = row.getModelId() == null ? null : modelMap.get(row.getModelId());
            AiModelProviderDO provider = row.getProviderId() == null ? null : providerMap.get(row.getProviderId());
            Set<String> capabilities = policy.agentCapabilities(actor, row.getId());
            boolean manage = capabilities.contains(MANAGE.name()) && writableRevision(row.getRevision());
            String reason = unavailableReason(row, model, provider);
            String publishReason = manage && update ? publicationReason(row, reason) : "无权发布或助手版本不可修改";
            return new AiAgentRespVO(row.getId(), row.getCode(), row.getName(), row.getAvatar(), row.getDescription(), row.getCategory(),
                    row.getSort(), row.getOwnerDeptId(), dept == null ? null : dept.getName(), row.getUserId(), user == null ? null : user.getNickname(),
                    row.getProviderId(), provider == null ? null : provider.getName(), row.getModelId(), model == null ? null : model.getName(),
                    reason == null, model == null ? null : model.getSupportsStreaming(), model == null ? null : model.getSupportsTools(),
                    model == null ? null : model.getContextTokenLimit(), model == null ? null : model.getMaxTokens(), reason,
                    row.getSystemPrompt(), row.getWelcomeMessage(), row.getPresetQuestions() == null ? List.of() : row.getPresetQuestions(),
                    row.getTemperature(), row.getMaxTokens(), row.getContextMaxMessages(), row.getContextTokenBudget(), row.getAnswerMode(),
                    row.getKnowledgeEnabled(), row.getRagflowRetrievalConfig(), row.getToolEnabled(), row.getStatus(), row.getRevision(),
                    row.getCreateTime(), row.getUpdateTime(), capabilities, manage && update,
                    manage && delete, manage && update && Objects.equals(row.getStatus(), ENABLED),
                    publishReason == null, publishReason, grant && capabilities.contains(GRANT.name()));
        }).toList();
    }

    @Override
    public AiAgentCreateOptionsRespVO createOptions() {
        AiAccessContext actor = policy.context();
        policy.requireAnyFunction(actor, AGENT_CREATE, AGENT_UPDATE);
        return new AiAgentCreateOptionsRespVO(actor.getDeptId(), AiAnswerModeEnum.KNOWLEDGE_ONLY, true, false,
                DEFAULT_CONTEXT_MESSAGES, null);
    }
}
