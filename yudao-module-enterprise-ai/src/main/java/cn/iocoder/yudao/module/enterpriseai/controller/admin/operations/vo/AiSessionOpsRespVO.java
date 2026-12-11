package cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiSessionOpsRespVO {
    private Long id;
    private Long agentId;
    private Long userId;
    private Long ownerDeptId;
    private Long modelId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
