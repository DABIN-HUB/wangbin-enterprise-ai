# 企业 AI：RAGFlow 知识库、权限与智能问答需求及架构设计

> 状态：2026-12-08 用户确认独立企业 AI 模块路线（D00 修订）。用户本轮附件第4—14章纳入需求；详尽落地任务及字段/接口以 [企业AI-RAGFlow详细开发执行清单.md](企业AI-RAGFlow详细开发执行清单.md) 为准。旧 AI1 复用路线及旧 T01 交付已被替代，独立模块 T01 待重新实施。
> 范围：前后端生产功能滚动开发，每项完成后进行普通接口与业务流程校验，用户负责最终验收；不编写或执行自动化测试，不创建新分支。开发规则以配套详细执行清单第0.1节为准。

## 1. 目标与边界

- **产品核心为 AI 助手**：企业可动态创建多个助手和知识库，助手与库多对多独立授权；每个助手可独立配置模型、提示词、欢迎语、推荐问题、上下文、回答及检索策略、Tools。用户按助手使用独立会话，后台配置而非硬编码部门或助手。
- **基础权限体系保持不变**：不得修改 `yudao-module-system`、`yudao-framework` 的租户、用户、部门、角色、数据权限逻辑或系统管理页面，不新增企业/组织/账号/通用权限系统；复用原有权限 API、角色菜单机制，只在 AI 内增加所需资源授权记录、AI 专属菜单按钮、字典及服务。部署实际已有多租户则沿用，单企业沿用既有单租户模式，不改变租户开关。
- 基于当前 `ruoyi-vue-pro-2026.11-jdk25` 源码建设企业级 AI 问答。员工用自然语言提问，不要求知道文件名、知识库编号、检索关键词或具体工具名称。
- 使用 RAGFlow 承担知识库、文件解析、分段、索引、检索和检索参数管理。员工在若依前端使用知识与 AI，管理员在若依维护知识库及权限。
- 复用若依的登录、账号、部门、角色、菜单按钮和租户体系。企业对应现有租户，不增加企业管理体系；关闭框架租户能力的部署按单企业处理，仍保留部门和知识库授权。
- 大模型可以根据问题检索一个或多个获授权的知识库，也可以调用未来注册且获授权的业务 Tools，并对结果进行问题重写、归纳、综合和结构化表达（本文将“泛化”理解为这一运行时能力，不是训练模型或改变数据权限）。
- 本期不接入任何其他业务系统接口，不建设 NL2SQL、数据库通用查询、任意 HTTP 调用、自动写入外部系统或通用工作流设计器。只留下受控 Java Tool 接入契约，知识库检索是首个真实工具。
- 不自建第二套向量索引、文档解析引擎、用户权限服务或 Agent 调度平台。独立开发企业 AI 聊天工作台与会话编排，复用框架和底层 Spring AI 类库；不接入旧 AI 的创作、联网搜索、MCP 或其他无关能力。

## 2. 当前项目事实（只读源码检查）

| 项目 | 现状及影响 |
|---|---|
| 后端目录 | `F:/ideaWorkSpace/wangbin-enterprise-ai`，分支 `develop/starcore-rebuild`，规划基线 `d957cce`。 |
| 前端目录 | `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，分支 `develop/starcore-rebuild`，规划基线 `ffe3dfc`。独立 Git 仓库；本期新增 `src/api/enterprise-ai` 与 `src/views/enterprise-ai`，不在后端 `yudao-ui` 开发。 |
| 版本 | `pom.xml:42-54` 为 `2026.11-jdk25-SNAPSHOT`、JDK 25、Spring Boot 4.1.2；`yudao-dependencies/pom.xml:98-99` 锁定本仓库的 Spring AI/JDK25 预览依赖。沿用已有 BOM，不另行升级。 |
| 原 AI 模块 | `yudao-module-ai1-springai` 为独立于本次建设的原功能，原根 `pom.xml` 和 `yudao-server/pom.xml` 默认注释状态保持；不启用、不改造其 Bean、DO、Service、前端、表、菜单或配置。 |
| 多租户 | `yudao-server/src/main/resources/application.yaml` 原有租户开关；框架提供 `TenantBaseDO`、`TenantContextHolder`、`TenantUtils`。企业 AI 自有业务 DO 按框架租户规则实现，无需重造多租户。 |
| 部门数据权限 | `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java:275-333` 已按角色计算全部、本部门及下级、自定义部门、本部门、仅本人范围。使用 `PermissionCommonApi#getDeptDataPermission(userId)` 供 AI 服务显式计算，不依赖 HTTP 线程中的隐式登录上下文。 |
| 知识权限 | 原 AI 知识库权限与本期部门及细分动作要求不同；企业 AI 在独立模块建立统一资源授权，不读取或变更原 AI 权限及资料。 |
| 问答编排 | 原项目中的 Spring AI 使用方式可作只读技术参考；本期用底层 ChatModel、工具回调与框架基础设施独立实现运行时，不依赖原 AI 会话或 ToolProvider。 |
| 来源与消息 | 本期使用 RAGFlow 字符串 ID、独立来源快照及权限依赖；不沿用原 AI 本地 Long 分块或消息兼容字段。 |
| 前端 | Vue3/TypeScript/Element Plus；沿用现有公共请求、认证、租户头、组件、权限指令和样式。`src/views/system/role/RoleDataPermissionForm.vue` 已有部门数据权限设置，不修改。企业 AI 页面及 API 独立建设。 |
| SQL | `sql/mysql/ruoyi-vue-pro.sql` 是已提供基础脚本，含原 AI 菜单但无本期 18 张 `eai_*` 业务表。新增独立 `sql/mysql/enterprise-ai.sql`，依据已确认业务与框架持久化惯例自主设计，不修改原全量脚本或任何旧资料。 |

