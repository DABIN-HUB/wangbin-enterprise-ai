package cn.iocoder.yudao.module.enterpriseai.service.permission;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.biz.system.permission.dto.DeptDataPermissionRespDTO;
import cn.iocoder.yudao.framework.datapermission.core.util.DataPermissionUtils;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.service.TenantFrameworkService;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission.*;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.*;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.permission.RoleApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

@Service("enterpriseAiAccessPolicyService")
public class AiAccessPolicyServiceImpl implements AiAccessPolicyService {
    static final int ENABLED = CommonStatusEnum.ENABLE.getStatus();
    @Value("${yudao.tenant.enable:true}")
    private boolean tenantEnabled;
    @Resource private ObjectProvider<TenantFrameworkService> tenantService;
    @Resource private ObjectProvider<TenantProperties> tenantProperties;
    @Resource private AdminUserApi userApi;
    @Resource private DeptApi deptApi;
    @Resource private RoleApi roleApi;
    @Resource private PermissionApi permissionApi;
    @Resource private PermissionService permissionService;
    @Resource private AiAgentMapper agentMapper;
    @Resource private AiKnowledgeMapper knowledgeMapper;
    @Resource private AiToolMapper toolMapper;
    @Resource private cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolRegistry toolRegistry;
    @Resource private AiAgentAclMapper agentAclMapper;
    @Resource private AiKnowledgeAclMapper knowledgeAclMapper;
    @Resource private AiToolAclMapper toolAclMapper;
    @Resource private AiAgentKnowledgeMapper agentKnowledgeMapper;
    @Resource private AiAgentToolMapper agentToolMapper;
    @Resource private AiKnowledgeDocumentMapper documentMapper;
    @Resource private AiRagflowConfigMapper configMapper;

    private Long tenantId() {
        if (!tenantEnabled) return 0L;
        Long tenant = TenantContextHolder.getTenantId();
        if (tenant == null || tenant <= 0 || TenantContextHolder.isIgnore()) throw exception(RESOURCE_ACCESS_DENIED);
        // The existing system APIs rely on the tenant interceptor. Reject configurations which exempt identity tables.
        TenantProperties properties = tenantProperties.getIfAvailable();
        if (properties == null || (properties.getIgnoreTables() != null && properties.getIgnoreTables().stream().anyMatch(name ->
                Set.of("system_users", "system_dept", "system_role").contains(name.toLowerCase(Locale.ROOT))))) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
        TenantFrameworkService service = tenantService.getIfAvailable();
        if (service == null) throw exception(RESOURCE_ACCESS_DENIED);
        service.validTenant(tenant);
        return tenant;
    }

    @Override
    public AiAccessContext context() { return context(SecurityFrameworkUtils.getLoginUserId()); }

    @Override
    public AiAccessContext context(Long userId) {
        Long tenant = tenantId();
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (userId == null || userId <= 0 || (login != null && (!Objects.equals(login.getId(), userId)
                || !Objects.equals(login.getUserType(), UserTypeEnum.ADMIN.getValue())
                || (tenantEnabled && !Objects.equals(login.getTenantId(), tenant))))) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
        // Only the exact user / department chain reads bypass department filtering; tenant isolation stays enabled.
        AdminUserRespDTO user;
        try {
            user = DataPermissionUtils.executeIgnore(() -> userApi.validateUser(userId));
        } catch (ServiceException ex) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
        if (user == null || !enabled(user.getStatus())) throw exception(RESOURCE_ACCESS_DENIED);
        Set<Long> roles = permissionService.getEnableUserRoleListByUserIdFromCache(userId).stream()
                .filter(role -> !tenantEnabled || Objects.equals(role.getTenantId(), tenant))
                .map(RoleDO::getId).collect(Collectors.toSet());
        if (!roles.isEmpty()) {
            roles = roleApi.getRoleList(roles).stream().filter(role -> enabled(role.getStatus()))
                    .map(role -> role.getId()).collect(Collectors.toSet());
        }
        Long deptId = user.getDeptId();
        Set<Long> ancestors = new HashSet<>();
        if (deptId != null) {
            DeptRespDTO dept = DataPermissionUtils.executeIgnore(() -> deptApi.getDept(user.getDeptId()));
            if (dept == null || !enabled(dept.getStatus())) {
                deptId = null;
            } else {
                List<DeptRespDTO> parents = DataPermissionUtils.executeIgnore(() -> deptApi.getParentDeptList(user.getDeptId()));
                for (DeptRespDTO parent : parents) {
                    if (!enabled(parent.getStatus())) break;
                    ancestors.add(parent.getId());
                }
            }
        }
        DeptDataPermissionRespDTO scope = permissionApi.getDeptDataPermission(userId);
        if (scope == null || scope.getDeptIds() == null) throw exception(RESOURCE_ACCESS_DENIED);
        return new AiAccessContext(tenant, userId, deptId, roles, ancestors, scope);
    }

