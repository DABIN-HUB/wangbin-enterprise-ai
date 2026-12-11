package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.agent.AiAgentToolService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
@Tag(name = "管理后台 - 企业 AI 助手工具绑定")
@RestController("enterpriseAiAgentToolController")
@RequestMapping("/enterprise-ai/agent/tool")
@Validated
public class AiAgentToolController {
    @Resource private AiAgentToolService service;
    @GetMapping("/list") @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:query') and @ss.hasPermission('enterprise-ai:tool:query')")
    public CommonResult<AiAgentToolListRespVO> list(@RequestParam("agentId") @Positive Long agentId) { return success(service.list(agentId)); }
    @PutMapping("/save") @PreAuthorize("@ss.hasPermission('enterprise-ai:agent:update') and @ss.hasPermission('enterprise-ai:tool:query')")
    public CommonResult<Boolean> save(@RequestBody @Valid AiAgentToolSaveReqVO req) { service.save(req); return success(true); }
}