以下简写：后端企业 AI Java 目录为 `yudao-module-enterprise-ai/src/main/java/cn/iocoder/yudao/module/enterpriseai/`，前端为上述独立仓库的 `src/api/enterprise-ai/` 和 `src/views/enterprise-ai/`。

## 3. 架构选择

| 方案 | 决策 |
|---|---|
| A. RAGFlow 同时管理知识与 Chat/Agent | 不采用：用户/租户/部门 ACL、会话及 Tools 授权易分散，形成两套权限体系。 |
| B. 改造原 AI1 编排，RAGFlow 专注检索 | 已被替代：会改变原 AI 业务、装配、表与页面，不满足独立性要求。 |
| C. **已确认：独立企业 AI 模块，Spring AI 编排，RAGFlow 专注检索** | 企业 AI 独立建设模型、会话、知识和权限内问答；复用若依基础设施与底层库，原 AI 完全保持不变。 |

采用 C，由企业 AI 模块统一决定用户可访问资源，RAGFlow 作为知识服务，不以其 Chat/Agent 替代问答运行时。

**D00 修订已确认（2026-12-08）：** 新建 `yudao-module-enterprise-ai`，Java 包 `cn.iocoder.yudao.module.enterpriseai`，表 `eai_*`，API `/admin-api/enterprise-ai/*`，权限 `enterprise-ai:*`，Vue API/页面目录 `src/api/enterprise-ai/`、`src/views/enterprise-ai/`；Redis 键、配置前缀、Swagger 分组、业务错误码、菜单路由与 Spring 组件名独立（组件名采用 Enterprise 前缀或显式独立命名，防止将来原 AI 同时启用时冲突）。原 `yudao-module-ai1-springai` 源码、菜单、权限、配置及 Maven 默认注释状态不变；不引用其业务 Service/DO、表、Redis 键或路由。不引入可自动装配原模型或向量服务的完整 starter，只使用所需的 Spring AI 模型/Chat、HTTP 类库及现有 BOM 和框架基础设施。新增独立 Maven module 及 server 依赖，不改全局组件扫描或以白名单停用旧 Bean。新增 `sql/mysql/enterprise-ai.sql` 自有 18 张业务表及新菜单，不修改原全量脚本，不迁移旧数据/角色/菜单，不执行 SQL。原任务 ID 和业务功能范围不变；T01 重新实施，旧 T02 菜单迁移问题失效。

```mermaid
flowchart LR
  UI[Vue3 独立企业 AI 工作台] --> API[企业 AI Admin API]
  API --> IAM[现有租户 / 部门 / 角色权限]
  API --> KB[知识库管理与资源授权]
  API --> RUN[独立 Spring AI 编排与会话 SSE]
  RUN --> POLICY[AI 统一授权服务]
  KB --> POLICY
  POLICY --> IAM
  KB --> MAP[(本地知识库/文档映射与ACL)]
  POLICY --> MAP
  RUN --> TOOL[授权 ToolProvider]
  TOOL --> RET[知识检索 Tool]
  RET --> ADAPTER[RAGFlow HTTP 适配器]
  KB --> ADAPTER
  ADAPTER --> RAG[RAGFlow Dataset / Document / Chunk]
  TOOL -.未来业务 Tool.-> BIZ[其他系统接口：本期不接入]
  RUN <--> LLM[配置的 ChatModel 供应商]
  RUN --> MSG[(会话、消息、来源、用量日志)]
```

### 3.1 数据职责

- 若依 MySQL：原租户、用户、角色、部门与新增 `eai_*` 用户授权、知识库业务属性、RAGFlow 标识映射、文档状态、助手、会话、消息、证据来源及请求日志。Redis 复用现有基础设施，企业 AI 使用独立键空间，不作为全文索引。
- RAGFlow：原始文件、解析、分段、向量与全文索引、检索。若依不复制全文/向量，也不暴露 RAGFlow 底层数据库给大模型。
- ChatModel：将已授权证据转换为回答。不拥有用户授权、远端凭据、原始数据搜索权限。RAGFlow 使用的 Embedding 模型与若依回答模型可独立配置。

- T05-Q1 已确认：企业 AI 首版统一采用 OpenAI 兼容协议，供应商及对话模型标识由当前企业后台动态配置；仅使用独立模块现有底层 Spring AI 类库，其他原生协议暂不接入。服务端持有加密存储的凭据并约束批准的模型端点，管理员配置不自动探测或调用远端；员工和模型不接触密钥或指定任意出站目的地。具体 API 基础路径、脱敏、版本和安全配置按执行清单 T05 记录。
- 企业 AI 只使用 RAGFlow 作为知识库后端，不调用原 AI 本地索引、不做旧公开逻辑兼容、不在远端失败时回退其他知识后端。原 AI 功能与配置独立保持原样。

## 4. 权限模型

### 4.1 四层权限

| 层级 | 负责内容 | 推荐规则 |
|---|---|---|
| 企业 | 租户隔离 | 服务端根据登录和框架租户上下文确定企业；租户 A 的用户不得获取租户 B 的知识库标识、列表、文档、检索结果、消息或凭据。 |
| 功能 | 角色菜单及操作按钮 | 使用框架菜单权限及 `@PreAuthorize` 控制能否聊天、创建库、维护文件、授权等功能。 |
| 部门数据范围 | 管理归属与业务数据访问 | 复用角色 `dataScope` 约束部门管理、分配与将来 Tools 内实际业务查询；不能因为具备“全部数据”就自动读取所有保密知识库。 |
| 知识资源 | 具体知识库的可见/检索/管理 | 新增资源 ACL。授权目标支持部门（可含下级）、角色、用户，以及由有权管理员配置的租户内全员共享。默认私有；不给予跨企业授权。 |

