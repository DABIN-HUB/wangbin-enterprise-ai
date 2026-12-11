package cn.iocoder.yudao.module.enterpriseai.service.model;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.ai.chat.model.ChatModel;
import java.util.List;

public interface AiModelService {
    Long create(@NotNull @Valid AiModelSaveReqVO req);
    void update(@NotNull @Valid AiModelSaveReqVO req);
    void delete(@NotNull @Positive Long id);
    void setDefault(@NotNull @Positive Long id);
    AiModelRespVO get(@NotNull @Positive Long id);
    PageResult<AiModelRespVO> page(@NotNull @Valid AiModelPageReqVO req);
    List<AiModelSimpleRespVO> simpleList();
    /** Agent editor: independent function gate, same non-secret model projection. */
    List<AiModelSimpleRespVO> agentOptions();

    /** 管理端有效默认配置；没有可用默认时返回 null，不作为助手调用的回退。 */
    AiModelSimpleRespVO getDefault();

    /** T16: 必须在助手写事务中先锁定模型及供应商，再使用返回的真实配对保存助手。 */
    AiModelDO lockForAgentBinding(@NotNull @Positive Long modelId);

    /** 每次调用依据真实助手绑定重新授权、选择；不接收员工指定的模型编号。 */
    ChatModel getChatModel(@NotNull @Positive Long agentId, boolean requireStreaming, boolean requireTools);

    /** Worker 仅能传已持久化会话的可信身份，并在对应租户上下文中执行。 */
    ChatModel getChatModel(@NotNull AiAccessContext context, @NotNull @Positive Long agentId,
                           boolean requireStreaming, boolean requireTools);
}
