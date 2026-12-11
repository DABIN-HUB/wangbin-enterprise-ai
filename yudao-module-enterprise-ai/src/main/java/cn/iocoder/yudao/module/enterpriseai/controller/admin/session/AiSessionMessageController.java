package cn.iocoder.yudao.module.enterpriseai.controller.admin.session;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.service.operations.AiOperationsService;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name="管理后台 - 企业 AI 本人消息")
@RestController("enterpriseAiSessionMessageController")
@RequestMapping("/enterprise-ai/session/message")
@Validated
public class AiSessionMessageController {
    @Resource private AiHistoryAccessService history;
    @Resource private AiOperationsService operations;

    @GetMapping("/ops-page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:query')")
    public CommonResult<PageResult<AiSessionMessageOpsRespVO>> opsPage(@RequestParam("sessionId") @Positive Long sessionId,
            @RequestParam(value="pageNo", defaultValue="1") @Min(1) int pageNo,
            @RequestParam(value="pageSize", defaultValue="20") @Min(1) @Max(100) int pageSize) {
        return success(operations.messagePage(sessionId,pageNo,pageSize));
    }

    @Resource private cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionMessageService messages;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.session.runtime.AiSessionStreamRuntime runtime;

    @PostMapping(value="/send-stream", produces="text/event-stream;charset=UTF-8")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    @cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog(requestEnable=false,responseEnable=false)
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter sendStream(@RequestBody @jakarta.validation.Valid SendReqVO request,
            jakarta.servlet.http.HttpServletResponse response) {
        var emitter = runtime.send(request); streamHeaders(response); return emitter;
    }
    @PostMapping(value="/regenerate-stream", produces="text/event-stream;charset=UTF-8")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    @cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog(requestEnable=false,responseEnable=false)
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter regenerateStream(@RequestBody @jakarta.validation.Valid RegenerateReqVO request,
            jakarta.servlet.http.HttpServletResponse response) {
        var emitter = runtime.regenerate(request); streamHeaders(response); return emitter;
    }
    @PostMapping(value="/resume-stream", produces="text/event-stream;charset=UTF-8")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter resumeStream(@RequestParam("messageId") @Positive Long messageId,
            @RequestParam(value="lastEventId",defaultValue="0") String lastEventId, jakarta.servlet.http.HttpServletResponse response) {
        var emitter = runtime.resume(messageId,lastEventId); streamHeaders(response); return emitter;
    }
    @PostMapping("/stop-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<Boolean> stopMy(@RequestParam("sessionId") @Positive Long sessionId,@RequestParam("messageId") @Positive Long messageId) {
        runtime.stop(sessionId,messageId); return success(true);
    }
    private static void streamHeaders(jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("Cache-Control","no-store"); response.setHeader("X-Accel-Buffering","no");
    }

    @GetMapping("/round-state-my")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use') and @ss.hasPermission('enterprise-ai:agent:use')")
    public CommonResult<AiSessionRoundStateRespVO> roundStateMy(@RequestParam("sessionId") @Positive Long sessionId,
            @RequestParam(value="clientRequestId", required=false) @Pattern(regexp="[A-Za-z0-9_-]{1,64}") String clientRequestId) {
        return success(messages.roundStateMy(sessionId, clientRequestId));
    }

    @GetMapping("/my-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<PageResult<AiSessionMessageRespVO>> myList(@RequestParam("sessionId") @Positive Long sessionId,
            @RequestParam(value="pageNo",defaultValue="1") @Min(1) int pageNo,
            @RequestParam(value="pageSize",defaultValue="20") @Min(1) @Max(50) int pageSize) {
        return success(history.myList(sessionId,pageNo,pageSize));
    }
    @GetMapping("/sources")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:session:use')")
    public CommonResult<List<SourceVO>> sources(@RequestParam("messageId") @Positive Long messageId) {
        return success(history.listSources(messageId));
    }
}
