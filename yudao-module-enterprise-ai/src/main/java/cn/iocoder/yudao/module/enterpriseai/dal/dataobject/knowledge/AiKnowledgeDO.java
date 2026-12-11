package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import java.util.List;
import java.util.Map;

@TableName(value = "eai_knowledge", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiKnowledgeDO extends TenantBaseDO {
    @TableId
    private Long id;
    private String name;
    private String description;
    private String avatar;
    private Integer status;
    private Long userId;
    private Long ownerDeptId;
    private String category;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> tags;
    private Long ragflowConfigId;
    private String ragflowDatasetId;
    private String ragflowEmbeddingModel;
    private String ragflowParserType;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private Map<String, Object> ragflowParserConfig;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private RagflowRetrievalConfig ragflowRetrievalConfig;
    private String syncStatus;
    private String syncError;
    private Long revision;
    private Integer documentCount;
    private Integer chunkCount;
}
