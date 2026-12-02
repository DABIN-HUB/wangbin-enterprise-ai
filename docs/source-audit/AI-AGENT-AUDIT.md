# AI Agent 源码专项审查（T00）

审查日期：2026-12-02。产品：StarCore Enterprise AI。结论仅针对用户本地源码快照，非功能验收或安全认证。

## 1. 基线、范围与判定口径

- 后端 `F:/ideaWorkSpace/wangbin-enterprise-ai`，HEAD `d957cce0acec0d61e370a554de6ff415ca7bdf5c`，分支 `docs/t00-source-audit`。审查开始已有未跟踪 `docs/`。
- 前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，分支 `main`，相对跟踪分支 ahead 1。未检出其他版本。
- **实际模块是 `yudao-module-ai1-springai`，不是旧版 `yudao-module-ai`。** 根 `pom.xml:33-54` 显示 JDK 25、Spring Boot 4.1.2，AI reactor 模块默认注释；`yudao-server/pom.xml:104-109` 默认不引入 AI；`yudao-dependencies/pom.xml:98-99,861-876` 固定 `cn.iocoder.spring-ai` BOM `2.1.0-jdk25-preview-20261119`、Alibaba `1.1.2.2-jdk25-20261119`，并管理 TinyFlow。不能把此快照直接称为 JDK17/21 版本；也不能把普通 Spring AI 版本的行为视为该定制预览依赖的运行证明。
- 本文证据路径缩写：`A/` = 后端 `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/`；`T/` = 后端 `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/`；`S` = 后端 `yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql`；`F/` = 前端仓库根。`路径:行号` 为当前本地文件行号，Controller URL 使用源码声明的相对路由，不含部署前缀。
- 完整实现 = 对所述有限能力，静态 Controller/Service/持久化或实际调用链闭合；不等于运行通过。部分实现 = 有基础实现、但距目标仍有实质缺口；未实现 = 本次检索范围未找到目标业务实现（不否定外部依赖可能提供能力）；未验证 = 静态证据不足以判定。所有行的运行验证一律 `NOT_TESTED`。不启动、不编译、不运行测试、不连接外部服务/数据库，不修改原代码。

## 2. 结论摘要

本快照确有 Agent 产品形态：可配置助手、个人助手与市场、会话与历史、模型路由与流式生成、长期记忆归档、按绑定装配工具、分块消息与引用、请求用量及 Redis 任务队列。**应优先保留此对话运行框架，而不是从零开发第二套 Agent CRUD、ChatClient 或聊天生成队列。** 现有 Agent 的业务含义主要是「配置 + 一次多轮模型回复」，不是独立企业级任务编排产品。TinyFlow 有设计/测试入口，但 LLM 节点被明确拒绝；不能用其存在证明通用多 Agent、审批、步骤恢复已完成。生产 SQL 完整性是采用前的重要阻塞项（见第 5 节）。

## 3. 独立审查明细（任务书 4.1–4.4）

表中 DB 实体与测试 DDL 对照见第 5 节；表中“有 DB”指有 DO/Mapper 持久化实现，不代表已安装数据库。

