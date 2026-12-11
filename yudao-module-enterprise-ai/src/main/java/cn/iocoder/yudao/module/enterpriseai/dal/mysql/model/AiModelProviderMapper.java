package cn.iocoder.yudao.module.enterpriseai.dal.mysql.model;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelProviderDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiModelProviderMapper")
public interface AiModelProviderMapper extends BaseMapperX<AiModelProviderDO> {
    /** T06 must acquire the same row lock before creating a model reference. */
    default AiModelProviderDO lockProvider(Long tenantId, Long id) {
        return selectOne(new QueryWrapper<AiModelProviderDO>().eq("tenant_id", tenantId).eq("id", id).last("FOR UPDATE"));
    }

    default AiModelProviderDO selectRuntimeProvider(Long tenantId, Long id) {
        return selectOne(new QueryWrapper<AiModelProviderDO>().select("id", "tenant_id", "platform", "url",
                "status", "headers", "revision", "api_key").eq("tenant_id", tenantId).eq("id", id));
    }
}
