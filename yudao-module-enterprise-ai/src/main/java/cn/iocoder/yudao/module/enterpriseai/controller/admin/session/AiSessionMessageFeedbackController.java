package cn.iocoder.yudao.module.enterpriseai.controller.admin.session;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.operations.AiOperationsService;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback.AiSessionMessageFeedbackMyRespVO;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback.AiSessionMessageFeedbackSaveReqVO;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionMessageFeedbackService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.MESSAGE_CONFIG_INVALID;

@Tag(name = "管理后台 - 企业 AI 本人消息反馈")
@RestController("enterpriseAiSessionMessageFeedbackController")
@RequestMapping("/enterprise-ai/session/message/feedback")
@Validated
@ApiAccessLog(requestEnable = false, responseEnable = false, sanitizeKeys = {"comment"})
public class AiSessionMessageFeedbackController {
    @Resource private AiSessionMessageFeedbackService service;
    @Resource private AiOperationsService operations;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:feedback:query')")
    @ApiAccessLog(requestEnable = false, responseEnable = false, sanitizeKeys = {"comment"})
    public CommonResult<PageResult<AiFeedbackOpsRespVO>> opsPage(@Valid AiOpsQueryReqVO req) { return success(operations.feedbackPage(req)); }
    @GetMapping("/statistics")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:feedback:query')")
    @ApiAccessLog(requestEnable = false, responseEnable = false)
    public CommonResult<AiFeedbackStatisticsVO> statistics(@Valid AiOpsQueryReqVO req) { return success(operations.feedbackStatistics(req)); }


    @PostMapping("/save")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use') and @ss.hasPermission('enterprise-ai:agent:use')")
    public CommonResult<AiSessionMessageFeedbackMyRespVO> save(@Valid @RequestBody AiSessionMessageFeedbackSaveReqVO request) {
        return success(service.save(request));
    }

    @GetMapping("/my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use') and @ss.hasPermission('enterprise-ai:agent:use')")
    public CommonResult<AiSessionMessageFeedbackMyRespVO> my(@RequestParam("messageId") @Positive Long messageId) {
        return success(service.my(messageId));
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use') and @ss.hasPermission('enterprise-ai:agent:use')")
    public CommonResult<Boolean> delete(@RequestParam("messageId") @Positive Long messageId) {
        return success(service.delete(messageId));
    }

    // The global validation handler logs raw rejected values. Keep feedback errors local and content-free.
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            ConstraintViolationException.class, MethodArgumentTypeMismatchException.class})
    public CommonResult<?> invalidPayload() { return CommonResult.error(MESSAGE_CONFIG_INVALID); }
}
