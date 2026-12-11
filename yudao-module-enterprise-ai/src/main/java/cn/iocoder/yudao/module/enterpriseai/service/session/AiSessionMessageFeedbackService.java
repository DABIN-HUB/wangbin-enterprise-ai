package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback.AiSessionMessageFeedbackMyRespVO;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback.AiSessionMessageFeedbackSaveReqVO;

/** Employee-only evaluation of an exact currently readable completed assistant attempt. */
public interface AiSessionMessageFeedbackService {
    AiSessionMessageFeedbackMyRespVO save(AiSessionMessageFeedbackSaveReqVO request);
    AiSessionMessageFeedbackMyRespVO my(Long messageId);
    boolean delete(Long messageId);
}