| ID | 实现程度 | 功能 | 调用入口 / 调用链 | 存储 / UI | 复用、缺口与证据 |
|---|---|---|---|---|---|
| AG-01 | 完整实现 | Agent 定义 | `AiAgentDO`，`AiAgentServiceImpl.buildAgent` | ai1_agent；AgentForm | 直接复用配置模型；`A/dal/dataobject/agent/AiAgentDO.java:26-174`，`A/service/agent/AiAgentServiceImpl.java:465-481` |
| AG-02 | 完整实现 | 创建/编辑/删除 | `/ai1/agent/create-my`、`update-my`、`delete-my` → createAgentMy/updateAgentMy/deleteAgentMy → AgentMapper | ai1_agent；`F/src/views/ai1/agent/AgentForm.vue:333-359` | 保留个人 CRUD、服务端绑定校验；`A/controller/admin/agent/AiAgentController.java:80-99`，`A/service/agent/AiAgentServiceImpl.java:138-171,370-399` |
| AG-03 | 完整实现 | 配置参数与生成草稿 | `/generate-draft` → generateAgentDraft → 模型同步调用、JSON 解析 → VO；保存独立 | ai1_agent、请求日志；AgentDraftForm、AgentForm | 草稿不是持久化 Agent；`A/controller/admin/agent/vo/AiAgentSaveReqVO.java:35-115`，`A/service/agent/AiAgentServiceImpl.java:175-244`，`F/src/api/ai1/agent/index.ts:46-89` |
| AG-04 | 完整实现 | 运行 | `/ai1/session/message/send-stream` → sendSessionMessageStream → runtime.submit/open → generate | ai1_session_message、Redis；会话页 | 复用单次回复运行框架；`A/controller/admin/session/AiSessionMessageController.java:51-55`，`A/service/session/AiSessionMessageServiceImpl.java:73-109`，`A/service/session/runtime/AiSessionStreamRuntime.java:924-1009` |
| AG-05 | 部分实现 | 生命周期 | Agent create/update/delete、启停、公开状态；worker SmartLifecycle.start/stop | ai1_agent；管理/个人/市场页 | 有配置生命周期和 worker 生命周期，无独立 Agent 实例运行/发布版本生命周期证据；`A/service/agent/AiAgentServiceImpl.java:105-163`，`A/service/session/runtime/AiSessionStreamRuntime.java:115-117,304-379` |
| AG-06 | 完整实现 | 状态 | `/update-status`、`/update-public-status` → service → mapper；运行时 validateAgentUsable | ai1_agent.status/publicStatus；管理页 | 管理状态可用，与消息生成状态分开；`A/controller/admin/agent/AiAgentController.java:131-154`，`A/service/agent/AiAgentServiceImpl.java:114-132,263-290` |
| AG-07 | 完整实现 | 执行上下文 | generate 构造 `AiToolContext` 及 `RunContext` | tenant/user/agent/session/message、引用收集器；消息页 | 复用上下文，不等同于通用任务上下文；`A/tool/AiToolContext.java:28-72`，`A/service/session/runtime/AiSessionStreamRuntime.java:944-992,1480-1536` |
| AG-08 | 完整实现 | 用户关联 | createAgentMy 取登录用户；validateAgentEditable/Visible/Usable | ai1_agent.user_id、public_status；my/market | 本人、公开及管理权限语义；企业成员授权需扩展；`A/controller/admin/agent/AiAgentController.java:55-99`，`A/service/agent/AiAgentServiceImpl.java:138-171,263-305` |
| AG-09 | 部分实现 | 企业关联 | TenantBaseDO + 租户 SQL 上下文 | ai1_agent.tenant_id（S:184）；无另一个企业成员关系字段 | 租户基础不等于集团、多企业成员/共享；`A/dal/dataobject/agent/AiAgentDO.java:34-91`，`A/service/session/runtime/AiSessionStreamRuntime.java:695-710` |
| AG-10 | 未实现 | 部门关联及部门级授权 | Agent 配置与可用性校验未见部门绑定 | ai1_agent 无部门字段（S:153-187）；表单未见企业部门授权 | 自研业务 ACL，复用系统部门/权限基础；`A/dal/dataobject/agent/AiAgentDO.java:45-174`，`A/service/agent/AiAgentServiceImpl.java:263-290` |
| AG-11 | 完整实现 | 模型关联 | validateAgentConfig → modelService.validateChatModel；generate 选择模型 | ai1_agent.provider_id/model_id；模型管理 | 复用供应商、模型、参数；`A/service/agent/AiAgentServiceImpl.java:370-374`，`A/service/model/AiModelServiceImpl.java:204-212,391-408` |
| AG-12 | 部分实现 | 知识库关联 | validateBinding → knowledgeService；AiKnowledgeSearchToolProvider 装配、检索 | ai1_agent.knowledge_base_ids；AgentForm | 已有多知识绑定与可用范围；RAGFlow/文档 ACL 不等价；`A/service/agent/AiAgentServiceImpl.java:389-399,427-438`，`A/tool/knowledge/AiKnowledgeSearchToolProvider.java:90-134,156-194`，`F/src/views/ai1/agent/AgentForm.vue:195-218` |
| AG-13 | 部分实现 | 工具关联 | AiToolProvider 各组件，MCP/Skill/Knowledge/WebSearch 按 Agent 开关选择 | ai1_agent.mcp_ids/skill_ids 等；AgentForm | 有动态作用域，未证明通用 ai1_tool 注册记录绑定到会话；`A/dal/dataobject/agent/AiAgentDO.java:137-174`，`A/service/session/runtime/AiSessionStreamRuntime.java:944-968`，`F/src/views/ai1/agent/AgentForm.vue:147-229` |
| AG-14 | 完整实现 | ChatClient | generate → ChatClient.create(chatModel).prompt(...).advisors(...).stream() | ai1_session_message、request log；聊天页 | 真实业务流而非仅依赖；`A/service/session/runtime/AiSessionStreamRuntime.java:982-1035` |
| AG-15 | 完整实现 | ChatModel、多提供方 | AiModelServiceImpl.getChatModel → factory.getOrCreateChatModel → 按平台创建 | ai1_model/provider；模型页 | 禁止重复客户端封装；具体模型服务未验证；`A/service/model/AiModelServiceImpl.java:391-408`，`A/framework/ai/core/model/AiModelFactoryImpl.java:184-225,327-367` |
| AG-16 | 部分实现 | ChatMemory/ChatMemoryRepository | 项目自建 buildHistoryMessages、AiMemoryTool、AiAgentMemoryService | ai1_session_message、ai1_agent_memory；记忆页 | 有等价业务基础，`git grep -nE 'ChatMemoryRepository|ChatMemory' -- yudao-module-ai1-springai` 未发现相关 Spring 类使用；不能说使用 Spring ChatMemoryRepository；`A/service/session/runtime/AiSessionStreamRuntime.java:1046-1083,1196-1205` |
| AG-17 | 完整实现 | 会话管理/隔离（用户级） | `/ai1/session/create-my`、get-my/my-list/update/delete → validateSessionMy、SessionMapper | ai1_session；会话列表 | 校验本人所有权；企业级隔离另验；`A/controller/admin/session/AiSessionController.java:55-95`，`A/service/session/AiSessionServiceImpl.java:53-116`，`F/src/api/ai1/session/index.ts:22-57` |
| AG-18 | 完整实现 | 多轮对话与历史读取 | buildHistoryMessages → getSessionMessageListBySessionIdAndIdLessThan → mapper → UserMessage/AssistantMessage | ai1_session_message；消息页 | 保留最近整轮文本，非完整历史工具上下文重建；`A/service/session/runtime/AiSessionStreamRuntime.java:1046-1083`，`A/dal/mysql/session/AiSessionMessageMapper.java:44-52` |
| AG-19 | 部分实现 | 上下文窗口 | YudaoAiProperties.Session.History 默认 200 条、24000 Token 预算；按字符估算裁剪 | 配置与历史库；无独立窗口策略 UI | 模型实际 tokenizer、系统指令/附件/工具整体预算仍需验证；`A/framework/ai/config/YudaoAiProperties.java:300-310`，`A/service/session/runtime/AiSessionStreamRuntime.java:1059-1082` |
| AG-20 | 完整实现 | 消息保存及引用 | createRoundMessages 落用户消息及助手占位；saveAssistantMessage 回填 parts/chunkIds/webPages/status/model/usage | ai1_session_message；SessionMessageList/来源组件 | 已有持久化与展示，企业文档版本溯源另需适配；`A/service/session/AiSessionMessageServiceImpl.java:156-180,243-275`，`A/service/session/runtime/AiSessionStreamRuntime.java:1211-1225` |
| AG-21 | 完整实现 | 多模型切换 | `/update-model-my` → updateSessionModelMy → validateChatModel/显式写入；generate 优先会话模型 | ai1_session.model_id；会话页 | 可切换或清空跟随默认；`A/service/session/AiSessionServiceImpl.java:78-88`，`A/service/session/runtime/AiSessionStreamRuntime.java:932-936`，`F/src/views/ai1/session/my/index.vue:501,676,1051` |
| AG-22 | 完整实现 | 长期记忆 | `/ai1/agent/memory/*` → memoryService → mapper；AiMemoryArchiveJob.execute → archiveMemory → AiMemoryTool.generate；injectMemory | ai1_agent_memory；个人/管理记忆页 | 有用户+Agent 跨会话记忆及水位线，生产保留期及权限撤销策略待设计；`A/controller/admin/agent/memory/AiAgentMemoryController.java:52-116`，`A/service/memory/AiAgentMemoryServiceImpl.java:137-184,210-313`，`A/job/memory/AiMemoryArchiveJob.java:20-25`，`A/service/session/runtime/AiSessionStreamRuntime.java:1196-1205` |
| AG-23 | 完整实现 | @Tool / ToolCallback 注册基础 | AiAutoConfiguration.toolCallbacks → ToolCallbacks.from(PersonService)；FunctionToolCallback；业务 AiToolProvider | Person 内存示例；业务有消息分块 | 基础能力可用，示例不等于企业工具；`A/framework/ai/config/AiAutoConfiguration.java:515-545`，`A/tool/method/PersonServiceImpl.java:33-35,199-283` |
| AG-24 | 部分实现 | ToolCallbackProvider/动态注册与执行 | 业务为自定义 AiToolProvider → List<ToolCallback> → AiChatUtils → ChatClient；测试出现 MethodToolCallbackProvider | 绑定 + 消息；MCP 页 | 不是把 `ToolCallbackProvider` 接口名当完整注册中心；`A/tool/AiToolProvider.java:21-33`，`A/service/session/runtime/AiSessionStreamRuntime.java:951-1006`，`T/framework/ai/core/model/mcp/DouBaoMcpTests.java:10,26` |
| AG-25 | 部分实现 | 工具 Schema、参数校验 | MCP inputSchema、FunctionToolCallback，知识检索回调自定义验证 | MCP 快照/消息；MCP 工具表 | 已有业务校验和 schema 传递，统一后端完整业务参数校验仍需建设；`A/tool/mcp/AiMcpToolProvider.java:148-184`，`A/tool/knowledge/AiKnowledgeSearchToolProvider.java:156-194` |
| AG-26 | 部分实现 | 工具权限控制 | 配置资源校验 + MCP 调用前复查 + tenant 上下文 | ai1_mcp、ai1_agent；MCP 管理 | 有资源级和工具允许名单；企业动作/对象权限尚需扩展；`A/service/mcp/AiMcpServiceImpl.java:291-322`，`A/tool/mcp/AiMcpToolProvider.java:157-174` |
| AG-27 | 完整实现 | 工具记录、异常 | AiToolCallbackRecorder.call → buffer.startTool/finishTool；runtime.saveAssistantMessage | ai1_session_message.parts.ToolCall；SessionMessageTool | 有调用次数、状态、入出参、耗时、错误，不等于跨系统不可变审计；`A/tool/AiToolCallbackRecorder.java:91-118`，`A/service/session/runtime/AiSessionMessagePartBuffer.java:191-247`，`F/src/views/ai1/session/components/SessionMessageTool.vue:18-85` |
| AG-28 | 未实现 | 工具用户确认/人工批准 | 在所读回调装配/记录执行链未找到等待用户确认状态和批准入口 | 消息 ToolCall 记录，不是审批单 | 高风险企业写操作必须独立授权确认，现有停止按钮不是审批；`A/tool/AiToolCallbackRecorder.java:91-118`，`A/controller/admin/session/AiSessionMessageController.java:42-94` |
| AG-29 | 部分实现 | 多轮工具调用 | ChatClient + ChatOptions callbacks，AiRequestLogAdvisor 分轮聚合；有回调总限额 | ai1_session_message、ai1_request_log | 有真实接入及测试用例；具体 preview 依赖、多模型工具循环兼容性运行未验证；`A/util/AiChatUtils.java:90-156`，`A/service/requestlog/advisor/AiRequestLogAdvisor.java:24-27,74-96`，`T/service/requestlog/advisor/AiRequestLogAdvisorTest.java:111-230` |
| AG-30 | 部分实现 | 多步骤执行/条件分支 | `/ai1/workflow/test` → AiWorkflowServiceImpl.testWorkflow → Tinyflow.toChain().executeForResult | ai1_workflow DO；WorkflowDesign | 实有图执行测试入口，LLM 节点被拒；条件分支真实运行和与会话集成未验证；`A/service/workflow/AiWorkflowServiceImpl.java:107-131`，`F/src/views/ai1/workflow/form/WorkflowDesign.vue:3-12,104-142` |
| AG-31 | 部分实现 | 任务状态/执行步骤 | 助手消息 status；runtime worker 消费与终态处理；消息 buffer | ai1_session_message、Redis Stream；聊天页 | 消息级状态及工具分块已有，缺统一 Run/Step 实体与状态机；`A/enums/session/AiSessionMessageStatusEnum.java:19-22`，`A/service/session/runtime/AiSessionStreamRuntime.java:695-855` |
| AG-32 | 部分实现 | 失败恢复 | reclaimTasks → handleTask → interruptTask → readPartialResult/replay；completeTaskResult | DB 消息及有 TTL 的 Redis 结果；续传 | 已有补偿和保留部分回答，不是从任意业务步骤断点继续；`A/service/session/runtime/AiSessionStreamRuntime.java:630-680,729-751,830-904`，`A/framework/ai/config/YudaoAiProperties.java:270-276` |
| AG-33 | 未实现 | AI 工作流人工审批 | workflow 仅 CRUD/test，未见审批/暂停等待执行入口 | workflow graph，非审批状态/记录 | BPM 基础是否复用由其他专项评估；`A/controller/admin/workflow/AiWorkflowController.java:29-74`，`A/service/workflow/AiWorkflowServiceImpl.java:107-131` |
| AG-34 | 未实现 | 多 Agent 协作 | 会话指向单一 agentId，generate 选一个 Agent；workflow 无 LLM 节点执行 | ai1_session.agent_id；无协作运行记录 | 若需求确认则自研协作调度，先避免过度引入；`A/dal/dataobject/session/AiSessionDO.java:43-66`，`A/service/session/runtime/AiSessionStreamRuntime.java:924-936`，`A/service/workflow/AiWorkflowServiceImpl.java:120-131` |
| AG-35 | 部分实现 | 执行结果传递 | TinyFlow variables → executeForResult；工具返回至模型、消息分块 | graph/parts；测试结果和聊天显示 | 依赖内部节点结果语义未验证，无耐久业务步骤输入输出传递；`A/service/workflow/AiWorkflowServiceImpl.java:107-117`，`A/tool/AiToolCallbackRecorder.java:109-118` |
| AG-36 | 部分实现 | 工作流持久化 | create/update/deleteWorkflow → mapper，graph 字段 | ai1_workflow DO；流程设计页 | 定义持久化有代码，运行历史、步骤检查点及生产 DDL未找到；`A/service/workflow/AiWorkflowServiceImpl.java:39-66`，`A/dal/dataobject/workflow/AiWorkflowDO.java:15-49` |
| AG-37 | 部分实现 | 任务取消 | `/stop-my` → cancel；worker 停止检查、冻结 buffer；会话删除取消 | assistant STOPPED；聊天页 | 聊天取消闭合；外部系统已提交事务的撤销、通用编排取消不等价；`A/service/session/AiSessionMessageServiceImpl.java:204-209`，`A/service/session/runtime/AiSessionStreamRuntime.java:496-529,591-625`，`F/src/views/ai1/session/my/index.vue:1001` |
| AG-38 | 完整实现 | Token 统计、请求日志 | 请求 Advisor → requestLogService → Mapper；UsageController → usageMapper 聚合 | ai1_request_log、消息；Usage 页面 | 复用 token/失败/时延/缓存命中；`A/service/requestlog/AiRequestLogServiceImpl.java:57-66,142-181`，`A/service/usage/AiUsageServiceImpl.java:89-118,122-180`，`F/src/api/ai1/usage/index.ts:106-128` |
| AG-39 | 未实现 | 模型计价与费用核算 | 现有模型请求和 usage 聚合以 Token、次数、耗时为主 | 日志 DO 无金额字段 | 单价版本、币种、账务结算自研；`A/dal/dataobject/requestlog/AiRequestLogDO.java:45-156`，`A/service/usage/AiUsageServiceImpl.java:92-118,196-221` |
| AG-40 | 部分实现 | Prompt 管理 | Agent.systemPrompt、草稿、系统提示组装 | ai1_agent.system_prompt；AgentForm | 有助手指令编辑，无独立 Prompt 版本发布/回滚链证据；`A/dal/dataobject/agent/AiAgentDO.java:93-118`，`A/service/session/runtime/AiSessionStreamRuntime.java:938-942`，`F/src/views/ai1/agent/AgentForm.vue:99-103` |

