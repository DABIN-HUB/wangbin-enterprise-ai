package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import java.math.BigDecimal;
import java.util.Map;

@TableName(value = "eai_knowledge_document", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiKnowledgeDocumentDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long knowledgeId;
    private String name;
    private Integer chunkCount;
    private String fileType;
    private Long fileSize;
    private String ragflowDocumentId;
    private Long uploaderId;
    // Staged replacement attributes; authoritative file attributes change only after upload ACK.
    private String pendingName;
    private String pendingFileType;
    private Long pendingFileSize;
    private String pendingMimeType;
    private String mimeType;
    private String ragflowParserType;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private Map<String, Object> ragflowParserConfig;
    private String parseStatus;
    private BigDecimal parseProgress;
    private String parseMessage;
    private Integer status;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private Map<String, Object> metadata;
    private Integer version;
    private String syncStatus;
    private String syncError;
    private Long revision;
}
