package cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission.AiKnowledgeAclDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiKnowledgeAclMapper")
public interface AiKnowledgeAclMapper extends BaseMapperX<AiKnowledgeAclDO> {
    default void closeGrants(Long tenant, Long knowledge) {
        update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<AiKnowledgeAclDO>()
                .eq("tenant_id", tenant).eq("knowledge_id", knowledge).set("status", 1));
    }
}
