package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.provider;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;
import java.util.Map;

@Data
public class AiModelProviderSaveReqVO {
    @Positive private Long id;
    @NotBlank @Size(max = 255) private String name;
    @NotBlank @Pattern(regexp = "OPENAI_COMPATIBLE") private String platform;
    @NotBlank @Size(max = 1024) private String url;
    @Size(max = 512) private String remark;
    @NotNull @Min(0) @Max(1) private Integer status;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private String apiKey;
    @ToString.Exclude private Map<String, String> headers;
    @PositiveOrZero private Long revision;
}
