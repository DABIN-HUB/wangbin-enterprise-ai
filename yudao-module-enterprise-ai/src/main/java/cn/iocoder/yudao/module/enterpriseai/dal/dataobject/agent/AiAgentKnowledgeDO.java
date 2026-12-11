package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;

@TableName(value = "eai_agent_knowledge", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiAgentKnowledgeDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long agentId;
    private Long knowledgeId;
    private Integer sort;
    @TableField(typeHandler = Jackson3TypeHandler.class, updateStrategy = FieldStrategy.ALWAYS)
    private RagflowRetrievalConfig retrievalConfig;
    private Integer status;
}
