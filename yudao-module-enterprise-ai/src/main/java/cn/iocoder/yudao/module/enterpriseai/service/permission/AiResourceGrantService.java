package cn.iocoder.yudao.module.enterpriseai.service.permission;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.AiAgentMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.AiKnowledgeMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.AiKnowledgeTaskMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission.*;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.*;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.permission.RoleApi;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.RESOURCE_ACCESS_DENIED;
import static cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessPolicyServiceImpl.*;

/** Internal batch grant API. T04 controllers must derive ctx from the logged-in actor. */
@Service("enterpriseAiResourceGrantService")
public class AiResourceGrantService {
    private static final int DISABLED = 1;
    @Resource private AiAccessPolicyServiceImpl policy;
    @Resource private AiAgentMapper agentMapper;
    @Resource private AiKnowledgeMapper knowledgeMapper;
    @Resource private AiKnowledgeTaskMapper knowledgeTaskMapper;
    @Resource private AiToolMapper toolMapper;
    @Resource private cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolRegistry toolRegistry;
    @Resource private AiAgentAclMapper agentAclMapper;
    @Resource private AiKnowledgeAclMapper knowledgeAclMapper;
    @Resource private AiToolAclMapper toolAclMapper;
    @Resource private DeptApi deptApi;
    @Resource private RoleApi roleApi;
    @Resource private AdminUserService userService;

    public record GrantItem(AiSubjectTypeEnum subjectType, Long subjectId, Boolean includeChildren,
                            String action, LocalDateTime expireTime) { }
    public record GrantRecord(Long id, String subjectType, Long subjectId, Boolean includeChildren,
                              String action, LocalDateTime expireTime, Integer status, Long grantorId) { }
    public record GrantFilter(AiSubjectTypeEnum subjectType, Long subjectId, String action, Integer status) { }
    public record GrantDetail(GrantRecord grant, String subjectName, boolean expired, boolean canModify) { }
    public record GrantableResource(Long id, String name, Integer status, Long ownerDeptId,
                                    String ownerDeptName, Set<String> grantableActions, boolean canSave) { }
    private record ResourceSummary(Long id, String name, Integer status, Long ownerDeptId) { }
    private record GrantKey(AiSubjectTypeEnum type, Long id, String action) { }
    private record AclTable<T extends AiAclDO>(BaseMapperX<T> mapper, String resourceColumn, Supplier<T> factory) { }

    public PageResult<GrantRecord> page(AiAccessContext ctx, AiResourceTypeEnum type, Long resourceId, PageParam page) {
        ctx = policy.fresh(ctx);
        checkGrantAuthority(ctx, type, resourceId);
        return pageRows(ctx, table(type, resourceId), resourceId, page, new GrantFilter(null, null, null, null));
    }

    /** T04 HTTP read projection. Names are resolved only for subjects on this authorized page. */
    public PageResult<GrantDetail> pageDetails(AiAccessContext ctx, AiResourceTypeEnum type, Long resourceId,
                                               PageParam page, GrantFilter filter) {
        ctx = policy.fresh(ctx);
        requireDeliveredType(type);
        checkGrantAuthority(ctx, type, resourceId);
        validateFilter(type, filter);
        PageResult<GrantRecord> rows = pageRows(ctx, table(type, resourceId), resourceId, page, filter);
        Set<String> actions = requireDelegableActions(ctx, type, resourceId);
        Map<Long, String> users = userNames(subjectIds(rows.getList(), AiSubjectTypeEnum.USER));
        Map<Long, String> depts = deptNames(subjectIds(rows.getList(), AiSubjectTypeEnum.DEPT));
        Map<Long, String> roles = roleNames(subjectIds(rows.getList(), AiSubjectTypeEnum.ROLE));
        LocalDateTime now = LocalDateTime.now();
        return new PageResult<>(rows.getList().stream().map(row -> {
            String subjectName = switch (row.subjectType()) {
                case "TENANT" -> Objects.equals(row.subjectId(), 0L) ? "企业全员" : null;
                case "USER" -> users.get(row.subjectId());
                case "DEPT" -> depts.get(row.subjectId());
                case "ROLE" -> roles.get(row.subjectId());
                default -> null;
            };
            if (subjectName == null || subjectName.isBlank()) subjectName = String.valueOf(row.subjectId());
            return new GrantDetail(row, subjectName, row.expireTime() != null && !row.expireTime().isAfter(now),
                    actions.contains(row.action()));
        }).toList(), rows.getTotal());
    }

