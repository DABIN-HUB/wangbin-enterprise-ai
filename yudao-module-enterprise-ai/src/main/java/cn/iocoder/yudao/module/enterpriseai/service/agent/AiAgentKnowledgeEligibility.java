package cn.iocoder.yudao.module.enterpriseai.service.agent;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiRagflowConfigDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.AiKnowledgeTaskMapper;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowApiVersion;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowSettings;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowParserConfigService;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Objects;

/** Local publication/binding eligibility, independent of any actor's ACLs. No remote calls. */
@Component
public class AiAgentKnowledgeEligibility {
    @Resource private RagflowSettings settings;
    @Resource private AiKnowledgeTaskMapper tasks;

    boolean configAvailable(AiRagflowConfigDO config) {
        if (config == null || !Objects.equals(config.getStatus(), 0) || !Boolean.TRUE.equals(config.getHasKey())
                || !RagflowApiVersion.VERSION.equals(config.getApiVersion()) || config.getRevision() == null
                || config.getRemoteOwnerId() == null || !config.getRemoteOwnerId().matches("[A-Za-z0-9_-]{1,128}")) return false;
        try {
            settings.requireAllowedUrl(config.getBaseUrl());
            RagflowSettings.validateTimeouts(config.getConnectTimeoutMs(), config.getReadTimeoutMs());
            return true;
        } catch (ServiceException ex) { return false; }
    }

    /** During a mutation the caller holds the config and exact knowledge row locks. */
    boolean available(AiRagflowConfigDO config, AiKnowledgeDO kb) {
        return configAvailable(config) && kb != null && Objects.equals(kb.getTenantId(), config.getTenantId())
                && Objects.equals(kb.getStatus(), 0) && "READY".equals(kb.getSyncStatus())
                && Objects.equals(kb.getRagflowConfigId(), config.getId())
                && kb.getRagflowDatasetId() != null && kb.getRagflowDatasetId().matches("[A-Za-z0-9_-]{1,128}")
                && RagflowParserConfigService.validEmbedding(kb.getRagflowEmbeddingModel())
                && !tasks.hasDeleteIntent(kb.getTenantId(), kb.getId(), false);
    }

    boolean validOverlay(AiKnowledgeDO kb, RagflowRetrievalConfig agent, RagflowRetrievalConfig binding) {
        if (kb == null) return false;
        try {
            return RagflowRetrievalConfig.merge(kb.getRagflowRetrievalConfig(), agent, binding).complete();
        } catch (IllegalArgumentException ex) { return false; }
    }

    public boolean eligible(AiRagflowConfigDO config, AiKnowledgeDO kb, RagflowRetrievalConfig agent,
                     RagflowRetrievalConfig binding) {
        return available(config, kb) && validOverlay(kb, agent, binding);
    }
}
