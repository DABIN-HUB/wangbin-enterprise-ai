package cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentToolDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiAgentToolMapper")
public interface AiAgentToolMapper extends BaseMapperX<AiAgentToolDO> {
    default java.util.List<AiAgentToolDO> bindings(Long tenantId, Long agentId, boolean lock) {
        return selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiAgentToolDO>()
                .eq("tenant_id", tenantId).eq("agent_id", agentId).orderByAsc("tool_id", "id").last(lock, "FOR UPDATE"));
    }
}