## 4. 核心调用链和边界

### 4.1 Agent 配置、资源与权限

1. `F/src/api/ai1/agent/index.ts:46-121` 与 `A/controller/admin/agent/AiAgentController.java:55-164` 一一对应个人 CRUD、草稿、市场、管理员列表/状态。UI 实际存在 `F/src/views/ai1/agent/my/index.vue`、`market/index.vue`、`manager/index.vue`、`AgentForm.vue`。表单实际加载 MCP 资源列表、打开详情、执行保存（AgentForm:333-359），不是孤立页面。
2. `AiAgentServiceImpl.createAgentMy` 固定登录用户、私有状态；`updateAgentMy` 沿用所有者并校验配置，`deleteAgentMy` 校验可编辑（138-171）。`validateAgentConfig` 校验供应商/对话模型及打开能力的绑定（370-399）；公开 Agent 的新增绑定/上架执行公开资源校验（427-460）。`AiAgentMapper` 提供分页、启用/本人或公开列表及资源引用查询（`A/dal/mysql/agent/AiAgentMapper.java:25-87`）。
3. `validateAgentUsable` 检查存在、启用、可见；可见性考虑本人/公开及 Agent 管理权限（`A/service/agent/AiAgentServiceImpl.java:263-290`）。这是现有资源政策，不是 StarCore 的部门、多企业共享政策。`AiAgentDO`、`AiSessionDO`、`AiSessionMessageDO`、`AiAgentMemoryDO` 继承 `TenantBaseDO`；其 tenantId 与 `TenantDatabaseInterceptor.getTenantId` 有基础链（`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/db/TenantBaseDO.java:14-19`，同目录 `TenantDatabaseInterceptor.java:41-82`）。不直接断言所有表、SQL 与租户部署配置都隔离通过；尤其模型/供应商/请求日志 DO 继承 BaseDO（见下）。

