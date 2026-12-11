package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("eai_tool")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiToolDO extends TenantBaseDO {
    @TableId
    private Long id;
    private String name;
    private String description;
    private Integer status;
    private String requiredPermission;
    private Integer timeoutMs;
    private Long revision;
    // Legacy config_json is intentionally not mapped or read by the tool infrastructure.
}
