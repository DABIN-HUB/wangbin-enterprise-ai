package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.agent.AiAgentKnowledgeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 助手知识库绑定")
@RestController("enterpriseAiAgentKnowledgeController")
@RequestMapping("/enterprise-ai/agent/knowledge")
@Validated
public class AiAgentKnowledgeController {
    @Resource private AiAgentKnowledgeService service;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowKnowledgeRetrievalService retrieval;

    @GetMapping("/retrievable-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:use') and @ss.hasPermission('enterprise-ai:knowledge:retrieve')")
    public CommonResult<List<cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.RetrievalSearchRespVO.DirectoryItem>> retrievableList(
            @RequestParam("agentId") @Positive Long agentId) {
        return success(retrieval.directory(agentId));
    }

    @GetMapping("/my-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:use') and @ss.hasPermission('enterprise-ai:knowledge:retrieve')")
    public CommonResult<List<cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.RetrievalSearchRespVO.DirectoryItem>> myList(
            @RequestParam("agentId") @Positive Long agentId) {
        return success(retrieval.myDirectory(agentId));
    }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query')")
    public CommonResult<AiAgentKnowledgeListRespVO> list(@RequestParam("agentId") @Positive Long agentId) {
        return success(service.list(agentId));
    }

    @GetMapping("/bindable-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query')")
    public CommonResult<List<AiAgentKnowledgeBindableRespVO>> bindableList(@RequestParam("agentId") @Positive Long agentId) {
        return success(service.bindableList(agentId));
    }

    @PutMapping("/save")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:update')")
    public CommonResult<Boolean> save(@Valid @RequestBody AiAgentKnowledgeSaveReqVO req) {
        service.save(req);
        return success(true);
    }

    @PostMapping("/quick-grant")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:update') and @ss.hasPermission('enterprise-ai:knowledge:grant')")
    public CommonResult<Boolean> quickGrant(@Valid @RequestBody AiAgentKnowledgeQuickGrantReqVO req) {
        service.quickGrant(req);
        return success(true);
    }
}
