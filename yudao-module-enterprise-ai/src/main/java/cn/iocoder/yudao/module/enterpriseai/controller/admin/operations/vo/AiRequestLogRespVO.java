package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AiRequestLogRespVO {
    private Long id;
    private String requestId;
    private Long userId;
    private Long ownerDeptId;
    private Long agentId;
    private Long sessionId;
    private Long providerId;
    private Long modelId;
    private String model;
    private String platform;
    private Integer status;
    private LocalDateTime beginTime;
    private LocalDateTime endTime;
    private Long duration;
    private Integer modelCallCount;
    private Long inputTokens;
    private Long outputTokens;
    private Long totalTokens;
    private Long cacheReadInputTokens;
    private String errorCode;
    private List<Stage> stages;
    public record Stage(String stage, String status, Long durationMs, Long safeCount) {}
}