    AiAccessContext fresh(AiAccessContext ctx) {
        if (ctx == null || !Objects.equals(ctx.getTenantId(), tenantId())) throw exception(RESOURCE_ACCESS_DENIED);
        return context(ctx.getUserId());
    }

    static boolean enabled(Integer status) { return Objects.equals(ENABLED, status); }
    static boolean validId(Long id) { return id != null && id > 0; }
    static <T> QueryWrapper<T> tenantQuery(AiAccessContext ctx) {
        return new QueryWrapper<T>().eq("tenant_id", ctx.getTenantId());
    }

    @Override
    public void requireFunction(AiAccessContext ctx, String permission) {
        if (!hasFunction(fresh(ctx), permission)) throw exception(RESOURCE_ACCESS_DENIED);
    }
    @Override
    public void requireAnyFunction(AiAccessContext ctx, String... permissions) {
        AiAccessContext current = fresh(ctx);
        if (permissions == null || permissions.length == 0 || !permissionApi.hasAnyPermissions(current.getUserId(), permissions)) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
    }

    boolean hasFunction(AiAccessContext ctx, String permission) {
        return permission != null && !permission.isBlank() && permissionApi.hasAnyPermissions(ctx.getUserId(), permission);
    }

    @Override
    public void requireManagementScope(AiAccessContext ctx, Long ownerDeptId, Long ownerUserId) {
        if (!managementScope(fresh(ctx), ownerDeptId, ownerUserId)) throw exception(RESOURCE_ACCESS_DENIED);
    }
    private boolean managementScope(AiAccessContext ctx, Long dept, Long user) {
        DeptDataPermissionRespDTO scope = ctx.getDataPermission();
        return Boolean.TRUE.equals(scope.getAll()) || (dept != null && scope.getDeptIds().contains(dept))
                || (Boolean.TRUE.equals(scope.getSelf()) && Objects.equals(ctx.getUserId(), user));
    }

    /** Explicit SQL predicates for tenant, action, resource, active time and matching enabled subjects. */
    private <T extends AiAclDO> QueryWrapper<T> aclQuery(AiAccessContext ctx, String column, Long resourceId, String action) {
        return this.<T>matchingAclQuery(ctx, column, resourceId).eq("action", action);
    }

    private <T extends AiAclDO> QueryWrapper<T> matchingAclQuery(AiAccessContext ctx, String column, Long resourceId) {
        QueryWrapper<T> q = AiAccessPolicyServiceImpl.<T>tenantQuery(ctx)
                .eq("status", ENABLED).eq(resourceId != null, column, resourceId)
                .and(w -> w.isNull("expire_time").or().gt("expire_time", LocalDateTime.now()));
        return q.and(w -> {
            w.nested(x -> x.eq("subject_type", "TENANT").eq("subject_id", 0L).eq("include_children", false))
                    .or(x -> x.eq("subject_type", "USER").eq("subject_id", ctx.getUserId()).eq("include_children", false));
            if (!ctx.getEnabledRoleIds().isEmpty()) w.or(x -> x.eq("subject_type", "ROLE")
                    .in("subject_id", ctx.getEnabledRoleIds()).eq("include_children", false));
            if (ctx.getDeptId() != null) w.or(x -> x.eq("subject_type", "DEPT").eq("subject_id", ctx.getDeptId()));
            if (!ctx.getAncestorDeptIds().isEmpty()) w.or(x -> x.eq("subject_type", "DEPT")
                    .in("subject_id", ctx.getAncestorDeptIds()).eq("include_children", true));
        });
    }

