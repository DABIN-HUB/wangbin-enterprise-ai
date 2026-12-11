package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/** Operational metadata only: never request/response content. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("eai_request_log")
public class AiRequestLogDO extends TenantBaseDO {
    @TableId private Long id;
    private String requestId;
    private Long userId;
    private Integer bizType;
    private Long bizId;
    private Long sessionId;
    private Long agentId;
    private Long providerId;
    private Long modelId;
    private String model;
    private String platform;
    private Long ownerDeptId;
    private Integer status;
    private String errorCode;
    private LocalDateTime beginTime;
    private LocalDateTime endTime;
    private Long duration;
    private Integer modelCallCount;
    private Long inputTokens;
    private Long outputTokens;
    private Long totalTokens;
}
