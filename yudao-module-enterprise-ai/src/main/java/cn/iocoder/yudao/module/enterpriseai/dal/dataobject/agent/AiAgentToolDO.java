package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;


@TableName(value = "eai_agent_tool")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiAgentToolDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long agentId;
    private Long toolId;
    private Integer status;
}