    private <T extends AiAclDO> Set<Long> aclIds(AiAccessContext ctx, BaseMapperX<T> mapper, String col,
                                                 String action, Function<T, Long> id) {
        return mapper.selectList(this.<T>aclQuery(ctx, col, null, action).select(col))
                .stream().map(id).filter(AiAccessPolicyServiceImpl::validId).collect(Collectors.toSet());
    }
    private <T extends AiAclDO> boolean matches(AiAccessContext ctx, BaseMapperX<T> mapper,
                                                String col, Long resourceId, String action) {
        return validId(resourceId) && mapper.selectCount(this.<T>aclQuery(ctx, col, resourceId, action)) > 0;
    }
    private boolean agentAllowed(AiAccessContext ctx, AiAgentDO row, AiAgentActionEnum action) {
        if (row == null || action == null || !Objects.equals(row.getTenantId(), ctx.getTenantId())) return false;
        // USE is the published-resource ACL gate; directory and execution callers also check actual configuration.
        // Delegation deliberately uses raw active ACLs, including on disabled assistants.
        if (action == AiAgentActionEnum.USE ? !enabled(row.getStatus()) : !managementScope(ctx, row.getOwnerDeptId(), row.getUserId())) return false;
        return matches(ctx, agentAclMapper, "agent_id", row.getId(), action.name());
    }
    private boolean knowledgeManagement(AiKnowledgeActionEnum action) {
        return action == AiKnowledgeActionEnum.MANAGE || action == AiKnowledgeActionEnum.GRANT
                || action == AiKnowledgeActionEnum.DOC_MANAGE || action == AiKnowledgeActionEnum.BIND;
    }
    private boolean knowledgeAllowed(AiAccessContext ctx, AiKnowledgeDO row, AiKnowledgeActionEnum action) {
        if (row == null || action == null || !Objects.equals(row.getTenantId(), ctx.getTenantId())) return false;
        if (knowledgeManagement(action) ? !managementScope(ctx, row.getOwnerDeptId(), row.getUserId())
                : !enabled(row.getStatus()) || !"READY".equals(row.getSyncStatus())) return false;
        return matches(ctx, knowledgeAclMapper, "knowledge_id", row.getId(), action.name());
    }
    AiAgentDO agent(AiAccessContext ctx, Long id) {
        return validId(id) ? agentMapper.selectOne(AiAccessPolicyServiceImpl.<AiAgentDO>tenantQuery(ctx).eq("id", id)) : null;
    }
    AiKnowledgeDO knowledge(AiAccessContext ctx, Long id) {
        return validId(id) ? knowledgeMapper.selectOne(AiAccessPolicyServiceImpl.<AiKnowledgeDO>tenantQuery(ctx).eq("id", id)) : null;
    }
    AiToolDO tool(AiAccessContext ctx, Long id) {
        return validId(id) && !toolRegistry.codes().isEmpty() ? toolMapper.selectOne(AiAccessPolicyServiceImpl.<AiToolDO>tenantQuery(ctx)
                .eq("id", id).in("name", toolRegistry.codes())) : null;
    }
    @Override
    public boolean canAgent(AiAccessContext ctx, Long id, AiAgentActionEnum action) {
        ctx = fresh(ctx);
        return agentAllowed(ctx, agent(ctx, id), action);
    }
    @Override
    public boolean canKnowledge(AiAccessContext ctx, Long id, AiKnowledgeActionEnum action) {
        ctx = fresh(ctx);
        return knowledgeAllowed(ctx, knowledge(ctx, id), action);
    }
    @Override
    public AiAgentDO requireAgent(AiAccessContext ctx, Long id, AiAgentActionEnum action) {
        ctx = fresh(ctx); AiAgentDO row = agent(ctx, id);
        if (!agentAllowed(ctx, row, action)) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }
    @Override
    public AiKnowledgeDO requireKnowledge(AiAccessContext ctx, Long id, AiKnowledgeActionEnum action) {
        ctx = fresh(ctx); AiKnowledgeDO row = knowledge(ctx, id);
        if (!knowledgeAllowed(ctx, row, action)) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }
    private <T> QueryWrapper<T> scopeQuery(AiAccessContext ctx, Set<Long> ids, boolean management) {
        QueryWrapper<T> q = AiAccessPolicyServiceImpl.<T>tenantQuery(ctx).in("id", ids);
        if (!management) return q.eq("status", ENABLED);
        DeptDataPermissionRespDTO scope = ctx.getDataPermission();
        if (Boolean.TRUE.equals(scope.getAll())) return q;
        return q.and(w -> {
            w.apply("1 = 0");
            if (!scope.getDeptIds().isEmpty()) w.or().in("owner_dept_id", scope.getDeptIds());
            if (Boolean.TRUE.equals(scope.getSelf())) w.or().eq("user_id", ctx.getUserId());
        });
    }
    @Override
    public Set<Long> listAgentIds(AiAccessContext ctx, AiAgentActionEnum action) {
        ctx = fresh(ctx);
        if (action == null) throw exception(RESOURCE_ACCESS_DENIED);
        Set<Long> ids = aclIds(ctx, agentAclMapper, "agent_id", action.name(), AiAgentAclDO::getAgentId);
        if (ids.isEmpty()) return Set.of();
        return agentMapper.selectList(this.<AiAgentDO>scopeQuery(ctx, ids, action != AiAgentActionEnum.USE).select("id"))
                .stream().map(AiAgentDO::getId).collect(Collectors.toUnmodifiableSet());
    }
    @Override
    public Set<Long> listKnowledgeIds(AiAccessContext ctx, AiKnowledgeActionEnum action) {
        ctx = fresh(ctx);
        if (action == null) throw exception(RESOURCE_ACCESS_DENIED);
        Set<Long> ids = aclIds(ctx, knowledgeAclMapper, "knowledge_id", action.name(), AiKnowledgeAclDO::getKnowledgeId);
        if (ids.isEmpty()) return Set.of();
        boolean management = knowledgeManagement(action);
        return knowledgeMapper.selectList(this.<AiKnowledgeDO>scopeQuery(ctx, ids, management)
                        .eq(!management, "sync_status", "READY").select("id"))
                .stream().map(AiKnowledgeDO::getId).collect(Collectors.toUnmodifiableSet());
    }
    private boolean toolAllowed(AiAccessContext ctx, AiToolDO row) {
        var definition = row == null ? null : toolRegistry.find(row.getName());
        return definition != null && Objects.equals(row.getTenantId(), ctx.getTenantId()) && enabled(row.getStatus())
                && row.getRevision() != null && row.getRevision() >= 0
                && definition.validTimeout(row.getTimeoutMs() == null ? definition.defaultTimeoutMs() : row.getTimeoutMs())
                && hasFunction(ctx, TOOL_USE) && hasFunction(ctx, definition.requiredPermission())
                && matches(ctx, toolAclMapper, "tool_id", row.getId(), AiToolActionEnum.USE.name());
    }
    @Override
    public boolean canTool(AiAccessContext ctx, Long id) {
        ctx = fresh(ctx);
        return toolAllowed(ctx, tool(ctx, id));
    }
    @Override
    public AiToolDO requireTool(AiAccessContext ctx, Long id) {
        ctx = fresh(ctx); AiToolDO row = tool(ctx, id);
        if (!toolAllowed(ctx, row)) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }
    @Override
    public Set<Long> listToolIds(AiAccessContext ctx) {
        ctx = fresh(ctx);
        if (!hasFunction(ctx, TOOL_USE) || toolRegistry.codes().isEmpty()) return Set.of();
        Set<Long> ids = aclIds(ctx, toolAclMapper, "tool_id", AiToolActionEnum.USE.name(), AiToolAclDO::getToolId);
        if (ids.isEmpty()) return Set.of();
        Set<Long> result = new HashSet<>();
        for (AiToolDO row : toolMapper.selectList(AiAccessPolicyServiceImpl.<AiToolDO>tenantQuery(ctx).in("id", ids)
                .in("name", toolRegistry.codes()).eq("status", ENABLED))) {
            if (toolAllowed(ctx, row)) result.add(row.getId());
        }
        return Set.copyOf(result);
    }
    @Override
    public AiToolDO requireBoundTool(AiAccessContext ctx, Long agentId, Long toolId) {
        ctx = fresh(ctx);
        requireFunction(ctx, AGENT_USE);
        AiAgentDO agent = requireAgent(ctx, agentId, AiAgentActionEnum.USE);
        AiToolDO tool = requireTool(ctx, toolId);
        if (!Boolean.TRUE.equals(agent.getToolEnabled()) || agentToolMapper.selectCount(AiAccessPolicyServiceImpl.<AiAgentToolDO>tenantQuery(ctx)
                .eq("agent_id", agentId).eq("tool_id", toolId).eq("status", ENABLED)) == 0) throw exception(RESOURCE_ACCESS_DENIED);
        return tool;
    }
    @Override
    public Set<String> agentCapabilities(AiAccessContext ctx, Long id) {
        ctx = fresh(ctx); AiAgentDO row = agent(ctx, id); Set<String> actions = new HashSet<>();
        for (AiAgentActionEnum action : AiAgentActionEnum.values()) if (agentAllowed(ctx, row, action)) actions.add(action.name());
        return Set.copyOf(actions);
    }
    @Override
    public Set<String> knowledgeCapabilities(AiAccessContext ctx, Long id) {
        ctx = fresh(ctx); AiKnowledgeDO row = knowledge(ctx, id); Set<String> actions = new HashSet<>();
        for (AiKnowledgeActionEnum action : AiKnowledgeActionEnum.values()) if (knowledgeAllowed(ctx, row, action)) actions.add(action.name());
        return Set.copyOf(actions);
    }
    @Override
    public Set<String> toolCapabilities(AiAccessContext ctx, Long id) {
        ctx = fresh(ctx); return toolAllowed(ctx, tool(ctx, id)) ? Set.of("USE") : Set.of();
    }

