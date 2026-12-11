package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class AiModelSaveReqVO {
    @Positive private Long id;
    @NotNull @Positive private Long providerId;
    @NotBlank @Size(max = 255) private String name;
    @NotBlank @Size(max = 255) private String model;
    @NotNull @Min(1) @Max(1) private Integer type;
    @NotBlank @Pattern(regexp = "OPENAI_COMPATIBLE") private String platform;
    @Size(max = 255) private String description;
    @DecimalMin("0") @DecimalMax("2") private Double temperature;
    @Positive private Integer maxTokens;
    @Positive private Integer contextTokenLimit;
    @NotNull @Size(min = 1, max = 2) private List<@NotBlank String> inputModalities;
    @NotNull private Boolean supportsStreaming;
    @NotNull private Boolean supportsTools;
    @NotNull private Integer sort;
    @NotNull @Min(0) @Max(1) private Integer status;
}
