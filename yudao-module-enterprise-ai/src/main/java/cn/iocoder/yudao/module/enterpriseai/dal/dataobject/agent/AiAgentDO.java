package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import java.util.List;

@TableName(value = "eai_agent", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiAgentDO extends TenantBaseDO {
    @TableId
    private Long id;
    private String code;
    private String name;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String description;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String avatar;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String category;
    private Integer sort;
    private Long userId;
    private Integer status;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String systemPrompt;
    private Long providerId;
    private Long modelId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Double temperature;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer maxTokens;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String welcomeMessage;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> presetQuestions;
    private Boolean knowledgeEnabled;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long ownerDeptId;
    private String answerMode;
    private Integer contextMaxMessages;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer contextTokenBudget;
    @TableField(typeHandler = Jackson3TypeHandler.class, updateStrategy = FieldStrategy.ALWAYS)
    private RagflowRetrievalConfig ragflowRetrievalConfig;
    private Boolean toolEnabled;
    private Long revision;
}
