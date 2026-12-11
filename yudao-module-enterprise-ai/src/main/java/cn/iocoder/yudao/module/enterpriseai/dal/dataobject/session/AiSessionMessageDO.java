package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionMessagePart;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiAcceptedRetrievalScope;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.DependencyRef;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;

/** Internal history, never returned directly by an employee controller. */
@TableName(value = "eai_session_message", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiSessionMessageDO extends TenantBaseDO {
    @TableId private Long id;
    private Long sessionId;
    private String role;
    private Integer status;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<AiSessionMessagePart> parts;
    private Long modelId;
    private String model;
    private Long providerId;
    private Long agentRevision;
    private String requestId;
    private String requestKind;
    private String requestFingerprint;
    private Long inputTokens;
    private Long outputTokens;
    private Long totalTokens;
    private String clientRequestId;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<Long> scopeKnowledgeIds;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private AiAcceptedRetrievalScope acceptedRetrievalScope;
    private Long parentMessageId;
    private Integer attemptNo;
    private Boolean activeAnswer;
    private String rewrittenQuestion;
    private String intentType;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<DependencyRef> dependencyRefs;
    private Integer evidenceVersion;
    private String errorCode;
    private String workerToken;
    private java.time.LocalDateTime leaseUntil;
    private java.time.LocalDateTime runDeadline;
    private Long providerRevision;
    private String modelSignature;
    private Integer eventSeq;
    private Boolean journalValid;
}
