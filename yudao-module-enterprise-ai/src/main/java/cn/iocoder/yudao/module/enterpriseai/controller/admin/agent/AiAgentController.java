package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model.AiModelSimpleRespVO;
import cn.iocoder.yudao.module.enterpriseai.service.agent.AiAgentService;
import cn.iocoder.yudao.module.enterpriseai.service.model.AiModelService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 助手")
@RestController("enterpriseAiAgentController")
@RequestMapping("/enterprise-ai/agent")
@Validated
public class AiAgentController {
    @Resource private AiAgentService service;
    @Resource private AiModelService modelService;

    @PostMapping("/create-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:create')")
    public CommonResult<Long> create(@Valid @RequestBody AiAgentSaveReqVO req) { return success(service.create(req)); }

    @PutMapping("/update-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody AiAgentSaveReqVO req) {
        service.update(req);
        return success(true);
    }

    @GetMapping({"/get-my", "/get"})
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query')")
    public CommonResult<AiAgentRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query')")
    public CommonResult<PageResult<AiAgentRespVO>> page(@Valid AiAgentPageReqVO req) { return success(service.page(req, false)); }

    @GetMapping("/my-page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query')")
    public CommonResult<PageResult<AiAgentRespVO>> myPage(@Valid AiAgentPageReqVO req) { return success(service.page(req, true)); }

    @GetMapping({"/simple-list", "/admin-simple-list"})
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query')")
    public CommonResult<List<AiAgentSimpleRespVO>> simpleList() { return success(service.simpleList()); }

    @GetMapping("/my-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:use')")
    public CommonResult<List<AiAgentUseRespVO>> myList() { return success(service.myList()); }

    @DeleteMapping("/delete-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") @Positive Long id,
                                        @RequestParam("revision") @PositiveOrZero Long revision) {
        service.delete(id, revision);
        return success(true);
    }

    @PutMapping("/update-status")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:update')")
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AiAgentStatusReqVO req) {
        service.updateStatus(req);
        return success(true);
    }

    @GetMapping("/model-options")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:agent:create', 'enterprise-ai:agent:update')")
    public CommonResult<List<AiModelSimpleRespVO>> modelOptions() { return success(modelService.agentOptions()); }

    @GetMapping("/create-options")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:agent:create', 'enterprise-ai:agent:update')")
    public CommonResult<AiAgentCreateOptionsRespVO> createOptions() { return success(service.createOptions()); }
}
