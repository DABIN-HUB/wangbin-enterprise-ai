# MCP 与外部 Tools 集成源码专项审查（T00）

审查日期：2026-12-02；StarCore Enterprise AI。范围：任务书第 7 节及 Agent Tool Calling 交叉项。只读防御性静态审查，不访问外部系统、不连接数据库、不启动服务、不运行测试、不修改业务源码或 Git。

## 1. 审查基线与口径

- 后端 `F:/ideaWorkSpace/wangbin-enterprise-ai`，HEAD `d957cce0acec0d61e370a554de6ff415ca7bdf5c`，分支 `docs/t00-source-audit`，审查前已有未跟踪 docs/；前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，`main`，ahead 1。
- 实际实现是 `yudao-module-ai1-springai`。根 `pom.xml:34-54` 与 `yudao-server/pom.xml:104-109`：AI 模块默认未加入 reactor/服务依赖；JDK25、Spring Boot 4.1.2；`yudao-dependencies/pom.xml:98-99,861-870`：定制 `cn.iocoder.spring-ai` BOM `2.1.0-jdk25-preview-20261119`，不是已经验证兼容的普通 Spring AI 版本。当前不是任务书预期的 JDK17/21 基线。
- 路径缩写：`A/` = 后端 `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/`，`T/` = 后端 `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/`，`S` = 后端 `yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql`，`F/` = 前端仓库根。`路径:行号` 是当前快照行号，路由为 Controller 注解相对 URL。
- 完整实现：特定受限能力的实际静态调用链闭合；部分实现：存在实现但缺目标业务能力；未实现：本次源码范围未发现目标实现；未验证：证据不足。任何“完整实现”均不代表已运行或上线安全，所有运行项目一律 `NOT_TESTED`。对凭证值不做摘录。

## 2. 主要结论

当前不是仅引入 MCP Starter：存在持久化的 MCP 多服务管理、真实 `McpSyncClient`、Streamable HTTP/stdio 进程传输、工具发现和选用、运行时动态回调、调用前资源权限复查、错误记录和缓存连接恢复；真实会话已接入这些回调。**MCP Client 和 Spring AI Tools 是优先复用对象。** 与之不同的是 MCP Server 端：Starter、示例工具、开关和安全配置已存在，但默认关闭，未发现企业业务 Server 认证授权及交付闭环。内置 `ai1_tool` CRUD 有代码但未发现连接到当前 `AiSessionStreamRuntime` 的动态提供方，且缺独立前端管理页面及已找到的 DDL；不能把示例工具当成企业系统 Adapter。企业接口目录、业务对象权限、写操作确认、幂等/补偿及独立审计尚需扩展。先接企业 Java Adapter + Tools，必要时才增加受治理的 MCP Server，不重复实现协议核心。

## 3. 独立审查明细（任务书 7.1–7.3）

DB 表的存在仅指 DO/Mapper 持久化或测试 schema 证据，第 6 节单独说明生产 DDL 缺口。

