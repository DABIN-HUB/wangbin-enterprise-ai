package cn.iocoder.yudao.module.enterpriseai.service.model;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelProviderDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.AiAgentMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelFactoryImpl;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.*;
import java.util.stream.Collectors;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings.PLATFORM;

@Service("enterpriseAiModelService")
@Validated
public class AiModelServiceImpl implements AiModelService {
    @Resource private AiAccessPolicyService accessPolicy;
    @Resource private AiModelMapper modelMapper;
    @Resource private AiModelProviderMapper providerMapper;
    @Resource private AiAgentMapper agentMapper;
    @Resource private AiModelFactoryImpl modelFactory;

    private Long authorize(String permission) {
        AiAccessContext ctx = accessPolicy.context();
        accessPolicy.requireFunction(ctx, permission);
        return ctx.getTenantId();
    }

    private QueryWrapper<AiModelDO> tenantQuery(Long tenantId) {
        return new QueryWrapper<AiModelDO>().eq("tenant_id", tenantId);
    }

    private AiModelDO requireRow(AiModelDO row) {
        if (row == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return row;
    }

    private static boolean providerEnabled(AiModelProviderDO provider) {
        return provider != null && Objects.equals(provider.getStatus(), 0) && PLATFORM.equals(provider.getPlatform());
    }

    private static boolean enabled(AiModelDO row) {
        return Objects.equals(row.getStatus(), 0) && Objects.equals(row.getType(), 1) && PLATFORM.equals(row.getPlatform());
    }

    private static boolean agentCapable(AiModelDO row) {
        return enabled(row) && row.getModel() != null && !row.getModel().isBlank()
                && row.getInputModalities() != null && row.getInputModalities().contains("TEXT")
                && Boolean.TRUE.equals(row.getSupportsStreaming());
    }

    private AiModelDO values(AiModelSaveReqVO req, Long tenantId) {
        List<String> modalities = req.getInputModalities();
        Double temperature = req.getTemperature();
        Integer maxTokens = req.getMaxTokens(), contextLimit = req.getContextTokenLimit();
        if (!PLATFORM.equals(req.getPlatform()) || !Objects.equals(req.getType(), 1)
                || (!Objects.equals(req.getStatus(), 0) && !Objects.equals(req.getStatus(), 1))
                || req.getName() == null || req.getName().isBlank() || req.getModel() == null || req.getModel().isBlank()
                || modalities == null || !modalities.contains("TEXT")
                || modalities.stream().anyMatch(m -> !"TEXT".equals(m) && !"IMAGE".equals(m))
                || new HashSet<>(modalities).size() != modalities.size()
                || req.getSupportsStreaming() == null || req.getSupportsTools() == null
                || (temperature != null && (!Double.isFinite(temperature) || temperature < 0 || temperature > 2))
                || (maxTokens != null && maxTokens <= 0) || (contextLimit != null && contextLimit <= 0)
                || (maxTokens != null && contextLimit != null && maxTokens > contextLimit)) {
            throw exception(MODEL_CONFIG_INVALID);
        }
        AiModelDO row = new AiModelDO();
        row.setTenantId(tenantId);
        row.setProviderId(req.getProviderId());
        row.setName(req.getName().strip());
        row.setModel(req.getModel().strip());
        row.setPlatform(PLATFORM);
        row.setType(1);
        row.setDescription(req.getDescription());
        row.setTemperature(temperature);
        row.setMaxTokens(maxTokens);
        row.setContextTokenLimit(contextLimit);
        row.setInputModalities(modalities.contains("IMAGE") ? List.of("TEXT", "IMAGE") : List.of("TEXT"));
        row.setSupportsStreaming(req.getSupportsStreaming());
        row.setSupportsTools(req.getSupportsTools());
        row.setSort(req.getSort());
        row.setStatus(req.getStatus());
        return row;
    }

    /** Provider locks precede model locks. On moves, lock both providers in ID order.
     * The initial read is solely a lock-order hint: under repeatable read it can be stale. */
    private LockedModel lockModel(Long tenantId, Long id, Long newProviderId) {
        AiModelDO hint = requireRow(modelMapper.selectOne(tenantQuery(tenantId).eq("id", id)));
        Long oldProviderId = hint.getProviderId();
        if (oldProviderId == null) throw exception(MODEL_CONFIG_INVALID);
        SortedSet<Long> providerIds = new TreeSet<>();
        providerIds.add(oldProviderId);
        if (newProviderId != null) providerIds.add(newProviderId);
        Map<Long, AiModelProviderDO> providers = new HashMap<>();
        for (Long providerId : providerIds) providers.put(providerId, providerMapper.lockProvider(tenantId, providerId));
        AiModelDO current = requireRow(modelMapper.lockModel(tenantId, id));
        if (!Objects.equals(current.getProviderId(), oldProviderId)) throw exception(MODEL_WRITE_CONFLICT);
        return new LockedModel(current, providers.get(newProviderId == null ? oldProviderId : newProviderId));
    }

    private record LockedModel(AiModelDO model, AiModelProviderDO provider) {}

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(AiModelSaveReqVO req) {
        Long tenantId = authorize(MODEL_CREATE);
        if (req.getId() != null) throw exception(MODEL_CONFIG_INVALID);
        AiModelDO row = values(req, tenantId);
        row.setIsDefault(false);
        row.setRevision(0L);
        try {
            if (!providerEnabled(providerMapper.lockProvider(tenantId, row.getProviderId()))) throw exception(MODEL_CONFIG_INVALID);
            if (modelMapper.insert(row) != 1 || row.getId() == null) throw exception(MODEL_WRITE_CONFLICT);
            return row.getId();
        } catch (DuplicateKeyException ex) {
            throw exception(MODEL_ALREADY_EXISTS);
        } catch (ConcurrencyFailureException ex) {
            throw exception(MODEL_WRITE_CONFLICT);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(AiModelSaveReqVO req) {
        Long tenantId = authorize(MODEL_UPDATE);
        if (req.getId() == null) throw exception(MODEL_CONFIG_INVALID);
        AiModelDO row = values(req, tenantId);
        try {
            LockedModel locked = lockModel(tenantId, req.getId(), row.getProviderId());
            AiModelDO current = locked.model();
            boolean moved = !Objects.equals(current.getProviderId(), row.getProviderId());
            if ((moved || enabled(row)) && !providerEnabled(locked.provider())) throw exception(MODEL_CONFIG_INVALID);
            if (moved && agentMapper.hasModelReference(tenantId, current.getId())) throw exception(MODEL_PROVIDER_REFERENCED);
            row.setId(current.getId());
            if (current.getRevision() == null || current.getRevision() < 0 || current.getRevision() == Long.MAX_VALUE)
                throw exception(MODEL_WRITE_CONFLICT);
            row.setRevision(current.getRevision());
            if (!AiModelFactoryImpl.ModelIdentity.of(current).equals(AiModelFactoryImpl.ModelIdentity.of(row)))
                row.setRevision(current.getRevision() + 1);
            // An ordinary editor cannot set/clear the default except through disabling it.
            row.setIsDefault(enabled(current) && enabled(row) && Boolean.TRUE.equals(current.getIsDefault()));
            if (modelMapper.update(row, new UpdateWrapper<AiModelDO>().eq("tenant_id", tenantId)
                    .eq("id", current.getId())) != 1) throw exception(MODEL_WRITE_CONFLICT);
        } catch (DuplicateKeyException ex) {
            throw exception(MODEL_ALREADY_EXISTS);
        } catch (ConcurrencyFailureException ex) {
            throw exception(MODEL_WRITE_CONFLICT);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Long tenantId = authorize(MODEL_DELETE);
        try {
            lockModel(tenantId, id, null);
            if (agentMapper.hasModelReference(tenantId, id)) throw exception(RESOURCE_IN_USE);
            if (modelMapper.delete(tenantQuery(tenantId).eq("id", id)) != 1) throw exception(MODEL_WRITE_CONFLICT);
        } catch (ConcurrencyFailureException ex) {
            throw exception(MODEL_WRITE_CONFLICT);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long id) {
        Long tenantId = authorize(MODEL_UPDATE);
        try {
            LockedModel target = lockModel(tenantId, id, null);
            if (!enabled(target.model()) || !providerEnabled(target.provider())) throw exception(MODEL_CONFIG_INVALID);
            modelMapper.clearOtherDefaults(tenantId, id);
            if (!Boolean.TRUE.equals(target.model().getIsDefault()) && modelMapper.update(null,
                    new UpdateWrapper<AiModelDO>().eq("tenant_id", tenantId).eq("id", id)
                            .set("is_default", true)) != 1) throw exception(MODEL_WRITE_CONFLICT);
        } catch (DuplicateKeyException | ConcurrencyFailureException ex) {
            // The functional unique index is the final cross-provider concurrency guard.
            // Throw, never retry in this transaction after clearing the previous default.
            throw exception(MODEL_WRITE_CONFLICT);
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public AiModelDO lockForAgentBinding(Long modelId) {
        AiAccessContext ctx = accessPolicy.context();
        accessPolicy.requireAnyFunction(ctx, AGENT_CREATE, AGENT_UPDATE);
        try {
            LockedModel target = lockModel(ctx.getTenantId(), modelId, null);
            if (!enabled(target.model()) || !providerEnabled(target.provider())) throw exception(CONFIG_NOT_EXISTS);
            if (!agentCapable(target.model())) throw exception(MODEL_CAPABILITY_NOT_SUPPORTED);
            return target.model();
        } catch (ConcurrencyFailureException ex) {
            throw exception(MODEL_WRITE_CONFLICT);
        }
    }

    private Map<Long, AiModelProviderDO> providers(Long tenantId, Collection<AiModelDO> models) {
        Set<Long> ids = models.stream().map(AiModelDO::getProviderId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) return Map.of();
        // Explicit non-secret metadata projection even though the provider DO excludes its key by default.
        return providerMapper.selectList(new QueryWrapper<AiModelProviderDO>().select("id", "name", "status", "platform")
                .eq("tenant_id", tenantId).in("id", ids)).stream()
                .collect(Collectors.toMap(AiModelProviderDO::getId, provider -> provider));
    }

    @Override
    @Transactional(readOnly = true)
    public AiModelRespVO get(Long id) {
        Long tenantId = authorize(MODEL_QUERY);
        AiModelDO row = requireRow(modelMapper.selectOne(tenantQuery(tenantId).eq("id", id)));
        return response(row, providers(tenantId, List.of(row)).get(row.getProviderId()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AiModelRespVO> page(AiModelPageReqVO req) {
        Long tenantId = authorize(MODEL_QUERY);
        PageResult<AiModelDO> page = modelMapper.selectPage(req, tenantQuery(tenantId)
                .like(req.getName() != null && !req.getName().isBlank(), "name", req.getName())
                .eq(req.getProviderId() != null, "provider_id", req.getProviderId())
                .eq(req.getStatus() != null, "status", req.getStatus()).orderByAsc("sort", "id"));
        Map<Long, AiModelProviderDO> providers = providers(tenantId, page.getList());
        return new PageResult<>(page.getList().stream().map(row -> response(row, providers.get(row.getProviderId()))).toList(), page.getTotal());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiModelSimpleRespVO> simpleList() {
        Long tenantId = authorize(MODEL_QUERY);
        List<AiModelDO> models = modelMapper.selectList(tenantQuery(tenantId).eq("type", 1).eq("platform", PLATFORM)
                .eq("status", 0).orderByAsc("sort", "id"));
        Map<Long, AiModelProviderDO> providers = providers(tenantId, models);
        return models.stream().filter(row -> providerEnabled(providers.get(row.getProviderId())))
                .map(row -> simpleResponse(row, providers.get(row.getProviderId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiModelSimpleRespVO> agentOptions() {
        AiAccessContext ctx = accessPolicy.context();
        accessPolicy.requireAnyFunction(ctx, AGENT_CREATE, AGENT_UPDATE);
        List<AiModelDO> models = modelMapper.selectList(tenantQuery(ctx.getTenantId())
                .eq("type", 1).eq("platform", PLATFORM).eq("status", 0)
                .eq("supports_streaming", true).orderByAsc("sort", "id"));
        Map<Long, AiModelProviderDO> providers = providers(ctx.getTenantId(), models);
        return models.stream().filter(AiModelServiceImpl::agentCapable)
                .filter(row -> providerEnabled(providers.get(row.getProviderId())))
                .map(row -> simpleResponse(row, providers.get(row.getProviderId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AiModelSimpleRespVO getDefault() {
        Long tenantId = authorize(MODEL_QUERY);
        AiModelDO row = modelMapper.selectOne(tenantQuery(tenantId).eq("type", 1).eq("platform", PLATFORM)
                .eq("status", 0).eq("is_default", true));
        if (row == null) return null;
        AiModelProviderDO provider = providers(tenantId, List.of(row)).get(row.getProviderId());
        return providerEnabled(provider) ? simpleResponse(row, provider) : null;
    }

    private AiModelSimpleRespVO simpleResponse(AiModelDO row, AiModelProviderDO provider) {
        return new AiModelSimpleRespVO(row.getId(), row.getName(), row.getProviderId(), provider.getName(),
                row.getModel(), row.getPlatform(), row.getType(), row.getStatus(), row.getSupportsStreaming(),
                row.getSupportsTools(), row.getInputModalities(), row.getContextTokenLimit(), row.getMaxTokens(), row.getIsDefault());
    }

    private AiModelRespVO response(AiModelDO row, AiModelProviderDO provider) {
        return new AiModelRespVO(row.getId(), row.getName(), row.getProviderId(), provider == null ? null : provider.getName(),
                row.getModel(), row.getPlatform(), row.getType(), row.getStatus(), row.getSupportsStreaming(),
                row.getSupportsTools(), row.getInputModalities(), row.getContextTokenLimit(), row.getMaxTokens(), row.getIsDefault(),
                row.getDescription(), row.getTemperature(), row.getSort(), provider == null ? null : provider.getStatus(), row.getCreateTime());
    }

    @Override
    public ChatModel getChatModel(Long agentId, boolean requireStreaming, boolean requireTools) {
        return modelFactory.getChatModel(accessPolicy.context(), agentId, requireStreaming, requireTools);
    }

    @Override
    public ChatModel getChatModel(AiAccessContext context, Long agentId, boolean requireStreaming, boolean requireTools) {
        return modelFactory.getChatModel(context, agentId, requireStreaming, requireTools);
    }
}