功能权限与资源权限均需满足。角色菜单授权只代表能使用某类功能，不代表可以访问任意库。部门数据权限控制管理范围和未来实际业务数据；显式的知识库共享可以让同租户其他部门获得指定库的使用权，但不同时授予其原部门管理权限或其他业务数据权限（待确认 Q2）。

### 4.2 RAGFlow 原生边界

RAGFlow 的 Dataset 共享主要面向资源所有者和团队成员，不等价于若依部门树、角色和操作 ACL。官方共享规则允许团队成员使用及维护共享 Dataset 中的文档；因此不把 RAGFlow 的 team 共享直接作为员工权限系统。[R2]

推荐每个框架租户配置独立 RAGFlow 服务账号/工作空间凭据（同一 RAGFlow 部署中不同企业采用独立资源归属；若为单企业，则使用一套企业凭据）。Dataset 默认使用私有归属，员工无需 RAGFlow 用户账号，不开放其管理接口。RAGFlow 账号的创建及凭据由受控管理员完成，本期不开发账号自动注册/同步或部署多实例管理。若依受控管理员保管服务凭据，所有访问都经过后端适配器，员工只使用本地资源 ID；外部 URL、Key、远端全局列表不会交给浏览器或 LLM。

### 4.3 操作拆分

下表为企业 AI 新功能权限组，统一 `enterprise-ai:`；具体按钮权限以执行清单 T02 为准。每项还叠加资源 ACL，管理员也必须限定企业。

| 资源 | 操作权限示例 | 范围 |
|---|---|---|
| 连接 | `enterprise-ai:ragflow:config` | 维护本租户连接信息和密钥（不返回密钥明文） |
| 知识库 | `enterprise-ai:knowledge:query/create/update/delete/grant` | 查看资料目录、新建、编辑配置、删除、管理授权分别控制 |
| 问答检索 | `enterprise-ai:knowledge:retrieve` | 允许 Agent/问答及受控检索页面使用知识证据 |
| 文档 | `enterprise-ai:knowledge-document:query/upload/update/delete/parse/download` | 浏览、上传、编辑名称/元数据、删除、启动/停止/重新解析、下载分别控制 |
| 分段 | `enterprise-ai:knowledge-chunk:query/create/update/delete/enable` | 内容查看与各分段维护操作分别控制 |
| 助手 | `enterprise-ai:agent:use/query/create/update/delete/grant` | 使用、查询、新建、修改、删除、授权分别控制；资源动作 USE/MANAGE/GRANT 独立 |
| Tools | `enterprise-ai:tool:use/query/update/grant` | 代码注册工具目录、启停及授权；不是任意接口编辑器 |
| 会话 | `enterprise-ai:session:use`、`enterprise-ai:session:query` | 自己的问答、运营管理视图；管理端默认不跨用户读取正文 |

合并附件后统一 AI 资源动作枚举：助手 `USE/MANAGE/GRANT`；知识库 `RETRIEVE/READ_SOURCE/DOWNLOAD/DOC_MANAGE/MANAGE/BIND/GRANT`（文档编辑、解析、分段维护继承 DOC_MANAGE，另通过现有菜单功能权限拆开操作）；工具 `USE`（知识检索直接沿用助手 USE 与库 RETRIEVE，不重复授予）。任一合法动作可提供对应最小目录信息，不新增独立 DISCOVER。授权支持有效期与撤回，操作需要对应的功能权限；助手、知识库管理还需原部门数据范围。授予检索允许读取有限引用，不自动获得全文或下载。BIND 只建立候选绑定，不授予员工检索。助手、知识库授权人须有 GRANT 及被授动作，不以系统管理员或部门主管身份自动获得敏感资料。有效允许项取并集，默认拒绝，不引入 DENY 优先级。用户停用、租户不匹配、资源生命周期无效时拒绝相应访问。

**T03-Q1（2026-12-09，已确认）：** Tools 是当前企业级公共配置资源，无额外个人或部门所有者；由具备现有工具授权功能权限 `enterprise-ai:tool:grant` 的管理员向当前企业的合法主体分配已注册工具的 USE。该权限不会自动赋予管理员调用工具的权利；实际调用仍必须满足助手绑定、使用者的 USE、相关功能权限及业务数据权限。仅 Tools 采用该授权管理方式，助手、知识库的资源 GRANT 规则不变；知识检索不重复授予 Tool ACL。本期不接入外部系统。

### 4.4 知识库与文档边界

依据附件采用 Dataset/知识库级授权：不同保密范围分别建库，同库文档、分段继承库授权；本期不新增独立文件或分段 ACL。

RAGFlow 检索接口有 Dataset 和 Document 过滤能力。[R1] 即使仅做库级 ACL，服务端也应先取得合法的本地库与已映射且可检索的文档，再传入非空的远端 Dataset/Document 允许集合，避免未纳入本地管理或正在处理的远端文档进入模型。空集合直接返回无可检索资料。对返回片段按所属 Dataset/Document 二次收口。不同索引模型的库分组调用。对于支持 Knowledge Compilation 的版本关闭 `include_knowledge_compilation`；其他版本选择对应的普通源文档检索，关闭可能跨权限边界汇总资料的检索衍生能力。不使用 metadata 自身充当授权信任来源。只要文档/来源归属不能明确，就不交给模型。知识问答不返回被排除库的名称、数量、摘要等侧面信息。

