package cn.iocoder.yudao.module.enterpriseai.controller.admin.model;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.tool.*;
import cn.iocoder.yudao.module.enterpriseai.service.model.AiToolServiceImpl;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
@Tag(name = "管理后台 - 企业 AI 工具")
@RestController("enterpriseAiToolController")
@RequestMapping("/enterprise-ai/tool")
@Validated
public class AiToolController {
    @Resource private AiToolServiceImpl service;
    @GetMapping("/page") @PreAuthorize("@ss.hasPermission('enterprise-ai:tool:query')")
    public CommonResult<PageResult<AiToolRespVO>> page(@Valid AiToolPageReqVO req) { return success(service.page(req)); }
    @GetMapping("/get") @PreAuthorize("@ss.hasPermission('enterprise-ai:tool:query')")
    public CommonResult<AiToolRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }
    @GetMapping("/simple-list") @PreAuthorize("@ss.hasPermission('enterprise-ai:tool:query')")
    public CommonResult<List<AiToolSimpleRespVO>> simpleList() { return success(service.simpleList()); }
    @PostMapping("/sync") @PreAuthorize("@ss.hasPermission('enterprise-ai:tool:update')")
    public CommonResult<Boolean> sync() { service.sync(); return success(true); }
    @PutMapping("/update") @PreAuthorize("@ss.hasPermission('enterprise-ai:tool:update')")
    public CommonResult<Boolean> update(@RequestBody @Valid AiToolUpdateReqVO req) { service.update(req); return success(true); }
}
