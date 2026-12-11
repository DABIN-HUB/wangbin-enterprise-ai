package cn.iocoder.yudao.module.enterpriseai.service.permission;

import cn.iocoder.yudao.framework.common.biz.system.permission.dto.DeptDataPermissionRespDTO;
import java.util.Set;

/** 服务端身份快照，不作为请求 DTO。每次授权判断重新读取有效身份。 */
public final class AiAccessContext {
    private final Long tenantId;
    private final Long userId;
    private final Long deptId;
    private final Set<Long> enabledRoleIds;
    private final Set<Long> ancestorDeptIds;
    private final boolean all;
    private final boolean self;
    private final Set<Long> scopeDeptIds;

    AiAccessContext(Long tenantId, Long userId, Long deptId, Set<Long> enabledRoleIds,
                    Set<Long> ancestorDeptIds, DeptDataPermissionRespDTO scope) {
        this.tenantId = tenantId;
        this.userId = userId;
        this.deptId = deptId;
        this.enabledRoleIds = Set.copyOf(enabledRoleIds);
        this.ancestorDeptIds = Set.copyOf(ancestorDeptIds);
        this.all = Boolean.TRUE.equals(scope.getAll());
        this.self = Boolean.TRUE.equals(scope.getSelf());
        this.scopeDeptIds = Set.copyOf(scope.getDeptIds());
    }
    public Long getTenantId() { return tenantId; }
    public Long getUserId() { return userId; }
    public Long getDeptId() { return deptId; }
    public Set<Long> getEnabledRoleIds() { return enabledRoleIds; }
    public Set<Long> getAncestorDeptIds() { return ancestorDeptIds; }
    public DeptDataPermissionRespDTO getDataPermission() {
        DeptDataPermissionRespDTO result = new DeptDataPermissionRespDTO();
        result.setAll(all);
        result.setSelf(self);
        result.setDeptIds(scopeDeptIds);
        return result;
    }
}
