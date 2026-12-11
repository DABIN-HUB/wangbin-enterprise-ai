package cn.iocoder.yudao.module.enterpriseai.enums;

/**
 * 企业 AI 功能权限标识，与独立菜单配置一致；资源操作仍需校验当前用户的资源动作及管理范围。
 */
public interface AiPermissionConstants {

    // ========== 助手 ==========
    String AGENT_USE = "enterprise-ai:agent:use";
    String AGENT_QUERY = "enterprise-ai:agent:query";
    String AGENT_CREATE = "enterprise-ai:agent:create";
    String AGENT_UPDATE = "enterprise-ai:agent:update";
    String AGENT_DELETE = "enterprise-ai:agent:delete";
    String AGENT_GRANT = "enterprise-ai:agent:grant";

    // ========== 知识库 ==========
    String KNOWLEDGE_QUERY = "enterprise-ai:knowledge:query";
    String KNOWLEDGE_CREATE = "enterprise-ai:knowledge:create";
    String KNOWLEDGE_UPDATE = "enterprise-ai:knowledge:update";
    String KNOWLEDGE_DELETE = "enterprise-ai:knowledge:delete";
    String KNOWLEDGE_GRANT = "enterprise-ai:knowledge:grant";
    String KNOWLEDGE_RETRIEVE = "enterprise-ai:knowledge:retrieve";

    // ========== 文档 ==========
    String KNOWLEDGE_DOCUMENT_QUERY = "enterprise-ai:knowledge-document:query";
    String KNOWLEDGE_DOCUMENT_UPLOAD = "enterprise-ai:knowledge-document:upload";
    String KNOWLEDGE_DOCUMENT_UPDATE = "enterprise-ai:knowledge-document:update";
    String KNOWLEDGE_DOCUMENT_PARSE = "enterprise-ai:knowledge-document:parse";
    String KNOWLEDGE_DOCUMENT_DELETE = "enterprise-ai:knowledge-document:delete";
    String KNOWLEDGE_DOCUMENT_DOWNLOAD = "enterprise-ai:knowledge-document:download";

    // ========== 切片 ==========
    String KNOWLEDGE_CHUNK_QUERY = "enterprise-ai:knowledge-chunk:query";
    String KNOWLEDGE_CHUNK_CREATE = "enterprise-ai:knowledge-chunk:create";
    String KNOWLEDGE_CHUNK_UPDATE = "enterprise-ai:knowledge-chunk:update";
    String KNOWLEDGE_CHUNK_DELETE = "enterprise-ai:knowledge-chunk:delete";
    String KNOWLEDGE_CHUNK_ENABLE = "enterprise-ai:knowledge-chunk:enable";

    // ========== RAGFlow 配置 ==========
    String RAGFLOW_CONFIG = "enterprise-ai:ragflow:config";

    // ========== 模型 ==========
    String MODEL_QUERY = "enterprise-ai:model:query";
    String MODEL_CREATE = "enterprise-ai:model:create";
    String MODEL_UPDATE = "enterprise-ai:model:update";
    String MODEL_DELETE = "enterprise-ai:model:delete";

    // ========== 模型供应商 ==========
    String MODEL_PROVIDER_QUERY = "enterprise-ai:model-provider:query";
    String MODEL_PROVIDER_CREATE = "enterprise-ai:model-provider:create";
    String MODEL_PROVIDER_UPDATE = "enterprise-ai:model-provider:update";
    String MODEL_PROVIDER_DELETE = "enterprise-ai:model-provider:delete";

    // ========== 工具 ==========
    String TOOL_QUERY = "enterprise-ai:tool:query";
    String TOOL_UPDATE = "enterprise-ai:tool:update";
    String TOOL_GRANT = "enterprise-ai:tool:grant";
    String TOOL_USE = "enterprise-ai:tool:use";

    // ========== 会话 ==========
    String SESSION_USE = "enterprise-ai:session:use";
    String SESSION_QUERY = "enterprise-ai:session:query";

    // ========== 运营 ==========
    String REQUEST_LOG_QUERY = "enterprise-ai:request-log:query";
    String USAGE_QUERY = "enterprise-ai:usage:query";
    String FEEDBACK_QUERY = "enterprise-ai:feedback:query";

}
