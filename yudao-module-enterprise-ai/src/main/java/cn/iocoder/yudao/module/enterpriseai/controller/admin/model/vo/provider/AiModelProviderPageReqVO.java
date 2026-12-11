package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.provider;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelProviderPageReqVO extends PageParam {
    @Size(max = 255) private String name;
    @Min(0) @Max(1) private Integer status;
}
