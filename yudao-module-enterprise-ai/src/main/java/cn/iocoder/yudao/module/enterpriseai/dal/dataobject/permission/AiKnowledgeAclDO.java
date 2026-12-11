package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.permission;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("eai_knowledge_acl")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiKnowledgeAclDO extends AiAclDO {
    private Long knowledgeId;
}