    /** Resource candidates are filtered by T03 GRANT + management scope BEFORE database pagination/count. */
    public PageResult<GrantableResource> resourcePage(AiAccessContext ctx, AiResourceTypeEnum type, PageParam page,
                                                       String name, Integer status, Long resourceId) {
        ctx = policy.fresh(ctx);
        requireDeliveredType(type);
        validateStatus(status);
        if (resourceId != null && !validId(resourceId)) throw exception(RESOURCE_ACCESS_DENIED);
        Set<Long> ids;
        PageResult<ResourceSummary> rows;
        if (type == AiResourceTypeEnum.AGENT) {
            policy.requireFunction(ctx, AGENT_GRANT);
            ids = policy.listAgentIds(ctx, AiAgentActionEnum.GRANT);
            if (ids.isEmpty()) return PageResult.empty();
            rows = resourceRows(ctx, agentMapper, ids, page, name, status, resourceId,
                    row -> new ResourceSummary(row.getId(), row.getName(), row.getStatus(), row.getOwnerDeptId()));
        } else if (type == AiResourceTypeEnum.TOOL) {
            policy.requireFunction(ctx, TOOL_GRANT);
            if (toolRegistry.codes().isEmpty()) return PageResult.empty();
            PageResult<AiToolDO> tools = toolMapper.selectPage(page, AiAccessPolicyServiceImpl.<AiToolDO>tenantQuery(ctx)
                    .in("name", toolRegistry.codes()).eq(resourceId != null, "id", resourceId)
                    .eq(status != null, "status", status).like(name != null && !name.isBlank(), "name", name)
                    .select("id", "name", "status").orderByDesc("id"));
            rows = new PageResult<>(tools.getList().stream().map(row -> new ResourceSummary(row.getId(),
                    row.getName(), row.getStatus(), null)).toList(), tools.getTotal());
        } else {
            policy.requireFunction(ctx, KNOWLEDGE_GRANT);
            ids = policy.listKnowledgeIds(ctx, AiKnowledgeActionEnum.GRANT);
            if (ids.isEmpty()) return PageResult.empty();
            rows = resourceRows(ctx, knowledgeMapper, ids, page, name, status, resourceId,
                    row -> new ResourceSummary(row.getId(), row.getName(), row.getStatus(), row.getOwnerDeptId()));
        }
        Map<Long, String> depts = deptNames(rows.getList().stream().map(ResourceSummary::ownerDeptId)
                .filter(AiAccessPolicyServiceImpl::validId).collect(Collectors.toSet()));
        List<GrantableResource> result = new ArrayList<>();
        for (ResourceSummary row : rows.getList()) {
            Set<String> actions = requireDelegableActions(ctx, type, row.id());
            String deptName = depts.get(row.ownerDeptId());
            if ((deptName == null || deptName.isBlank()) && validId(row.ownerDeptId())) deptName = String.valueOf(row.ownerDeptId());
            boolean canSave = type != AiResourceTypeEnum.KNOWLEDGE
                    || !knowledgeTaskMapper.hasDeleteIntent(ctx.getTenantId(), row.id(), false);
            result.add(new GrantableResource(row.id(), row.name(), row.status(), row.ownerDeptId(), deptName, actions, canSave));
        }
        return new PageResult<>(result, rows.getTotal());
    }

    private <T> PageResult<ResourceSummary> resourceRows(AiAccessContext ctx, BaseMapperX<T> mapper, Set<Long> ids,
                                                         PageParam page, String name, Integer status, Long resourceId,
                                                         Function<T, ResourceSummary> projection) {
        if (resourceId != null && !ids.contains(resourceId)) return PageResult.empty();
        PageResult<T> rows = mapper.selectPage(page, AiAccessPolicyServiceImpl.<T>tenantQuery(ctx)
                .in("id", ids).eq(resourceId != null, "id", resourceId).eq(status != null, "status", status)
                .like(name != null && !name.isBlank(), "name", name).select("id", "name", "status", "owner_dept_id")
                .orderByDesc("id"));
        return new PageResult<>(rows.getList().stream().map(projection).toList(), rows.getTotal());
    }

    private void requireDeliveredType(AiResourceTypeEnum type) {
        if (type == null) throw exception(RESOURCE_ACCESS_DENIED);
    }

    private Set<String> requireDelegableActions(AiAccessContext ctx, AiResourceTypeEnum type, Long id) {
        Set<String> actions = policy.delegableActions(ctx, type, id);
        if (!actions.contains(type == AiResourceTypeEnum.TOOL ? "USE" : "GRANT")) throw exception(RESOURCE_ACCESS_DENIED);
        return actions;
    }

