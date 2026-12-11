package cn.iocoder.yudao.module.enterpriseai.dal.mysql.session;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiSessionMapper")
public interface AiSessionMapper extends BaseMapperX<AiSessionDO> {
    default QueryWrapper<AiSessionDO> owned(Long tenantId, Long userId) {
        return new QueryWrapper<AiSessionDO>().eq("tenant_id", tenantId).eq("user_id", userId);
    }
    default AiSessionDO findOwned(Long tenantId, Long userId, Long id, boolean lock) {
        return selectOne(owned(tenantId, userId).eq("id", id).last(lock ? "FOR UPDATE" : ""));
    }
    default UpdateWrapper<AiSessionDO> exact(AiSessionDO row) {
        return new UpdateWrapper<AiSessionDO>().eq("tenant_id", row.getTenantId()).eq("user_id", row.getUserId())
                .eq("agent_id", row.getAgentId()).eq("id", row.getId()).eq("revision", row.getRevision());
    }
}