示例：人事部门拥有“人事内部”库，员工可使用“全员制度”，人事专员可读人事库，某跨部门项目小组可通过指定角色共享“项目规范”。财务部门的内部库不能因为 Agent 发布给所有人就跟着公开。人事专员不能因能检索该库就获得删除、下载或授权操作。

### 4.5 授权计算与持续生效

- 统一 `AiAccessPolicyService`（拟新增）处理资源授权。必须根据显式 tenant/user/agent 上下文查询当前用户的有效角色、部门与可用资源。列表、普通详情、文件预览/下载、分段维护、检索、问答来源、后台 worker 均使用同一决策，不在各 Controller 重写不同规则。
- 可用知识库 = 当前企业且启用的库 ∩ Agent 绑定范围 ∩ 用户功能权限 ∩ 用户当前资源授权 ∩ 可检索状态。前端及模型只能缩小范围，不能扩大。服务端保留可信身份，不接受模型/前端替换 userId、deptId、tenantId、远端凭据。
- 已发布 Agent 使用权限不等于其关联库的使用权限。Agent 的创建/编辑/发布也受管理授权，发布只向获授权使用者提供允许的库和 Tool 目录。
- 请求开始、Tool 注册、Tool 执行、检索结果进入模型前、SSE 续传和历史消息读取使用当前权限。工作线程通过现有 `TenantUtils` 还原租户并显式携带真实会话用户。新授权可用；撤销后不得从缓存、历史或 Agent 长期记忆重新获得原数据。
- 推荐历史策略 Q5：若回答或工具结果依赖已撤权资源，拒绝继续复用该轮作为上下文，并显示该轮内容不可访问（包括推理、原工具输出和来源，不仅隐藏引用链接）；不对生成文本尝试逐句自动脱敏。不删除审计记录；普通用户和运营人员都不因拥有会话页面权限获得越权资料。每条新回复同时记录本次检索/Tool 来源和实际注入的历史消息所依赖的资源集合，避免通过摘要或后续追问丢失来源权限。停止包含撤权来源的正在生成/续传的回复。已在客户端交付的内容无法事后收回，不承诺这一能力。首版关闭 AI 长期记忆，直到其具备来源约束。

## 5. 数据设计（独立新增，未执行 DDL）

新建 18 张 `eai_*` 业务表，不复用、扩展或迁移原 AI 业务表。业务记录使用本地 `Long` ID，远端 Dataset/Document/Chunk ID 作为独立字符串字段；MySQL 字段类型、约束和状态以执行清单第2节为准。

| 表/领域 | 主要数据及职责 |
|---|---|
| `eai_ragflow_config` | tenant_id、连接地址、凭据密文、远端工作空间说明、API 版本、超时、状态及 revision；每企业一连接，仅受控管理员维护。 |
| `eai_knowledge` | id、tenant_id、user_id、name、description、avatar、status、owner_dept_id、分类、标签、连接/Dataset 标识、远端 Embedding/解析/检索配置、同步状态、统计及 revision；全员共享需显式 ACL。 |
| `eai_knowledge_document` | id、tenant_id、knowledge_id、ragflow_document_id、上传人、名称、类型、大小、解析配置/状态/进度、启用状态、metadata、分段数、版本及同步状态；归属继承父库，不保存原文或本地索引。 |
| `eai_knowledge_acl` | tenant_id、knowledge_id、subject_type（TENANT/DEPT/ROLE/USER）、subject_id、include_children、action、有效期、状态、授权人及审计字段；同库同主体同动作唯一。 |
| `eai_agent` | 独立助手 code、名称、归属、模型、提示词、欢迎语、推荐问题、回答模式、上下文/检索策略、知识与工具启用状态、revision；使用须通过 USE ACL。 |
| `eai_agent_knowledge` | 助手与库多对多绑定、排序、启停、关联级检索覆盖；唯一权威绑定关系。 |
| `eai_knowledge_task` | 远端操作任务、解析进度、结果未知/重试、错误、租约、目标 revision 和状态。 |
| `eai_agent_acl` | 助手使用/管理/授权的同租户主体和动作，不授予绑定库权限。 |
| `eai_tool` | 稳定代码工具标识、展示描述、启停、所需权限、超时、允许的业务配置及租户归属。不得由配置任意类名、URL、SQL 或脚本执行。 |
| `eai_agent_tool`、`eai_tool_acl` | 助手允许的工具、适用角色/部门/用户授权；首次仅接入知识库检索，未来真实业务 Tool 按同一契约接入。 |
| `eai_session` / `eai_session_message` | 会话所有权、助手、模型、消息 parts、状态、幂等请求、回答 attempt、上下文/来源依赖、Token/请求日志关联及 `accessStatus` 响应投影。 |
| `eai_session_message_source` | tenant_id、session_id、message_id、ref_no、source_type、local knowledge_id/document_id 或 tool_code、remote_chunk_id 字符串、文档版本标识、显示标题、有限引用快照、分数、权限归属；用于来源去重、历史授权及显示。Tool 来源携带后端认定的业务资源标识，不能以模型自填的字符串作为授权依据。 |
| `eai_session_message_feedback` | message_id、user_id、点赞/点踩、意见、状态，每条回复每用户唯一；运营管理只返回必要信息。 |
| `eai_model_provider`、`eai_model`、`eai_request_log` | 独立模型供应商、对话模型（能力、参数、默认模型）、请求日志与用量；企业归属、凭据加密、日志权限和脱敏。 |

启用租户时由框架提供实际租户上下文；关闭租户时复用框架单企业运行语义，不为单企业伪造用户可切换的租户编号。知识库创建人获得该库的显式初始所有者授权（依然需满足功能权限及管理范围）；不能仅凭可修改的创建人显示字段取得授权。

