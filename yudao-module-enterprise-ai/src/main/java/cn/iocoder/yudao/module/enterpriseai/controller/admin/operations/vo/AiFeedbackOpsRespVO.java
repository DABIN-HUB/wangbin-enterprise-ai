package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;
import lombok.ToString;
import java.time.LocalDateTime;

@Data
public class AiFeedbackOpsRespVO {
    private Long id;
    private Long messageId;
    private Long sessionId;
    private Long userId;
    private Long ownerDeptId;
    private Long agentId;
    private String feedbackType;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS)
    @ToString.Exclude private String comment;
    private String commentAccessStatus = "RESTRICTED";
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
