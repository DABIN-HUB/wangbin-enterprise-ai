package cn.iocoder.yudao.module.system.service.starcore;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.tenant.TenantService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;

/** 只识别本次请求的有效 System 登录身份，不授予企业成员或资源权限。 */
@Service
@RequiredArgsConstructor
public class DirectoryIdentity {
    private final AdminUserService users;
    private final TenantService tenants;

    public record Actor(long userId, long tenantId) {}

    public Actor current() {
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || login.getId() == null || login.getTenantId() == null
                || !UserTypeEnum.ADMIN.getValue().equals(login.getUserType()) || TenantContextHolder.isIgnore()
                || !login.getTenantId().equals(TenantContextHolder.getTenantId())
                || (login.getVisitTenantId() != null && !login.getTenantId().equals(login.getVisitTenantId()))
                || (login.getExpiresTime() != null && !login.getExpiresTime().isAfter(LocalDateTime.now()))) {
            throw new ServiceException(FORBIDDEN);
        }
        tenants.validTenant(login.getTenantId());
        AdminUserDO user = users.getUser(login.getId());
        if (user == null || !CommonStatusEnum.isEnable(user.getStatus()) || !login.getTenantId().equals(user.getTenantId())) {
            throw new ServiceException(FORBIDDEN);
        }
        return new Actor(user.getId(), login.getTenantId());
    }
}
