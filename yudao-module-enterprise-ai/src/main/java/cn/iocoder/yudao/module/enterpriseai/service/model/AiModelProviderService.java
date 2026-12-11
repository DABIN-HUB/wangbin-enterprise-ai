package cn.iocoder.yudao.module.enterpriseai.service.model;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.provider.*;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public interface AiModelProviderService {
    Long create(@NotNull @Valid AiModelProviderSaveReqVO req);
    void update(@NotNull @Valid AiModelProviderSaveReqVO req);
    void delete(@NotNull @Positive Long id);
    AiModelProviderRespVO get(@NotNull @Positive Long id);
    PageResult<AiModelProviderRespVO> page(@NotNull @Valid AiModelProviderPageReqVO req);
    List<AiModelProviderSimpleRespVO> simpleList();
}