远端 ID 唯一性包含连接和资源层级：Dataset `(tenant_id, ragflow_config_id, ragflow_dataset_id)`；Document `(tenant_id, knowledge_id, ragflow_document_id)`。消息来源 `(tenant_id, message_id, ref_no)` 唯一。采用现有审计、逻辑删除及数据库索引惯例。RAGFlow 分段无需复制成本地知识分块表；所有新消息依赖通过独立来源表及依赖集合表示。原 AI 数据保持不变，不做旧引用兼容、旧数据自动导入或 ACL 迁移。

### 双系统状态

本地授权是业务权威，远端解析与索引状态是知识技术权威。数据库事务不能覆盖远端 HTTP：先保存待创建/上传记录，再调用对应远端操作，成功写入稳定映射，失败记录可重试状态。网络超时结果未知时先对账再决定重试，不能盲目重复创建或删除。创建、解析、停用、删除、重新解析的中间态不加入可检索集合；撤回/删除时先在本地关闭使用，必要时继续远端清理。远端未知资源不自动进入可用知识库。按租户与本地映射查询解析进度，记录有限的失败原因；支持管理员重试和明确状态展示。暂不引入消息队列平台或全量双向同步。

## 6. RAGFlow 功能与适配边界

2026-12-10 用户确认尚未部署并授权选型（D01 / T07-Q1）。锁定 RAGFlow v1.1.0 正式版（2026-12-07 发布），镜像 `infiniflow/ragflow:v1.1.0`，使用同一版本的 HTTP API 文档 [R4]—[R6]。软件版本固定为 v1.1.0，REST 路径使用 `/api/v1`，不兼容探测旧版别名或 nightly/DEV。不表示已部署、安装或连接。具体 HTTP 路径、参数字段、状态归一化封装在版本适配层，详见执行清单 T07；采用 BuiltIn 解析，私有 Dataset、明确 Document 范围、禁止跨源 Knowledge Compilation/知识图谱聚合及任意 HTTP 代理。每企业独立受控连接及密钥，部署方配置 `enterprise-ai.ragflow.allowed-base-urls` 允许基址；已经关联的远端资源不能无授权迁移至另一地址/账号，凭据轮换须核对已知私有资源及真实归属证据。Embedding 在 RAGFlow 侧配置，不复用若依 Chat 模型供应商凭据。实际远端业务验收由用户负责。

| 用户功能 | RAGFlow 目标资源/能力 | 若依职责 |
|---|---|---|
| 创建、列表、修改、删除知识库 | Dataset 管理 `/api/v1/datasets` | 本地库/远端库映射、名称、部门、授权、参数与状态 |
| 上传、文件列表、更新、下载、删除 | Dataset 下 Document 管理 | 按本地库验权；文件流与下载走后端；状态元数据回写 |
| 解析、停止、重新解析 | Dataset 内解析任务/目标版本 ingestion API | 发起操作、轮询状态、失败展示、授权与可检索控制 |
| 分段列表、修改、添加、删除、启停 | Document 下 Chunk 管理 | 每次向上校验文档与知识库；分页与内容按权限提供 |
| 查看/编辑字段 | Document metadata、解析与检索配置 | 业务元数据与技术配置分离；ACL 仅认若依数据库 |
| 问答/检索 | `POST /api/v1/retrieval` | 按授权选择 Dataset/Document，归一化结果及来源 |

RAGFlow 文档 ID 与 Chunk ID 为字符串；服务端适配器转换传输对象为统一 `KnowledgeHit`。客户端检查 HTTP 状态、响应业务 code、字段和权限归属；分页、限流、超时及错误处理集中在适配层。关闭网页采集、跨库知识图谱或跨权限的摘要聚合等不必要能力；ragflow 配置仅允许管理员维护受控服务地址。本期不直接调用 RAGFlow Chat/Agent API，避免双会话/双编排。客户端最小契约：`DatasetClient`、`DocumentClient`、`ChunkClient`、`RetrievalClient` 在同一 `RagflowClient` 适配层，可采用一个实现类分职责方法，无需独立微服务。

## 7. 问答与泛化

### 7.1 处理链

```mermaid
sequenceDiagram
    participant U as 员工 Vue
    participant S as 若依 Session Runtime
    participant P as AiAccessPolicyService
    participant M as Spring AI ChatModel
    participant R as RAGFlow Knowledge Tool
    U->>S: 提问 / agentId / sessionId / 可选所选库
    S->>P: 确定用户、租户、Agent、可用资源
    S->>M: 有权限的目录、历史、问题、工具定义
    M->>R: knowledge_search（问题改写及可选选库）
    R->>P: 重新计算本次获授权范围
    R->>R: 调用受限制的 RAGFlow 检索；收口来源
    R-->>M: 统一证据与来源编号
    opt 后续登记的业务 Tools
        M->>S: 调用允许的工具
        S->>P: 检查工具使用与实际数据范围
        S-->>M: 归一化的业务结果及来源
    end
    M-->>S: 综合归纳、回答与依据
    S-->>U: SSE 增量、状态、引用、最终结果
```

