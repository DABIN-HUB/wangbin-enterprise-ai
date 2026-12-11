package cn.iocoder.yudao.module.enterpriseai.service.agent;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

public interface AiAgentService {
    Long create(@NotNull @Valid AiAgentSaveReqVO req);
    void update(@NotNull @Valid AiAgentSaveReqVO req);
    AiAgentRespVO get(@NotNull @Positive Long id);
    PageResult<AiAgentRespVO> page(@NotNull @Valid AiAgentPageReqVO req, boolean mine);
    List<AiAgentSimpleRespVO> simpleList();
    List<AiAgentUseRespVO> myList();
    /** Internal T17/T21 eligibility for an authorized agent snapshot; no model call or management permission. */
    AiModelDO usableModel(AiAccessContext actor, AiAgentDO agent);
    void delete(@NotNull @Positive Long id, @NotNull @PositiveOrZero Long revision);
    void updateStatus(@NotNull @Valid AiAgentStatusReqVO req);
    AiAgentCreateOptionsRespVO createOptions();
}