### 4.2 真实生成，而不是只存在 chat 接口

`F/src/views/ai1/session/my/index.vue:325,529,666-747,805,1001` → `F/src/api/ai1/session/index.ts:22-57` 与 `session/message/index.ts:89-223`（fetchEventSource） → Controller send/resume/stop（`A/controller/admin/session/AiSessionMessageController.java:42-72`）→ Service 校验会话所有权/Agent 状态、事务内双消息、异步投递与连接（`A/service/session/AiSessionMessageServiceImpl.java:73-109,156-180,184-209`）→ runtime（`A/service/session/runtime/AiSessionStreamRuntime.java:418-480,630-824,924-1035,1211-1255`）。

生成时先在任务租户上下文重新检查会话用户与 Agent，选模型，拼接系统指令、记忆、按预算裁剪的历史、当前问题/附件；各 `AiToolProvider` 动态生成回调和提示片段；通过 `AiChatUtils.buildChatOptions` 注入回调；调用真实 `ChatClient.create(...).stream().chatResponse()`，不是直接拼接 mock。模型配置与 Provider 由 `AiModelServiceImpl.getChatModel`/`AiModelFactoryImpl` 解析（见 AG-15）。`AiRequestLogAdvisor` 采模型原生轮次的使用量（`A/service/requestlog/advisor/AiRequestLogAdvisor.java:24-27,74-96`）。

