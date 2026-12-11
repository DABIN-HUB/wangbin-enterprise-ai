package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 可授权资源分页请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiGrantableResourcePageReqVO extends PageParam {
    @NotBlank
    @Pattern(regexp = "AGENT|KNOWLEDGE|TOOL")
    private String resourceType;
    @Size(max = 200)
    private String name;
    @Min(0)
    @Max(1)
    private Integer status;
    @Positive
    private Long resourceId;
}