    /** Delegation is not execution: an actor must possess an active grant for the action even on disabled resources. */
    void requireDelegableAgentAction(AiAccessContext ctx, Long id, AiAgentActionEnum action) {
        ctx = fresh(ctx);
        AiAgentDO row = agent(ctx, id);
        if (!agentAllowed(ctx, row, AiAgentActionEnum.GRANT)
                || !matches(ctx, agentAclMapper, "agent_id", id, action.name())) throw exception(RESOURCE_ACCESS_DENIED);
    }
    void requireDelegableKnowledgeAction(AiAccessContext ctx, Long id, AiKnowledgeActionEnum action) {
        ctx = fresh(ctx);
        AiKnowledgeDO row = knowledge(ctx, id);
        if (!knowledgeAllowed(ctx, row, AiKnowledgeActionEnum.GRANT)
                || !matches(ctx, knowledgeAclMapper, "knowledge_id", id, action.name())) throw exception(RESOURCE_ACCESS_DENIED);
    }

    /** Read projection for the grant service after its function gate, using the same GRANT/scope and active ACL
     * predicates as requireDelegable*. Do not filter execution actions by resource status when delegating. */
    Set<String> delegableActions(AiAccessContext ctx, AiResourceTypeEnum type, Long id) {
        return switch (type) {
            case AGENT -> agentAllowed(ctx, agent(ctx, id), AiAgentActionEnum.GRANT)
                    ? delegableActions(ctx, agentAclMapper, "agent_id", id, AiAgentActionEnum.values()) : Set.of();
            case KNOWLEDGE -> knowledgeAllowed(ctx, knowledge(ctx, id), AiKnowledgeActionEnum.GRANT)
                    ? delegableActions(ctx, knowledgeAclMapper, "knowledge_id", id, AiKnowledgeActionEnum.values()) : Set.of();
            case TOOL -> hasFunction(ctx, TOOL_GRANT) && tool(ctx, id) != null ? Set.of("USE") : Set.of();
        };
    }

