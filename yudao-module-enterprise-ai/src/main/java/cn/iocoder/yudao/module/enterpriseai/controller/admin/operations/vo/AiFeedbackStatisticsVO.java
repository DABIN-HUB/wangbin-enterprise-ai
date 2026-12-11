package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;

@Data
public class AiFeedbackStatisticsVO {
    private Long feedbackCount;
    private Long likeCount;
    private Long dislikeCount;
}