任务队列以消息为工作单位、Redis 消费组与锁协调、多实例 worker 线程、结果流读写、stop 请求及终态补偿均有实现。失联后 `resumeSessionMessageStream` 经所有权校验从事件 ID 续传，不重新生成（`A/service/session/AiSessionMessageServiceImpl.java:184-200`）；已生成的部分通过 replay 保留，认领中断任务不自动重跑（runtime:729-751,830-904）。消息保存与结果流不是同一事务（runtime:857-878），故不能承诺外部动作 exactly-once。事件保留期限由配置决定（`YudaoAiProperties.java:270-276`）；这是聊天回复的基础，不应与通用执行步骤、永久审计、事件持久化重复定义。

### 4.3 工具与知识注入

`A/tool/AiToolProvider.java:21-33` 是会话动态扩展点；真实组件 `AiKnowledgeSearchToolProvider`、`AiSkillToolProvider`、`AiMcpToolProvider`、`AiWebSearchToolProvider` 分别执行授权资源装配、技能、MCP、联网（`A/tool/knowledge/AiKnowledgeSearchToolProvider.java:90-134,156-194`；`A/tool/skill/AiSkillToolProvider.java:34-63`；`A/tool/mcp/AiMcpToolProvider.java:71-163`；`A/tool/websearch/AiWebSearchToolProvider.java:112-118`）。知识引用由 collector 收集再写回消息（runtime:945-948,1211-1221）。每次回复由 recorder 包装，总调用上限默认 20（`A/framework/ai/config/YudaoAiProperties.java:314-328`；`A/tool/AiToolCallbackRecorder.java:91-118`），但不能代替业务权限、确认、幂等或外部操作补偿。MCP 专项详见配套报告。