    private <T extends AiAclDO> Set<String> delegableActions(AiAccessContext ctx, BaseMapperX<T> mapper,
                                                           String column, Long id, Enum<?>[] actions) {
        Set<String> matched = mapper.selectList(this.<T>matchingAclQuery(ctx, column, id).select("action"))
                .stream().map(AiAclDO::getAction).collect(Collectors.toSet());
        if (!matched.contains("GRANT")) return Set.of();
        Set<String> result = new LinkedHashSet<>();
        for (Enum<?> action : actions) if (matched.contains(action.name())) result.add(action.name());
        return result;
    }

    void validateSubject(AiSubjectTypeEnum type, Long id, boolean includeChildren) {
        if (type == null || id == null || (type != AiSubjectTypeEnum.DEPT && includeChildren)) throw exception(RESOURCE_ACCESS_DENIED);
        if (type == AiSubjectTypeEnum.TENANT) {
            if (id != 0L) throw exception(RESOURCE_ACCESS_DENIED);
            return;
        }
        if (!validId(id)) throw exception(RESOURCE_ACCESS_DENIED);
        try {
            switch (type) {
                case USER -> DataPermissionUtils.executeIgnore(() -> userApi.validateUser(id));
                case DEPT -> DataPermissionUtils.executeIgnore(() -> deptApi.validateDeptList(Set.of(id)));
                case ROLE -> roleApi.validRoleList(Set.of(id));
                default -> throw exception(RESOURCE_ACCESS_DENIED);
            }
        } catch (ServiceException ex) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
    }

