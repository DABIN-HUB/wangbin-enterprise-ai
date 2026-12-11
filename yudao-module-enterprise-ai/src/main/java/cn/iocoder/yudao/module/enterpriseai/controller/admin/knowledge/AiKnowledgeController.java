package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.AiKnowledgeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 知识库")
@RestController("enterpriseAiKnowledgeController")
@RequestMapping("/enterprise-ai/knowledge")
@Validated
public class AiKnowledgeController {
    @Resource private AiKnowledgeService service;

    @PostMapping("/create-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:create')")
    public CommonResult<Long> create(@Valid @RequestBody AiKnowledgeSaveReqVO request) { return success(service.create(request)); }

    @PutMapping("/update-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody AiKnowledgeSaveReqVO request) {
        service.update(request);
        return success(true);
    }

    @PutMapping("/update-search-config")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:update')")
    public CommonResult<Boolean> updateSearchConfig(@Valid @RequestBody AiKnowledgeSearchConfigReqVO request) {
        service.updateSearchConfig(request);
        return success(true);
    }

    @GetMapping("/parser-options")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:knowledge:query','enterprise-ai:knowledge:create','enterprise-ai:knowledge:update')")
    public CommonResult<AiKnowledgeParserOptionsRespVO> parserOptions() { return success(service.parserOptions()); }

    @PutMapping("/update-status")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:update')")
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AiKnowledgeStatusReqVO request) {
        service.updateStatus(request);
        return success(true);
    }

    @DeleteMapping("/delete-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") @Positive Long id,
            @RequestParam("revision") @jakarta.validation.constraints.PositiveOrZero Long revision) {
        service.delete(id, revision);
        return success(true);
    }

    @GetMapping("/agents")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:query')")
    public CommonResult<AiKnowledgeAgentsRespVO> agents(@RequestParam("knowledgeId") @Positive Long knowledgeId) {
        return success(service.agents(knowledgeId));
    }

    @GetMapping("/statistics")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:query')")
    public CommonResult<AiKnowledgeStatisticsRespVO> statistics(@RequestParam("knowledgeId") @Positive Long knowledgeId) {
        return success(service.statistics(knowledgeId));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:query')")
    public CommonResult<AiKnowledgeRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:query')")
    public CommonResult<PageResult<AiKnowledgeRespVO>> page(@Valid AiKnowledgePageReqVO request) { return success(service.page(request, false)); }

    @GetMapping("/my-page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:query')")
    public CommonResult<PageResult<AiKnowledgeRespVO>> myPage(@Valid AiKnowledgePageReqVO request) { return success(service.page(request, true)); }

    @GetMapping("/simple-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:query')")
    public CommonResult<List<AiKnowledgeSimpleRespVO>> simpleList() { return success(service.simpleList()); }

    @GetMapping("/document-simple-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:query')")
    public CommonResult<List<AiKnowledgeDocumentAccessRespVO>> documentSimpleList() { return success(service.documentSimpleList()); }

    @GetMapping("/create-options")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:knowledge:create','enterprise-ai:knowledge:update')")
    public CommonResult<AiKnowledgeCreateOptionsRespVO> createOptions() { return success(service.createOptions()); }
}
