package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiSessionMessageOpsRespVO {
    private Long id;
    private Long sessionId;
    private String role;
    private Integer status;
    private Long parentMessageId;
    private Integer attemptNo;
    private Boolean activeAnswer;
    private Long modelId;
    private LocalDateTime createTime;
}
