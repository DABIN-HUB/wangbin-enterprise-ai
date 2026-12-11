package cn.iocoder.yudao.module.enterpriseai.dal.mysql.session;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiRequestLogMapper")
public interface AiRequestLogMapper extends BaseMapperX<AiRequestLogDO> {
    default UpdateWrapper<AiRequestLogDO> running(AiSessionMessageDO message) {
        return new UpdateWrapper<AiRequestLogDO>().eq("tenant_id", message.getTenantId())
                .eq("request_id", message.getRequestId()).eq("session_id", message.getSessionId())
                .eq("biz_id", message.getId()).eq("status", 10);
    }
}