    private void validateStatus(Integer status) {
        if (status != null && status != ENABLED && status != DISABLED) throw exception(RESOURCE_ACCESS_DENIED);
    }

    private void validateFilter(AiResourceTypeEnum type, GrantFilter filter) {
        if (filter == null) throw exception(RESOURCE_ACCESS_DENIED);
        validateStatus(filter.status());
        Long id = filter.subjectId();
        if (id != null && (id < 0 || (filter.subjectType() == AiSubjectTypeEnum.TENANT && id != 0L)
                || (filter.subjectType() != null && filter.subjectType() != AiSubjectTypeEnum.TENANT && id == 0L))) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
        if (filter.action() != null) {
            try {
                if (type == AiResourceTypeEnum.AGENT) AiAgentActionEnum.valueOf(filter.action());
                else if (type == AiResourceTypeEnum.TOOL) AiToolActionEnum.valueOf(filter.action());
                else AiKnowledgeActionEnum.valueOf(filter.action());
            } catch (IllegalArgumentException ex) {
                throw exception(RESOURCE_ACCESS_DENIED);
            }
        }
    }

    private Set<Long> subjectIds(List<GrantRecord> rows, AiSubjectTypeEnum type) {
        return rows.stream().filter(row -> type.name().equals(row.subjectType())).map(GrantRecord::subjectId)
                .filter(AiAccessPolicyServiceImpl::validId).collect(Collectors.toSet());
    }

    // AdminUserApi#getUserList explicitly ignores data permissions; use the existing scoped system service instead.
    private Map<Long, String> userNames(Set<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        if (!ids.isEmpty()) userService.getUserList(ids).forEach(row -> names.put(row.getId(), row.getNickname()));
        return names;
    }

    private Map<Long, String> deptNames(Set<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        if (!ids.isEmpty()) deptApi.getDeptList(ids).forEach(row -> names.put(row.getId(), row.getName()));
        return names;
    }

