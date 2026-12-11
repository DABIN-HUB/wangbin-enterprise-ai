package cn.iocoder.yudao.module.enterpriseai.controller.admin.model;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.provider.*;
import cn.iocoder.yudao.module.enterpriseai.service.model.AiModelProviderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.MODEL_PROVIDER_CONFIG_INVALID;

@Tag(name = "管理后台 - 企业 AI 模型供应商")
@RestController("enterpriseAiModelProviderController")
@RequestMapping("/enterprise-ai/model-provider")
@Validated
@ApiAccessLog(requestEnable = false, sanitizeKeys = {"apiKey", "headers", "url"})
public class AiModelProviderController {
    @Resource private AiModelProviderService service;

    // The global validation handler logs rejected values; credential endpoints must not do that.
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
            ConstraintViolationException.class, HandlerMethodValidationException.class})
    public CommonResult<?> invalidProviderRequest() {
        return CommonResult.error(MODEL_PROVIDER_CONFIG_INVALID);
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model-provider:create')")
    @ApiAccessLog(requestEnable = false, sanitizeKeys = {"apiKey", "headers", "url"})
    public CommonResult<Long> create(@Valid @RequestBody AiModelProviderSaveReqVO req) { return success(service.create(req)); }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model-provider:update')")
    @ApiAccessLog(requestEnable = false, sanitizeKeys = {"apiKey", "headers", "url"})
    public CommonResult<Boolean> update(@Valid @RequestBody AiModelProviderSaveReqVO req) {
        service.update(req);
        return success(true);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model-provider:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") @Positive Long id) {
        service.delete(id);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model-provider:query')")
    public CommonResult<AiModelProviderRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:model-provider:query')")
    public CommonResult<PageResult<AiModelProviderRespVO>> page(@Valid AiModelProviderPageReqVO req) { return success(service.page(req)); }

    @GetMapping("/simple-list")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:model-provider:query','enterprise-ai:model:query','enterprise-ai:model:create','enterprise-ai:model:update')")
    public CommonResult<List<AiModelProviderSimpleRespVO>> simpleList() { return success(service.simpleList()); }
}
