package cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiKnowledgeMapper")
public interface AiKnowledgeMapper extends BaseMapperX<AiKnowledgeDO> {
    /** Internal projection for the minimal document directory, after ACL filtering. */
    default List<AiKnowledgeDO> documentAccessCandidates(Long tenant, Set<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return selectList(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", tenant).in("id", ids)
                .select("id", "name", "status", "sync_status", "ragflow_config_id", "ragflow_dataset_id")
                .orderByDesc("id"));
    }
}
