package cn.iocoder.yudao.module.enterpriseai.dal.mysql.model;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiModelMapper")
public interface AiModelMapper extends BaseMapperX<AiModelDO> {
    /** Caller holds the provider row lock. A current read avoids a stale repeatable-read snapshot. */
    default boolean hasProviderReference(Long tenantId, Long providerId) {
        return selectOne(new QueryWrapper<AiModelDO>().select("id")
                .eq("tenant_id", tenantId).eq("provider_id", providerId).last("LIMIT 1 FOR UPDATE")) != null;
    }

    default AiModelDO lockModel(Long tenantId, Long id) {
        return selectOne(new QueryWrapper<AiModelDO>().eq("tenant_id", tenantId).eq("id", id).last("FOR UPDATE"));
    }

    /** Do not update a partially populated DO: optional model parameters must remain unchanged. */
    default void clearOtherDefaults(Long tenantId, Long targetId) {
        update(null, new UpdateWrapper<AiModelDO>().eq("tenant_id", tenantId).eq("is_default", true)
                .ne("id", targetId).set("is_default", false));
    }

    default void clearProviderDefaults(Long tenantId, Long providerId) {
        update(null, new UpdateWrapper<AiModelDO>().eq("tenant_id", tenantId).eq("provider_id", providerId)
                .eq("is_default", true).set("is_default", false));
    }
}
