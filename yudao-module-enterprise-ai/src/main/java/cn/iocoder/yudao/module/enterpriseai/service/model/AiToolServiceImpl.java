package cn.iocoder.yudao.module.enterpriseai.service.model;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.tool.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolRegistry;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import java.time.LocalDateTime;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

@Service("enterpriseAiToolService")
@Validated
public class AiToolServiceImpl {
    @Resource private AiToolMapper mapper;
    @Resource private AiToolRegistry registry;
    @Resource private AiAccessPolicyService policy;

    private AiAccessContext authorize(String permission) {
        AiAccessContext actor = policy.context();
        policy.requireFunction(actor, permission);
        return actor;
    }
    private boolean has(AiAccessContext actor, String permission) {
        try { policy.requireFunction(actor, permission); return true; }
        catch (ServiceException ex) { return false; }
    }
    private QueryWrapper<AiToolDO> query(AiAccessContext actor) {
        return new QueryWrapper<AiToolDO>().eq("tenant_id", actor.getTenantId()).in("name", registry.codes());
    }
    /** Called only after tool:query. Empty code registry never becomes an unrestricted SQL query. */
    public List<AiToolDO> registeredRows(AiAccessContext actor) {
        policy.requireFunction(actor, TOOL_QUERY);
        return registry.codes().isEmpty() ? List.of() : mapper.selectList(query(actor).orderByAsc("name", "id"));
    }
    public PageResult<AiToolRespVO> page(@NotNull @Valid AiToolPageReqVO req) {
        AiAccessContext actor = authorize(TOOL_QUERY);
        if (registry.codes().isEmpty()) return PageResult.empty();
        PageResult<AiToolDO> page = mapper.selectPage(req, query(actor)
                .like(req.getName() != null && !req.getName().isBlank(), "name", req.getName())
                .eq(req.getStatus() != null, "status", req.getStatus()).orderByAsc("name", "id"));
        boolean update = has(actor, TOOL_UPDATE), grant = has(actor, TOOL_GRANT);
        return new PageResult<>(page.getList().stream().map(row -> response(row, update, grant)).toList(), page.getTotal());
    }
    public AiToolRespVO get(@NotNull @Positive Long id) {
        AiAccessContext actor = authorize(TOOL_QUERY);
        if (registry.codes().isEmpty()) throw exception(RESOURCE_NOT_AVAILABLE);
        AiToolDO row = mapper.selectOne(query(actor).eq("id", id));
        if (row == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return response(row, has(actor, TOOL_UPDATE), has(actor, TOOL_GRANT));
    }
    public List<AiToolSimpleRespVO> simpleList() {
        return registeredRows(authorize(TOOL_QUERY)).stream().map(row -> new AiToolSimpleRespVO(row.getId(),
                row.getName(), row.getName(), row.getDescription(), row.getStatus())).toList();
    }
    private AiToolRespVO response(AiToolDO row, boolean update, boolean grant) {
        AiToolRegistry.Definition def = registry.find(row.getName());
        if (def == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return new AiToolRespVO(row.getId(), def.code(), def.code(), def.description(), row.getDescription(), row.getStatus(),
                def.requiredPermission(), row.getTimeoutMs() == null ? def.defaultTimeoutMs() : row.getTimeoutMs(),
                def.maxTimeoutMs(), row.getRevision(), update && writable(row.getRevision()), grant, row.getCreateTime(), row.getUpdateTime());
    }
    private static boolean writable(Long revision) { return revision != null && revision >= 0 && revision < Long.MAX_VALUE; }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void sync() {
        AiAccessContext actor = authorize(TOOL_UPDATE);
        for (AiToolRegistry.Definition def : registry.definitions()) {
            if (mapper.selectCount(new QueryWrapper<AiToolDO>().eq("tenant_id", actor.getTenantId()).eq("name", def.code())) > 0) continue;
            AiToolDO row = new AiToolDO();
            row.setTenantId(actor.getTenantId()); row.setName(def.code()); row.setDescription(def.description());
            row.setStatus(1); row.setRequiredPermission(def.requiredPermission()); row.setTimeoutMs(def.defaultTimeoutMs()); row.setRevision(0L);
            try { mapper.insert(row); }
            catch (DuplicateKeyException ex) {
                // Concurrent registration of the same stable code is idempotent. Never replace a historical row.
                if (mapper.selectCount(new QueryWrapper<AiToolDO>().eq("tenant_id", actor.getTenantId()).eq("name", def.code())) == 0)
                    throw exception(RESOURCE_NOT_AVAILABLE);
            }
        }
    }
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(@NotNull @Valid AiToolUpdateReqVO req) {
        try { updateLocked(req); }
        catch (org.springframework.dao.ConcurrencyFailureException ex) { throw exception(TOOL_REVISION_CONFLICT); }
    }
    private void updateLocked(AiToolUpdateReqVO req) {
        AiAccessContext actor = authorize(TOOL_UPDATE);
        AiToolDO row = mapper.lockTool(actor.getTenantId(), req.id());
        policy.requireFunction(actor, TOOL_UPDATE);
        AiToolRegistry.Definition def = row == null ? null : registry.find(row.getName());
        if (def == null) throw exception(RESOURCE_NOT_AVAILABLE);
        if (!writable(row.getRevision()) || !Objects.equals(row.getRevision(), req.revision())) throw exception(TOOL_REVISION_CONFLICT);
        int timeout = req.timeoutMs() == null ? def.defaultTimeoutMs() : req.timeoutMs();
        if (!def.validTimeout(timeout)) throw exception(TOOL_CONFIG_INVALID);
        if (Objects.equals(row.getDescription(), req.description()) && Objects.equals(row.getStatus(), req.status())
                && Objects.equals(row.getTimeoutMs(), timeout)) return;
        if (mapper.update(null, new UpdateWrapper<AiToolDO>().eq("tenant_id", actor.getTenantId()).eq("id", row.getId())
                .eq("revision", req.revision()).set("description", req.description()).set("status", req.status())
                .set("timeout_ms", timeout).set("revision", req.revision() + 1)
                .set("updater", actor.getUserId().toString()).set("update_time", LocalDateTime.now())) != 1) throw exception(TOOL_REVISION_CONFLICT);
    }
}