    @Resource private cn.iocoder.yudao.module.enterpriseai.service.agent.AiAgentKnowledgeEligibility retrievalEligibility;

    @Override
    public RetrievalScope resolveRetrievalScope(AiAccessContext ctx, Long agentId, List<Long> selectedIds) {
        if (!validId(agentId)) throw exception(RETRIEVAL_SCOPE_INVALID);
        return resolveRetrieval(ctx, agentId, selectedIds, null);
    }

    @Override
    public RetrievalScope resolveManagementRetrievalScope(AiAccessContext ctx, Long knowledgeId) {
        if (knowledgeId != null && !validId(knowledgeId)) throw exception(RETRIEVAL_SCOPE_INVALID);
        return resolveRetrieval(ctx, null, knowledgeId == null ? null : List.of(knowledgeId), null);
    }

    @Override
    public void recheckRetrievalScope(AiAccessContext ctx, RetrievalScope accepted) {
        if (accepted == null || ctx == null || !Objects.equals(ctx.getTenantId(), accepted.tenantId())
                || !Objects.equals(ctx.getUserId(), accepted.userId())) throw exception(RESOURCE_ACCESS_DENIED);
        RetrievalScope current = resolveRetrieval(ctx, accepted.agentId(), new ArrayList<>(accepted.knowledges().keySet()), accepted);
        if (!accepted.equals(current)) throw exception(RETRIEVAL_SCOPE_INVALID);
    }

