package cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentKnowledgeDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;
import java.util.List;

@Mapper
@Component("enterpriseAiAgentKnowledgeMapper")
public interface AiAgentKnowledgeMapper extends BaseMapperX<AiAgentKnowledgeDO> {
    /** T18 writers must lock config -> knowledge -> agent and advance agent revision in the same transaction. */
    default List<AiAgentKnowledgeDO> activeBindings(Long tenant, Long agent, boolean lock) {
        return selectList(new QueryWrapper<AiAgentKnowledgeDO>().eq("tenant_id", tenant)
                .eq("agent_id", agent).eq("status", 0).orderByAsc("knowledge_id", "id")
                .last(lock ? "FOR UPDATE" : ""));
    }

    default List<AiAgentKnowledgeDO> bindings(Long tenant, Long agent, boolean lock) {
        return selectList(new QueryWrapper<AiAgentKnowledgeDO>().eq("tenant_id", tenant)
                .eq("agent_id", agent).orderByAsc("knowledge_id", "id").last(lock ? "FOR UPDATE" : ""));
    }

    /** Do not join assistants: disabled/missing assistants still retain blocking enabled bindings.
     * Future T18 writers must lock config -> library and require enabled + READY before binding.
     */
    default boolean hasActiveBinding(Long tenant, Long knowledge, boolean lock) {
        return selectOne(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiAgentKnowledgeDO>()
                .select("id").eq("tenant_id", tenant).eq("knowledge_id", knowledge).eq("status", 0)
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1")) != null;
    }
    default void closeBindings(Long tenant, Long knowledge) {
        update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<AiAgentKnowledgeDO>()
                .eq("tenant_id", tenant).eq("knowledge_id", knowledge).set("status", 1));
    }
}
