package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** Internal persistence boundary. No T21 HTTP send/stream endpoint or worker. */
public interface AiSessionMessageService {
    AiSessionMessageAccepted acceptSend(@NotNull @Valid SendReqVO request);
    AiSessionMessageAccepted acceptRegenerate(@NotNull @Valid RegenerateReqVO request);

    AiSessionRoundStateRespVO roundStateMy(@NotNull @Positive Long sessionId,
                                         @Pattern(regexp="[A-Za-z0-9_-]{1,64}") String clientRequestId);

}
