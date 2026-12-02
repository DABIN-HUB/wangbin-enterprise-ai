# MODULE-BOUNDARY — 模块责任、复用清单与前端/费用架构

T01 概念设计，所有新增逻辑职责并非现存模块名或正式接口。主需求来源 [PRODUCT-REQUIREMENTS.md](PRODUCT-REQUIREMENTS.md)；T00 审查实际类、路径、方法、SQL、前端页面见相应专项和 [复用清单](../source-audit/REUSE-CATALOG.md)。不对未装配的模块作默认可用承诺。本文件是 FE-001/002/003/005/006、COST-001~004 主责文档，并提供跨域边界。

## 1. 模块职责与调用边界

路径简写：`Y` = 后端 `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/`；`I` = `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/`；`A` = `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/`；`P` = `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/`；`F` = 前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web/src/`。均为 T00 已核查实际路径。

| 逻辑模块 / 定位 | 角色、输入→输出、处理与责任 | 现有源证据 / 新增需求与复用 | 禁止越界、异常及验收 |
|---|---|---|---|
| System/Framework/Infra 基础 | 管理员/普通用户使用认证、账号、角色、部门、租户、文件；输出用户上下文、功能权限与受控原件服务 | `Y/controller/admin/user/UserController.java:55-105` → `AdminUserServiceImpl`；`Y/service/permission/PermissionServiceImpl.java:134-242,275-333`；`Y/controller/admin/tenant/TenantController.java:80-132`；`I/controller/admin/file/FileController.java:38-82` → `FileServiceImpl`; tenant/security/data-permission starters；A-01~03/D-01~04；ENT/SEC-001/002/007 | 不直接授予集团企业内容读权；上下文不明拒绝；需要实际授权验收和数据库条件。 |
| 企业成员与组织（规划增量） | 人员、集团/企业、部门与角色管理者，处理成员关系、状态、多部门与切换，输出服务端有效成员上下文 | `Y/dal/dataobject/user/AdminUserDO.java:29-62` 单 deptId；TEN-12/14/15；C-01/02；ENT 全域 | 不另造基础登录/租户拦截；企业对应隔离域与身份方案 Q04~08；SEC-001 通过后供其他模块。 |
| 业务授权决策（规划增量） | 资源/部门/企业/角色管理者，接受服务端身份和资源动作，输出受权范围与决策证据、失效传播 | `P/service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java:201-275`，`P/service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java`；AI1 owner/public；B-05/C-03；SEC-001~011 | ADR-001/002 强制，模型和引擎非授权权威，未知默认拒绝；ACL、授权继承、历史政策按 Q09~11/15/23；验证文档、缓存、任务和引用闭环。 |
| 唯一企业知识业务域（PMS 候选） | 库管理员或有权员工，接收原件/目录/元数据/成员与审批，输出唯一业务文档及版本、有效状态、可见资源 | `P/controller/admin/kb/library/PmsKnowledgeLibraryController.java:71-108` → LibraryServiceImpl；`P/controller/admin/kb/content/PmsKnowledgeDocumentController.java:79-133` → DocumentServiceImpl；PMS 协作 CRUD 与成员/回收/标签/目录 UI；A-09/B-03~05/C-04；KB 全域 | Q06 未决，正式DDL/许可未得；不把 PMS 普通状态当审核/发布、处理状态；不与 AI1 形成第二套可编辑库。版本与授权、有效状态、回收都要验收。 |
| RAGFlow Adapter（规划增量） | 内部业务知识处理、Agent/Routing、Run 使用；输入业务文档版本/授权范围，输出外部状态、经过业务复核的检索结果和来源，执行可靠投影与对账 | `A/tool/knowledge/AiKnowledgeSearchToolProvider.java:90-194` → `service/knowledge/search/AiKnowledgeSearchServiceImpl.java` 现有检索适配入口；KB-51/C-05/B-06/D-10；RAG 全域，SEC-005/006，TECH-005 | RAGFlow 唯一生产引擎、统一服务 ADR-002：映射、隔离、范围和引用必须以固定实际版本核验，安全能力不足阻断相关上线；不双写旧 AI1 索引，不把引擎拥有者当业务主体。 |
| AI1 Agent / Model / Session / Memory | 助手/模型管理员配置模板/版本/模型；员工提交授权上下文及问题；输出会话/文本和工具分块、用量 | `A/controller/admin/agent/AiAgentController.java:55-154` → `AiAgentServiceImpl`；`A/service/model/AiModelServiceImpl.java:391-408` → `AiModelFactoryImpl`；`A/service/session/AiSessionMessageServiceImpl.java:73-109,243-275` → `AiSessionStreamRuntime`；A-04~08/D-06/07；AI-007~012 | 不另建设基础 ChatClient/ChatModel、Agent/Session；配置与历史按有效成员/权限；真实模型未验，失败/缺用量不猜。 |
| 问题理解与路由（规划增量） | 受权员工、助手配置；自然语言→意图/领域/实体/澄清/受权知识或业务数据源 | `A/service/session/runtime/AiSessionStreamRuntime.java:944-1035` 工具装配与 ChatClient；C-06/B-06；AI-001~006 | 不将关键词匹配唯一依据，不让模型决定授权；实时数据走工具、制度走 RAG，混合时保留不同依据；未知明确澄清。 |
| 企业业务 Run/Step 与事件（规划增量） | 员工发起，管理者按需审批，系统负责运行状态；输出有序耐久事件、回执、引用、异常与检查点 | `AiSessionStreamRuntime.java:418-533,630-906,1249-1439`；`AiSessionMessagePartBuffer.java`；现有单回复 Redis worker、有限结果流与终态修复；C-08/09/B-12/D-07；RUN/EVT | 增量业务语义非复制底层，消息、Run、Step 分离；模型停止不撤销外部提交；未知状态不盲重试；Q13/Q22 待决；保留真实历史、复查授权。 |
| 通用推送 / AI 会话流 | 通用通知在线推送；AI 流展示实际业务事件、消息增量、回放和停止 | `yudao-framework/yudao-spring-boot-starter-websocket/.../sse/core/controller/SseController.java:62-147` → SseEmitterSessionManager/SseMessageSender；`I/api/sse/SseSenderApiImpl.java`；AI1 自有流；`F/api/ai1/session/message/index.ts:88-146`；D-05/07/11 | 通用 SSE 与 AI 流职责不同；Redis TTL 非永久审计；多实例/代理/浏览器待验；仅受权订阅。 |
| 企业业务 Tools / Java Adapter / MCP | 管理员登记实际业务接口能力；有权员工/Agent 业务查询；输出规范化数据、来源、回执及审计；按需外部接入复用同 Adapter | `A/tool/AiToolProvider.java:21-33`、`A/tool/AiToolCallbackRecorder.java:91-118`；`A/controller/admin/mcp/AiMcpController.java:48-155` → `AiMcpServiceImpl`；`A/tool/mcp/AiMcpToolProvider.java:106-184`；MCP-18/22/33；TOOL 全域 | 首期只读候选 Q14；外部 Server Q17；正式数据源 HTTP/字段/权限合同未知，禁止模型自主授权或任意业务操作。用正常受控接口验证，不造外部事实。 |
| 费用与审计（增量结合现有） | 企业财务/获权管理者输入厂商用量、定价版本、回执、预算及归属；输出计量、分类成本、统计和审计 | `A/service/requestlog/AiRequestLogServiceImpl.java:153-181`、`AiUsageServiceImpl.java`、`AiRequestLogDO.java`；A-08/B-17/C-13；COST-001~004，SEC-010 | Token 不等于真实费用；缺失价格/用量/币种明确未知；预算和保留策略 Q16/Q18/Q24；验收见 §3。 |
| Vue3 企业工作台 / 管理体验 | 所有七类角色按权限操作，消费上述业务服务和实时事件；输出真实、可解释、可恢复的 UI 状态 | `F/views/ai1/session/my/index.vue`、`F/views/ai1/agent/AgentForm.vue`、`F/components/MarkdownView/index.vue`、`F/views/pms/kb`、文件上传，动态权限路由；FE-01~20 原证据，FE-001~006 | 不复制通用页面/组件或让前端隐藏代替授权；不要绕过 `ts:check`；接口/菜单/异常/真实交互分别验收。 |

依赖方向：基础模块不反向依赖业务知识、模型、外部系统；企业授权可供知识、路由、运行、Tools 和前端消费；知识业务域不依赖 AI1 对话；引擎处理投影非业务权威；Agent/Routing 通过领域入口访问知识/Tools，不直接自行确定目标权限；Run/Step 仅编排真实有权业务能力，事件由真实状态产生；统计和审计消费记录，不成为业务授权源。上述是逻辑设计，具体 Maven 组织及依赖环解决在 T02；不要在 T01 添加模块或改 POM。

## 2. 前端完整体验（FE-001~006、EVT-005）

### 角色和信息架构

| 工作区/页面 | 主要用户/输入 | 输出与交互、主要复用 | 正常异常/权限要求与验收 |
|---|---|---|---|
| 企业工作台与企业/部门选择 | 有效企业成员；选择合法企业及多部门上下文 | 所属企业、部门、身份、角色、可用助手/知识/任务入口；复用系统布局、导航、选择组件 | 切换时清除上一上下文的显示、订阅和异步状态，拒绝不可选身份；旧任务策略 Q22，FE-001/006 |
| 知识管理中心 | 企业/KB 管理员、授权编辑者；空间/库、目录、标签、文件、权限 | 库列表、文档目录、批量导入、状态/重试/审核/发布/版本历史、撤回/归档/回收、权限成员、显式共享接收企业及有效期；复用 PMS 页面、`UploadFile`/`useUpload` | 部分导入失败逐文件展示；区分业务状态与 RAGFlow 处理状态；有权才显示/调用下载、审核或共享；不能在索引处理中冒称发布可检索，FE-002 |
| 助手与模型管理 | AI 助手管理员、模型管理员角色；模板、领域、库/工具绑定、配置参数 | AgentForm、模型选择/Provider/ModelForm、助手列表、Prompt 版本、发布及使用范围；保留已有 AI1 UI | 配置与发布、使用权分开；失效模型/工具或知识引用明确状态；不在 UI 展示凭据；FE-003/005 |
| AI 对话页面 | 普通员工或审批者，输入自然语言及必要业务条件 | SessionList、SessionMessageInput、MessageParts、MarkdownView、代码块、表格、打字机和历史；实时数据/知识引用不同展示，缺失数据、澄清、无结果/无权限/异常明确 | 不将无权限资源名称显示为提示，不用未授权历史作模型上下文；重连/用户停止/失败后状态与权威消息一致；FE-003/006、EVT-005 |
| AI 执行时间线与历史 | 发起者、经授权审阅/审批角色；选择运行或步骤 | 已执行步骤和状态、输入摘要/输出来源、耗时、引用、工具详情/回执、失败/取消/未知/恢复；复用 AI1 SSE 客户端并适配 Run/Step 耐久事件 | 真实 Run/Step 状态，不凭 UI 模拟执行；事件重放按序去重、缺口显式恢复，订阅/重连/查看历史时当前授权，FE-004 |
| 人工确认窗口 | 有权审批人；待确认业务操作及批准/拒绝 | 明确企业、目标业务、操作概要、影响、回执/审批状态；确认与真实执行关联 | 未获得业务授权/有效确认不执行；拒绝不继续；确认后上下文或参数变化需按批准策略复查，避免承诺撤销已提交外部操作；RUN-007/FE-004 |
| 业务工具与 MCP 管理 | 授权工具/助手管理员；连接配置、实际 API 合同、发布状态 | 可用工具/版本、测试状态、工具授权绑定、失败、调用审计；复用 McpForm/ToolTable | 缺合同/密钥只显示不可用及必要说明；不展示秘密；外部 Server 按 Q17 决定，不给员工普遍管理权。 |
| 用量、费用和预算 | 企业财务/管理员、受权部门角色；企业/部门/时段、模型和统计口径 | 现有 Usage/RequestLog 组件、费用明细、预算告警及成本分维度统计 | 估算/实报/未知清楚区分；身份数据和费用访问权分开；FE-005 |

现有 `src/views/ai1` 下个人/市场/管理界面，`src/views/pms/kb` 下文档协作界面，可保留的真实 API 和页面路径详 FE/KB 专项。优先复用 `axios` 请求基础、动态权限路由、Dialog/ContentWrap/Pagination/DictTag、文件上传、MarkdownView 与会话组件，不重画所有基础 UI。新增的 ACL/状态/时间线页面为逻辑导航需求而非正式路由。前端 `ts:check` 失败是独立技术债（TECH-004），不能跳过；确保自动导入声明、生成过程、现有组件错误和六个菜单路径差异按方案审批后修复。正常验收要包括角色权限、切换后显示和取消旧请求、无结果/异常、重复事件、恢复及引用访问，不等同现有 `build:prod` 成功。

## 3. 费用/计量与审计职责（COST-001~004）

### 输入与可核验输出

- 从现有 AI1 `AiRequestLogDO`、`AiRequestLogServiceImpl`、`AiUsageServiceImpl` 得到请求标识、模型/供应商、使用量、状态、耗时和归属关联候选；T00 `AiUsageUtilsTest` 30 个局部用例仅证明部分归一化。RAGFlow 的索引模型、rerank、解析等费用若供应商提供独立回执，作为独立类别统计，不默认归入 AI1 聊天 Token。
- 记录真实供应商回执与其计量单位（输入/输出 Token 或其他合同单位）；未报告的用量为 UNKNOWN，0 仅在明确返回零且语义可确认时使用。费用记录区分原币金额与展示币种、价目版本/生效期、模型/请求/企业成员与 Run 归属；同一回执去重，防止流式片段重复累计。
- 费用预估的概念计算是 **按合同计量类别计量数 × 适用费率/合同单价单位汇总**；不是已选定的计价公式或实际厂商结算。不同费率类别、缓存/批量/其他计量、单位及舍入以厂商合同为准；真实账单对账与预估单独记录，不把估算覆盖实际。币种、税/汇率和结算周期 Q24 待财务政策确认，不能臆造。
- 统计输出：按企业、部门、模型、助手、任务、时间窗和真实/估算/未知维度过滤/汇总；用户必须有相应统计访问权。未知项与有效覆盖数显式列出，不以已知部分冒称全量成本。共享 Run、多部门、使用者组织变更时成本归属以经过确认且可追踪的执行上下文及财务政策决定。

### 业务流程与异常

```mermaid
flowchart LR
  Log["AI1 请求用量／外部处理回执"] --> Meter["统一计量与归属"]
  Meter --> Rate["固定价目版本／厂商账单或未知"]
  Rate --> Cost["真实费用／估算／未知分开"]
  Cost --> Budget["企业部门成本汇总与预算策略"]
  Budget --> UI["有权费用统计工作台"]
  Meter --> Audit["业务审计及对账"]
  Cost --> Audit
