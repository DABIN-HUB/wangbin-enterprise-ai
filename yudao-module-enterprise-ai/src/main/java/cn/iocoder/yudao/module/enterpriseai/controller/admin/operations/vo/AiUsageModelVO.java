package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiUsageModelVO extends AiUsageSummaryVO {
    private Long providerId;
    private Long modelId;
    private String model;
    private String platform;
}
