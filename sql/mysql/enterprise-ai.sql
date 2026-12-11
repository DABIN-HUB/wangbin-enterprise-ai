-- 企业 AI 平台：独立模块 yudao-module-enterprise-ai 自主设计的业务表及菜单权限，不是官方 SQL。
-- MySQL 8.2，T01—T30 最终首次安装增量 SQL；在 ruoyi-vue-pro.sql 初始化后的数据库上执行一次。
-- 不适用于任意历史版本的原地升级；已有企业 AI 表或菜单时须先单独核对实际版本及迁移方案。
-- 全部 18 张表使用 eai_ 前缀，不依赖或修改原 AI 模块业务表；不包含旧数据迁移或兼容字段。
-- 仅初始化独立菜单及功能权限，不初始化角色授权、资源 ACL 或密钥；不建本地向量/切片、创作、MCP、Skills、记忆等独立表。
-- 业务字段由新模块的 TenantBaseDO、Service 和权限校验维护。DDL 本身不实施租户授权或凭据加密。
-- ACL、绑定、反馈等唯一关系通过状态撤销/恢复，不重复插入；业务引用及软删除由 Service 校验，不做级联物理删除。
-- 业务状态、动作、类型及能力由独立模块 Java 契约和前端枚举维护，不初始化 system_dict 数据。

SET NAMES utf8mb4;

