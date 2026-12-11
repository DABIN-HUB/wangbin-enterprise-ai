package cn.iocoder.yudao.module.enterpriseai.service.agent;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.enterpriseai.service.model.AiToolServiceImpl;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolRegistry;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.MANAGE;

@Service("enterpriseAiAgentToolService")
@Validated
public class AiAgentToolServiceImpl implements AiAgentToolService {
    @Resource private AiAccessPolicyService policy;
    @Resource private AiAgentMapper agents;
    @Resource private AiAgentToolMapper relations;
    @Resource private AiToolMapper tools;
    @Resource private AiToolServiceImpl toolService;
    @Resource private AiToolRegistry registry;
    private static boolean active(Integer status) { return Objects.equals(status, 0); }
    private static boolean writable(Long revision) { return revision != null && revision >= 0 && revision < Long.MAX_VALUE; }
    private AiAccessContext authorize(String permission) {
        AiAccessContext ctx = policy.context();
        policy.requireFunction(ctx, permission);
        policy.requireFunction(ctx, TOOL_QUERY);
        return ctx;
    }
    private boolean bindable(AiToolDO row) {
        var def = row == null ? null : registry.find(row.getName());
        return def != null && active(row.getStatus()) && writable(row.getRevision())
                && def.validTimeout(row.getTimeoutMs() == null ? def.defaultTimeoutMs() : row.getTimeoutMs());
    }
    @Override
    @Transactional(readOnly = true)
    public AiAgentToolListRespVO list(Long agentId) {
        AiAccessContext actor = authorize(AGENT_QUERY);
        AiAgentDO agent = policy.requireAgent(actor, agentId, MANAGE);
        List<AiToolDO> rows = toolService.registeredRows(actor);
        Map<Long, AiToolDO> visible = rows.stream().collect(Collectors.toMap(AiToolDO::getId, row -> row));
        List<AiAgentToolListRespVO.Binding> bindings = new ArrayList<>();
        for (AiAgentToolDO binding : relations.bindings(actor.getTenantId(), agentId, false)) {
            AiToolDO tool = visible.get(binding.getToolId());
            if (tool == null) continue; // Removed code not exposed; omission allows only closure, never reactivation.
            bindings.add(new AiAgentToolListRespVO.Binding(tool.getId(), tool.getName(), tool.getName(), tool.getDescription(),
                    binding.getStatus(), tool.getStatus(), bindable(tool)));
        }
        boolean canSave = writable(agent.getRevision());
        try { policy.requireFunction(actor, AGENT_UPDATE); } catch (ServiceException ex) { canSave = false; }
        return new AiAgentToolListRespVO(agentId, agent.getRevision(), canSave, canSave ? null : "无权修改或助手版本不可修改",
                bindings, rows.stream().map(tool -> new AiAgentToolListRespVO.Option(tool.getId(), tool.getName(), tool.getName(),
                        tool.getDescription(), tool.getStatus(), bindable(tool))).toList());
    }
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void save(AiAgentToolSaveReqVO req) {
        try { saveLocked(req); }
        catch (org.springframework.dao.DuplicateKeyException | org.springframework.dao.ConcurrencyFailureException ex) {
            throw exception(AGENT_REVISION_CONFLICT);
        }
    }
    private void saveLocked(AiAgentToolSaveReqVO req) {
        AiAccessContext initial = authorize(AGENT_UPDATE);
        AiAgentDO hint = policy.requireAgent(initial, req.agentId(), MANAGE);
        checkRevision(hint, req.revision());
        Long tenant = initial.getTenantId();
        Set<Long> desired = new TreeSet<>(req.toolIds());
        if (desired.size() != req.toolIds().size()) throw exception(TOOL_CONFIG_INVALID);
        List<AiAgentToolDO> before = relations.bindings(tenant, req.agentId(), false);
        Set<Long> lockIds = new TreeSet<>(desired);
        before.forEach(row -> lockIds.add(row.getToolId()));
        // Stable Tool -> Agent lock order. Missing/removed records can be closed but not selected.
        Map<Long, AiToolDO> locked = new HashMap<>();
        for (Long id : lockIds) {
            AiToolDO row = tools.lockTool(tenant, id);
            if (row != null) locked.put(id, row);
        }
        AiAgentDO agent = agents.lockAgent(tenant, req.agentId());
        AiAccessContext actor = authorize(AGENT_UPDATE);
        if (!Objects.equals(actor.getTenantId(), tenant) || !Objects.equals(actor.getUserId(), initial.getUserId()) || agent == null)
            throw exception(RESOURCE_ACCESS_DENIED);
        policy.requireAgent(actor, agent.getId(), MANAGE);
        checkRevision(agent, req.revision());
        List<AiAgentToolDO> current = relations.bindings(tenant, agent.getId(), true);
        if (!before.equals(current)) throw exception(AGENT_REVISION_CONFLICT);
        Map<Long, AiAgentToolDO> existing = current.stream().collect(Collectors.toMap(AiAgentToolDO::getToolId, row -> row));
        for (Long id : desired) {
            AiToolDO tool = locked.get(id);
            AiAgentToolDO relation = existing.get(id);
            if (tool == null || registry.find(tool.getName()) == null || (!bindable(tool) && (relation == null || !active(relation.getStatus()))))
                throw exception(RESOURCE_NOT_AVAILABLE);
        }
        boolean changed = false;
        LocalDateTime now = LocalDateTime.now();
        String user = actor.getUserId().toString();
        for (AiAgentToolDO row : current) {
            int status = desired.contains(row.getToolId()) ? 0 : 1;
            if (Objects.equals(row.getStatus(), status)) continue;
            if (relations.update(null, new UpdateWrapper<AiAgentToolDO>().eq("tenant_id", tenant).eq("agent_id", agent.getId())
                    .eq("tool_id", row.getToolId()).eq("id", row.getId()).set("status", status)
                    .set("updater", user).set("update_time", now)) != 1) throw exception(AGENT_REVISION_CONFLICT);
            changed = true;
        }
        for (Long id : desired) {
            if (existing.containsKey(id)) continue;
            AiAgentToolDO row = new AiAgentToolDO();
            row.setTenantId(tenant); row.setAgentId(agent.getId()); row.setToolId(id); row.setStatus(0);
            row.setCreator(user); row.setUpdater(user);
            if (relations.insert(row) != 1) throw exception(AGENT_REVISION_CONFLICT);
            changed = true;
        }
        if (changed && agents.update(null, new UpdateWrapper<AiAgentDO>().eq("tenant_id", tenant).eq("id", agent.getId())
                .eq("revision", req.revision()).set("revision", req.revision() + 1).set("updater", user).set("update_time", now)) != 1)
            throw exception(AGENT_REVISION_CONFLICT);
    }
    private static void checkRevision(AiAgentDO row, Long revision) {
        if (!writable(revision) || !Objects.equals(row.getRevision(), revision)) throw exception(AGENT_REVISION_CONFLICT);
    }
}
