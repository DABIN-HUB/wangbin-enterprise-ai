package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiKnowledgeDocumentPageReqVO extends PageParam {
    @NotNull @Positive private Long knowledgeId;
    @Size(max = 255) private String name;
    @Min(0) @Max(1) private Integer status;
    @Pattern(regexp = "PENDING|SYNCING|READY|FAILED|UNKNOWN") private String syncStatus;
    @Pattern(regexp = "PENDING|QUEUED|RUNNING|SUCCESS|FAILED|CANCELLED|UNKNOWN") private String parseStatus;
}
