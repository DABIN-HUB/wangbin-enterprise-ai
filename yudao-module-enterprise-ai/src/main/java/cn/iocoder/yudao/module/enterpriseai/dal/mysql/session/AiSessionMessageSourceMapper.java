package cn.iocoder.yudao.module.enterpriseai.dal.mysql.session;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;
import java.util.List;

@Mapper
@Component("enterpriseAiSessionMessageSourceMapper")
public interface AiSessionMessageSourceMapper extends BaseMapperX<AiSessionMessageSourceDO> {
    default List<AiSessionMessageSourceDO> forMessage(AiSessionDO session, Long messageId) {
        // Detect inconsistent session identity instead of silently ignoring such a source.
        return selectList(new QueryWrapper<AiSessionMessageSourceDO>().eq("tenant_id", session.getTenantId())
                .eq("message_id", messageId).orderByAsc("ref_no").last("LIMIT 101"));
    }
}
