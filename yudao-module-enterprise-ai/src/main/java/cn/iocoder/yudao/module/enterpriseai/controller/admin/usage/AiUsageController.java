package cn.iocoder.yudao.module.enterpriseai.controller.admin.usage;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.operations.AiOperationsService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import java.util.List;

@RestController("enterpriseAiUsageController")
@RequestMapping("/enterprise-ai/usage")
@Validated
public class AiUsageController {
    @Resource private AiOperationsService operations;
    @GetMapping("/summary")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:usage:query')")
    public CommonResult<AiUsageSummaryVO> summary(@Valid AiOpsQueryReqVO req) { return success(operations.usageSummary(req)); }
    @GetMapping("/trend")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:usage:query')")
    public CommonResult<List<AiUsageTrendVO>> trend(@Valid AiOpsQueryReqVO req) { return success(operations.usageTrend(req)); }
    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:usage:query')")
    public CommonResult<PageResult<AiUsageModelVO>> page(@Valid AiOpsQueryReqVO req) { return success(operations.usagePage(req)); }
    @GetMapping("/summary-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<AiUsageSummaryVO> summaryMy(@Valid AiOpsQueryReqVO req) { return success(operations.mySummary(req)); }
}