| ID | 实现程度 | 功能 | 调用入口 / 调用链 | 存储 / UI | 复用与缺口、证据 |
|---|---|---|---|---|---|
| MCP-01 | 完整实现 | MCP Client | `AiMcpController.testMcpConnect` → `AiMcpServiceImpl.testMcpConnect`/testConnect → `McpClient.sync` → initialize/listTools；实际调用 getOrCreateClient | ai1_mcp；McpForm | 真实 SDK client，不是仅 Starter；`A/controller/admin/mcp/AiMcpController.java:93-99`，`A/service/mcp/AiMcpServiceImpl.java:575-604,648-680` |
| MCP-02 | 部分实现 | MCP Server | Server WebMVC Starter、示例工具 Bean、安全配置、application.yaml server.enabled=false | 无企业服务目录/授权持久化证据 | 示例/自动配置基础；部署、协议版本及认证未验；`yudao-module-ai1-springai/pom.xml:238-259`，`A/framework/ai/config/AiAutoConfiguration.java:515-545`，`A/framework/security/config/SecurityConfiguration.java:21-36`，`yudao-server/src/main/resources/application.yaml:191-206` |
| MCP-03 | 完整实现 | MCP Transport 抽象 | `AiMcpTransportEnum` → `AiMcpServiceImpl.buildTransport` 分派 | transport、配置；McpForm | 复用 SDK transport 生命周期；`A/enums/mcp/AiMcpTransportEnum.java:19-24`，`A/service/mcp/AiMcpServiceImpl.java:687-702` |
| MCP-04 | 完整实现 | stdio Client | buildTransport → buildStdioTransport → StdioClientTransport；默认禁用并进行权限控制 | ai1_mcp；UI 按权限展示 stdio 选项 | 仅作为受控部署基础，不开放给普通业务用户；`A/service/mcp/AiMcpServiceImpl.java:341-394,687-702,743-754`，`A/framework/ai/config/YudaoAiProperties.java:335-340`，`F/src/views/ai1/mcp/McpForm.vue:280-282` |
| MCP-05 | 完整实现 | Streamable HTTP Client | buildHttpTransport → HttpClientStreamableHttpTransport.Builder → initialize | URL/headers/timeout；McpForm | 实际使用 Streamable HTTP；并非把旧 SSE 示例当此能力；`A/service/mcp/AiMcpServiceImpl.java:709-737`；旧 SSE 配置参见 application.yaml:191-205 |
| MCP-06 | 完整实现 | 工具发现 | testConnect → listTools；getMcpToolList 缓存并调用 listTools | ai1_mcp.tools_snapshot、McpConnect VO；McpToolTable | 有服务端返回的名称描述等信息；发现分页与 SDK 内部能力未实测；`A/service/mcp/AiMcpServiceImpl.java:418-480,575-604`，`F/src/views/ai1/mcp/McpForm.vue:375-376` |
| MCP-07 | 完整实现 | 工具列表、启用选择 | test/list 发现 → 保存 allowedTools → validateAllowedToolsByConnect → mapper；会话按允许清单交集装配 | allowed_tools/tools_snapshot；McpForm/Preview | 复用资源级 allowlist；`A/service/mcp/AiMcpServiceImpl.java:178-225,418-445`，`A/tool/mcp/AiMcpToolProvider.java:106-141`，`F/src/views/ai1/mcp/McpForm.vue:305-311,506-515` |
| MCP-08 | 完整实现 | 工具调用 | `AiMcpToolProvider.callTool` → validateToolCallable → `AiMcpServiceImpl.callMcpTool` → `client.callTool` → 文本结果 | message.parts.ToolCall；聊天工具块 | 真实调用链；不保证任何外部业务接口已接入；`A/tool/mcp/AiMcpToolProvider.java:148-174`，`A/service/mcp/AiMcpServiceImpl.java:485-511` |
| MCP-09 | 部分实现 | 参数 Schema | MCP tool.inputSchema → FunctionToolCallback.inputSchema；大工具集合支持按需发现的 Schema | 运行时 schema；快照主要为名称/描述 | 有模型契约透传；完整 schema 服务端验证、schema 版本治理未证明；`A/tool/mcp/AiMcpToolProvider.java:148-184,234-292`，`A/dal/dataobject/mcp/AiMcpDO.java:98-115` |
| MCP-10 | 部分实现 | 身份认证 | Client HTTP 请求头配置和 header customizer；Server 配置依赖 Starter | ai1_mcp.headers/config；McpForm | 客户端可携凭证，未见面向企业 Server 的端到端身份映射、凭证刷新、每用户授权协议闭环；`A/service/mcp/AiMcpServiceImpl.java:730-737,760-774`，`A/framework/security/config/SecurityConfiguration.java:21-36` |
| MCP-11 | 部分实现 | MCP 授权 | Controller `@PreAuthorize`、owner 校验、公开/启用校验、每次 validateToolCallable | tenantId/userId/publicStatus/allowedTools；my/market/admin | 有本地资源权限；还需企业动作和记录级 ACL，不将公开等同业务授权；`A/controller/admin/mcp/AiMcpController.java:54-99,127-155`，`A/service/mcp/AiMcpServiceImpl.java:240-322` |
| MCP-12 | 完整实现 | 工具执行日志（会话内） | recorder.call → buffer.startTool/finishTool → saveAssistantMessage | ai1_session_message.parts，SessionMessageTool | 复用用户可见工具过程；独立企业审计另扩展；`A/tool/AiToolCallbackRecorder.java:91-118`，`A/service/session/runtime/AiSessionMessagePartBuffer.java:191-247`，`A/service/session/runtime/AiSessionStreamRuntime.java:1211-1225` |
| MCP-13 | 完整实现 | 错误处理/连接恢复 | testConnect 结构化失败；listTools 失败短期阻断；callMcpTool 区分业务错误/连接异常并清理缓存 | 连接缓存、日志、消息状态；UI 测试反馈 | 避免自动重复带副作用操作；`A/service/mcp/AiMcpServiceImpl.java:453-480,485-527,575-604`，`A/tool/mcp/AiMcpToolProvider.java:167-174` |
| MCP-14 | 完整实现 | 多 MCP Server 管理（客户端注册多个远端） | `/ai1/mcp/{my-page,create-my,update-my,delete-my,market-page,page}` → MCPService/Mapper；按配置缓存多个 client | ai1_mcp；个人/市场/管理页 | 真实 CRUD、发现、缓存及引用管理；并非本地部署多个 MCP Server；`A/controller/admin/mcp/AiMcpController.java:48-155`，`A/service/mcp/AiMcpServiceImpl.java:136-149,178-234,648-680` |
| MCP-15 | 完整实现 | @Tool 方法示例 | AiAutoConfiguration.toolCallbacks(PersonService) → ToolCallbacks.from → `PersonServiceImpl` @Tool | Person 内存 store；无企业业务页面 | 示例教学，不是企业接入；`A/framework/ai/config/AiAutoConfiguration.java:515-523`，`A/tool/method/PersonServiceImpl.java:33-35,199-283` |
| MCP-16 | 完整实现 | ToolCallback 与 Bean 注册 | AiAutoConfiguration FunctionToolCallback Bean、AiToolProvider 自定义扩展点 | 运行时回调；MCP/知识等资源 | 复用回调 API，不另造底层调用协议；`A/framework/ai/config/AiAutoConfiguration.java:525-545`，`A/tool/AiToolProvider.java:21-33` |
| MCP-17 | 部分实现 | ToolCallbackProvider | `MethodToolCallbackProvider` 在测试示例；业务运行时使用 `List<AiToolProvider>` | 测试/会话运行时 | 明确区分 Spring AI 接口和项目自定义接口，不推定存在统一 Provider 注册产品；`T/framework/ai/core/model/mcp/DouBaoMcpTests.java:10,26`，`A/service/session/runtime/AiSessionStreamRuntime.java:951-968` |
| MCP-18 | 部分实现 | 通用工具 CRUD/注册中心 | `/ai1/tool/*` → AiToolServiceImpl → ToolCallbackResolver 校验名称并持久化 | ai1_tool DO/Mapper；未找到对应前端 API/页、DDL | 有管理接口，不是端到端已接当前 Agent 的执行中心；`A/controller/admin/model/AiToolController.java:35-81`，`A/service/model/AiToolServiceImpl.java:32-79`，`A/dal/dataobject/model/AiToolDO.java:16-46` |
| MCP-19 | 完整实现 | 动态工具注册（每次回复） | generate 遍历 AiToolProvider → 动态 List<ToolCallback> → recorder → ChatOptions | 会话上下文；AgentForm 资源配置 | 实有动态装配，不是只读取 DB 注册记录；`A/service/session/runtime/AiSessionStreamRuntime.java:944-992`，`A/util/AiChatUtils.java:90-156` |
| MCP-20 | 部分实现 | Agent 与工具绑定 | Agent.mcpIds/skillIds/knowledgeBaseIds、开关 → validateBinding → provider | ai1_agent 列表；AgentForm | 有 MCP/Skill/Knowledge/WebSearch 绑定，未发现通用 ai1_tool 绑定；`A/dal/dataobject/agent/AiAgentDO.java:137-174`，`A/service/agent/AiAgentServiceImpl.java:389-399,427-438`，`F/src/views/ai1/agent/AgentForm.vue:147-229` |
| MCP-21 | 部分实现 | 工具权限/运行时复查 | `AiMcpToolProvider` → TenantUtils → validateToolCallable；知识提供方按可用范围运行 | ai1_mcp/ai1_agent；UI 允许列表 | 已有调用级资源校验；企业记录/字段/动作授权仍须由业务侧承担；`A/tool/mcp/AiMcpToolProvider.java:157-174`，`A/service/mcp/AiMcpServiceImpl.java:302-322`，`A/tool/knowledge/AiKnowledgeSearchToolProvider.java:125-134,156-194` |
| MCP-22 | 未实现 | 工具执行确认 | recorder 通过限额和状态检查后委派原工具；未见用户确认/审批状态或批准接口 | tool 分块无审批对象；UI 工具展示 | 必须补企业写操作审批/最小权限策略；`A/tool/AiToolCallbackRecorder.java:91-118`，`A/dal/dataobject/session/AiSessionMessageDO.java:161-191` |
| MCP-23 | 部分实现 | 工具调用审计 | 消息 ToolCall 日志、模型请求 log 和错误记录 | parts、ai1_request_log；会话/用量页 | 有会话可读记录，未见独立业务审计表、授权决策和外部业务事务关联；`A/service/session/runtime/AiSessionStreamRuntime.java:994-1035,1211-1225`，`A/dal/dataobject/requestlog/AiRequestLogDO.java:45-156` |
| MCP-24 | 完整实现 | HTTP REST 技术基础 | `AiVideoHttpClient.execute` → WebClient/HttpClient/response mapping；MCP HTTP 独立 | 行业 API 适配基础、模型配置 | 复用 Spring HTTP 及项目异常/超时约定，不把视频实现当 ERP 通用客户端；`A/framework/ai/core/video/AiVideoHttpClient.java:92-145` |
| MCP-25 | 部分实现 | OAuth2 | System OAuth2OpenController token、authorize、check-token、revoke；不是企业出站 OAuth2 Connector | 系统 OAuth2 既有能力；本专项未验证其生产表 | 平台认证基础可用候选，ERP OAuth2 客户端/授权映射与续期需独立确认；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/OAuth2OpenController.java:85-178,184-255` |
| MCP-26 | 部分实现 | API Key/Token | MCP headers、模型 Provider apiKey 字段，modelService 传入 factory | ai1_mcp、ai1_model_provider；模型与 MCP 配置页 | 已有凭证适配；生产 Secret 管理、企业授权/轮换、审计尚需治理；`A/dal/dataobject/mcp/AiMcpDO.java:53-64`，`A/service/model/AiModelServiceImpl.java:391-408`，`S:268-285` |
| MCP-27 | 未验证 | Webhook | 其他业务模块有回调类和 DTO，未完成其回调调用链审查 | 非当前 MCP/Agent 统一回调产品 | `git ls-files '*Webhook*'` 命中 `yudao-module-im/src/main/java/cn/iocoder/yudao/module/im/framework/rtc/core/LiveKitWebhookEventDTO.java`；不因此认定企业 Webhook 已闭环，需后续专项确认 |
| MCP-28 | 部分实现 | 第三方系统配置 | AiMcpDO + ProviderDO 及各自管理 Service/UI | ai1_mcp、ai1_model_provider；McpForm、ProviderForm | 仅覆盖 MCP/模型等类别配置，尚未发现 ERP/CRM 等统一连接器目录；`A/dal/dataobject/mcp/AiMcpDO.java:37-98`，`A/service/mcp/AiMcpServiceImpl.java:178-225`，`F/src/api/ai1/model/provider/index.ts` |
| MCP-29 | 部分实现 | 参数映射、数据格式转换 | `FunctionToolCallback` 回调参数，MCP map arguments 与 readText/structuredContent；HTTP result mapping | 代码级映射，消息输出 | 无业务型可配置字段/枚举/单位映射证据；`A/tool/mcp/AiMcpToolProvider.java:148-184`，`A/service/mcp/AiMcpServiceImpl.java:485-511,852-864`，`A/framework/ai/core/video/AiVideoHttpClient.java:124-145` |
| MCP-30 | 完整实现 | 接口超时基础 | MCP requestTimeout/initializationTimeout 与 HTTP connectTimeout；AiVideoHttpClient 单次超时 | request_timeout_ms、部署配置 | 复用超时控制；端到端预算、企业侧未知状态另建；`A/service/mcp/AiMcpServiceImpl.java:83-113,583-586,666-671,730-737,771-775`，`A/framework/ai/core/video/AiVideoHttpClient.java:103-106,124-155` |
| MCP-31 | 部分实现 | 重试与降级 | MCP listTools/客户端连接失败缓存清理、下次重建；不自动重跑工具；视频 HTTP 禁用自动重试 | 缓存/日志而非业务补偿表 | 保留安全默认，企业读操作有限重试、写动作结果确认/补偿需设计；`A/service/mcp/AiMcpServiceImpl.java:453-480,485-511`，`A/framework/ai/core/video/AiVideoHttpClient.java:103-106` |
| MCP-32 | 部分实现 | 幂等机制 | `@Idempotent` 框架切面 → Redis setIfAbsent；会话 runtime 消息锁 | Redis；消息状态，无外部订单操作账本证据 | 复用入口去重原语，不等同外部系统事务幂等；`yudao-framework/yudao-spring-boot-starter-protection/src/main/java/cn/iocoder/yudao/framework/idempotent/core/aop/IdempotentAspect.java:39-64`，`A/service/session/runtime/AiSessionStreamRuntime.java:695-751` |
| MCP-33 | 未实现 | 企业 ERP/CRM/MES/WMS 统一 Adapter + Tools | 本模块真实 AiToolProvider 类型为 MCP、Skill、知识、联网；未发现企业 Adapter 注册到此链 | 无统一企业操作目录/结果账本 UI | 保留各业务模块已有 API 作为候选；业务 Adapter 需按真实系统契约开发；`A/tool/AiToolProvider.java:21-33`，`A/service/session/runtime/AiSessionStreamRuntime.java:944-992`；`A/tool/mcp/AiMcpToolProvider.java:71-163` |
| MCP-34 | 部分实现 | 多轮工具调用与限制 | generate → ChatOptions → ChatClient.stream；AiRequestLogAdvisor 和 recorder 限额 | parts、请求日志 | 已有真实回调接入/测试意图，preview 依赖、不同模型行为未运行；`A/service/session/runtime/AiSessionStreamRuntime.java:967-1009`，`A/tool/AiToolCallbackRecorder.java:91-118`，`T/service/requestlog/advisor/AiRequestLogAdvisorTest.java:111-230` |

## 4. MCP Client 实际调用链（管理、运行与生命周期）

### 4.1 多服务管理、连通性、工具发现

- 前端 API：`F/src/api/ai1/mcp/index.ts:52-110` 与 `A/controller/admin/mcp/AiMcpController.java:48-155` 对齐。页面 `F/src/views/ai1/mcp/my/index.vue`、`manager/index.vue`、`market/index.vue`、`McpForm.vue`、`components/McpPreview.vue`、`components/McpToolTable.vue` 均存在。`McpForm.vue:305-311,375-376,506-515` 有读取当前选择、测试连接、工具允许名单及保存的实际调用。
- API：GET my-page/get-my/simple-list/market-page/get/page；POST create-my/test-connect；PUT update-my/update-public-status；DELETE delete-my，均在 `/ai1/mcp` 下。修改/删除/测试和管理员接口对应声明的 `ai1:mcp:create/update/delete/public/query` 权限（Controller:54-99,127-155）；用户自身查询及市场列表与管理查询区分。实际权限菜单与角色授予需另验。
- `AiMcpServiceImpl.createMcpMy` / update / delete（178-234）维护持久化服务配置与工具允许名单。`validateMcpEditable`（240-245）校验属主，公开状态校验（249-259），服务删除检查 Agent 引用（225-234）。`validateAllowedToolsByConnect`（418-445）通过连接发现验证选择集合，不只相信浏览器提交；`AiMcpSaveReqVO`（29-90）限制名称、transport、超时与创建分组工具选择等输入。
- 真实 SDK：`testConnect`（575-604）构造临时 sync client、初始化、读 serverInfo、listTools 并返回 connectable/toolCount 等；运行时 `getOrCreateClient`（648-680）建立/复用连接；`getMcpToolList`（453-480）发现实际工具并缓存，失败暂时跳过避免影响其他提供方；缓存回收与 close 在（136-149,777-785）有对应实现。
- 传输枚举仅 HTTP（Streamable HTTP）、STDIO（`AiMcpTransportEnum.java:19-24`）。HTTP SDK transport（`AiMcpServiceImpl.java:709-737`）和 stdio SDK transport（743-754）都有实现；`YudaoAiProperties.java:335-361` 包含 stdio 开关、失败跳过、工具阈值、结果上限、超时等。旧 `spring.ai.mcp.client.sse` 示例与动态 DB Client 路径分开，不能证明动态 Client 支持旧 SSE 传输。实际部署配置与 SDK 协商未测试。stdio 默认禁用（`application.yaml:287-291`），必须维持受控使用边界。

### 4.2 实际 Agent → Tool → MCP 调用

业务调用链（不涉及工具实际执行或远端请求）：

1. `AiAgentController` → `AiAgentServiceImpl.validateAgentConfig/validateAgentResourceList`（370-399） → 校验 `mcpEnabled/mcpIds` 绑定；`AiAgentDO.java:148-155` 落库，公开 Agent 的资源校验见 Service:427-438。
2. `AiSessionMessageController.sendSessionMessageStream`（51-55）→ `AiSessionMessageServiceImpl.sendSessionMessageStream`（73-109）→ `AiSessionStreamRuntime.generate`（924-968）构建携带 tenant/user/agent/session/message 的 `AiToolContext`，遍历实际 `AiToolProvider` Bean。
3. `AiMcpToolProvider.getToolCallbacks/buildTools`（71-141）依据 Agent 绑定和会话用户可用列表、工具允许集合构建回调。规模较大时按需工具发现而非全部加入模型上下文（`AiMcpToolProvider.java:71-99`；阈值定义 `YudaoAiProperties.java:345-348`）。以 MCP 服务及工具信息区分工具名称（Provider:194-206）。
4. `AiMcpToolProvider.buildToolCallback`（148-154）透传 inputSchema 到 Spring AI `FunctionToolCallback`；`AiSessionStreamRuntime`（967-1006）包装日志回调并构建 ChatOptions，经真实 ChatClient 调用。
5. `AiMcpToolProvider.callTool`（157-174）在租户上下文调用 `AiMcpServiceImpl.validateToolCallable`（302-322），以最新资源信息复查绑定、可见性、启用和工具允许名单。通过校验才调用 `AiMcpServiceImpl.callMcpTool`（485-511）。该路径明确避免自动重跑副作用工具；调用返回文本/结构化结果归一和脱敏截断（852-864、508-509）。不将其解释为 ERP 事务幂等保证。
6. `AiToolCallbackRecorder.call`（91-118）记录输入、状态、结果、异常；`AiSessionMessagePartBuffer`（191-247）记录时间与 tool part，`AiSessionStreamRuntime.saveAssistantMessage`（1211-1225）持久化。`F/src/views/ai1/session/components/SessionMessageTool.vue:18-85` 真实渲染结果、错误、状态、耗时，`F/src/api/ai1/session/message/index.ts:7-19,89-153` 有数据契约与 SSE 接收。

### 4.3 与 `@Tool`/通用工具记录的关系

Maven `yudao-module-ai1-springai/pom.xml:238-259` 有 MCP Server WebMVC Starter、MCP Client Starter（不是一个独立 MCP 业务模块）。`A/framework/ai/config/AiAutoConfiguration.java:515-545` 有 `ToolCallbacks.from(personService)` 和 FunctionToolCallback Bean 注册。`A/tool/method/PersonServiceImpl.java:33-35,199-283` 表明 Person 数据是内存示例 CRUD；其他函数示例位于 `A/tool/function/`，不能视为真实企业 ERP API。

`A/service/model/AiToolServiceImpl.java:32-79` CRUD 使用 `ToolCallbackResolver` 校验名字，`A/dal/dataobject/model/AiToolDO.java:16-46` 仅 id/name/description/status（BaseDO），`A/controller/admin/model/AiToolController.java:35-81` 有创建、编辑、删除、查询、simple-list。**实际会话运行不是按该表读取任意工具并执行。** `git grep -nE 'ChatMemoryRepository|ChatMemory|ToolCallbackProvider|AiToolService|McpServer|spring.ai.mcp' -- yudao-module-ai1-springai yudao-server/src/main/resources` 的 AiToolService 使用点为 Controller、接口、实现自身；动态装配明确是 `AiToolProvider`（runtime:951-968），不是 `ai1_tool` 记录。前端跟踪树 `git ls-files src/api/ai1 src/views/ai1` 未找到通用 tool 管理路径；存在 MCP 和会话 Tool 展示组件。通用 CRUD 属「有后端接口/持久化代码，未证明运行连接及 UI」而非完整产品。

### 4.4 MCP Server 的真实边界

`yudao-server/src/main/resources/application.yaml:191-206` 显示 server/client Starter 开关均为 false，Server 名称/版本/示例描述；`A/framework/security/config/SecurityConfiguration.java:21-36` 对自动配置的 MCP 协议路由有专门安全规则，**必须在实际对外部署前独立核验认证及授权**，本次不运行或接入。当前仅能确认 Starter、示例回调与配置；未见项目自己实现完整企业 Server 业务资源授权、凭证生命周期、租户成员身份传递与企业操作审计。Server 只考虑在企业 Adapter 业务能力成熟后用现有 SDK/Starter 受控暴露，不重复实现协议，也不直接开放示例工具。实际 Server transport、TLS、协议协商、跨平台客户端兼容性均 `NOT_TESTED`。

## 5. 防御性控制与集成治理评估

| 控制面 | 已观察到的基础 | 采用前必须确认/扩展 |
|---|---|---|
| 平台开关与管理权限 | AI 模块默认不启用，Starter Server 默认关闭，stdio 默认关闭；Controller 有权限注解，McpForm 有对应能力显示限制。证据见 MCP-02/04/11 | 保持默认安全配置；部署管理、网络访问与本地进程权限最小化；只允许授权管理者配置，不以 UI 隐藏代替后台授权。 |
| 企业出站身份 | 配置可携请求凭证，已有租户 + 会话用户上下文，MCP 资源所有者/公开模型（MCP-10/11/21/26） | 组织身份映射、凭证分租户管理/最小权限/轮换、凭证引用与敏感配置回显控制、传输安全；真实租户 SQL 策略由其他专项核验。 |
| 工具范围与调用授权 | 绑定、可用性、allowlist、运行时复查（MCP-07/20/21） | 企业 API 一律按已认证企业、用户、动作、对象和字段权限重新校验；公开 Agent/MCP 只是资源可见性，不能继承私有 ERP 凭证或业务权限。对撤权及时性另做批准的正常业务验收。 |
| 输入与输出约束 | Schema 透传、VO 校验、结果截断和脱敏（MCP-09/13/29） | Schema 不是最终业务校验；以 Adapter 权威 DTO、字段范围和业务约束为准。工具返回当作不可信业务数据，限制数据出境并明确字段级脱敏；本轮不宣称所有日志/返回都安全。 |
| 写操作确认 | 限额与消息停止存在；未找到人工确认协议（MCP-22/34） | 默认先实现最小权限只读工具；写操作必须有确定性策略、可理解的授权确认、关联外部业务结果、取消/补偿政策。用户停止生成不表示远端已提交事务被撤销。 |
| 外部系统可靠性 | MCP 超时与缓存失效；不自动重跑有副作用的调用，已有 Redis 幂等基础（MCP-30/31/32） | 按外部 API 语义区分超时未知、业务失败和成功；建立操作幂等、状态对账、补偿/人工处理。不把模型重试、消息队列恢复当外部事务可靠性。 |
| 审计与追踪 | 聊天 tool part、request log、用量与状态（MCP-12/23） | 企业持久审计需关联调用标识、操作者、授权决策、业务对象、确认与外部回执；按保留/脱敏策略独立治理，不能仅依赖可删除消息记录。 |

以上为防御性架构控制点，不含攻击测试或利用复现。权限/安全专项对部署配置及运行验证未完成，不给出安全通过结论。

## 6. DB、Mapper 与前端证据

| 实体 | 已观察的代码/SQL | 当前程度 |
|---|---|---|
| `ai1_mcp` | `A/dal/dataobject/mcp/AiMcpDO.java:23-115` 继承 TenantBaseDO，`A/dal/mysql/mcp/AiMcpMapper.java`（ServiceImpl:152-185,225-234,277-318 实际调用）；`S:230-251` PK id，name/transport/url/headers/config/status/description/request_timeout_ms/user_id/public_status/allowed_tools/tools_snapshot/tenant_id 及通用字段 | 测试 DDL + 业务 CRUD 已有；生产表、实际索引/约束未知 |
| `ai1_agent` | `A/dal/dataobject/agent/AiAgentDO.java:137-174`，`S:153-187`；PK id，UNIQUE tenant_id/code，mcp_enabled/mcp_ids 等 | 列表持久化，不是独立企业工具授权关系表 |
| `ai1_tool` | `A/dal/dataobject/model/AiToolDO.java:16-46`，`A/dal/mysql/model/AiToolMapper.java`，`A/service/model/AiToolServiceImpl.java:38-99` | CRUD 持久化代码存在；未找到相应 DDL，UI/API 封装未发现 |
| `ai1_session_message` | `A/dal/dataobject/session/AiSessionMessageDO.java:31-191`；`S:206-228` PK id，session_id、role、parts、status、模型/使用量、引用、tenant_id；`A/service/session/runtime/AiSessionStreamRuntime.java:1211-1225` 持久化 | tool 调用日志内嵌 JSON parts，非独立审计表 |
| `ai1_request_log` | `A/dal/dataobject/requestlog/AiRequestLogDO.java:33-156`；`S:86-114` PK id，request_id、agent_id/session_id、user_id、biz、model、status、tokens、tenant_id；`A/service/requestlog/AiRequestLogServiceImpl.java:153-181` 写入 | 模型用量和请求日志，不能证明每个企业动作有审计 |
| `ai1_model_provider` | `A/dal/dataobject/model/AiModelProviderDO.java:22-73`；`S:268-285` PK id，平台、连接与凭证配置（不摘录值）、tenant_id | 模型服务配置非通用企业连接器目录 |

SQL 检索证据：对 Git 跟踪 `*.sql` 执行 `git grep -ilE 'create[[:space:]]+table.*ai1_' -- '*.sql'`，仅测试 `create_tables.sql` 命中；逐行扫描 `sql/` 下 SQL 文件 `CREATE TABLE` 与 ai1_/ai_ 名称组合未发现业务建表。`sql/mysql/ruoyi-vue-pro.sql:4243-4246,6851-6854,6866-6868` 有 tool/MCP 菜单权限初始化，**不是业务表 DDL**。不能把多数据库字典/菜单匹配当生产建表证据，也不能把测试 SQL 当成生产 SQL；生产 DDL/索引/部署 `UNKNOWN`。测试表多数仅 PK，未证明生产唯一/普通索引、真实数据存在。未查询真实数据库。

前端路径与调用证据：

| 路径 | 观察到的功能 |
|---|---|
| `F/src/api/ai1/mcp/index.ts:52-110` | MCP 列表、详情、CRUD、上架、连接测试 REST 封装 |
| `F/src/views/ai1/mcp/McpForm.vue:13-26,280-311,375-376,506-515` | 传输选择、配置、选工具、连接测试、保存 |
| `F/src/views/ai1/mcp/{my,market,manager}/index.vue`、`components/McpPreview.vue`、`components/McpToolTable.vue` | 已确认文件存在；完整页面行为未运行 |
| `F/src/views/ai1/agent/AgentForm.vue:173-185,333-359` | 已有 MCP 关联选择与保存 |
| `F/src/views/ai1/session/components/SessionMessageTool.vue:18-85` | 工具分块状态、结果、错误、耗时展示 |

未发现单独通用工具管理前端 API/页面路径；对 `/ai1/tool` 的后端管理接口不能据菜单行推断可用。

## 7. 已有测试源码（NOT_TESTED）

| 测试证据 | 源码覆盖意图 |
|---|---|
| `T/service/mcp/AiMcpServiceImplTest.java:133-290,309-532` | 创建配置、allowlist、连接测试、编辑/删除/引用与状态 |
| 同文件 `552-711` | 可用资源、工具调用权限及相关参数校验 |
| 同文件 `873-1210` | 多客户端、缓存、初始化/发现失败重建、业务异常与连接异常区分（仅测试源码） |
| 同文件 `1265-1350` | 存在 Streamable HTTP 初始化/发现/调用和 stdio 发现调用测试方法，未执行 |
| `T/tool/mcp/AiMcpToolProviderTest.java:96-180,197-240` | 实际工具回调、名单过滤、授权复查、阈值装配 |
| `T/tool/AiToolCallbackRecorderTest.java:27-78` | 执行成功/失败、超次数、停止后的记录行为 |
| `T/framework/ai/core/model/mcp/DouBaoMcpTests.java:10,26,35` | 示例 MethodToolCallbackProvider/模型调用测试，未执行；不证明生产 Server |

本专项作者未运行测试或外部工具。汇总验证已在同 SHA 隔离快照独立编译 AI1（含 MCP 源码）并执行 `AiMcpUtilsTest` 两个选定纯本地用例（见 `SOURCE-AUDIT-TEST-REPORT.md` TV-05/06）。外部 SDK 协议实际兼容性、认证、真实 ERP 数据权限、工具调用、超时/重试/取消、多实例、前端交互仍待授权验收。

## 8. StarCore 集成建议（不是正式设计冻结）

优先路径（逻辑依赖）：企业业务 REST API → Java Adapter → Spring AI Tools → 现有 Agent 会话运行框架。现有 `AiToolProvider` 为最佳扩展位置候选（`A/tool/AiToolProvider.java:21-33`），保留 `AiToolContext`、标准回调、日志、模型、多轮对话及流式消息。企业侧正常业务 API 与授权查询要由业务服务承担；不要让模型直接构造任意目标或代替业务授权。复用基础 HTTP/异常、超时及幂等原语，ERP/CRM/MES/WMS/OA 的接口 DTO、身份、参数映射、数据权限、外部结果语义由各 Adapter 按实际接口契约实现。业务模块已有 CRUD（ERP/CRM 等）不自动等于已注册企业 AI Tools。

必要时另一路：外部 AI Agent → 受控 MCP Server（现有 SDK/Starter 候选）→ 同一个 Java Adapter → 企业 REST API。仅对经过审批、明确授权和审计的企业操作提供接口；不要维护第二套业务逻辑、第二套租户判断或示例 Server 当正式生产 Server。先保留当前 MCP Client 管理及回调能力，待明确开放给哪些外部 Agent 后再评估 Server 认证/部署/传输。

| 复用分类 | 内容与依据 |
|---|---|
| DIRECT_REUSE | MCP Client、Streamable HTTP、工具发现/名单、多个服务 CRUD 页面、连接缓存和工具 callback 记录（MCP-01/03/05/06/07/08/12/13/14/19/30）；均是静态候选，生产 schema 和运行仍待验证 |
| EXTEND | MCP/Tool 权限策略、企业连接器配置/凭证管理、Schema/DTO 校验、统一调用审计、通用工具管理与 Agent 动态装配衔接（MCP-09/10/11/18/20/21/23/26/28/29/31/32）；沿现有 Controller/Service/UI/Provider 扩展，具体字段、接口和授权维度待 T01 决策 |
| SELF_DEVELOP | 各企业系统 Java Adapter、企业动作/对象级授权、用户确认、业务幂等/外部结果账本、审计和业务接口映射（MCP-22/23/29/32/33）；复用 OAuth2/HTTP/工具基础，是否集成 Webhook 随实际系统需求确定（MCP-25/27） |
| DO_NOT_DUPLICATE | SDK MCP 协议客户端和 transport、Spring AI ToolCallback、已有动态装配及会话展示/基础日志（MCP-01/03/05/08/16/19/12/34）；Server 采用已有 SDK/Starter 而不从头实现协议（MCP-02），但须补企业 Server 安全闭环；stdio 仅受控候选（MCP-04） |

## 9. 阻塞项与后续验证（不执行）

1. 确认目标版本与定制 Spring AI 预览 BOM 可获得性、MCP SDK 实际解析版本、JDK/Boot 兼容性；模块启用应由拥有者批准并在隔离环境验证。
2. 获取对应 AI 生产建表/升级脚本，特别 ai1_mcp、ai1_agent、ai1_tool、会话与日志；对比测试 DDL 与实体映射。没有生产库证据前不得宣称业务可上线。
3. 由权限专项核验企业、租户、用户、部门、角色、工具与数据的合成策略；确定凭证访问策略与受控出站网络。MCP Server 的认证授权属于开放前硬门槛。
4. 取得各真实 ERP/CRM/MES/WMS/OA API 规范、认证方式、只读/写操作范围、限流超时、幂等/回执及数据权限合同；不得凭现有模型 Provider 或 Person 示例承诺完成集成。
5. 后续安全的正常业务测试需覆盖管理、发现、模型工具兼容、取消异常、受授权数据和审计、跨节点恢复；本轮只有静态源证据，未运行任何测试。

等待产品所有者审核，不开发 ERP Adapter，不开发 MCP Server，不修改 AI 源码及数据库，不冻结架构。
