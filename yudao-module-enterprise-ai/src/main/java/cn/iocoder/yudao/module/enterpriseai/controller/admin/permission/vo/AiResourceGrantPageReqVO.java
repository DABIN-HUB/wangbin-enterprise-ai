package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 资源授权分页请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiResourceGrantPageReqVO extends PageParam {
    @NotBlank
    @Pattern(regexp = "AGENT|KNOWLEDGE|TOOL")
    private String resourceType;
    @NotNull
    @Positive
    private Long resourceId;
    @Pattern(regexp = "TENANT|DEPT|ROLE|USER")
    private String subjectType;
    @PositiveOrZero
    private Long subjectId;
    @Pattern(regexp = "USE|MANAGE|GRANT|RETRIEVE|READ_SOURCE|DOWNLOAD|DOC_MANAGE|BIND")
    private String action;
    @Min(0)
    @Max(1)
    private Integer status;
}
