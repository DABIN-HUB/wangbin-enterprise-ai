package cn.iocoder.yudao.module.system.dal.dataobject.starcore;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("starcore_org_node")
public class OrgNodeDO extends TenantBaseDO {
    @TableId(type = IdType.INPUT)
    private String id;
    private String kind;
    private String name;
    private String groupId;
    private Boolean enabled;
    private Integer revision;
}