### 4.4 Agent 与工作流的区别

`A/controller/admin/workflow/AiWorkflowController.java:29-74` 有明确 CRUD 和 `test` 权限；`A/service/workflow/AiWorkflowServiceImpl.java:39-66,107-131` 保存/加载 graph 并执行 TinyFlow 测试；关键限制：`parseFlowParam` 在 126-128 行明确拒绝 `llmNode`（旧模型桥接已断开）。`F/src/api/ai1/workflow/index.ts:3-25` 与 `F/src/views/ai1/workflow/form/WorkflowDesign.vue:3-12,104-142` 存在设计与执行测试界面，不能证明 AI 任务编排已闭环。单 Agent chat 运行与工作流定义并非同一执行引擎；TinyFlow 条件语义、节点恢复等依赖内部能力未验证。

## 5. 数据库、Mapper 与菜单证据

对全部 Git 跟踪 `*.sql` 查询 `git grep -ilE 'create[[:space:]]+table.*ai1_' -- '*.sql'`，仅返回 AI 模块测试 `create_tables.sql`；另按普通 SQL 文件逐行检查 `sql/` 各数据库目录（MySQL、PostgreSQL、DM 等），未检出 AI1 CREATE TABLE 定义；MySQL 主初始化脚本的 AI 匹配主要是字典/菜单初始化，而非业务建表。**不能据菜单、DO 或测试 DDL 宣称生产 schema 就绪。** 以下是测试 DDL/源码映射，所有生产索引、迁移、真实安装状态 `UNKNOWN`。

