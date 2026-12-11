package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/** 共同 ACL 字段；各资源的外键由独立 DO 映射。 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class AiAclDO extends TenantBaseDO {
    @TableId
    private Long id;
    private String subjectType;
    private Long subjectId;
    private Boolean includeChildren;
    private String action;
    private LocalDateTime expireTime;
    private Integer status;
    private Long grantorId;
}
