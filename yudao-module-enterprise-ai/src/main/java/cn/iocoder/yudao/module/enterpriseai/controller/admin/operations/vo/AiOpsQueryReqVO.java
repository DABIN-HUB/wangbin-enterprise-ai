package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@Data
public class AiOpsQueryReqVO {
    @NotNull @Min(1) private Integer pageNo = 1;
    @NotNull @Min(1) @Max(100) private Integer pageSize = 20;
    @DateTimeFormat(pattern = "uuuu-MM-dd HH:mm:ss") private LocalDateTime[] timeRange;
    @Positive private Long agentId;
    @Positive private Long modelId;
    @Positive private Long userId;
    @Positive private Long ownerDeptId;
    private Integer status;
    @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") private String requestId;
    @Positive private Long sessionId;
    @Pattern(regexp = "LIKE|DISLIKE") private String type;
}