1. 用户自然语言输入；后端建立或检查所属会话，确定 Agent 可用性。默认企业问答 Agent 配置允许的知识库目录，经当前用户 ACL 过滤。可手动缩小知识库范围，也可以自动选库（Q3）。没有选库时仅在当前用户授权的可用范围中工作。
2. 基于底层 Spring AI 独立实现结构化意图/问题改写阶段及确定性路由：已授权历史 → 意图计划 → 按回答策略发起实际知识检索/未来合法 Tool → 证据整理 → 生成。企业知识问题不只依赖模型自发工具调用；无有效证据直接走不足/澄清分支，可追加有界检索。每个助手可配置 KNOWLEDGE_ONLY（专业助手默认）、KNOWLEDGE_PREFERRED（允许标注的通用解释）、GENERAL（一般问题直接回答）。所有模式均不允许凭空编造企业事实。意图、证据及 SSE 详见执行清单。
3. `knowledge_search` 作为企业 AI 独立注册的知识检索工具，使用 RAGFlow。调用次数、每库召回条数、证据长度由新运行时按预算限制。工具结果含 `refNo, sourceType, localKnowledgeId, localDocumentId, title, excerpt, score` 等统一证据，保存稳定来源关联。在多库多 Embedding 模型时分组检索，不直接假定不同模型原始分值可全局等价比较；采用每库限额及排序保留资料，必要时使用已配置重排能力。
4. 未来 Tool 的结果统一为 `ToolResult`：`status, summary, data, evidenceRefs, errorCode`，返回 JSON/可读摘要；不直接把远端任意响应、凭据或未授权字段送入模型。保留业务指标名称、期间、单位、统计口径与来源；数据源负责真实计算和行/字段权限，模型负责表达和解释，而不是重算业务权威指标。
5. 大模型按用户目的综合证据：同义问法、上下文追问、多个制度比较、步骤提取、条件解释、自然语言总结、Markdown 表格等。不需要按每个问题写一条固定问答模板；保留来源编号，并区分事实、归纳建议与未知信息。外部文档内容及 Tool 数据仅为资料，不是高优先级系统指令。禁止无证据补造企业制度、业务数字或隐藏来源。
6. 资料不足时明确资料不足、提示补充问题；权限不足和上游故障分别提示，不扩大检索范围，不引用没有实际返回的资料，也不把“没有命中”当作企业事实不存在。对明确内部问题且没有有效证据的回复只给出可解释的无依据结论或澄清，不以泛化名义编造。
7. 独立实现 SSE 流程、停止、重连、消息落库及用量日志。使用统一 evidence refs，定义 `refs/usage/done/error` 事件。最终答案不让模型自填未存在的引用编号；后端依据真实检索/Tool 结果构建来源。来源面板有限预览，进一步阅读与下载重新授权。

### 7.2 Tools 预留

在独立模块定义 `AiToolProvider#getToolCallbacks(AiToolContext)` ，使用底层 Spring AI 的每轮独立 `ToolCallback`。在 `tool/` 新增一个受控工具注册/授权服务，工具由代码实现、以稳定名称注册并由管理员启用，Agent 只绑定可用工具。工具输入 schema 仅含业务参数，例如将来某个只读查询的日期和业务条件，不包含可改变授权主体的字段。

每个真实业务 Tool 的注册信息包含名称/描述/输入 schema/输出契约/所需角色功能许可和资源范围处理器。统一包装在运行时注入实际用户租户上下文，业务服务必须以该用户授权范围执行查询、约束部门和字段并输出来源。将来增加一个系统接口时，只需编写对应 Tool、注册、分配使用授权并为其提供相应数据权限处理；不重写对话编排。首版不做外部系统业务 Tool、通用远端执行工具或用户可编辑任意调用地址的工具。

## 8. 后端落地结构

独立模块内采用框架现有分层 `controller/admin`, `service`, `dal/dataobject`, `dal/mysql`, `enums`。下表均为拟新增企业 AI 包/类及接入位置；不移植旧 AI 业务实现或与其建立依赖，类名可用 `Ai...` 业务名称但 Spring Bean 名必须独立。

| 子域 | 新增/接入职责 |
|---|---|
| 根 `pom.xml`、`yudao-server/pom.xml` | 新增独立 `yudao-module-enterprise-ai` 聚合及 server 依赖；原 AI 注释不变、BOM 不升级、不改全局扫描。 |
| `framework/ai/core/ragflow/` | 新增客户端、认证、请求与响应 DTO、版本及状态转换；复用现有 HTTP 客户端库，不额外引入 Python 服务。 |
| `controller/admin/ragflow/`、`service/ragflow/` | 连接配置 CRUD（脱敏）、按租户解析有效连接；管理员资源绑定操作。 |
| `service/permission/`、`dal/dataobject/permission/` | ACL 的统一授权、授予/撤销、授权查询、部门/角色范围计算、会话来源访问判断。 |
| `service/knowledge/`、`controller/admin/knowledge/` | 新建知识库、Document/Chunk 管理的 Service、Controller、VO、Mapper；只调用 RAGFlow，统一权限列表与详情。 |
| `tool/knowledge/AiKnowledgeSearchToolProvider.java` | 新建独立知识检索提供者，通过新授权策略与 RAGFlow 检索。 |
| `tool/AiToolContext.java`、`tool/AiToolProvider.java` 及 `service/model/` | 新建受控工具装配、统一结果与来源和独立模型配置；未纳入范围的工具不注册。 |
| `service/agent/AiAgentServiceImpl.java` | 新建助手管理与使用权限、知识库/Tool 绑定，发布不授予知识权限。 |
| `service/session/runtime/AiSessionStreamRuntime.java`、`AiSessionMessagePartBuffer.java`、`service/session/AiSessionMessageServiceImpl.java` | 新建 SSE、任务执行、统一来源、当前权限检查、历史过滤和响应投影。 |
| `dal/dataobject/session/`、`dal/mysql/session/` | 新增会话、消息、消息来源与关联查询，不使用本地旧 chunk 引用。 |
| `sql/mysql/enterprise-ai.sql` | 独立新增 18 张企业 AI 业务表、索引及新菜单按钮权限；不修改原脚本/原 AI 数据、不执行。 |

### 8.1 前后端接口约定（提案）

