package cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow.vo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class AiRagflowConfigSaveReqVO {
    @NotBlank @Size(max = 100) private String name;
    @NotBlank @Size(max = 512) private String baseUrl;
    @NotNull @Pattern(regexp = "v1[.]1[.]0") private String apiVersion;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @ToString.Exclude @EqualsAndHashCode.Exclude
    @Size(max = 2048) private String apiKey;
    @NotNull private KeyAction keyAction;
    public enum KeyAction { KEEP, REPLACE, CLEAR }
    @Size(max = 128) private String workspaceLabel;
    @NotNull @Min(1000) @Max(60000) private Integer connectTimeoutMs;
    @NotNull @Min(1000) @Max(300000) private Integer readTimeoutMs;
    @NotNull @Min(0) @Max(1) private Integer status;
    @PositiveOrZero private Long revision;
}
