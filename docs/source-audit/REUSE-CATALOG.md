# StarCore Enterprise AI — T00 四类正式复用清单（待所有者审核）

## 0. 判定规则及证据索引

本清单绑定后端 `d957cce0acec0d61e370a554de6ff415ca7bdf5c` / 前端 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`。按 **可独立作出复用决策的能力包** 归并，并非直接把 229 个跨专项检查项相加为功能数。一项能力包只有一个主分类；跨专项证据可以复用；D 是对已有基础能力禁止重建的规范，不是另外一套功能。A/D 表示已证实存在实际实现链、可优先保留的候选，**不等于生产业务验收或无条件上线**。正式采用仍依赖生产 DDL、装配、运行与授权验证；B 的增量字段/接口/权限描述只是设计需求，不冻结命名、数据库或 API；C 为达到目标业务语义所缺层，不要求复制底层实现。

证据编号可定位以下报告独立明细表的完整源码路径、关键类方法、调用入口、DB、API 和组件；以下表再给关键主链便于决策。目录宏（相对各仓根）：`A`=后端 `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/`，`P`=后端 `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/`，`Y`=后端 `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/`，`I`=后端 `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/`，`S`=后端 `yudao-framework/yudao-spring-boot-starter-websocket/src/main/java/cn/iocoder/yudao/framework/sse/`，`W`=前端 `src/`。`TEN/PER`=`TENANT-PERMISSION-AUDIT.md`；`AG`=`AI-AGENT-AUDIT.md`；`KB`=`KNOWLEDGE-MODULE-AUDIT.md`；`SSE`=`SSE-STREAMING-AUDIT.md`；`MCP`=`MCP-TOOLS-INTEGRATION-AUDIT.md`；`FE`=`FRONTEND-REUSE-AUDIT.md`。物理表、接口完整库存与 VO 见 `DATABASE-API-AUDIT.md`。测试以 `SOURCE-AUDIT-TEST-REPORT.md` 为准。

## DIRECT_REUSE

| ID | 功能（静态基础可直接使用候选） | 调用链、存储、API / UI 证据 | 复用注意事项与关联审查项 |
|---|---|---|---|
| A-01 | 租户 CRUD、套餐、启停、管理员配置 | `Y/controller/admin/tenant/TenantController.java:80-132` → `service/tenant/TenantServiceImpl.java:100-160` → TenantMapper/TenantDO；`system_tenant`、`system_tenant_package`；系统租户管理页 | 保留隔离域管理；套餐不是企业资源 ACL。TEN-01、TEN-02、TEN-03、TEN-10、TEN-11 |
| A-02 | 企业内单租户部门树 | `Y/service/dept/DeptServiceImpl.java:50-101,283-289` → DeptDO/Mapper；`system_dept`；部门树 UI | 复用树，不把单 deptId 解读为多部门。TEN-13 |
| A-03 | 部门/本人数据权限基础扩展点 | `yudao-framework/yudao-spring-boot-starter-biz-data-permission/.../DeptDataPermissionRule.java:91-145` + `Y/framework/datapermission/config/DataPermissionConfiguration.java:18-25` → 角色范围，Mapper 查询 | 仅已纳入规则的关系库业务表；具体知识 ACL 列 B/C。PER-05 |
| A-04 | Agent 基本 CRUD、配置、草稿、状态及列表 | `A/controller/admin/agent/AiAgentController.java:55-154` → `AiAgentServiceImpl.java:105-244,370-481` → AiAgentMapper/DO `ai1_agent`；`W/views/ai1/agent/AgentForm.vue`、`home/`、市场列表 | AI1 生产 DDL/装配门槛，保留配置身份；草稿生成、公开市场策略需与企业规则分离。AG-01、AG-02、AG-03、AG-06、AG-08、FE-01 |
| A-05 | 模型、供应商、Embedding/Reranker 配置管理 | `A/service/model/AiModelServiceImpl.java:204-212,391-408` → AiModelFactory/AiModelMapper；`ai1_model/provider`；ModelSelect、ProviderList、ModelForm | 不将当前 AI 模型配置等同 RAGFlow 引擎内部配置；凭证/可用范围扩展。AG-11、AG-21、KB-29、FE-12 |
| A-06 | 当前用户历史、消息持久化、多轮文本历史 | `A/controller/admin/session/AiSessionController.java:55-95` → `AiSessionServiceImpl`；`AiSessionMessageServiceImpl.java:156-180,243-275` → MessageMapper；`ai1_session`,`ai1_session_message`；`W/views/ai1/session/my/index.vue` | 本人会话级能力，历史权限策略、业务引用语义另 B。AG-17、AG-18、AG-20、SSE-39、SSE-40、FE-07 |
| A-07 | 长期记忆管理及归档 | `A/controller/admin/agent/memory/AiAgentMemoryController.java:52-116` → `AiAgentMemoryServiceImpl.java:137-174,203-204,330-349` → `ai1_agent_memory`；记忆页面 | 用户+Agent 粒度；保留期限、企业/成员退出可见性需政策补齐。AG-22 |
| A-08 | Token 消耗与模型请求日志 | `A/service/requestlog/AiRequestLogServiceImpl.java:57-66,142-181` → RequestLogDO/Mapper；`A/service/usage/AiUsageServiceImpl.java` → UsageController；Usage UI | `AiUsageUtilsTest` 30 个选定用例实测通过，未验真实供应商账单；缺费用计价（C）。AG-38、FE-17 |
| A-09 | PMS 库成员和内容协作管理基础 | `P/controller/admin/kb/library/PmsKnowledgeLibraryController.java:71-108` → LibraryServiceImpl/Mapper；`P/controller/admin/kb/content/PmsKnowledgeDocumentController.java` → DocumentServiceImpl；`pms_knowledge_*`；`W/views/pms/kb` 相关页见 KB 报告 §8.3 | PMS 独立编译通过；保留标签、文件夹、模板、回收及协作交互；业务权威候选非冻结，生产 DDL 缺失；企业 ACL 联通列 B/C。KB-05、KB-09、KB-11、KB-15、KB-48、KB-49 |
| A-10 | 通用 SSE 连接及在线通知（非 AI 任务） | `S/core/controller/SseController.java:62-147` → SseEmitterSessionManager → `S/core/sender/SseMessageSender.java:58-193`；`I/api/sse/SseSenderApiImpl.java:16-40`；用户连接内存/MQ；演示页 `W/views/infra/sse/index.vue` | 只承诺静态在线传输，不把 Pub/Sub 作为耐久事件日志；默认关闭；SSE-01、SSE-02、SSE-03、SSE-04、SSE-05、SSE-06、SSE-07、SSE-08、SSE-09、SSE-12 |
| A-11 | AI 会话消息过程、文本/心跳/结束/异常和停止 | `A/controller/admin/session/AiSessionMessageController.java:51-73` → `AiSessionMessageServiceImpl.java:90-109,184-209` → `AiSessionStreamRuntime.java:418-533,791-855,980-1035,1249-1439` → Redis 结果流/消息；`W/api/ai1/session/message/index.ts:88-146`、会话页 | 已有消息级续传、异常、停止和部分回答，保留语义而非引入通用 SSE 的第二 AI 下行；任务业务扩展见 B/C。AG-04、AG-07、SSE-14、SSE-15、SSE-16、SSE-17、SSE-20、SSE-21、SSE-22、SSE-23、SSE-24、SSE-32、SSE-35、SSE-37、SSE-46、FE-03 |
| A-12 | MCP Client 配置、资源管理与工具发现、调用及记录 | `A/controller/admin/mcp/AiMcpController.java:48-155` → `AiMcpServiceImpl.java:178-225,418-527,575-604,648-737` → AiMcpMapper/DO `ai1_mcp`；`A/tool/mcp/AiMcpToolProvider.java:106-184` → callback；`W/views/ai1/mcp/McpForm.vue` | 保留 Streamable HTTP、工具列表和现有连接缓存，不准未经治理的外部工具调用；配置/权限生产化见 B。AG-27、MCP-01、MCP-03、MCP-05、MCP-06、MCP-07、MCP-08、MCP-12、MCP-13、MCP-14、MCP-30、FE-15 |

## EXTEND

| ID | 现有能力包及对应缺口 | 实际代码落点（完整链/表/API/UI 见编号） | 预期扩展方式、接口/字段/权限需求及兼容风险（不冻结） |
|---|---|---|---|
| B-01 | 租户身份到企业成员上下文、企业切换 | TEN-06、TEN-09、TEN-12、TEN-16、AG-09、KB-06、KB-41、PER-07、FE-18；TenantController/TokenSecurity/TenantContext，系统租户与账号 | 现有租户与认证不重写；业务成员/企业状态和上下文来源由 C-01 定义；加受权成员切换/查询、登录态及上下文失效、缓存/异步传播；防止将平台管理访问混同普通企业成员。 |
| B-02 | 多部门范围、部门级授权 | TEN-15、AG-10、KB-07、KB-42、PER-08、FE-19；`AdminUserDO.java:29-62`、DeptServiceImpl、PMS LibraryMember | 多部门成员关系见 C-02；扩展现有数据范围计算与前端选择器，不把主部门/多岗位误作多部门；需成员部门集合、有效期、授权范围接口及规则迁移。 |
| B-03 | 知识库业务 CRUD、分类、状态、管理页面 | KB-01、KB-02、KB-03、KB-04、KB-10、KB-11、KB-48、KB-49、KB-52、FE-09；`P/service/kb/library/PmsKnowledgeLibraryServiceImpl.java:55-138`；`AiKnowledgeController`、KnowledgeForm | 推荐一套权威业务库（PMS 候选）并扩企业属性、分类、发布状态；保留筛选/管理交互；新增业务与外部投影关联查询和状态同步权限；不要共用 AI1 的公开/索引 status 作审核状态。 |
| B-04 | 文档导入、预览、处理状态与清理一致性 | KB-13、KB-15、KB-23、KB-24、KB-25、KB-45、FE-10、FE-11；`P/service/kb/content/PmsKnowledgeDocumentServiceImpl.java`；`A/controller/admin/knowledge/AiKnowledgeDocumentController.java:40-139` → DocumentService/Mapper | 复用 UI 上传/导入及 infra 原件；业务登记一次，处理投影异步；增加版本/期望/实际/失败及对账状态查询、重解析与删除权限；远端索引和数据库非同一事务，避免虚假完成。 |
| B-05 | 现有知识成员/内容 ACL 扩展为企业授权 | KB-08、KB-40、KB-42、KB-43、KB-46、KB-47、PER-07、PER-08、PER-09、PER-10、PER-12、PER-13、FE-20；`P/service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java:201-275`、`content/PmsKnowledgeContentPermissionServiceImpl.java`，`pms_knowledge_*_member`；AI1 owner/public | 复用现有成员/权限 UI 和规则实现，统一授权权威；扩展主体（企业/部门/角色/用户）、资源级别、动作、有效期与授权变更接口；检索、任务、历史、缓存及下载与撤销策略联动。跨企业特殊授权列 C-03；不宣称现有权限已贯通。 |
| B-06 | 多知识绑定与检索服务入口 | AG-12、KB-28、KB-34、KB-35、KB-36、KB-38、KB-39、KB-44、PER-14；`A/tool/knowledge/AiKnowledgeSearchToolProvider.java:90-194` → `A/service/knowledge/search/AiKnowledgeSearchServiceImpl.java`；AgentForm | 改为统一业务库标识及授权文档范围；通过 C-05 Adapter，补可用检索诊断、Top K/分数语义、来源、授权复核，异构模型不可直接比较分数。旧 chunk 编辑/检索配置需隔离或迁移。 |
| B-07 | Agent 生命周期、企业使用授权及工具绑定 | AG-05、AG-09、AG-10、AG-13、AG-26、MCP-20、MCP-21、FE-13；`A/service/agent/AiAgentServiceImpl.java:105-305,370-438` → AgentMapper/DO；`A/service/session/runtime/AiSessionStreamRuntime.java:944-992`；AgentForm | 增加可用企业/成员/部门、发布配置、可用工具与知识范围、使用授权接口；避免破坏已有个人 Agent/会话及保存校验。 |
| B-08 | 会话历史、上下文预算与企业记忆 | AG-16、AG-19、AG-22、PER-15、TEN-16、FE-02、FE-07；`A/service/session/runtime/AiSessionStreamRuntime.java:1046-1083`；`AiSessionMessageServiceImpl.java:243-275`；AiAgentMemoryServiceImpl | 原生历史策略不等同 Spring ChatMemoryRepository，也不保证最大上下文 token；补模型/附件/工具预算、成员上下文、保留期/撤权处理、历史读权限及清除范围；保持现有消息兼容。 |
| B-09 | Prompt 编辑与发布交互 | AG-40、FE-14；`A/dal/dataobject/agent/AiAgentDO.java:93-118` + AgentForm；runtime 构建系统指令 | 保留表单和运行注入；接 C-07 版本管理，增加绑定版本/可编辑与发布权限、变更记录和回滚界面；历史运行固定版本。 |
| B-10 | 业务引用与溯源显示 | AG-20、KB-37、SSE-30、SSE-43、FE-08；`AiSessionMessageDO.java:78-88`、`AiSessionMessageServiceImpl.java:243-270`、`W/views/ai1/session/components/SessionMessageParts.vue` | 现有 chunkId/网页引用随当前数据拼装；接 C-10 版本化证据，改可见引用 DTO、受权预览和历史展示，不能以失效链接冒充原始证据。 |
| B-11 | 通用 SSE 多设备/集群及部署 | SSE-10、SSE-11、SSE-13、SSE-50；SseEmitterSessionManager、SseProperties、YudaoSseAutoConfiguration；nginx compose | 保留通用通道；扩设备/连接管理、配额、代理超时/关闭、监控和配置校验；不声称通用通道能重放任务。 |
| B-12 | 会话结果流到 Run 事件前端契约 | SSE-19、SSE-25、SSE-26、SSE-27、SSE-28、SSE-29、SSE-30、SSE-31、SSE-33、SSE-34、SSE-36、SSE-38、SSE-41、SSE-42、SSE-44、SSE-45、AG-31、AG-32、AG-35、AG-37、FE-02、FE-03；AiSessionStreamRuntime、MessagePartBuffer；会话 TS/Vue | 扩业务事件映射（Run/Step、增量、引用、完成、错误、心跳）、游标/顺序、断线恢复/回放、步骤展现与打字机节奏；旧消息/Redis TTL 继续可读；持久 Run/Step 与恢复语义列 C-08/09。 |
| B-13 | 工作流候选、审批集成 | AG-30、AG-33、AG-36；`A/service/workflow/AiWorkflowServiceImpl.java:107-131` TinyFlow 测试入口；`yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/controller/admin/task/BpmTaskController.java:164-165` → `service/task/BpmTaskUpdateServiceImpl.java:135-146` | 已有图设计/测试，LLM 节点拒绝；BPM 有审批入口候选，未审全业务流程/未编译 BPM。独立企业 Run 不以 TinyFlow 当成完备执行引擎；审核/审批用 BPM 评估复用，不先复制。 |
| B-14 | MCP 认证、授权、生命周期及受控出站 | MCP-02、MCP-04、MCP-09、MCP-10、MCP-11、MCP-21、MCP-26、MCP-28、MCP-31、MCP-34、AG-25、AG-26、AG-29；McpServiceImpl、McpToolProvider、SecurityConfiguration；McpForm | 保留标准客户端；扩企业连接范围、凭证引用和轮换、Schema 版本与参数校验、超时/安全失败策略、动作级授权和最小化出站；stdio 默认关闭，Server 身份认证/授权须验证后才采用。 |
| B-15 | Tool CRUD 到动态 Provider 与运行时绑定 | AG-13、AG-23、AG-24、MCP-17、MCP-18、MCP-19、MCP-20、FE-16；`A/controller/admin/model/AiToolController.java:35-81` → `AiToolServiceImpl.java:38-99` → AiToolMapper；`AiToolProvider.java:21-33` 及 Runtime | Tool CRUD 不是统一执行注册中心；接 C-12 治理，扩登记接口、稳定工具版本/能力及权限、配置与 UI；保持 Spring AI ToolCallback 接口和既有工具分块。 |
| B-16 | 企业业务接入技术基础 | MCP-24、MCP-25、MCP-27、MCP-29、MCP-30、MCP-31、MCP-32；AI `AiVideoHttpClient.java:92-145`、系统 OAuth2 入口及 protection starter | 保留 REST、认证、超时、重试和幂等原语；仍需各企业 Adapter 的 DTO/映射/外部回执语义；Webhook 的通用登记/验签/订阅完整性未验证，按实际系统另决策。 |
| B-17 | Token/统计 UI 扩展与计量边界 | AG-38、FE-17、MCP-23；AiRequestLogDO、AiUsageServiceImpl、Usage/RequestLog 页面 | 增加企业/部门/任务维度，关联 C-13 计价和 C-12 审计；保留 unknown 语义，不能以估算补造真实计费。 |
| B-18 | 部署装配、生产 schema 与前端门禁 | SSE-48、SSE-49、SSE-50、MCP-02、PER-17、FE-20；根 POM:31,35、server POM:107,149、SQL 库存、构建报告 TV-08/10 | 正式模块启用、配套授权生产 SQL、菜单/路由、代理、profile、依赖兼容性及类型检查；当前不可上线。不是 T00 修改任务，不用测试 fixture 代正式 schema，不以页面存在当接口可用。 |

## SELF_DEVELOP

| ID | 必须自主实现的目标业务层（非复制底层） | 缺口证据与理由 | 依赖、设计边界 |
|---|---|---|---|
| C-01 | 集团、企业主体与人员-多企业成员关系 | TEN-12、TEN-14、AG-09：`system_tenant` 与租户账号，`AdminUserDO` 单隔离域，未发现目标成员模型 | 复用租户、统一身份/RBAC；待决集团与法人、隔离域基数、加入/退出、生效权限；不预设正式表。 |
| C-02 | 多部门成员关系与上下文业务策略 | TEN-15、FE-19、AG-10；实际单 `deptId`、部门树 | 复用 DeptService/选择组件，定义多归属范围、主部门及授权继承；依赖 C-01。 |
| C-03 | 集团跨企业显式共享和统一授权决策层 | PER-11、PER-16、KB-44、KB-46；PMS 内容 ACL 与 AI1 owner/public 独立，无外部授权适配 | 在 B-05 继承已有协作权限基础，新增跨主体许可、授权撤销、目标资源可访问范围与决策审计，默认拒绝；外部引擎只消费确定范围，不把跨租户管理权限当共享。 |
| C-04 | 文档版本、密级、审核发布、有效期/归档业务状态 | KB-26、KB-27、KB-25；PMS 回收、AI1 process_status/replace_document_id 不等价版本与审核 | 以单一权威业务知识域 + infra 原件为根；审批优先评估 BPM，补审核决策、有效版本、过期、发布与回收规则。 |
| C-05 | RAGFlow Adapter 与可靠索引投影/状态对账 | KB-51、PER-16、KB-45、KB-52；`AiKnowledgeIndexService`/`AiKnowledgeSearchService` 现为本地原生处理，无 RAGFlow 实现 | 业务标识↔Dataset/Document/版本映射，以路线选定的外部引擎 API 为准；幂等同步、查询状态、引用回传、异常补偿。引擎版本及 ACL 能力待验证。 |
| C-06 | 企业问题理解与知识/业务路由（领域、意图、歧义、多领域） | KB-39、AG-12、AG-30、MCP-33：现有是绑定库/模型工具选择；在实际 AI1、PMS Java 和 AI1 UI 检索意图识别、智能路由、KnowledgeRoute/IntentClassifier 专用符号，未见独立企业语义路由实现 | 复用 Agent/Tools，先授权再根据用户问题进行库/业务能力选择；区分无结果与含糊问题；多知识/结构化查询、综合分析经可观测路由。不能让模型自行决定权限。 |
| C-07 | 独立 Prompt 版本、发布和回滚 | AG-40、FE-14；Agent systemPrompt 编辑并非独立版本库 | 复用 Agent UI/配置与模型客户端，定义版本、发布授权、绑定和历史记录。 |
| C-08 | 企业 Run/Step 领域对象及编排状态机 | AG-31、AG-33、AG-34、AG-35、SSE-47、SSE-42；现有消息状态和工具 part 不是全流程步骤；TinyFlow LLM 节点拒绝 | 扩展上层业务任务/步骤/输入输出、审批及取消，不另造基础 AI 会话 worker/ChatClient；是否多 Agent 协作、独立任务、审批依需求确认。 |
| C-09 | 业务事件耐久记录与业务检查点/恢复 | AG-32、AG-36、SSE-36、SSE-38、SSE-44、SSE-45、SSE-47；Redis Stream 有 TTL/重放及终态修复，无耐久通用事件与副作用续跑 | 依 C-08，事件顺序、投影、检查点、执行审计、业务成功/未知状态和人工确认；复用结果流传输，不盲目重试已执行的外部副作用。 |
| C-10 | 企业级稳定引用与文档版本来源证据 | KB-37、SSE-43、FE-08；消息 chunkId/web引用、当前引用解析，不是不可变版本源 | 依 C-04/05 与统一权限、B-10；建立有效文档版本与引擎引用映射，历史证据访问及撤权由所有者确定。 |
| C-11 | ERP/CRM/MES/WMS/OA 等 Java Adapter 及结构化业务查询 | MCP-33、MCP-29、MCP-31、MCP-32、KB-39；现有各业务 CRUD、HTTP 基础不是外部业务 API 适配器 | 每系统按真实接口合同、字段/单位、身份、权限、授权操作、结果回执与只读/写边界；同一 Adapter 供 Tools/MCP，不复制外部系统。 |
| C-12 | 统一 AI 工具治理、人工确认及企业审计 | AG-28、MCP-22、MCP-23、MCP-18、FE-16；动态 Provider/回调日志已有，缺企业业务能力登记、发布/审批、授权决策和外部事务审计 | 基于 B-14/15、C-11，统一工具版本/可调用主体、审计和确认；外部 MCP Server 若业务需要则复用协议实现并接同一 Adapter，不复制治理。 |
| C-13 | 模型成本、预算和费用统计业务口径 | AG-39、FE-17；已有 token 统计和 request log，无价格版本/币种/费用结算域 | 依 A-08/B-17；区分真实厂商回执与估算、费用政策与用户可见性。 |
| C-14 | 企业知识治理（质量检查、知识图谱/Wiki 的业务编排与发布） | KB-25、KB-26、KB-51；AI1、PMS 真实管理/检索源码；额外在两模块 Java 及 AI1 UI 搜索 knowledge graph、知识图谱、Wiki、知识质量，未检出目标独立业务实现（少量非功能词命中排除） | 不从零重写引擎图谱、Wiki 生成或质量算法；由固定 RAGFlow 版本证明相应引擎能力后，仅自研业务审核、质量规则、来源/ACL、发布和对账。外部能力与版本未确定，标记 UNKNOWN/NOT_VERIFIED。 |

## DO_NOT_DUPLICATE

| ID | 禁止重复开发的基础能力（只扩业务语义） | 已有证据与边界 | 适用审查编号 |
|---|---|---|---|
| D-01 | 用户管理和基础登录认证 | `Y/controller/admin/user/UserController.java:55-105` → AdminUserServiceImpl/Mapper；系统 auth / security 过滤、Token、tenant context（TEN/PER 实际链）；system_users / oauth2 表；登录/用户页面。账号与人员成员层区别见 C-01。 | PER-01、TEN-05、TEN-04 |
| D-02 | 角色、菜单按钮与接口权限底座 | `Y/controller/admin/permission/RoleController.java:44-93`、PermissionController → RoleServiceImpl/PermissionServiceImpl → role/menu/user-role/role-menu；前端动态路由和按钮；资源授权仍须 B/C。 | PER-02、PER-03、PER-04、PER-06 |
| D-03 | ORM 租户拦截、Redis/cache 公共基础 | tenant starter `YudaoTenantAutoConfiguration.java:74-82`/`TenantDatabaseInterceptor.java:31-81`/TenantContextHolder；redis starter `config/YudaoRedisAutoConfiguration.java`、`YudaoCacheAutoConfiguration.java`、`core/TimeoutRedisCacheManager.java`；不因新集团模型再造 ORM/Redis 通用封装；例外需专门治理。 | TEN-07、TEN-08、TEN-16 |
| D-04 | 通用文件上传/存储适配 | `I/controller/admin/file/FileController.java:38-82` → `I/service/file/FileServiceImpl.java`、FileConfigServiceImpl、FileMapper；`infra_file/config/content`；`UploadFile/useUpload`。保留原件访问授权，不能把通用 URL 当企业 ACL。 | KB-12、KB-14、FE-10 |
| D-05 | 底层 SSE 连接/编码、心跳、Redis MQ 发送 | A-10 已有实现且选定编码测试通过；禁止另一套语义等价连接池/编码/广播框架；通用通知不承担耐久事件。 | SSE-01、SSE-02、SSE-03、SSE-04、SSE-05、SSE-06、SSE-07、SSE-08、SSE-09、SSE-12 |
| D-06 | 模型 ChatClient/ChatModel/Streaming 封装 | `A/service/model/AiModelServiceImpl.java:391-408` → `A/framework/ai/core/model/AiModelFactoryImpl.java` → 模型客户端；`AiSessionStreamRuntime.java:980-1035`。不重复创建各供应商底层客户端。 | AG-14、AG-15、SSE-14、SSE-15 |
| D-07 | 已有基础 Agent 对话运行与消息级 worker/Redis 续传 | AG-04 的 Controller→Service→Runtime；结果流、会话和消息保留。C-08/09 为业务层，不重造单回复队列、取消、增量/回放协议。 | AG-04、AG-07、AG-17、AG-18、SSE-22、SSE-23、SSE-24、SSE-35、SSE-37、SSE-46 |
| D-08 | 基础 Spring AI Tools 和回调协议 | `A/framework/ai/config/AiAutoConfiguration.java:515-545`、`A/tool/AiToolProvider.java:21-33`、`AiToolCallbackRecorder.java:91-118`，现有 Person 仅示例；保留标准 Schema/回调抽象与日志。 | AG-23、AG-24、MCP-15、MCP-16、MCP-19、MCP-12 |
| D-09 | MCP SDK 协议/传输基础 | `AiMcpServiceImpl.java:687-737`、对应 Starter POM，MCP Client 已真实实现；Server 示例非企业功能；若需 Server 复用 SDK 协议，自己只补业务、认证授权。 | MCP-01、MCP-02、MCP-03、MCP-04、MCP-05、MCP-08 |
| D-10 | RAG 解析/分块/Embedding/索引/召回重排引擎 | 已有 AI1 `AiKnowledgeIndexServiceImpl`、`AiKnowledgeKeywordIndexer`、`AiKnowledgeSearchServiceImpl`；实际 SimpleVectorStore；目标由 RAGFlow 接管。不得再自研整套 OCR/向量库/全文检索/Reranker，或对同一业务版本双索引双写。验证目标引擎质量而非复制旧实现。 | KB-16、KB-17、KB-18、KB-19、KB-20、KB-21、KB-22、KB-30、KB-31、KB-32、KB-33、KB-50 |
| D-11 | 通用前端消息/Markdown/代码/表格渲染 | `W/views/ai1/session/components/SessionMessageParts.vue` → `W/components/MarkdownView/index.vue:2-65`；SessionList/SessionMessageInput/API 流。保留通用组件、完善语义与类型检查。 | FE-04、FE-05、FE-06、SSE-18 |

## 5. 防止重复与验收边界

A/共用基础与 D/禁止复制条款存在证据交叉，但主决策包按其职责计数，D 不是第二套生产模块。例如 A-11 复用实际 AI 会话链、D-07 禁止重建等价运行设施，B-12/C-08/C-09 为新增企业业务语义，不能将它们解读成四套实现。PMS 业务知识域与 AI1/RAGFlow 的取舍、模块启用、权限模型及运行验证均须 T01 决策。审查项目统计与本清单决策数量分别在状态报告按真实表行计算；运行验收未执行的部分仍 `NOT_TESTED`，不因分类 A/D 改成 PASS。未经所有者审核不得开始 T01 架构冻结或业务开发。
