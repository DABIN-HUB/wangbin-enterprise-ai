package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelPageReqVO extends PageParam {
    @Size(max = 255) private String name;
    @Positive private Long providerId;
    @Min(0) @Max(1) private Integer status;
}
