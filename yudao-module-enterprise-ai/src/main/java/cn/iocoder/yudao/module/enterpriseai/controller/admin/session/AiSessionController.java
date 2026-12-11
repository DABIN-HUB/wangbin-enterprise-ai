package cn.iocoder.yudao.module.enterpriseai.controller.admin.session;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.operations.AiOperationsService;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 本人会话")
@RestController("enterpriseAiSessionController")
@RequestMapping("/enterprise-ai/session")
@Validated
public class AiSessionController {
    @Resource private AiSessionService service;
    @Resource private AiOperationsService operations;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:query')")
    public CommonResult<PageResult<AiSessionOpsRespVO>> opsPage(@Valid AiOpsQueryReqVO req) { return success(operations.sessionPage(req)); }
    @GetMapping("/ops-get")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:query')")
    public CommonResult<AiSessionOpsRespVO> opsGet(@RequestParam("id") @Positive Long id) { return success(operations.sessionGet(id)); }


    @PostMapping("/create-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<Long> create(@Valid @RequestBody AiSessionCreateReqVO req) { return success(service.create(req)); }

    @GetMapping("/my-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<PageResult<AiSessionMyRespVO>> myList(@RequestParam("agentId") @Positive Long agentId,
            @RequestParam(value = "pageNo", defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(value = "pageSize", defaultValue = "20") @Min(1) @Max(100) int pageSize) {
        return success(service.myList(agentId, pageNo, pageSize));
    }

    @GetMapping("/my-recent-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use') and @ss.hasPermission('enterprise-ai:agent:use')")
    public CommonResult<List<AiSessionMyRespVO>> myRecentList(
            @RequestParam(value = "limit", defaultValue = "6") @Min(1) @Max(20) int limit) {
        return success(service.myRecentList(limit));
    }

    @GetMapping("/my-unavailable-page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<PageResult<AiSessionMyRespVO>> unavailablePage(
            @RequestParam(value = "pageNo", defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(value = "pageSize", defaultValue = "20") @Min(1) @Max(100) int pageSize) {
        return success(service.unavailablePage(pageNo, pageSize));
    }

    @GetMapping("/get-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<AiSessionMyRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }

    @PutMapping("/update-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<Boolean> update(@Valid @RequestBody AiSessionUpdateReqVO req) { service.update(req); return success(true); }

    @DeleteMapping("/delete-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<Boolean> delete(@RequestParam("id") @Positive Long id) { service.delete(id); return success(true); }
}
