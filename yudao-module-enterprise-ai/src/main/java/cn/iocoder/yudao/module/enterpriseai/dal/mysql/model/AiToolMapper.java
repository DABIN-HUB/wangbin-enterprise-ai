package cn.iocoder.yudao.module.enterpriseai.dal.mysql.model;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiToolMapper")
public interface AiToolMapper extends BaseMapperX<AiToolDO> {
    default AiToolDO lockTool(Long tenantId, Long id) {
        return selectOne(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiToolDO>()
                .eq("tenant_id", tenantId).eq("id", id).last("FOR UPDATE"));
    }
}
