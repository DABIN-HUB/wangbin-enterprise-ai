package cn.iocoder.yudao.module.enterpriseai.controller.admin.requestlog;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.operations.AiOperationsService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
@RestController("enterpriseAiRequestLogController")
@RequestMapping("/enterprise-ai/request-log")
@Validated
public class AiRequestLogController {
    @Resource private AiOperationsService operations;
    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:request-log:query')")
    public CommonResult<PageResult<AiRequestLogRespVO>> page(@Valid AiOpsQueryReqVO req) { return success(operations.logPage(req)); }
    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:request-log:query')")
    public CommonResult<AiRequestLogRespVO> get(@RequestParam("id") @Positive Long id) { return success(operations.logGet(id)); }
    @GetMapping("/statistics")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:request-log:query')")
    public CommonResult<AiUsageSummaryVO> statistics(@Valid AiOpsQueryReqVO req) { return success(operations.logStatistics(req)); }
}