```

Q16 推荐先告警与人工管理，硬限制条件需可核验实时费用、并发与预留策略；实际规则待批准。上线前明确发起时及后续模型调用的预算授权、不足/未知如何反馈、停止后实际厂商费用归集，不能承诺用户停止使费用为零。在出现漏回执/变更价目/重放时保留原记录并对账；禁止静默补造支出数。审计访问采用 SEC-010，监控记录不得含秘密，内容级披露按正常授权。依赖：AI1/Run/Tool/企业成员、供应商正式计量合同、费用政策；COST-001~004 的各 AC 从统一清单执行。尚无外部真实账单或价格、未开始实现。

### 显式主责需求与验收落点（补充索引）

| 需求 ID | 本文设计落点 / 未来验收要点 |
|---|---|
| FE-001 | §2 工作台，真实企业及部门身份切换与上下文隔离 |
| FE-002 | §2 知识中心，授权管理、版本与发布/处理状态区分 |
| FE-003 | §2 助手配置及对话，发布、使用及历史授权 |
| FE-005 | §2 模型、用量及费用页，按已授权统计维度展示 |
| FE-006 | §2 统一加载、空结果、异常、等待、拒绝与恢复状态；关键页面可访问，敏感信息不披露 |
| COST-001 | §3 请求级用量、原始计量回执及去重 |
| COST-002 | §3 价格版本、币种、计量单位与可复算凭据；真实/估算/未知分离 |
| COST-003 | §3 企业、部门、助手、模型、任务归属及授权统计 |
| COST-004 | §3 Q16/Q24 所有者决定预算与结算策略，依据实际费用证据验收 |

以上均引用唯一需求定义及 AC-ID，不新增需求或宣称运行通过。

## 4. 直接复用/扩展/自研/禁止重复的总体映射

基础租户/认证/RBAC/Redis/文件、模型/Agent/Session、通用 SSE 和 AI1 流、Tools/MCP 协议及前端通用组件优先复用（D-01~11）。企业成员及组织、跨主体授权、文档版本发布、RAGFlow Adapter、语义路由、业务 Run/Step、长期证据/引用、业务 Adapter、费用规则等是新语义，不是重造协议或引擎。PMS 作为知识唯一权威候选需 Q06 和 V02，RAGFlow 唯一生产引擎为已给定约束；旧 AI1 检索/索引在该生产文档链不得重复执行。四类决策完整包见 T00 `REUSE-CATALOG.md`，Q20 审核其适用性和例外。无正式数据库与 API 冻结，所有权利和技术未验项目保留。