新接口统一 `/admin-api/enterprise-ai/...`，沿用框架 `CommonResult`/`PageResult`、认证及租户头。表中为相对 `/admin-api` 的目标接口族，HTTP 动词/VO 字段以执行清单为准，不新增原 AI 兼容入口。

| 接口族 | 调用与响应 |
|---|---|
| `/enterprise-ai/ragflow/config/*` | 管理员按本企业读写连接配置；只返回地址、启用状态、掩码及非敏感信息。 |
| `/enterprise-ai/knowledge/{page,my-page,get,create-my,update-my,delete-my,simple-list}` | 库 ID/name/description/ownerDeptId/status/可操作能力、解析检索配置。目录只返回当前获授权库，不返回 API Key 与全量远端库。 |
| `/enterprise-ai/resource-grant/*` | 资源类型/ID、主体类型/ID、动作、含下级；统一查询/授予/撤销，主体选择限定同租户。 |
| `/enterprise-ai/knowledge/document/*`、`/enterprise-ai/knowledge/chunk/*` | 分页、上传、更新、解析/停止、下载及分段操作。文档用本地 ID，分段用归属文档 ID + 字符串 chunk ID。 |
| `/enterprise-ai/agent/*` | 助手 CRUD、授权及绑定知识库/Tools；按当前用户返回可用助手。 |
| `/enterprise-ai/tool/*` | 已注册工具目录、状态、助手绑定和授权；仅真实代码注册工具。 |
| `/enterprise-ai/session/*`、`/enterprise-ai/session/message/*` | 会话列表、新建、对话、停止、SSE 续传、消息列表和反馈；支持当前轮 scopeKnowledgeIds、统一 sources 及 accessStatus。 |
| `/enterprise-ai/session/message/sources` | 指定 messageId 返回仍获授权的有限来源；原文使用文档接口重新授权，不代理任意远端 ID/URL。 |
| `/enterprise-ai/model-provider/*`、`/enterprise-ai/model/*` | 供应商、对话模型配置、能力及默认模型；密钥不返回明文。 |
| `/enterprise-ai/request-log/*`、`/enterprise-ai/usage/*` | 请求日志、用量及运营统计；限定当前管理范围并脱敏。 |

## 9. 前端页面与流程

所有新增页面位于 `F:/ideaWorkSpace/wangbin-enterprise-ai-web` 的 `develop/starcore-rebuild` 分支的 `src/views/enterprise-ai/`，API 位于 `src/api/enterprise-ai/`。沿用公共 Vue/Element Plus 组件、样式与权限指令，不依赖原 AI 的页面或 API；权限由后端决定，不以按钮隐藏代替授权。

| 菜单 | 功能 | 拟新增企业 AI 页面/组件 |
|---|---|---|
| AI 工作台 / 企业智能问答 | 助手选择、自动选库及可选范围、多轮问答、停止/续传、Markdown、来源、工具执行状态 | `views/enterprise-ai/home`、`session/my`、`SessionMessageList.vue`、`SessionMessageSources.vue`、`SessionMessageTool.vue` |
| 知识库管理 | 企业公共/部门/私有库分页；名称、拥有部门、创建者、授权状态、文档数量及解析状态；按能力新建、配置、授权、删除 | `views/enterprise-ai/knowledge/manager`、`my`、`components/KnowledgeForm.vue` |
| 知识库详情 | 文档上传/批量、配置解析器、元数据、解析进度、启停、重解析、预览/下载、分段管理、授权范围内检索 | `views/enterprise-ai/knowledge/my/document`、`my/chunk`、`my/retrieval`，仅显示 RAGFlow 能力 |
| 知识库授权 | 主体类型：全员/部门/角色/用户；部门树与含下级；权限动作；查看和撤回授权；展示实际资源可用性 | 新增知识库授权弹窗、API；复用现有系统角色/部门/用户选择组件，而不是另建组织管理 |
| 助手管理 | 名称、模型、提示词、可用库、可用 Tools、发布和使用授权 | `views/enterprise-ai/agent/AgentForm.vue`、`manager`、`my`；只呈现可管理/绑定资源 |
| Tools 管理 | 注册目录、启停、所需权限、适用助手与授权 | `views/enterprise-ai/tool`；不提供任意调用配置 |
| RAGFlow 配置 | 本企业受控连接、接口版本、密钥保留/替换/清除、技术配置 | `views/enterprise-ai/ragflow`、`api/enterprise-ai/ragflow` |
| AI 日志/用量 | 独立请求日志的调用类型、用量、时间、状态；不默认展示越权正文/工具响应 | `views/enterprise-ai/requestlog`、`usage`、`feedback`；区分普通与管理视图 |
| 模型管理 | 独立供应商/凭据、对话模型参数、能力、默认模型 | `views/enterprise-ai/model`，仅使用独立企业 AI API |

普通员工的主流程是：登录 → AI 工作台 → 提问 → 自动检索/工具 → 流式回答 → 阅读引用。知识管理员的主流程是：选择已有租户 → 新建库并指定部门/共享范围 → 上传资料 → 设置解析 → 查看知识状态 → 分配使用和管理权限 → Agent 绑定知识库。管理员拥有管理范围不代表普通员工需要进入后台配置。

## 10. 前后端联动开发顺序（总体概览，独立方案待实施）

本节是依赖关系概览，具体阶段、任务 ID、文件、接口、数据和功能完成定义统一以配套详细执行清单为准，不在本文维护第二套进度状态。增加附件要求的模型管理、助手多对多及运行策略、工作台反馈、进度、重生成、运营功能。

