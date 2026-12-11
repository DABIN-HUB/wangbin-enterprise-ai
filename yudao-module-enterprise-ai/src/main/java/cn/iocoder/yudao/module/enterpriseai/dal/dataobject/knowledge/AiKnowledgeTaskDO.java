package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.AiKnowledgeTaskMeta;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@TableName(value = "eai_knowledge_task", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(onlyExplicitlyIncluded = true)
public class AiKnowledgeTaskDO extends TenantBaseDO {
    @TableId
    @ToString.Include
    private Long id;
    private Long knowledgeId;
    private Long documentId;
    private Long configId;
    private Long configRevision;
    private AiKnowledgeTaskOperation operation;
    private String requestKey;
    private Long actorUserId;
    private Long targetRevision;
    private String remoteDatasetId;
    private String remoteDocumentId;
    /** Internal continuation only, never supplied by an HTTP caller. */
    private Long sourceTaskId;
    private String resultDocumentId;
    private AiKnowledgeTaskStatus taskStatus;
    private Integer retryCount;
    private LocalDateTime nextRunTime;
    private LocalDateTime leaseUntil;
    private String leaseToken;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private AiKnowledgeTaskMeta requestMeta;
    /** Normalized pre-write remote state; FRESH_PENDING additionally proves a never-parsed mapping. */
    private String parseBaseline;
    /** Current run proved by an active observation or exact predecessor transition when stopping. */
    private Boolean parseRunProven;
    private Integer observationCount;
    private Boolean chunkCountPending;
    private String errorCode;
    private String errorMessage;
    private LocalDateTime finishTime;
}
