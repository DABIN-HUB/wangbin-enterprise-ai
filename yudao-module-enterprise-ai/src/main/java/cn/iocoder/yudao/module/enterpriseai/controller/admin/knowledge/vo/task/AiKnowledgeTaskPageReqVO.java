package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.task;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiKnowledgeTaskPageReqVO extends PageParam {
    @NotNull @Positive
    private Long knowledgeId;
    @Positive
    private Long documentId;
    private AiKnowledgeTaskStatus status;
}
