package cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.ragflow.RagflowConfigService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.RAGFLOW_CONFIG_INVALID;

@Tag(name = "管理后台 - 企业 AI RAGFlow 配置")
@RestController("enterpriseAiRagflowConfigController")
@RequestMapping("/enterprise-ai/ragflow/config")
@ApiAccessLog(requestEnable = false, sanitizeKeys = {"apiKey", "baseUrl"})
public class AiRagflowConfigController {
    @Resource private RagflowConfigService service;
    @GetMapping("/get") @PreAuthorize("@ss.hasPermission('enterprise-ai:ragflow:config')")
    public CommonResult<AiRagflowConfigRespVO> get() { return success(service.get()); }
    @PutMapping("/save") @PreAuthorize("@ss.hasPermission('enterprise-ai:ragflow:config')")
    @ApiAccessLog(requestEnable = false, sanitizeKeys = {"apiKey", "baseUrl"})
    public CommonResult<Boolean> save(@Valid @RequestBody AiRagflowConfigSaveReqVO req) { service.save(req); return success(true); }
    @GetMapping("/capabilities") @PreAuthorize("@ss.hasPermission('enterprise-ai:ragflow:config')")
    public CommonResult<AiRagflowCapabilitiesRespVO> capabilities() { return success(service.capabilities()); }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
            ConstraintViolationException.class, HandlerMethodValidationException.class})
    public CommonResult<?> invalid() { return CommonResult.error(RAGFLOW_CONFIG_INVALID); }
}