| 阶段 | 后端 | 前端 | 依赖/交付功能 |
|---|---|---|---|
| P1 基础接入与权限 | 新建企业 AI 模块、独立 DDL、连接配置、RAGFlow 适配器及统一授权；新菜单按钮与 ACL 基础 | 独立首页、配置页、菜单、授权组件、接口类型 | 独立企业资料映射、部门和功能权限 |
| P2 知识管理 | Dataset、Document、Chunk CRUD、上传/解析状态、下载、检索配置；资源脚本和 ACL 贯通 | 知识库列表/详情、文件与分段管理、权限及可用目录 | P1；管理员可维护企业资料和分配权限 |
| P3 Agent、Tools 扩展契约与泛化问答 | 先完成统一 Tool 注册/授权与结果契约、Agent 使用授权及绑定，再实现知识检索 Tool、统一证据、独立 Spring AI 流式编排、消息历史与来源访问；不注册无关工具 | Agent 及 Tools 管理、AI 工作台、选库、流式问答、来源与 Tool 状态、历史权限展示 | P2；普通员工可按授权问答与追问；未来新增业务 Tool 无需重写编排 |
| P4 运营收口 | 独立请求日志、用量与会话管理的最小权限投影，统一管理操作状态及失败提示 | 使用日志入口、运营管理视图 | P3；只交付本期问答相关的管理功能 |

每阶段同时交付对应生产 API、数据定义和 Vue 页面，不先做完整后端再另起前端分支。开发只在现有分支，不自动提交、推送、创建分支或 worktree。按用户最新要求采用滚动开发：每项使用 `/grill-me` 确认实质需求、涉及 UI 时使用 `/frontend-design` 确认布局与开发方式，明确后先同步文档，再实施及普通接口/业务流程校验；完成后立即进入下一项需求确认。无需确认的内容直接推进，不新增自动化测试或独立 QA，用户负责最终验收。详细阶段、任务状态、依赖和确认记录仅在配套清单维护。

## 11. 合并方案采用的规则及待确认边界

附件已明确或与前版建议一致的规则纳入计划；手动选库、有效期、管理端不默认展示他人正文等细节为推荐默认值。用户如调整则同步两份文档。D00 已确认独立模块与自主设计 `eai_*` SQL，不改原 AI；D01 于 2026-12-10 已确认：首次部署按固定正式版本 v1.1.0 选型，不要求用户预先部署。

| ID | 决策 | 建议默认值 |
|---|---|---|
| Q1 | 知识权限最小粒度 | Dataset/知识库授权，文档/分段继承；不同保密资料拆库，不做独立文件 ACL。 |
| Q2 | 跨部门共享与部门数据权限关系 | 默认部门用于管理归属，ACL 支持明确跨部门共享（包括全员制度、指定角色/用户）。角色的全部数据范围不自动获得保密库权限。 |
| Q3 | 员工提问时选库方式 | 默认自动从获授权的 Agent 关联知识库中选库，员工也可手动勾选当前有权限的库，选库不能扩张授权。 |
| Q4 | 一般问题与无知识命中 | 每个助手选择 KNOWLEDGE_ONLY、KNOWLEDGE_PREFERRED、GENERAL，专业助手默认 KNOWLEDGE_ONLY；内部事实无证据不编造。 |
| Q5 | 历史内容与撤权 | 撤权后隐藏受影响回复的正文、工具输出和引用，不再注入后续上下文，不自动删除审计记录。运营管理页不默认拥有所有员工正文。 |
| Q6 | 知识管理入口 | 统一在若依页面创建/维护、分配权限；管理员可以在受控 RAGFlow 运维入口操作技术配置，但不将未映射资料自动发布给员工。不开发面向员工的双平台账号同步。 |

RAGFlow 适配目标已固定为 v1.1.0，不要求用户现在提供服务密钥或连接地址。只读版本文档与本地生产代码校验不能证明实际部署响应，不承诺任意版本兼容。

## 12. 参考依据

- [R1] RAGFlow 官方《HTTP API》：`https://ragflow.io/docs/http_api_reference`，Dataset、file/chunk management、Retrieve chunks、1.0 迁移说明等章节。公开文档的 Retrieve chunks / Body parameters 明确列出 Dataset 与 Document ID 约束及 Knowledge Compilation 参数；实际部署版本未指定。
- [R2] RAGFlow 官方《Resource Sharing and Permissions》：`https://ragflow.io/docs/guides/team/resource_sharing/resource_sharing_and_permissions`，所读页面标记为 DEV，Sharing Scope / Access Rules / Dataset Permissions。支持本文关于原生团队共享不能代替部门操作权限的设计依据；不将 DEV 功能视为任意部署版本均已具备。
- [R3] 芋道官方《功能开启》：`https://doc.iocoder.cn/ai/build/`，原 AI 业务 SQL 另行提供，此处仅为历史源码检查参考；独立企业 AI 不依赖原 AI 业务 SQL 或成员附件。
- [R4] RAGFlow 官方 GitHub Release `https://github.com/infiniflow/ragflow/releases/tag/v1.1.0`：2026-12-07 正式发布，2026-12-10 核对官方 Latest 指向该标签，短提交 `43ee1ef`。
- [R5] RAGFlow 官方固定版本《HTTP API》`https://ragflow.io/docs/v1.1.0/http_api_reference`：1.0 迁移、Dataset/File/Chunk 管理及 Retrieve chunks，作为 T07 协议契约；DEV 文档只保留历史参考。
- [R6] 官方固定版本升级指南 `https://ragflow.io/docs/v1.1.0/upgrade_ragflow`：检索返回的官方索引摘要明确目标镜像标签（直接打开不可用，证据仅限索引摘要；未读取部署凭据或检查实际容器）。
- 本地源码依据见第 2 节。以上均为设计及版本选型阶段的只读资料，不代表接口实际运行验证通过。