-- 模型供应商；密钥列容纳加密密文，headers 使用 JSON 对象格式。
CREATE TABLE `eai_model_provider` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NOT NULL COMMENT '供应商名称',
  `avatar` varchar(512) NULL DEFAULT NULL COMMENT '头像',
  `api_key` text NOT NULL COMMENT 'API 密钥（框架加密密文）',
  `platform` varchar(64) NOT NULL COMMENT '模型平台',
  `url` varchar(1024) NULL DEFAULT NULL COMMENT 'API 地址',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `headers` json NULL COMMENT '非秘密请求头（组织和项目）',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '配置修订号',
  `remark` varchar(512) NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_platform_status` (`tenant_id`, `platform`, `status`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 模型供应商';

-- 模型；导入模型可缺省对话参数，输入模态使用 JSON 数组。
CREATE TABLE `eai_model` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `provider_id` bigint NOT NULL COMMENT '供应商编号',
  `name` varchar(255) NOT NULL COMMENT '模型名称',
  `description` varchar(255) NULL DEFAULT NULL COMMENT '模型简介',
  `icon_url` varchar(1024) NULL DEFAULT NULL COMMENT '模型图标地址',
  `model` varchar(255) COLLATE utf8mb4_bin NOT NULL COMMENT '模型标识',
  `platform` varchar(64) NOT NULL COMMENT '模型平台',
  `type` int NOT NULL COMMENT '模型类型，1 对话',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序值',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `temperature` double NULL DEFAULT NULL COMMENT '温度参数',
  `max_tokens` int NULL DEFAULT NULL COMMENT '单条回复最大 Token 数',
  `input_modalities` json NULL COMMENT '输入模态数组',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '运行参数版本栅栏',
  `supports_streaming` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否支持流式输出',
  `supports_tools` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否支持工具调用',
  `is_default` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否企业默认对话模型',
  `context_token_limit` int NULL DEFAULT NULL COMMENT '上下文 Token 上限',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  -- 仅未删除的供应商/模型组合唯一；逻辑删除后允许重新导入。
  UNIQUE KEY `uk_tenant_provider_model` (`tenant_id`, `provider_id`, `model`, (CASE WHEN `deleted` = b'0' THEN 1 ELSE NULL END)),
  -- MySQL 函数索引利用 NULL 可重复，限制每租户至多一个启用且未删除的默认对话模型（CHAT=1）。
  UNIQUE KEY `uk_tenant_default_chat` (`tenant_id`, (CASE WHEN `deleted` = b'0' AND `type` = 1 AND `status` = 0 AND `is_default` = b'1' THEN 1 ELSE NULL END)),
  KEY `idx_tenant_type_status_sort` (`tenant_id`, `type`, `status`, `deleted`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 模型';

-- T07：每租户一份配置，密钥清除时可空，但启用条件由 Service 校验。
CREATE TABLE `eai_ragflow_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(100) NOT NULL COMMENT '配置名称',
  `base_url` varchar(512) NOT NULL COMMENT 'RAGFlow 服务基址',
  `encrypted_api_key` text NULL COMMENT 'API 密钥密文',
  `api_version` varchar(32) NOT NULL COMMENT 'API 版本',
  `workspace_label` varchar(128) NULL DEFAULT NULL COMMENT '工作空间标签',
  `remote_owner_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '已验证的远端私有数据集归属',
  `connect_timeout_ms` int NOT NULL COMMENT '连接超时毫秒数',
  `read_timeout_ms` int NOT NULL COMMENT '读取超时毫秒数',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '配置修订号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant` (`tenant_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI RAGFlow 企业连接配置';

-- 知识库；解析、向量和检索由 RAGFlow 管理，本地维护业务元数据及远端映射。
CREATE TABLE `eai_knowledge` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(100) NOT NULL COMMENT '知识库名称',
  `description` varchar(500) NULL DEFAULT NULL COMMENT '描述',
  `avatar` varchar(512) NULL DEFAULT NULL COMMENT '头像',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `user_id` bigint NOT NULL COMMENT '负责人用户编号',
  `owner_dept_id` bigint NULL DEFAULT NULL COMMENT '归属部门编号',
  `category` varchar(64) NULL DEFAULT NULL COMMENT '知识库分类',
  `tags` json NULL COMMENT '标签数组',
  `ragflow_config_id` bigint NULL DEFAULT NULL COMMENT 'RAGFlow 配置编号',
  `ragflow_dataset_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '远端数据集标识',
  `ragflow_embedding_model` varchar(255) NULL DEFAULT NULL COMMENT '远端向量模型标识',
  `ragflow_parser_type` varchar(64) NULL DEFAULT NULL COMMENT '远端解析类型',
  `ragflow_parser_config` json NULL COMMENT '远端解析配置',
  `ragflow_retrieval_config` json NULL COMMENT '远端检索配置',
  `sync_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '远端同步状态',
  `sync_error` varchar(500) NULL DEFAULT NULL COMMENT '脱敏同步错误',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '资源修订号',
  `document_count` int NOT NULL DEFAULT 0 COMMENT '文档数',
  `chunk_count` int NOT NULL DEFAULT 0 COMMENT '分段数',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_dataset` (`ragflow_config_id`, `ragflow_dataset_id`),
  KEY `idx_tenant_owner` (`tenant_id`, `user_id`, `deleted`),
  KEY `idx_tenant_department` (`tenant_id`, `owner_dept_id`, `deleted`),
  KEY `idx_tenant_status_sync` (`tenant_id`, `status`, `sync_status`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 知识库';

-- 文档；只保存业务元数据、远端映射及解析状态，原文和分段由 RAGFlow 管理。
CREATE TABLE `eai_knowledge_document` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `knowledge_id` bigint NOT NULL COMMENT '知识库编号',
  `name` varchar(255) NOT NULL COMMENT '文档名称',
  `chunk_count` int NOT NULL DEFAULT 0 COMMENT '文档分段数',
  `file_type` varchar(128) NULL DEFAULT NULL COMMENT '文件格式',
  `file_size` bigint NULL DEFAULT NULL COMMENT '文件字节数，未知为空',
  `ragflow_document_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '远端文档标识',
  `uploader_id` bigint NULL DEFAULT NULL COMMENT '上传用户编号',
  `pending_name` varchar(255) NULL DEFAULT NULL COMMENT '待替换文件名',
  `pending_file_type` varchar(128) NULL DEFAULT NULL COMMENT '待替换文件格式',
  `pending_file_size` bigint NULL DEFAULT NULL COMMENT '待替换文件大小',
  `pending_mime_type` varchar(128) NULL DEFAULT NULL COMMENT '待替换文件 MIME',
  `mime_type` varchar(128) NULL DEFAULT NULL COMMENT '文件 MIME 类型',
  `ragflow_parser_type` varchar(64) NULL DEFAULT NULL COMMENT '文档解析类型覆盖',
  `ragflow_parser_config` json NULL COMMENT '文档解析配置覆盖',
  `parse_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '远端解析状态',
  `parse_progress` decimal(5,2) NOT NULL DEFAULT 0.00 COMMENT '解析进度百分比',
  `parse_message` varchar(500) NULL DEFAULT NULL COMMENT '脱敏解析消息',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `metadata` json NULL COMMENT '业务元数据',
  `version` int NOT NULL DEFAULT 1 COMMENT '文档内容版本',
  `sync_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '远端同步状态',
  `sync_error` varchar(500) NULL DEFAULT NULL COMMENT '脱敏同步错误',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '资源修订号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_knowledge_document` (`tenant_id`, `knowledge_id`, `ragflow_document_id`),
  KEY `idx_tenant_knowledge_parse` (`tenant_id`, `knowledge_id`, `deleted`, `status`, `sync_status`, `parse_status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 知识库文档';

-- T08：记录数据集/文档操作、真实调用主体和租约，不保存上传正文或密钥。
CREATE TABLE `eai_knowledge_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `knowledge_id` bigint NOT NULL COMMENT '知识库编号',
  `document_id` bigint NULL DEFAULT NULL COMMENT '文档编号，库级任务为空',
  `config_id` bigint NOT NULL COMMENT 'RAGFlow 配置编号',
  `config_revision` bigint NOT NULL COMMENT '接受任务时固定的配置修订号',
  `operation` varchar(32) NOT NULL COMMENT '操作类型',
  `request_key` varchar(64) COLLATE utf8mb4_bin NOT NULL COMMENT '幂等请求标识',
  `actor_user_id` bigint NOT NULL COMMENT '操作用户编号',
  `target_revision` bigint NOT NULL COMMENT '目标资源修订号',
  `remote_dataset_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '远端数据集标识',
  `remote_document_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '远端文档标识',
  `source_task_id` bigint NULL DEFAULT NULL COMMENT '内部前驱任务编号',
  `result_document_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '上传确认的新映射',
  `task_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '任务状态',
  `retry_count` int NOT NULL DEFAULT 0 COMMENT '重试次数',
  `next_run_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下次可执行时间',
  `lease_until` datetime NULL DEFAULT NULL COMMENT '租约截止时间',
  `lease_token` varchar(64) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '租约标识',
  `request_meta` json NULL COMMENT '非敏感请求元数据',
  `parse_baseline` varchar(16) NULL DEFAULT NULL COMMENT '解析写入前状态及新映射证据',
  `parse_run_proven` bit(1) NOT NULL DEFAULT b'0' COMMENT '当前解析代次已证实',
  `observation_count` int NOT NULL DEFAULT 0 COMMENT '本轮有界观测次数',
  `chunk_count_pending` bit(1) NOT NULL DEFAULT b'0' COMMENT 'T15 写入确认后待只读核对分段总数',
  `error_code` varchar(64) NULL DEFAULT NULL COMMENT '错误编码',
  `error_message` varchar(500) NULL DEFAULT NULL COMMENT '脱敏错误摘要',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_request` (`tenant_id`, `request_key`),
  UNIQUE KEY `uk_tenant_task_source` (`tenant_id`, `source_task_id`),
  KEY `idx_tenant_dispatch` (`tenant_id`, `task_status`, `deleted`, `next_run_time`),
  KEY `idx_tenant_lease` (`tenant_id`, `task_status`, `deleted`, `lease_until`),
  KEY `idx_tenant_resource` (`tenant_id`, `knowledge_id`, `document_id`, `task_status`, `deleted`),
  KEY `idx_tenant_config_task` (`tenant_id`, `config_id`, `deleted`, `task_status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 知识库远端操作任务';

-- 助手；资源授权和知识库/工具绑定由 ACL 与关系表维护。
CREATE TABLE `eai_agent` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `code` varchar(64) COLLATE utf8mb4_bin NOT NULL COMMENT '服务端生成的助手稳定标识',
  `name` varchar(64) NOT NULL COMMENT '名称',
  `description` varchar(500) NULL DEFAULT NULL COMMENT '描述',
  `avatar` varchar(1024) NULL DEFAULT NULL COMMENT '头像',
  `category` varchar(64) NULL DEFAULT NULL COMMENT '助手业务分类',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `user_id` bigint NOT NULL COMMENT '负责人用户编号',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `system_prompt` text NULL COMMENT '系统指令',
  `provider_id` bigint NOT NULL COMMENT '默认供应商编号',
  `model_id` bigint NOT NULL COMMENT '默认模型编号',
  `temperature` double NULL DEFAULT NULL COMMENT '温度参数覆盖',
  `max_tokens` int NULL DEFAULT NULL COMMENT '最大 Token 数覆盖',
  `welcome_message` varchar(500) NULL DEFAULT NULL COMMENT '欢迎语',
  `preset_questions` json NULL COMMENT '预设问题数组',
  `knowledge_enabled` bit(1) NOT NULL DEFAULT b'0' COMMENT '知识检索开关',
  `owner_dept_id` bigint NULL DEFAULT NULL COMMENT '归属部门编号',
  `answer_mode` varchar(32) NOT NULL DEFAULT 'KNOWLEDGE_ONLY' COMMENT '回答模式',
  `context_max_messages` int NULL DEFAULT NULL COMMENT '历史消息数量预算',
  `context_token_budget` int NULL DEFAULT NULL COMMENT '上下文 Token 预算',
  `ragflow_retrieval_config` json NULL COMMENT '助手检索配置覆盖',
  `tool_enabled` bit(1) NOT NULL DEFAULT b'0' COMMENT '工具调用开关',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '资源修订号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_code` (`tenant_id`, `code`),
  KEY `idx_tenant_owner` (`tenant_id`, `user_id`, `deleted`),
  KEY `idx_tenant_department` (`tenant_id`, `owner_dept_id`, `deleted`),
  KEY `idx_tenant_status_sort` (`tenant_id`, `status`, `deleted`, `sort`),
  KEY `idx_model` (`model_id`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 助手';

-- 仅注册代码中已有工具，配置 JSON 不存可执行逻辑。
CREATE TABLE `eai_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) COLLATE utf8mb4_bin NOT NULL COMMENT '工具稳定代码',
  `description` text NULL COMMENT '工具描述',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `required_permission` varchar(128) NULL DEFAULT NULL COMMENT '所需功能权限标识',
  `timeout_ms` int NULL DEFAULT NULL COMMENT '执行超时毫秒数',
  `config_json` json NULL COMMENT '保留字段，不参与工具执行',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '工具配置版本',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_name` (`tenant_id`, `name`),
  KEY `idx_tenant_status` (`tenant_id`, `status`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 工具';

-- T03：每资源、主体、动作一条可恢复记录；TENANT 主体编号由 Service 固定为 0。
CREATE TABLE `eai_knowledge_acl` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `knowledge_id` bigint NOT NULL COMMENT '知识库编号',
  `subject_type` varchar(16) NOT NULL COMMENT '主体类型：TENANT/DEPT/ROLE/USER',
  `subject_id` bigint NOT NULL COMMENT '主体编号',
  `include_children` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否包括下级部门',
  `action` varchar(32) NOT NULL COMMENT '知识库授权动作',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '到期时间，空为长期',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `grantor_id` bigint NOT NULL COMMENT '授予用户编号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_resource_subject_action` (`tenant_id`, `knowledge_id`, `subject_type`, `subject_id`, `action`),
  KEY `idx_tenant_subject_action` (`tenant_id`, `subject_type`, `subject_id`, `action`, `status`, `deleted`, `expire_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 知识库资源授权';

CREATE TABLE `eai_agent_acl` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `agent_id` bigint NOT NULL COMMENT '助手编号',
  `subject_type` varchar(16) NOT NULL COMMENT '主体类型：TENANT/DEPT/ROLE/USER',
  `subject_id` bigint NOT NULL COMMENT '主体编号',
  `include_children` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否包括下级部门',
  `action` varchar(32) NOT NULL COMMENT '助手授权动作',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '到期时间，空为长期',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `grantor_id` bigint NOT NULL COMMENT '授予用户编号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_resource_subject_action` (`tenant_id`, `agent_id`, `subject_type`, `subject_id`, `action`),
  KEY `idx_tenant_subject_action` (`tenant_id`, `subject_type`, `subject_id`, `action`, `status`, `deleted`, `expire_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 助手资源授权';

CREATE TABLE `eai_tool_acl` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `tool_id` bigint NOT NULL COMMENT '工具编号',
  `subject_type` varchar(16) NOT NULL COMMENT '主体类型：TENANT/DEPT/ROLE/USER',
  `subject_id` bigint NOT NULL COMMENT '主体编号',
  `include_children` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否包括下级部门',
  `action` varchar(32) NOT NULL COMMENT '工具授权动作',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '到期时间，空为长期',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `grantor_id` bigint NOT NULL COMMENT '授予用户编号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_resource_subject_action` (`tenant_id`, `tool_id`, `subject_type`, `subject_id`, `action`),
  KEY `idx_tenant_subject_action` (`tenant_id`, `subject_type`, `subject_id`, `action`, `status`, `deleted`, `expire_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 工具资源授权';

-- T11/T18：助手知识库多对多关系的权威存储，绑定本身不授予使用权限。
CREATE TABLE `eai_agent_knowledge` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `agent_id` bigint NOT NULL COMMENT '助手编号',
  `knowledge_id` bigint NOT NULL COMMENT '知识库编号',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `retrieval_config` json NULL COMMENT '绑定检索配置覆盖',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_agent_knowledge` (`tenant_id`, `agent_id`, `knowledge_id`),
  KEY `idx_tenant_knowledge_status` (`tenant_id`, `knowledge_id`, `status`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 助手知识库绑定';

-- T19：助手工具多对多关系。
CREATE TABLE `eai_agent_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `agent_id` bigint NOT NULL COMMENT '助手编号',
  `tool_id` bigint NOT NULL COMMENT '工具编号',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：0 启用，1 停用',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_agent_tool` (`tenant_id`, `agent_id`, `tool_id`),
  KEY `idx_tenant_tool_status` (`tenant_id`, `tool_id`, `status`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 助手工具绑定';

-- 会话；Service 在发送消息时刷新 update_time，作为会话最近活动时间。
CREATE TABLE `eai_session` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `agent_id` bigint NOT NULL COMMENT '助手编号',
  `user_id` bigint NOT NULL COMMENT '会话用户编号',
  `title` varchar(50) NOT NULL COMMENT '会话标题',
  `model_id` bigint NULL DEFAULT NULL COMMENT '会话模型编号',
  `pinned` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否置顶',
  `pinned_time` datetime NULL DEFAULT NULL COMMENT '置顶时间',
  `revision` bigint NOT NULL DEFAULT 0 COMMENT '会话元数据版本',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_user_agent_time` (`tenant_id`, `user_id`, `agent_id`, `deleted`, `update_time`),
  KEY `idx_tenant_agent` (`tenant_id`, `agent_id`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 会话';

-- 用户消息及生成中的助手占位都可能未填模型、请求和用量。
-- parts 为 JSON 消息分块；来源及资源依赖由统一证据契约维护。
CREATE TABLE `eai_session_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `session_id` bigint NOT NULL COMMENT '会话编号',
  `role` varchar(16) NOT NULL COMMENT '消息角色',
  `status` int NOT NULL COMMENT '状态：0 生成中，1 完成，2 失败，3 停止',
  `parts` json NOT NULL COMMENT '消息分块数组',
  `model_id` bigint NULL DEFAULT NULL COMMENT '实际模型编号',
  `model` varchar(255) NULL DEFAULT NULL COMMENT '实际模型标识',
  `provider_id` bigint NULL DEFAULT NULL COMMENT '实际模型供应商编号',
  `agent_revision` bigint NULL DEFAULT NULL COMMENT '接受轮次的助手版本栅栏',
  `request_id` varchar(64) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '请求日志标识',
  `request_kind` varchar(16) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '请求种类（SEND/后续重生成）',
  `request_fingerprint` char(64) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '规范化请求 SHA-256 摘要',
  `input_tokens` bigint NULL DEFAULT NULL COMMENT '输入 Token 数，未知为空',
  `output_tokens` bigint NULL DEFAULT NULL COMMENT '输出 Token 数，未知为空',
  `total_tokens` bigint NULL DEFAULT NULL COMMENT '合计 Token 数，未知为空',
  `client_request_id` varchar(64) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '客户端幂等请求标识',
  `scope_knowledge_ids` json NULL COMMENT '用户选库，NULL 自动，空数组不检索',
  `accepted_retrieval_scope` json NULL COMMENT '实际接受的有界授权范围、版本及内部映射（无凭据）',
  `parent_message_id` bigint NULL DEFAULT NULL COMMENT '助手消息对应用户消息编号',
  `attempt_no` int NULL DEFAULT NULL COMMENT '助手回答尝试序号',
  `active_answer` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否生效回答',
  `rewritten_question` text NULL COMMENT '改写问题',
  `intent_type` varchar(32) NULL DEFAULT NULL COMMENT '意图类型',
  `dependency_refs` json NULL COMMENT '实际使用及传递的资源依赖',
  `evidence_version` int NULL DEFAULT NULL COMMENT '证据协议版本，空表示依赖未确认',
  `worker_token` char(36) COLLATE utf8mb4_bin NULL DEFAULT NULL,
  `lease_until` datetime(3) NULL DEFAULT NULL,
  `run_deadline` datetime(3) NULL DEFAULT NULL,
  `provider_revision` bigint NULL DEFAULT NULL,
  `model_signature` text NULL,
  `event_seq` int NOT NULL DEFAULT 0,
  `journal_valid` bit(1) NOT NULL DEFAULT b'1',
  `error_code` varchar(64) NULL DEFAULT NULL COMMENT '业务错误编码',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  `generating_session_id` bigint GENERATED ALWAYS AS (CASE WHEN `deleted` = b'0' AND `role` = 'ASSISTANT' AND `status` = 0 THEN `session_id` ELSE NULL END) STORED COMMENT '仅生成中的助手消息占用会话唯一槽位',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_session_client_request` (`tenant_id`, `session_id`, `client_request_id`),
  UNIQUE KEY `uk_tenant_generating_session` (`tenant_id`, `generating_session_id`),
  UNIQUE KEY `uk_tenant_parent_attempt` (`tenant_id`, `parent_message_id`, `attempt_no`),
  KEY `idx_tenant_session_message` (`tenant_id`, `session_id`, `deleted`, `id`),
  KEY `idx_tenant_session_role_status` (`tenant_id`, `session_id`, `role`, `status`, `deleted`, `id`),
  KEY `idx_eai_expired_deadline` (`tenant_id`, `status`, `deleted`, `run_deadline`),
  KEY `idx_eai_expired_lease` (`tenant_id`, `status`, `deleted`, `lease_until`),
  KEY `idx_tenant_create_time` (`tenant_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 会话消息';

-- T23：统一来源快照，远端切片 ID 是字符串，引用版本不随远端变更覆盖。
CREATE TABLE `eai_session_message_source` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `session_id` bigint NOT NULL COMMENT '会话编号',
  `message_id` bigint NOT NULL COMMENT '消息编号',
  `ref_no` int NOT NULL COMMENT '消息内引用编号',
  `source_type` varchar(16) NOT NULL COMMENT '来源类型：KNOWLEDGE/TOOL',
  `knowledge_id` bigint NULL DEFAULT NULL COMMENT '知识库编号',
  `document_id` bigint NULL DEFAULT NULL COMMENT '文档编号',
  `document_version` int NULL DEFAULT NULL COMMENT '引用文档版本',
  `remote_chunk_id` varchar(128) COLLATE utf8mb4_bin NULL DEFAULT NULL COMMENT '远端分段标识',
  `tool_code` varchar(64) NULL DEFAULT NULL COMMENT '工具稳定代码',
  `title` varchar(255) NOT NULL COMMENT '来源标题',
  `excerpt` text NOT NULL COMMENT '预算内证据摘录',
  `score` decimal(10,6) NULL DEFAULT NULL COMMENT '检索分数，未知为空',
  `location` json NULL COMMENT '来源定位信息',
  `dependency_refs` json NOT NULL COMMENT '来源资源依赖',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_message_ref` (`tenant_id`, `message_id`, `ref_no`),
  KEY `idx_tenant_session` (`tenant_id`, `session_id`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 消息来源快照';

-- T28：一条消息每用户一条反馈，撤销后更新原记录。
CREATE TABLE `eai_session_message_feedback` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `message_id` bigint NOT NULL COMMENT '消息编号',
  `user_id` bigint NOT NULL COMMENT '反馈用户编号',
  `feedback_type` varchar(16) NOT NULL COMMENT '反馈类型：LIKE/DISLIKE',
  `comment` varchar(1000) NULL DEFAULT NULL COMMENT '反馈意见',
  `status` int NOT NULL DEFAULT 0 COMMENT '状态：0 启用，1 停用',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_message_user` (`tenant_id`, `message_id`, `user_id`),
  KEY `idx_tenant_user_time` (`tenant_id`, `user_id`, `deleted`, `create_time`),
  KEY `idx_tenant_feedback_time` (`tenant_id`, `feedback_type`, `status`, `deleted`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 消息反馈';

-- 请求日志，记录实际模型调用及缓存读取 Token；未知用量为空。
CREATE TABLE `eai_request_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `request_id` varchar(64) COLLATE utf8mb4_bin NOT NULL COMMENT '服务端唯一请求标识',
  `user_id` bigint NULL DEFAULT NULL COMMENT '调用用户编号',
  `biz_type` int NOT NULL COMMENT '业务类型',
  `biz_id` bigint NULL DEFAULT NULL COMMENT '业务编号',
  `agent_id` bigint NULL DEFAULT NULL COMMENT '助手编号',
  `session_id` bigint NULL DEFAULT NULL COMMENT '会话编号',
  `provider_id` bigint NULL DEFAULT NULL,
  `model_call_count` int NOT NULL DEFAULT 0,
  `error_code` varchar(64) NULL DEFAULT NULL,
  `platform` varchar(64) NOT NULL COMMENT '模型平台快照',
  `model_id` bigint NOT NULL COMMENT '实际模型编号',
  `model` varchar(255) NOT NULL COMMENT '模型标识快照',
  `status` int NOT NULL COMMENT '状态：10 处理中，20 成功，30 失败，40 取消',
  `error_message` text NULL COMMENT '脱敏请求错误',
  `begin_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `duration` bigint NULL DEFAULT NULL COMMENT '耗时毫秒数',
  `input_tokens` bigint NULL DEFAULT NULL COMMENT '输入 Token 数，未知为空',
  `output_tokens` bigint NULL DEFAULT NULL COMMENT '输出 Token 数，未知为空',
  `total_tokens` bigint NULL DEFAULT NULL COMMENT '合计 Token 数，未知为空',
  `cache_read_input_tokens` bigint NULL DEFAULT NULL COMMENT '缓存读取输入 Token 数，未知为空',
  `response_metadata` json NULL COMMENT '白名单脱敏响应元数据',
  `owner_dept_id` bigint NULL DEFAULT NULL COMMENT '调用时归属部门快照',
  `active_stage` varchar(32) NULL DEFAULT NULL,
  `stage_started_at` datetime(3) NULL DEFAULT NULL,
  `stage_summary` json NULL COMMENT '分阶段状态、耗时及计数，不存正文',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_request` (`tenant_id`, `request_id`),
  KEY `idx_tenant_biz_time` (`tenant_id`, `biz_type`, `deleted`, `begin_time`),
  KEY `idx_tenant_user_time` (`tenant_id`, `user_id`, `deleted`, `begin_time`),
  KEY `idx_tenant_agent_time` (`tenant_id`, `agent_id`, `deleted`, `begin_time`),
  KEY `idx_tenant_model_time` (`tenant_id`, `model_id`, `deleted`, `begin_time`),
  KEY `idx_tenant_department_time` (`tenant_id`, `owner_dept_id`, `deleted`, `begin_time`),
  KEY `idx_tenant_session` (`tenant_id`, `session_id`, `deleted`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 请求日志';

-- T02—T30：独立菜单及按钮权限。仅首次安装执行一次；整段使用同一数据库连接。
-- 菜单类型：1 目录、2 菜单、3 按钮；状态：0 启用、1 停用。
-- 所有已交付的 1 个根目录、3 个子目录、16 个页面和 41 个功能权限均启用；不创建未交付入口。
-- 不修改原 AI 菜单，不添加角色菜单或租户套餐关系；管理员通过现有权限配置显式授予。
START TRANSACTION;

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component_name`, `status`)
VALUES ('企业 AI 平台', 1, 410, 0, '/enterprise-ai', 'tabler:ai', 'EnterpriseAiRoot', 0);
SET @eai_root_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('首页', 2, 10, @eai_root_id, 'home', 'ep:house', 'enterprise-ai/home/index', 'EnterpriseAiHome', 0);

-- 员工工作台（T25/T26）；使用权限与后台管理菜单分开。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('企业智能问答', 2, 20, @eai_root_id, 'session', 'ep:chat-dot-round', 'enterprise-ai/session/my/index', 'EnterpriseAiSessionMy', 0);
SET @eai_session_my_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('会话使用', 'enterprise-ai:session:use', 3, 20, @eai_root_id, 0),
('工具使用', 'enterprise-ai:tool:use', 3, 30, @eai_root_id, 0);

-- T17 独立员工目录已交付。角色菜单选择会过滤停用父级，故按钮放在启用的企业 AI 根目录下。
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('助手使用', 'enterprise-ai:agent:use', 3, 25, @eai_root_id, 0);

-- 助手管理（T16/T17 已交付管理配置、发布与独立员工 USE 目录）。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('助手管理', 2, 30, @eai_root_id, 'agent', 'ep:user', 'enterprise-ai/agent/manager/index', 'EnterpriseAiAgentManager', 0);
SET @eai_agent_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('助手查询', 'enterprise-ai:agent:query', 3, 10, @eai_agent_id, 0),
('助手新增', 'enterprise-ai:agent:create', 3, 20, @eai_agent_id, 0),
('助手修改', 'enterprise-ai:agent:update', 3, 30, @eai_agent_id, 0),
('助手删除', 'enterprise-ai:agent:delete', 3, 40, @eai_agent_id, 0);

-- 知识库及文档（T09/T11/T13—T15/T20）。文档、分段和检索先作为依赖具体资源的详情入口。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component_name`, `status`)
VALUES ('知识库与文档', 1, 40, @eai_root_id, 'knowledge', 'ep:collection', 'EnterpriseAiKnowledgeDirectory', 0);
SET @eai_knowledge_directory_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('知识库管理', 2, 10, @eai_knowledge_directory_id, 'manager', 'ep:folder', 'enterprise-ai/knowledge/manager/index', 'EnterpriseAiKnowledgeManager', 0);
SET @eai_knowledge_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('知识库查询', 'enterprise-ai:knowledge:query', 3, 10, @eai_knowledge_id, 0),
('知识库新增', 'enterprise-ai:knowledge:create', 3, 20, @eai_knowledge_id, 0),
('知识库修改', 'enterprise-ai:knowledge:update', 3, 30, @eai_knowledge_id, 0),
('知识库删除', 'enterprise-ai:knowledge:delete', 3, 40, @eai_knowledge_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`)
VALUES ('文档管理', 2, 20, @eai_knowledge_directory_id, 'document', 'ep:document', 'enterprise-ai/knowledge/my/document/index', 'EnterpriseAiKnowledgeDocument', 0, b'1');
SET @eai_document_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('文档查询', 'enterprise-ai:knowledge-document:query', 3, 10, @eai_document_id, 0),
('文档上传', 'enterprise-ai:knowledge-document:upload', 3, 20, @eai_document_id, 0),
('文档修改', 'enterprise-ai:knowledge-document:update', 3, 30, @eai_document_id, 0),
('文档解析', 'enterprise-ai:knowledge-document:parse', 3, 40, @eai_document_id, 0),
('文档删除', 'enterprise-ai:knowledge-document:delete', 3, 50, @eai_document_id, 0),
('文档下载', 'enterprise-ai:knowledge-document:download', 3, 60, @eai_document_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`)
VALUES ('分段管理', 2, 30, @eai_knowledge_directory_id, 'chunk', 'ep:document-copy', 'enterprise-ai/knowledge/my/chunk/index', 'EnterpriseAiKnowledgeChunk', 0, b'1');
SET @eai_chunk_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('分段查询', 'enterprise-ai:knowledge-chunk:query', 3, 10, @eai_chunk_id, 0),
('分段新增', 'enterprise-ai:knowledge-chunk:create', 3, 20, @eai_chunk_id, 0),
('分段修改', 'enterprise-ai:knowledge-chunk:update', 3, 30, @eai_chunk_id, 0),
('分段删除', 'enterprise-ai:knowledge-chunk:delete', 3, 40, @eai_chunk_id, 0),
('分段启停', 'enterprise-ai:knowledge-chunk:enable', 3, 50, @eai_chunk_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`)
VALUES ('检索验证', 2, 40, @eai_knowledge_directory_id, 'retrieval', 'ep:search', 'enterprise-ai/knowledge/my/retrieval/index', 'EnterpriseAiKnowledgeRetrieval', 0, b'1');
SET @eai_retrieval_id = LAST_INSERT_ID();

-- T20 先于员工工作台交付检索验证，同一功能权限供后续问答复用。
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('知识库检索', 'enterprise-ai:knowledge:retrieve', 3, 10, @eai_retrieval_id, 0);

-- 资源授权（T04/T12/T17/T19）；同一授权权限也用于各资源页面中的授权操作。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('授权管理', 2, 50, @eai_root_id, 'permission', 'ep:lock', 'enterprise-ai/permission/index', 'EnterpriseAiPermission', 0);
SET @eai_permission_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('助手授权', 'enterprise-ai:agent:grant', 3, 10, @eai_permission_id, 0),
('知识库授权', 'enterprise-ai:knowledge:grant', 3, 20, @eai_permission_id, 0),
('工具授权', 'enterprise-ai:tool:grant', 3, 30, @eai_permission_id, 0);

-- 模型管理（T06）。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('模型管理', 2, 60, @eai_root_id, 'model', 'ep:cpu', 'enterprise-ai/model/index', 'EnterpriseAiModel', 0);
SET @eai_model_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('模型查询', 'enterprise-ai:model:query', 3, 10, @eai_model_id, 0),
('模型新增', 'enterprise-ai:model:create', 3, 20, @eai_model_id, 0),
('模型修改', 'enterprise-ai:model:update', 3, 30, @eai_model_id, 0),
('模型删除', 'enterprise-ai:model:delete', 3, 40, @eai_model_id, 0);

-- 系统配置（T05/T07/T19）。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component_name`, `status`)
VALUES ('系统配置', 1, 70, @eai_root_id, 'config', 'ep:setting', 'EnterpriseAiConfigDirectory', 0);
SET @eai_config_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('模型供应商', 2, 10, @eai_config_id, 'model-provider', 'ep:connection', 'enterprise-ai/model/ProviderList', 'EnterpriseAiModelProvider', 0);
SET @eai_provider_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('供应商查询', 'enterprise-ai:model-provider:query', 3, 10, @eai_provider_id, 0),
('供应商新增', 'enterprise-ai:model-provider:create', 3, 20, @eai_provider_id, 0),
('供应商修改', 'enterprise-ai:model-provider:update', 3, 30, @eai_provider_id, 0),
('供应商删除', 'enterprise-ai:model-provider:delete', 3, 40, @eai_provider_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('RAGFlow 配置', 2, 20, @eai_config_id, 'ragflow', 'ep:setting', 'enterprise-ai/ragflow/index', 'EnterpriseAiRagflow', 0);
SET @eai_ragflow_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('RAGFlow 配置管理', 'enterprise-ai:ragflow:config', 3, 10, @eai_ragflow_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('Tools 管理', 2, 30, @eai_config_id, 'tool', 'ep:tools', 'enterprise-ai/tool/index', 'EnterpriseAiTool', 0);
SET @eai_tool_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('工具查询', 'enterprise-ai:tool:query', 3, 10, @eai_tool_id, 0),
('工具修改', 'enterprise-ai:tool:update', 3, 20, @eai_tool_id, 0);

-- 运营管理（T29）。
INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component_name`, `status`)
VALUES ('运营管理', 1, 80, @eai_root_id, 'operations', 'ep:data-analysis', 'EnterpriseAiOperationsDirectory', 0);
SET @eai_operations_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('请求日志', 2, 10, @eai_operations_id, 'request-log', 'ep:document', 'enterprise-ai/requestlog/index', 'EnterpriseAiRequestLog', 0);
SET @eai_request_log_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('请求日志查询', 'enterprise-ai:request-log:query', 3, 10, @eai_request_log_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('用量统计', 2, 20, @eai_operations_id, 'usage', 'ep:trend-charts', 'enterprise-ai/usage/index', 'EnterpriseAiUsage', 0);
SET @eai_usage_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('用量查询', 'enterprise-ai:usage:query', 3, 10, @eai_usage_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('会话运营', 2, 30, @eai_operations_id, 'session', 'ep:chat-line-round', 'enterprise-ai/session/manager/index', 'EnterpriseAiSessionManager', 0);
SET @eai_session_manager_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('会话查询', 'enterprise-ai:session:query', 3, 10, @eai_session_manager_id, 0);

INSERT INTO `system_menu` (`name`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`)
VALUES ('用户反馈', 2, 40, @eai_operations_id, 'feedback', 'ep:chat-line-square', 'enterprise-ai/feedback/index', 'EnterpriseAiFeedback', 0);
SET @eai_feedback_id = LAST_INSERT_ID();

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `status`) VALUES
('反馈查询', 'enterprise-ai:feedback:query', 3, 10, @eai_feedback_id, 0);

-- T08/T24：仅初始化两个业务任务记录；status=1 对应 JobStatusEnum.NORMAL。
-- 部署方通过现有定时任务同步入口注册 Quartz；插入业务记录本身不会注册调度器。
INSERT INTO `infra_job` (`name`, `status`, `handler_name`, `handler_param`, `cron_expression`, `retry_count`, `retry_interval`, `monitor_timeout`)
SELECT '企业AI RAGFlow 任务同步', 1, 'enterpriseAiRagflowTaskSyncJob', NULL, '0/15 * * * * ?', 0, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM `infra_job` WHERE `handler_name` = 'enterpriseAiRagflowTaskSyncJob' AND `deleted` = 0);

INSERT INTO `infra_job` (`name`, `status`, `handler_name`, `handler_param`, `cron_expression`, `retry_count`, `retry_interval`, `monitor_timeout`)
SELECT '企业AI 问答过期清理', 1, 'enterpriseAiRoundExpiryJob', NULL, '0/30 * * * * ?', 0, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM `infra_job` WHERE `handler_name` = 'enterpriseAiRoundExpiryJob' AND `deleted` = 0);

COMMIT;
