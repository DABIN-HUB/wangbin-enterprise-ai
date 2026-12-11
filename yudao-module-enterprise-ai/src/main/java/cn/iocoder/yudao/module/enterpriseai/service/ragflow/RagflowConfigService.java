package cn.iocoder.yudao.module.enterpriseai.service.ragflow;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow.vo.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowConnection;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.RagflowDatasetDTO;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;

public interface RagflowConfigService {
    AiRagflowConfigRespVO get();
    void save(AiRagflowConfigSaveReqVO req);
    AiRagflowCapabilitiesRespVO capabilities();
    /** Internal only. Caller must authorize local resources, and pass current persisted config ID/revision. */
    RagflowConnection resolve(AiAccessContext ctx, Long configId, Long revision);
    /** T08/T09: invoke from reference-write transaction before any task/mapping writes. No remote IO under lock. */
    void lockForReference(AiAccessContext ctx, Long configId, Long revision);
    /** T09: in the same locked mapping transaction, verify a private dataset result before storing its mapping. */
    void bindOwner(AiAccessContext ctx, Long configId, Long revision, String expectedDatasetId, RagflowDatasetDTO dataset);
}
