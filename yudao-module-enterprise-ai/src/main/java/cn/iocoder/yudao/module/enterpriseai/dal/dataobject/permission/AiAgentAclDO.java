package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("eai_agent_acl")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiAgentAclDO extends AiAclDO {
    private Long agentId;
}