    private Map<Long, String> roleNames(Set<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        if (!ids.isEmpty()) roleApi.getRoleList(ids).forEach(row -> names.put(row.getId(), row.getName()));
        return names;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void save(AiAccessContext ctx, AiResourceTypeEnum type, Long resourceId, List<GrantItem> grants) {
        ctx = policy.fresh(ctx);
        if (grants == null || grants.isEmpty()) throw exception(RESOURCE_ACCESS_DENIED);
        checkGrantAuthority(ctx, type, resourceId);
        lockResource(ctx, type, resourceId);
        // Revalidate after the resource lock, including the whole submitted set.
        ctx = policy.fresh(ctx);
        validateSave(ctx, type, resourceId, grants);
        saveRows(ctx, table(type, resourceId), resourceId, grants);
    }

    /** Non-writing preflight for coordinated multi-resource grants under all target resource locks.
     * The caller must still invoke save for each target within the same transaction. */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void validateSave(AiAccessContext ctx, AiResourceTypeEnum type, Long resourceId, List<GrantItem> grants) {
        ctx = policy.fresh(ctx);
        if (grants == null || grants.isEmpty()) throw exception(RESOURCE_ACCESS_DENIED);
        checkGrantAuthority(ctx, type, resourceId);
        requireGrantWritable(ctx, type, resourceId);
        Set<GrantKey> keys = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        for (GrantItem item : grants) {
            if (item == null || item.includeChildren() == null || (item.expireTime() != null && !item.expireTime().isAfter(now)))
                throw exception(RESOURCE_ACCESS_DENIED);
            checkAction(ctx, type, resourceId, item.action());
            policy.validateSubject(item.subjectType(), item.subjectId(), item.includeChildren());
            if (!keys.add(new GrantKey(item.subjectType(), item.subjectId(), item.action()))) throw exception(RESOURCE_ACCESS_DENIED);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void revoke(AiAccessContext ctx, AiResourceTypeEnum type, Long resourceId, Collection<Long> grantIds) {
        ctx = policy.fresh(ctx);
        if (grantIds == null || grantIds.isEmpty() || grantIds.stream().anyMatch(id -> !validId(id))) throw exception(RESOURCE_ACCESS_DENIED);
        checkGrantAuthority(ctx, type, resourceId);
        lockResource(ctx, type, resourceId);
        ctx = policy.fresh(ctx);
        checkGrantAuthority(ctx, type, resourceId);
        revokeRows(ctx, type, table(type, resourceId), resourceId, Set.copyOf(grantIds));
    }

    /** Only a resource creation service may call this immediately after inserting the new row, in the same transaction. */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void initializeAgentOwner(AiAccessContext ctx, Long agentId) {
        ctx = policy.fresh(ctx);
        policy.requireFunction(ctx, AGENT_CREATE);
        AiAgentDO row = policy.agent(ctx, agentId);
        if (row == null || !Objects.equals(row.getUserId(), ctx.getUserId()) || !Objects.equals(row.getCreator(), String.valueOf(ctx.getUserId())))
            throw exception(RESOURCE_ACCESS_DENIED);
        lockResource(ctx, AiResourceTypeEnum.AGENT, agentId);
        initialize(ctx, table(AiResourceTypeEnum.AGENT, agentId), agentId, AiAgentActionEnum.values());
    }

    /** No re-initialization on ownership transfer or editing. */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void initializeKnowledgeOwner(AiAccessContext ctx, Long knowledgeId) {
        ctx = policy.fresh(ctx);
        policy.requireFunction(ctx, KNOWLEDGE_CREATE);
        AiKnowledgeDO row = policy.knowledge(ctx, knowledgeId);
        if (row == null || !Objects.equals(row.getUserId(), ctx.getUserId()) || !Objects.equals(row.getCreator(), String.valueOf(ctx.getUserId())))
            throw exception(RESOURCE_ACCESS_DENIED);
        lockResource(ctx, AiResourceTypeEnum.KNOWLEDGE, knowledgeId);
        requireGrantWritable(ctx, AiResourceTypeEnum.KNOWLEDGE, knowledgeId);
        initialize(ctx, table(AiResourceTypeEnum.KNOWLEDGE, knowledgeId), knowledgeId, AiKnowledgeActionEnum.values());
    }

    private <T extends AiAclDO> void initialize(AiAccessContext ctx, AclTable<T> table, Long id, Enum<?>[] actions) {
        if (table.mapper().selectCount(resourceQuery(ctx, table, id)) != 0) throw exception(RESOURCE_ACCESS_DENIED);
        List<GrantItem> items = Arrays.stream(actions).map(action ->
                new GrantItem(AiSubjectTypeEnum.USER, ctx.getUserId(), false, action.name(), null)).toList();
        saveRows(ctx, table, id, items);
    }

    private void checkGrantAuthority(AiAccessContext ctx, AiResourceTypeEnum type, Long id) {
        if (type == null || !validId(id)) throw exception(RESOURCE_ACCESS_DENIED);
        switch (type) {
            case AGENT -> { policy.requireFunction(ctx, AGENT_GRANT); policy.requireAgent(ctx, id, AiAgentActionEnum.GRANT); }
            case KNOWLEDGE -> { policy.requireFunction(ctx, KNOWLEDGE_GRANT); policy.requireKnowledge(ctx, id, AiKnowledgeActionEnum.GRANT); }
            case TOOL -> { policy.requireFunction(ctx, TOOL_GRANT); if (policy.tool(ctx, id) == null) throw exception(RESOURCE_ACCESS_DENIED); }
        }
    }

    private void checkAction(AiAccessContext ctx, AiResourceTypeEnum type, Long id, String action) {
        if (action == null) throw exception(RESOURCE_ACCESS_DENIED);
        try {
            switch (type) {
                case AGENT -> policy.requireDelegableAgentAction(ctx, id, AiAgentActionEnum.valueOf(action));
                case KNOWLEDGE -> policy.requireDelegableKnowledgeAction(ctx, id, AiKnowledgeActionEnum.valueOf(action));
                case TOOL -> AiToolActionEnum.valueOf(action); // T03-Q1: only USE, no GRANT action or ownership scope
            }
        } catch (IllegalArgumentException ex) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
    }

    // All mutation paths lock the actual same-tenant resource by primary key before modifying its ACL.
    // The scoped unique index remains the final duplicate guard; never delete ACL rows.
    private void lockResource(AiAccessContext ctx, AiResourceTypeEnum type, Long id) {
        Object row = switch (type) {
            case AGENT -> agentMapper.lockAgent(ctx.getTenantId(), id);
            case KNOWLEDGE -> knowledgeMapper.selectOne(AiAccessPolicyServiceImpl.<AiKnowledgeDO>tenantQuery(ctx).eq("id", id).last("FOR UPDATE"));
            case TOOL -> toolMapper.lockTool(ctx.getTenantId(), id);
        };
        if (row == null) throw exception(RESOURCE_ACCESS_DENIED);
    }

    /** The knowledge row lock serializes grant saves with T11 deletion acceptance/ACL closure.
     * Read the persisted intent under that lock; even failed or unknown deletes cannot accept new grants.
     * Revocation deliberately does not use this write gate. */
    private void requireGrantWritable(AiAccessContext ctx, AiResourceTypeEnum type, Long id) {
        if (type == AiResourceTypeEnum.KNOWLEDGE && knowledgeTaskMapper.hasDeleteIntent(ctx.getTenantId(), id, true)) {
            throw exception(RESOURCE_ACCESS_DENIED);
        }
    }

    private AclTable<? extends AiAclDO> table(AiResourceTypeEnum type, Long id) {
        return switch (type) {
            case AGENT -> new AclTable<>(agentAclMapper, "agent_id", () -> { AiAgentAclDO row = new AiAgentAclDO(); row.setAgentId(id); return row; });
            case KNOWLEDGE -> new AclTable<>(knowledgeAclMapper, "knowledge_id", () -> { AiKnowledgeAclDO row = new AiKnowledgeAclDO(); row.setKnowledgeId(id); return row; });
            case TOOL -> new AclTable<>(toolAclMapper, "tool_id", () -> { AiToolAclDO row = new AiToolAclDO(); row.setToolId(id); return row; });
        };
    }
    private <T extends AiAclDO> QueryWrapper<T> resourceQuery(AiAccessContext ctx, AclTable<T> table, Long id) {
        return AiAccessPolicyServiceImpl.<T>tenantQuery(ctx).eq(table.resourceColumn(), id);
    }
    private <T extends AiAclDO> PageResult<GrantRecord> pageRows(AiAccessContext ctx, AclTable<T> table, Long id,
                                                                PageParam page, GrantFilter filter) {
        PageResult<T> result = table.mapper().selectPage(page, resourceQuery(ctx, table, id)
                .eq(filter.subjectType() != null, "subject_type", filter.subjectType() == null ? null : filter.subjectType().name())
                .eq(filter.subjectId() != null, "subject_id", filter.subjectId())
                .eq(filter.action() != null, "action", filter.action()).eq(filter.status() != null, "status", filter.status())
                .orderByDesc("id"));
        return new PageResult<>(result.getList().stream().map(row -> new GrantRecord(row.getId(), row.getSubjectType(), row.getSubjectId(),
                row.getIncludeChildren(), row.getAction(), row.getExpireTime(), row.getStatus(), row.getGrantorId())).toList(), result.getTotal());
    }
    private <T extends AiAclDO> UpdateWrapper<T> updateQuery(AiAccessContext ctx, AclTable<T> table, Long id, Long aclId) {
        return new UpdateWrapper<T>().eq("tenant_id", ctx.getTenantId()).eq(table.resourceColumn(), id).eq("id", aclId);
    }
    private <T extends AiAclDO> void saveRows(AiAccessContext ctx, AclTable<T> table, Long id, List<GrantItem> grants) {
        for (GrantItem item : grants) {
            T existing = table.mapper().selectOne(resourceQuery(ctx, table, id).eq("subject_type", item.subjectType().name())
                    .eq("subject_id", item.subjectId()).eq("action", item.action()).last("FOR UPDATE"));
            if (existing == null) {
                T row = table.factory().get();
                row.setTenantId(ctx.getTenantId()); row.setSubjectType(item.subjectType().name()); row.setSubjectId(item.subjectId());
                row.setAction(item.action()); row.setIncludeChildren(item.includeChildren()); row.setExpireTime(item.expireTime());
                row.setStatus(ENABLED); row.setGrantorId(ctx.getUserId());
                table.mapper().insert(row);
            } else {
                // Explicit set() preserves expiry clearing to NULL even with NOT_NULL entity update strategy.
                table.mapper().update(null, updateQuery(ctx, table, id, existing.getId()).set("include_children", item.includeChildren())
                        .set("expire_time", item.expireTime()).set("status", ENABLED).set("grantor_id", ctx.getUserId())
                        .set("updater", String.valueOf(ctx.getUserId())).set("update_time", LocalDateTime.now()));
            }
        }
    }
    private <T extends AiAclDO> void revokeRows(AiAccessContext ctx, AiResourceTypeEnum type, AclTable<T> table, Long id, Set<Long> ids) {
        List<T> rows = table.mapper().selectList(resourceQuery(ctx, table, id).in("id", ids).last("FOR UPDATE"));
        if (rows.size() != ids.size()) throw exception(RESOURCE_ACCESS_DENIED);
        for (T row : rows) checkAction(ctx, type, id, row.getAction());
        for (T row : rows) table.mapper().update(null, updateQuery(ctx, table, id, row.getId()).set("status", DISABLED)
                .set("updater", String.valueOf(ctx.getUserId())).set("update_time", LocalDateTime.now()));
    }
}
