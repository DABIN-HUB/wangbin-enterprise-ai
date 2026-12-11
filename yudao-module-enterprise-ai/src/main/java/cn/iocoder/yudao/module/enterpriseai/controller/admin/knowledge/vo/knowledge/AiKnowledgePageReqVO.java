package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiKnowledgePageReqVO extends PageParam {
    @Size(max = 100) private String name;
    @Size(max = 64) private String category;
    @Positive private Long ownerDeptId;
    @Min(0) @Max(1) private Integer status;
    @Pattern(regexp = "PENDING|SYNCING|READY|FAILED|UNKNOWN|DELETING") private String syncStatus;
}