| 表 | DO / Mapper | 已读测试 DDL（字段与约束） | 与 UI/API 关联 |
|---|---|---|---|
| ai1_agent | `A/dal/dataobject/agent/AiAgentDO.java:26-174`；`A/dal/mysql/agent/AiAgentMapper.java:25-87` | `S:153-187` PK id、UNIQUE(tenant_id,code)、user_id、public_status、status、system_prompt、provider_id/model_id、参数及各绑定 ID 列表 | AgentController、AgentForm |
| ai1_session | `A/dal/dataobject/session/AiSessionDO.java:20-74`、`A/dal/mysql/session/AiSessionMapper.java`（通过 Service:53-116 使用） | `S:189-204` PK id；agent_id/user_id/model_id/title/pinned/tenant_id | SessionController、会话页 |
| ai1_session_message | `A/dal/dataobject/session/AiSessionMessageDO.java:31-191`、`A/dal/mysql/session/AiSessionMessageMapper.java:44-52` | `S:206-228` PK id、session_id/role/parts/status、model/request、tokens、attachment_urls/chunk_ids/web_search_pages、tenant_id | SessionMessageController、SessionMessageTool/来源 |
| ai1_agent_memory | `A/dal/dataobject/memory/AiAgentMemoryDO.java:19-55`；memoryMapper 的实际调用 `A/service/memory/AiAgentMemoryServiceImpl.java:137-174,203-204,330-349` | `S:253-266` PK id、agent_id/user_id/content/last_message_id/tenant_id；此测试 DDL 无该业务组合唯一键 | 个人记忆、管理、归档 Job |
| ai1_model / ai1_model_provider | `A/dal/dataobject/model/AiModelDO.java:27-33`、`AiModelProviderDO.java:22-28`（均 BaseDO）；ModelServiceImpl:103-114,204-212,391-408 | `S:268-309` 两表 PK id；provider_id、模型参数、供应商平台/连接配置，测试 DDL 两表都有 tenant_id（不代表运行 ORM 策略） | ModelController/ProviderController、`F/src/views/ai1/model/index.vue`，`F/src/api/ai1/model/index.ts:43-84` |
| ai1_request_log | `A/dal/dataobject/requestlog/AiRequestLogDO.java:33-156`（BaseDO）；`A/service/requestlog/AiRequestLogServiceImpl.java:153-181` | `S:86-114` PK id、request/user/biz/agent/session/model/status/time/tokens/metadata/tenant_id | UsageController、Usage 组件 |
| ai1_workflow | `A/dal/dataobject/workflow/AiWorkflowDO.java:15-49`；`A/service/workflow/AiWorkflowServiceImpl.java:39-66` 使用 WorkflowMapper | 未找到对应 CREATE TABLE（含 S），只有 DO/Mapper 和菜单 | WorkflowController、WorkflowDesign |
| ai1_mcp、ai1_tool | `A/dal/dataobject/mcp/AiMcpDO.java:23-115`；`A/dal/dataobject/model/AiToolDO.java:16-46` | MCP `S:230-251`；Tool 未找到对应测试或生产 CREATE TABLE | 见 MCP 报告 |

测试 DDL 所列多数表只有 PK，没有生产 FK/普通索引证据，不能据此推断真实生产 DB。菜单证据 `sql/mysql/ruoyi-vue-pro.sql:4202,4239-4248,4288-4297,6846-6870`：会话、工具、工作流、Agent/MCP/记忆权限菜单已存在；实际授权集合和部署生效仍须核验。生产建表与 schema 补齐待用户取得相应版本 SQL 后核对，本轮不写 SQL。

## 6. 测试源文件证据（全部 NOT_TESTED）

