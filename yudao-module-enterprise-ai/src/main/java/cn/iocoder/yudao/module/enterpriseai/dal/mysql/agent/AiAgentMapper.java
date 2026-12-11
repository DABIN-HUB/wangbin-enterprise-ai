package cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiAgentMapper")
public interface AiAgentMapper extends BaseMapperX<AiAgentDO> {
    default AiAgentDO lockAgent(Long tenantId, Long id) {
        return selectOne(new QueryWrapper<AiAgentDO>().eq("tenant_id", tenantId).eq("id", id).last("FOR UPDATE"));
    }

    // T24 session/request acceptance must share lockAgent and persist the accepted revision.
    // Disabled, deleted or superseded revisions must never resume generation.

    /** Caller holds the model lock; all undeleted agents count, irrespective of publication status. */
    default boolean hasModelReference(Long tenantId, Long modelId) {
        return selectOne(new QueryWrapper<AiAgentDO>().select("id").eq("tenant_id", tenantId)
                .eq("model_id", modelId).last("LIMIT 1 FOR UPDATE")) != null;
    }
}
