package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import java.util.List;

/** No remote IDs, hidden relationship counts or knowledge content. */
public record AiAgentKnowledgeListRespVO(Long agentId, Long revision, boolean canSave, String saveUnavailableReason,
                                        List<Binding> bindings, List<GrantableKnowledge> grantableKnowledge) {
    public record Binding(Long knowledgeId, String name, Integer status, Integer knowledgeStatus, String syncStatus,
                          Integer sort, RagflowRetrievalConfig retrievalConfig, boolean bindable) {}
    public record GrantableKnowledge(Long knowledgeId, String name) {}
}
