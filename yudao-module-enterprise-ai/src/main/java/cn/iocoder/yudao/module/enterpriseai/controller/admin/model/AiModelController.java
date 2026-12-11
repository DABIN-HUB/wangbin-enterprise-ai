package cn.iocoder.yudao.module.enterpriseai.controller.admin.model;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model.*;
import cn.iocoder.yudao.module.enterpriseai.service.model.AiModelService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 模型")
@RestController("enterpriseAiModelController")
@RequestMapping("/enterprise-ai/model")
@Validated
public class AiModelController {
    @Resource private AiModelService service;

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:create')")
    public CommonResult<Long> create(@Valid @RequestBody AiModelSaveReqVO req) { return success(service.create(req)); }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody AiModelSaveReqVO req) {
        service.update(req);
        return success(true);
    }

    @PutMapping("/set-default")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:update')")
    public CommonResult<Boolean> setDefault(@Valid @RequestBody AiModelSetDefaultReqVO req) {
        service.setDefault(req.getId());
        return success(true);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") @Positive Long id) {
        service.delete(id);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:query')")
    public CommonResult<AiModelRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:query')")
    public CommonResult<PageResult<AiModelRespVO>> page(@Valid AiModelPageReqVO req) { return success(service.page(req)); }

    @GetMapping("/simple-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model:query')")
    public CommonResult<List<AiModelSimpleRespVO>> simpleList() { return success(service.simpleList()); }
}
