package cn.iocoder.yudao.module.enterpriseai.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * 企业 AI 业务错误码，使用独立的 1-061-000-000 段。
 * 对外提示不携带未授权资源名称、远端异常、连接地址或密钥。
 */
public interface ErrorCodeConstants {

    ErrorCode RESOURCE_NOT_AVAILABLE = new ErrorCode(1_061_000_000, "资源不可用");
    ErrorCode RESOURCE_ACCESS_DENIED = new ErrorCode(1_061_000_001, "无权执行该操作");
    ErrorCode CONFIG_NOT_EXISTS = new ErrorCode(1_061_000_002, "所需配置缺失或不可用，请联系管理员");
    ErrorCode RESOURCE_IN_USE = new ErrorCode(1_061_000_003, "资源已被引用，暂不能删除");
    ErrorCode SYNC_FAILED = new ErrorCode(1_061_000_004, "远端同步失败");
    ErrorCode SYNC_UNKNOWN = new ErrorCode(1_061_000_005, "远端同步结果未知，请先核对状态");
    ErrorCode PARSE_NOT_AVAILABLE = new ErrorCode(1_061_000_006, "文档解析未就绪或不可用");
    ErrorCode MODEL_CAPABILITY_NOT_SUPPORTED = new ErrorCode(1_061_000_007, "模型能力不满足当前操作要求");
    ErrorCode REQUEST_DUPLICATE = new ErrorCode(1_061_000_008, "请求编号已被使用且请求参数不一致");
    ErrorCode MESSAGE_GENERATING = new ErrorCode(1_061_000_009, "当前会话正在生成回复，请稍后再试");
    ErrorCode MESSAGE_ACCESS_RESTRICTED = new ErrorCode(1_061_000_010, "消息访问权限已失效或无法验证");
    ErrorCode RETRIEVAL_CONFIG_INVALID = new ErrorCode(1_061_000_011, "检索配置不合法");
    ErrorCode RETRIEVAL_SCOPE_INVALID = new ErrorCode(1_061_000_012, "所选检索范围不可用");
    ErrorCode EVIDENCE_DEPENDENCY_INVALID = new ErrorCode(1_061_000_013, "证据来源依赖缺失或无法验证");
    ErrorCode MODEL_PROVIDER_CONFIG_INVALID = new ErrorCode(1_061_000_014, "模型供应商配置不合法或凭据不可用");
    ErrorCode MODEL_PROVIDER_REVISION_CONFLICT = new ErrorCode(1_061_000_015, "模型供应商配置已变化，请刷新后重试");
    ErrorCode MODEL_CALL_FAILED = new ErrorCode(1_061_000_016, "模型调用失败，请联系管理员");
    ErrorCode MODEL_CONFIG_INVALID = new ErrorCode(1_061_000_017, "模型配置不合法或供应商不可用");
    ErrorCode MODEL_ALREADY_EXISTS = new ErrorCode(1_061_000_018, "该供应商下的模型标识已存在");
    ErrorCode MODEL_WRITE_CONFLICT = new ErrorCode(1_061_000_019, "模型配置已变化或存在并发操作，请刷新后重试");
    ErrorCode MODEL_PROVIDER_REFERENCED = new ErrorCode(1_061_000_020, "模型已被助手引用，不能更换供应商");
    ErrorCode RAGFLOW_CONFIG_INVALID = new ErrorCode(1_061_000_021, "RAGFlow 配置不合法或凭据不可用");
    ErrorCode RAGFLOW_CONFIG_CONFLICT = new ErrorCode(1_061_000_022, "RAGFlow 配置或引用已变化，请刷新后重试");
    ErrorCode RAGFLOW_CONFIG_LOCKED = new ErrorCode(1_061_000_023, "RAGFlow 配置已有引用或未完成任务，无法安全变更连接或凭据");
    ErrorCode RAGFLOW_OWNER_UNVERIFIED = new ErrorCode(1_061_000_024, "无法确认新凭据仍属于已映射私有知识库");
    ErrorCode TASK_CONFLICT = new ErrorCode(1_061_000_025, "任务当前状态或资源版本不允许该操作，请刷新后核对");
    ErrorCode KNOWLEDGE_CONFIG_INVALID = new ErrorCode(1_061_000_026, "知识库配置不合法");
    ErrorCode EMBEDDING_CHANGE_NOT_ALLOWED = new ErrorCode(1_061_000_027, "仅已确认的空知识库可更换 Embedding；请新建知识库并重新导入文档");

    ErrorCode DOCUMENT_FILE_INVALID = new ErrorCode(1_061_000_028, "文件类型、名称、大小或内容不符合上传策略");
    ErrorCode DOCUMENT_CONFIG_INVALID = new ErrorCode(1_061_000_029, "文档元数据或解析配置不合法");
    ErrorCode AGENT_CONFIG_INVALID = new ErrorCode(1_061_000_030, "助手配置不合法");
    ErrorCode AGENT_REVISION_CONFLICT = new ErrorCode(1_061_000_031, "助手配置已变化或存在并发操作，请刷新后重试");
    ErrorCode TOOL_CONFIG_INVALID = new ErrorCode(1_061_000_033, "工具配置不合法");
    ErrorCode TOOL_REVISION_CONFLICT = new ErrorCode(1_061_000_034, "工具配置已变化，请刷新后重试");
    ErrorCode AGENT_PUBLISH_NOT_AVAILABLE = new ErrorCode(1_061_000_032, "助手发布条件未满足，请检查模型、策略及知识库配置");
    ErrorCode SESSION_CONFIG_INVALID = new ErrorCode(1_061_000_035, "会话参数不合法");
    ErrorCode SESSION_REVISION_CONFLICT = new ErrorCode(1_061_000_036, "会话或消息状态已变化，请刷新后重试");
    ErrorCode MESSAGE_CONFIG_INVALID = new ErrorCode(1_061_000_037, "消息参数不合法");

    ErrorCode STREAM_RECOVERY_REQUIRED = new ErrorCode(1_061_000_038, "无法安全续传，请刷新本人消息历史");
}
