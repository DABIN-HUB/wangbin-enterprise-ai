package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.task.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.AiKnowledgeTaskService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 知识库同步任务")
@RestController("enterpriseAiKnowledgeTaskController")
@RequestMapping("/enterprise-ai/knowledge/task")
@Validated
public class AiKnowledgeTaskController {
    @Resource private AiKnowledgeTaskService taskService;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:knowledge:query','enterprise-ai:knowledge-document:query','enterprise-ai:knowledge-chunk:query')")
    public CommonResult<PageResult<AiKnowledgeTaskRespVO>> page(@Valid AiKnowledgeTaskPageReqVO request) {
        return success(taskService.page(request));
    }

    @PostMapping("/retry")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:knowledge:create','enterprise-ai:knowledge:update','enterprise-ai:knowledge:delete',"
            + "'enterprise-ai:knowledge-document:upload','enterprise-ai:knowledge-document:update','enterprise-ai:knowledge-document:delete',"
            + "'enterprise-ai:knowledge-document:parse','enterprise-ai:knowledge-chunk:create','enterprise-ai:knowledge-chunk:update',"
            + "'enterprise-ai:knowledge-chunk:delete','enterprise-ai:knowledge-chunk:enable')")
    public CommonResult<Boolean> retry(@Valid @RequestBody AiKnowledgeTaskRetryReqVO request) {
        taskService.retry(request.id());
        return success(true);
    }
}
