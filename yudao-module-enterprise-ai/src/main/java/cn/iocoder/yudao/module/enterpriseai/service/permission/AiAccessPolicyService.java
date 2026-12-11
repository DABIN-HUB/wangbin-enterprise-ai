package cn.iocoder.yudao.module.enterpriseai.service.permission;

import cn.iocoder.yudao.module.enterpriseai.enums.permission.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope;
import java.util.List;
import java.util.Set;

public interface AiAccessPolicyService {
    /** HTTP 使用当前认证用户。worker 仅传持久化会话的真实用户，须在原租户上下文中执行。 */
    AiAccessContext context(Long userId);
    AiAccessContext context();
    void requireFunction(AiAccessContext ctx, String permission);
    void requireAnyFunction(AiAccessContext ctx, String... permissions);
    boolean canAgent(AiAccessContext ctx, Long agentId, AiAgentActionEnum action);
    AiAgentDO requireAgent(AiAccessContext ctx, Long agentId, AiAgentActionEnum action);
    boolean canKnowledge(AiAccessContext ctx, Long knowledgeId, AiKnowledgeActionEnum action);
    AiKnowledgeDO requireKnowledge(AiAccessContext ctx, Long knowledgeId, AiKnowledgeActionEnum action);
    void requireManagementScope(AiAccessContext ctx, Long ownerDeptId, Long ownerUserId);
    Set<Long> listAgentIds(AiAccessContext ctx, AiAgentActionEnum action);
    Set<Long> listKnowledgeIds(AiAccessContext ctx, AiKnowledgeActionEnum action);
    Set<Long> listToolIds(AiAccessContext ctx);
    boolean canTool(AiAccessContext ctx, Long toolId);
    AiToolDO requireTool(AiAccessContext ctx, Long toolId);
    /** 工具配置及 ACL 已按真实 registry 核验；实际执行仍须由 T19 provider 检查轮次、模型及业务资源。 */
    AiToolDO requireBoundTool(AiAccessContext ctx, Long agentId, Long toolId);
    Set<String> agentCapabilities(AiAccessContext ctx, Long agentId);
    Set<String> knowledgeCapabilities(AiAccessContext ctx, Long knowledgeId);
    Set<String> toolCapabilities(AiAccessContext ctx, Long toolId);
    RetrievalScope resolveRetrievalScope(AiAccessContext ctx, Long agentId, List<Long> selectedIds);
    RetrievalScope resolveManagementRetrievalScope(AiAccessContext ctx, Long knowledgeId);
    /** Recheck only the original accepted resources; newly eligible documents are never added. */
    void recheckRetrievalScope(AiAccessContext ctx, RetrievalScope accepted);
}
