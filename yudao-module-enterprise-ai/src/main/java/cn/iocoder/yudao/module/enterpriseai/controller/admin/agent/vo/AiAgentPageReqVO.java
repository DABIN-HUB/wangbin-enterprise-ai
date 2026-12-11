package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiAgentPageReqVO extends PageParam {
    @Size(max = 64) private String name;
    @Size(max = 64) private String category;
    @Positive private Long ownerDeptId;
    @Min(0) @Max(1) private Integer status;
}
