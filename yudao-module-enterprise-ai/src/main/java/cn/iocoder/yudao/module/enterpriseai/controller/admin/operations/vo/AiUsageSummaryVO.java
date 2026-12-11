package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Counts are exact; token sums use decimal strings (including values exceeding signed long). */
@Data
@JsonInclude(JsonInclude.Include.ALWAYS)
public class AiUsageSummaryVO {
    private Long requestCount;
    private String modelCallCount;
    private Long runningCount;
    private Long successCount;
    private Long failureCount;
    private Long cancelCount;
    private String inputTokens;
    private String outputTokens;
    private String totalTokens;
    private Long inputKnownRequests;
    private Long outputKnownRequests;
    private Long totalKnownRequests;
    private Long usageRequestCount;
}