| 文件与观察到的测试方法 | 所覆盖的意图（不是通过结果） |
|---|---|
| `T/service/agent/AiAgentServiceImplTest.java:82-167,195-285,331-404,431-492` | Agent 可见性、启停、资源授权、CRUD、草稿错误 |
| `T/service/session/AiSessionServiceImplTest.java:56-199` | 会话创建、属主判断、模型切换/清空、删除 |
| `T/service/session/AiSessionMessageServiceImplTest.java:87-114,167-277,324-360,422-489` | 发送、权限、并发、投递失败、续传、停止、历史 |
| `T/service/session/runtime/AiSessionStreamRuntimeTest.java:151-175,272-423,470-624,632-878` | 多节点租户上下文、模型选择、历史预算、记忆、恢复/停止、锁与补偿 |
| `T/service/session/runtime/AiSessionTaskRecoveryIntegrationTest.java:175-311` | 真实集成测试源码存在：认领、部分结果、跨节点停止、消费组恢复；未运行 |
| `T/service/memory/AiAgentMemoryServiceImplTest.java:79-176,431-571`；`T/service/memory/AiMemoryToolTest.java:58-155` | 记忆编辑、清空水位线、归档及并发 |
| `T/tool/AiToolCallbackRecorderTest.java:27-78`；`T/tool/knowledge/AiKnowledgeSearchToolProviderTest.java:111-384` | 回调失败/次数/冻结、知识范围及检索行为 |
| `T/service/requestlog/advisor/AiRequestLogAdvisorTest.java:111-230` | 两轮工具调用的用量采集测试意图 |

本专项作者未运行测试；表中列出的测试文件仅静态证据。汇总验证另在同 SHA 隔离快照独立编译 AI1 并执行用量、知识排序、消息 buffer、MCP 工具函数的选定既有测试（详见 `SOURCE-AUDIT-TEST-REPORT.md` TV-05/06）；本表中的集成和业务行为仍 NOT_TESTED。真实模型调用、Redis 多实例、SQL 初始化、界面运行均 NOT_TESTED；所有者已确认本轮 JDK25 审查基线，最终选型另议。

## 7. 四类复用建议（非冻结架构）

- **DIRECT_REUSE**（源码级候选，前置编译/schema/runtime 验证）：Agent CRUD + 管理页面（AG-01/02/06）、模型工厂和供应商（AG-11/14/15/21）、会话消息/历史（AG-17/18/20）、记忆与用量（AG-22/38）、工具分块日志（AG-27）。
- **EXTEND**：沿原 AgentService/DO/表单补组织/使用策略，沿现有动态工具提供方接 RAGFlow 检索适配与授权范围；沿 runtime 扩充统一业务任务/步骤/引用快照事件、可追踪模型配置版本，避免改变既有 chat 消息含义；补模型上下文预算与 Prompt 版本。参见 AG-09/12/13/19/25/26/30/31/32/36/37/40。字段、API 及权限粒度待 T01 决策，不在本轮预冻结。
- **SELF_DEVELOP**：企业多成员关系与知识授权策略、RAGFlow Adapter、企业任务/步骤与外部业务操作审计、审批确认、计价与费用核算；多 Agent 编排只在确认存在真实需求时建设。依赖已有组织权限、模型、会话执行和工具层（AG-10/28/33/34/39）。
- **DO_NOT_DUPLICATE**：基础 ChatClient/ChatModel 包装、已实现的对话/记忆/工具调用框架、单回复任务投递和 Redis 续传层（AG-04/14/15/17/22/23/27/32）。不能因此禁止对通用任务层必要扩展；不能禁止为企业 ACL、新执行语义补独立业务层。

## 8. 阻塞和采用前验收门槛

1. 先确立真正目标 JDK/分支及定制 preview 依赖版本，核对该版本完整生产 AI SQL、依赖可获得性和兼容性；启用 AI 模块须另获批准。
2. 正常隔离环境验证会话生命周期、历史预算、取消/续传、多节点与任务恢复、模型 Tool Calling 兼容性；不能把静态实现或单元测试文件存在当成立证。
3. 组织权限和数据权限专项确认 tenant_id、Agent 可见性、知识与工具授权的合取关系及撤权语义，明确定义模型/供应商/请求日志访问策略。不要把公开配置解释为跨企业业务授权。
4. 确认 RAGFlow/检索的索引责任、文档级 ACL 与版本化引用，明确长期记忆数据保留政策和外部模型数据处理范围。
5. 明确业务任务与单回复的生命周期、审批/取消/补偿语义、模型用量与费用口径；TinyFlow 只能列为候选，不承诺 LLM 节点或通用编排通过。

本报告只做源码审查；等待产品所有者审核，不进入 T01 实施或架构冻结。
