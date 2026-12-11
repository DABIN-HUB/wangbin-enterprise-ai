package cn.iocoder.yudao.module.enterpriseai.service.agent;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
public interface AiAgentToolService {
    AiAgentToolListRespVO list(@NotNull @Positive Long agentId);
    void save(@NotNull @Valid AiAgentToolSaveReqVO req);
}
