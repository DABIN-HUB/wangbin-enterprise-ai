package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 资源批量撤销授权请求")
@Data
public class AiResourceGrantRevokeReqVO {
    @NotBlank
    @Pattern(regexp = "AGENT|KNOWLEDGE|TOOL")
    private String resourceType;
    @NotNull
    @Positive
    private Long resourceId;
    @NotEmpty
    private List<@NotNull @Positive Long> grantIds;
}
