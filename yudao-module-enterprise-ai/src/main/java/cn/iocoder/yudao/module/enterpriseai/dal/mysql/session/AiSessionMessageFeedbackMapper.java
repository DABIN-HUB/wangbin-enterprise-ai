package cn.iocoder.yudao.module.enterpriseai.dal.mysql.session;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageFeedbackDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

/** Callers must already hold the exact owned session and message locks. */
@Mapper
@Component("enterpriseAiSessionMessageFeedbackMapper")
public interface AiSessionMessageFeedbackMapper extends BaseMapperX<AiSessionMessageFeedbackDO> {
    default AiSessionMessageFeedbackDO findMy(Long tenantId, Long messageId, Long userId, boolean activeOnly) {
        return selectOne(new QueryWrapper<AiSessionMessageFeedbackDO>().eq("tenant_id", tenantId)
                .eq("message_id", messageId).eq("user_id", userId).eq(activeOnly, "status", 0).last("FOR UPDATE"));
    }

    default UpdateWrapper<AiSessionMessageFeedbackDO> exact(AiSessionMessageFeedbackDO row) {
        return new UpdateWrapper<AiSessionMessageFeedbackDO>().eq("tenant_id", row.getTenantId())
                .eq("message_id", row.getMessageId()).eq("user_id", row.getUserId()).eq("id", row.getId())
                .eq("status", row.getStatus());
    }
}
