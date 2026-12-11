package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public interface AiSessionService {
    Long create(@NotNull @Valid AiSessionCreateReqVO req);
    PageResult<AiSessionMyRespVO> myList(@NotNull @Positive Long agentId, @Min(1) int pageNo, @Min(1) @Max(100) int pageSize);
    List<AiSessionMyRespVO> myRecentList(@Min(1) @Max(20) int limit);
    PageResult<AiSessionMyRespVO> unavailablePage(@Min(1) int pageNo, @Min(1) @Max(100) int pageSize);
    AiSessionMyRespVO get(@NotNull @Positive Long id);
    void update(@NotNull @Valid AiSessionUpdateReqVO req);
    void delete(@NotNull @Positive Long id);
}
