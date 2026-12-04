package cn.iocoder.yudao.module.system.dal.dataobject.starcore;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("starcore_org_steward")
public class OrgStewardDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String nodeId;
    private Long userId;
}