    private RetrievalScope resolveRetrieval(AiAccessContext initial, Long agentId, List<Long> selectedIds, RetrievalScope accepted) {
        // Do not reuse a login-user data permission cache across IO. Retrieval requires an actual current authenticated actor.
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || initial == null || !Objects.equals(login.getId(), initial.getUserId())
                || SecurityFrameworkUtils.getAuthentication() == null || !SecurityFrameworkUtils.getAuthentication().isAuthenticated()
                || SecurityFrameworkUtils.skipPermissionCheck()
                || login.getExpiresTime() != null && !LocalDateTime.now().isBefore(login.getExpiresTime())) throw exception(RESOURCE_ACCESS_DENIED);
        login.setContext(null);
        AiAccessContext ctx = fresh(initial);
        if (selectedIds != null && (accepted == null && selectedIds.size() > 100
                || selectedIds.stream().anyMatch(id -> !validId(id)) || new HashSet<>(selectedIds).size() != selectedIds.size()))
            throw exception(RETRIEVAL_SCOPE_INVALID);
        AiAgentDO agent = null;
        if (agentId != null) {
            requireFunction(ctx, AGENT_USE);
            agent = requireAgent(ctx, agentId, AiAgentActionEnum.USE);
            if (!Boolean.TRUE.equals(agent.getKnowledgeEnabled()) || agent.getRevision() == null) throw exception(RETRIEVAL_SCOPE_INVALID);
        }
        requireFunction(ctx, KNOWLEDGE_RETRIEVE);
        Map<Long, RetrievalScope.KnowledgeScope> scopes = new LinkedHashMap<>();
        if (selectedIds != null && selectedIds.isEmpty()) return new RetrievalScope(ctx.getTenantId(), ctx.getUserId(), agentId,
                agent == null ? null : agent.getRevision(), scopes);
        AiRagflowConfigDO config = configMapper.summary(ctx.getTenantId());
        if (agent == null) {
            Collection<Long> ids = selectedIds != null ? selectedIds : new TreeSet<>(listKnowledgeIds(ctx, AiKnowledgeActionEnum.RETRIEVE));
            for (Long id : ids) addRetrievalLibrary(ctx, config, id, null, null, scopes);
        } else {
            for (AiAgentKnowledgeDO binding : agentKnowledgeMapper.selectList(AiAccessPolicyServiceImpl.<AiAgentKnowledgeDO>tenantQuery(ctx)
                    .eq("agent_id", agentId).eq("status", ENABLED).orderByAsc("sort", "id"))) {
                if (selectedIds == null || selectedIds.contains(binding.getKnowledgeId()))
                    addRetrievalLibrary(ctx, config, binding.getKnowledgeId(), agent, binding, scopes);
            }
        }
        if (selectedIds != null && !scopes.keySet().containsAll(selectedIds)) throw exception(RETRIEVAL_SCOPE_INVALID);
        if (accepted != null) {
            if (!new ArrayList<>(accepted.knowledges().keySet()).equals(new ArrayList<>(scopes.keySet()))) throw exception(RETRIEVAL_SCOPE_INVALID);
            // Exact bounded IDs; do not compare newly acquired access or newly parsed documents.
            scopes.replaceAll((id, scope) -> {
                var prior = accepted.knowledges().get(id);
                var docs = loadRetrievalDocuments(ctx, id, scope, 0, Math.max(1, prior.documents().size()), prior.documents().keySet());
                return scope.withDocuments(docs, prior.moreDocuments());
            });
        } else if (agentId == null && selectedIds == null) {
            // Directory only: one-row existence probe per eligible library.
            scopes.replaceAll((id, scope) -> scope.withDocuments(loadRetrievalDocuments(ctx, id, scope, 0, 1, null), false));
        } else {
            // Round-robin at most eight 512-document groups, with one additional row to detect incomplete coverage.
            Deque<Long> queue = new ArrayDeque<>(scopes.keySet());
            int groups = 0;
            while (!queue.isEmpty() && groups < 8) {
                Long id = queue.removeFirst(); var scope = scopes.get(id);
                long after = scope.documents().keySet().stream().mapToLong(Long::longValue).max().orElse(0L);
                var page = loadRetrievalDocuments(ctx, id, scope, after, 513, null);
                Map<Long, RetrievalScope.DocumentScope> docs = new LinkedHashMap<>(scope.documents());
                boolean more = page.size() > 512;
                int n = 0;
                for (var entry : page.entrySet()) { if (n++ == 512) break; docs.put(entry.getKey(), entry.getValue()); }
                if (!page.isEmpty()) groups++;
                scopes.put(id, scope.withDocuments(docs, more));
                if (more) queue.addLast(id);
            }
            for (Long id : queue) {
                var scope = scopes.get(id);
                if (scope.documents().isEmpty()) scopes.put(id, scope.withDocuments(Map.of(), !loadRetrievalDocuments(ctx,id,scope,0,1,null).isEmpty()));
            }
        }
        return new RetrievalScope(ctx.getTenantId(), ctx.getUserId(), agentId, agent == null ? null : agent.getRevision(), scopes);
    }

    private void addRetrievalLibrary(AiAccessContext ctx, AiRagflowConfigDO config, Long id, AiAgentDO agent,
            AiAgentKnowledgeDO binding, Map<Long, RetrievalScope.KnowledgeScope> out) {
        AiKnowledgeDO kb = knowledge(ctx, id);
        if (!knowledgeAllowed(ctx, kb, AiKnowledgeActionEnum.RETRIEVE) || kb.getRevision() == null
                || !retrievalEligibility.eligible(config, kb, agent == null ? null : agent.getRagflowRetrievalConfig(),
                    binding == null ? null : binding.getRetrievalConfig())) return;
        var effective = RagflowRetrievalConfig.merge(kb.getRagflowRetrievalConfig(), agent == null ? null : agent.getRagflowRetrievalConfig(),
                binding == null ? null : binding.getRetrievalConfig());
        out.put(id, new RetrievalScope.KnowledgeScope(config.getId(), config.getRevision(), kb.getRevision(),
                binding == null ? null : binding.getId(), kb.getName(), kb.getRagflowDatasetId(), kb.getRagflowEmbeddingModel(), effective, Map.of(), false));
    }

    private Map<Long, RetrievalScope.DocumentScope> loadRetrievalDocuments(AiAccessContext ctx, Long id,
            RetrievalScope.KnowledgeScope scope, long after, int limit, Collection<Long> acceptedIds) {
        Map<Long, RetrievalScope.DocumentScope> docs = new LinkedHashMap<>();
        for (AiKnowledgeDocumentDO doc : documentMapper.retrievalDocuments(ctx.getTenantId(), id, scope.configId(),
                scope.remoteDatasetId(), after, limit, acceptedIds)) {
            docs.put(doc.getId(), new RetrievalScope.DocumentScope(doc.getRagflowDocumentId(), doc.getVersion(), doc.getRevision(), doc.getName()));
        }
        return docs;
    }
}
