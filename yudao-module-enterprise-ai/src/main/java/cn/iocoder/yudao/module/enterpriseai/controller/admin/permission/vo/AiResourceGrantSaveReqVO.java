package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 资源批量授权请求")
@Data
public class AiResourceGrantSaveReqVO {
    @NotBlank
    @Pattern(regexp = "AGENT|KNOWLEDGE|TOOL")
    private String resourceType;
    @NotNull
    @Positive
    private Long resourceId;
    @NotEmpty
    private List<@NotNull @Valid GrantItem> grants;

    @Data
    public static class GrantItem {
        @NotBlank
        @Pattern(regexp = "TENANT|DEPT|ROLE|USER")
        private String subjectType;
        @NotNull
        @PositiveOrZero
        private Long subjectId;
        @NotNull
        private Boolean includeChildren;
        @NotBlank
        @Pattern(regexp = "USE|MANAGE|GRANT|RETRIEVE|READ_SOURCE|DOWNLOAD|DOC_MANAGE|BIND")
        private String action;
        private LocalDateTime expireTime;
    }
}
