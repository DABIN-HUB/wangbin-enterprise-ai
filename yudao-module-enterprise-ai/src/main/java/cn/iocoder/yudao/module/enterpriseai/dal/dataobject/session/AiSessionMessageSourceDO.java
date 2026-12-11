package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.DependencyRef;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;
import tools.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.List;

@TableName(value = "eai_session_message_source", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiSessionMessageSourceDO extends TenantBaseDO {
    @TableId private Long id;
    private Long sessionId;
    private Long messageId;
    private Integer refNo;
    private AiEvidence.SourceType sourceType;
    private Long knowledgeId;
    private Long documentId;
    private Integer documentVersion;
    private String remoteChunkId;
    private String toolCode;
    private String title;
    private String excerpt;
    private BigDecimal score;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private JsonNode location;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<DependencyRef> dependencyRefs;
}
