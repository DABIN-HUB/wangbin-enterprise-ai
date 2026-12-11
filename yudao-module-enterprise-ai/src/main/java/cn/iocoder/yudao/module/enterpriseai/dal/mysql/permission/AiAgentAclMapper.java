package cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission.AiAgentAclDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiAgentAclMapper")
public interface AiAgentAclMapper extends BaseMapperX<AiAgentAclDO> {
}
