package cn.iocoder.yudao.module.enterpriseai.service.agent;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public interface AiAgentKnowledgeService {
    AiAgentKnowledgeListRespVO list(@NotNull @Positive Long agentId);
    List<AiAgentKnowledgeBindableRespVO> bindableList(@NotNull @Positive Long agentId);
    void save(@NotNull @Valid AiAgentKnowledgeSaveReqVO req);
    void quickGrant(@NotNull @Valid AiAgentKnowledgeQuickGrantReqVO req);
}
