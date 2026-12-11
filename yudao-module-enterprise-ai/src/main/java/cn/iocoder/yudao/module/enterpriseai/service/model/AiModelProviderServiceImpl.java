package cn.iocoder.yudao.module.enterpriseai.service.model;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.provider.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelProviderDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.logging.LogLevel;
import org.springframework.stereotype.Service;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings.*;

@Service("enterpriseAiModelProviderService")
@Validated
public class AiModelProviderServiceImpl implements AiModelProviderService {
    @Resource private AiAccessPolicyService accessPolicy;
    @Resource private AiModelProviderMapper providerMapper;
    @Resource private AiModelMapper modelMapper;

    @PostConstruct
    void disableProviderSqlValueLogging() {
        // Only this credential-bearing mapper is affected, not the framework or other modules.
        LoggingSystem.get(getClass().getClassLoader()).setLogLevel(AiModelProviderMapper.class.getName(), LogLevel.OFF);
    }

    private Long authorize(String permission) {
        // context() validates the active administrative user and tenant; actual role/menu grants determine management.
        AiAccessContext ctx = accessPolicy.context();
        accessPolicy.requireFunction(ctx, permission);
        return ctx.getTenantId();
    }

    private QueryWrapper<AiModelProviderDO> tenantQuery(Long tenantId) {
        return new QueryWrapper<AiModelProviderDO>().eq("tenant_id", tenantId);
    }

    private AiModelProviderDO requireRow(AiModelProviderDO row) {
        if (row == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return row;
    }

    private AiModelProviderDO values(AiModelProviderSaveReqVO req, Long tenantId) {
        if (!PLATFORM.equals(req.getPlatform()) || !Set.of(0, 1).contains(req.getStatus())) {
            throw exception(MODEL_PROVIDER_CONFIG_INVALID);
        }
        AiModelProviderDO row = new AiModelProviderDO();
        row.setTenantId(tenantId);
        row.setName(req.getName().strip());
        row.setPlatform(PLATFORM);
        row.setUrl(normalizeUrl(req.getUrl()));
        row.setRemark(req.getRemark());
        row.setStatus(req.getStatus());
        row.setHeaders(validateHeaders(req.getHeaders()));
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(AiModelProviderSaveReqVO req) {
        Long tenantId = authorize(MODEL_PROVIDER_CREATE);
        if (req.getId() != null || req.getRevision() != null) throw exception(MODEL_PROVIDER_CONFIG_INVALID);
        AiModelProviderDO row = values(req, tenantId);
        validateKey(req.getApiKey());
        row.setApiKey(req.getApiKey());
        row.setRevision(0L);
        try { if (providerMapper.insert(row) != 1 || row.getId() == null) throw exception(MODEL_PROVIDER_CONFIG_INVALID); }
        catch (RuntimeException ex) { throw exception(MODEL_PROVIDER_CONFIG_INVALID); }
        return row.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(AiModelProviderSaveReqVO req) {
        Long tenantId = authorize(MODEL_PROVIDER_UPDATE);
        if (req.getId() == null || req.getRevision() == null) throw exception(MODEL_PROVIDER_CONFIG_INVALID);
        AiModelProviderDO current = requireRow(providerMapper.lockProvider(tenantId, req.getId()));
        if (!Objects.equals(current.getRevision(), req.getRevision()) || current.getRevision() == Long.MAX_VALUE) {
            throw exception(MODEL_PROVIDER_REVISION_CONFLICT);
        }
        AiModelProviderDO row = values(req, tenantId);
        if (replacementKey(req.getApiKey())) {
            validateKey(req.getApiKey());
            row.setApiKey(req.getApiKey());
        } else if (!Objects.equals(current.getUrl(), row.getUrl())) {
            throw exception(MODEL_PROVIDER_CONFIG_INVALID);
        }
        row.setRevision(current.getRevision() + 1);
        row.setId(current.getId());
        int count;
        try {
            count = providerMapper.update(row, new UpdateWrapper<AiModelProviderDO>().eq("tenant_id", tenantId)
                    .eq("id", current.getId()).eq("revision", current.getRevision()));
        } catch (RuntimeException ex) { throw exception(MODEL_PROVIDER_CONFIG_INVALID); }
        if (count != 1) throw exception(MODEL_PROVIDER_REVISION_CONFLICT);
        if (Objects.equals(current.getStatus(), 1) || Objects.equals(row.getStatus(), 1)) {
            // Clear on disable (and clean up any legacy marker before re-enabling).
            // The same provider lock is held by model creation, reassignment and default selection.
            try {
                modelMapper.clearProviderDefaults(tenantId, current.getId());
            } catch (ConcurrencyFailureException ex) {
                throw exception(MODEL_WRITE_CONFLICT);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Long tenantId = authorize(MODEL_PROVIDER_DELETE);
        requireRow(providerMapper.lockProvider(tenantId, id));
        if (modelMapper.hasProviderReference(tenantId, id)) throw exception(RESOURCE_IN_USE);
        if (providerMapper.delete(tenantQuery(tenantId).eq("id", id)) != 1) throw exception(RESOURCE_NOT_AVAILABLE);
    }

    @Override
    public AiModelProviderRespVO get(Long id) {
        return response(requireRow(providerMapper.selectOne(tenantQuery(authorize(MODEL_PROVIDER_QUERY)).eq("id", id))));
    }

    @Override
    public PageResult<AiModelProviderRespVO> page(AiModelProviderPageReqVO req) {
        PageResult<AiModelProviderDO> page = providerMapper.selectPage(req, tenantQuery(authorize(MODEL_PROVIDER_QUERY))
                .like(req.getName() != null && !req.getName().isBlank(), "name", req.getName())
                .eq(req.getStatus() != null, "status", req.getStatus()).orderByDesc("id"));
        return new PageResult<>(page.getList().stream().map(this::response).toList(), page.getTotal());
    }

    @Override
    public List<AiModelProviderSimpleRespVO> simpleList() {
        AiAccessContext ctx = accessPolicy.context();
        accessPolicy.requireAnyFunction(ctx, MODEL_PROVIDER_QUERY, MODEL_QUERY, MODEL_CREATE, MODEL_UPDATE);
        return providerMapper.selectList(tenantQuery(ctx.getTenantId()).select("id", "name", "platform")
                .eq("status", 0).eq("platform", PLATFORM).orderByAsc("name", "id")).stream()
                .map(row -> new AiModelProviderSimpleRespVO(row.getId(), row.getName(), row.getPlatform())).toList();
    }

    private AiModelProviderRespVO response(AiModelProviderDO row) {
        // The schema and write contract require a key; administrative queries never read it.
        return new AiModelProviderRespVO(row.getId(), row.getName(), row.getPlatform(), row.getUrl(), row.getRemark(),
                row.getStatus(), true, MASK, validateHeaders(row.getHeaders()), row.getRevision(), row.getCreateTime());
    }
}
