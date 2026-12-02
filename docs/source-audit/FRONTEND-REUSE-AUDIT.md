# StarCore Enterprise AI — 前端复用专项审查

- 阶段：T00-SOURCE-AUDIT / 第七阶段（任务书第九节）
- 日期：2026-12-02（本地时间）
- 状态：静态源码审查；运行、构建、联调及安全验收均为 **NOT_VERIFIED**。
- 本文件仅作复用评估，不是产品界面设计、接口冻结或开发授权。

## 1. 双仓库基线与范围

| 对象 | 实际目录 | 分支 | HEAD | 审查开始状态 |
|---|---|---|---|---|
| 前端 | `F:/ideaWorkSpace/wangbin-enterprise-ai-web` | `main` | `ffe3dfc35e63a9396f77233b0751ff84b5f04810` | `main...origin/main [ahead 1]`，无工作区修改 |
| 后端 | `F:/ideaWorkSpace/wangbin-enterprise-ai` | `docs/t00-source-audit` | `d957cce0acec0d61e370a554de6ff415ca7bdf5c` | `?? docs/`（其他专项文档可能并行产生） |

前端 `package.json:2-3` 为 `yudao-ui-admin-vue3`、`2026.11-snapshot`；不据此认定官方正式 release。`pnpm-workspace.yaml:4-8` 实际 catalog：Vue 3.5.41、Element Plus 2.14.4、TypeScript 6.0.3；`package.json:38,63,69,148` 声明 `@microsoft/fetch-event-source ^2.0.1`、`highlight.js ^11.11.1`、`markdown-it ^14.1.1`、Vite 8.2.1。存在 `pnpm-lock.yaml`；未安装依赖。

通过双仓库 `git ls-files`、实际文件读取、API HTTP 方法/路径与 Controller mapping 对照、部分关键 Service 跟踪、SQL 菜单配置对照进行审查。不是仅依据项目介绍或旧版 `src/views/ai` 目录推测。

### 1.1 前端实际模块盘点

前端跟踪文件 3558 个，其中 `src/` 下 3397 个；`src/views/ai1/` 下 200 个文件（含组件、工具与常量，不等于 200 个独立页面），`src/api/ai1/` 下 29 个文件。AI 页面目录：

| `src/views/ai1/` 子目录 | 跟踪文件数 | 定位 |
|---|---:|---|
| agent | 6 | 助手配置、市场、管理 |
| session | 13 | 对话、历史、消息、管理详情 |
| knowledge | 15 | 知识库、文档导入、分段、检索 |
| model | 8 | 模型及供应商 |
| mcp | 6 | MCP 配置、市场、工具清单 |
| skill | 8 | Skill 配置、文件树与编辑 |
| usage | 4 | 用量统计 |
| requestlog | 3 | 请求日志、详情与统计 |
| memory | 4 | 记忆管理 |
| home | 6 | AI 首页、快捷入口、近期会话 |
| workflow | 5 | 工作流列表、表单、设计与测试入口 |
| creation | 111 | OCR、ASR、图像、写作、脑图、音乐、语音、视频、PPT、短剧等创作子域 |
| components | 2 | `MarketCard.vue`、`TokenUsage.vue` |
| utils | 9 | 会话、常量、格式、思考档位及创作工具 |
| 合计 | 200 | 静态清单 |

系统共用路径：`src/views/{Login,system,infra,Profile,Home}`、`src/api/{login,system,infra}`、`src/components/`、`src/layout/`、`src/store/`、`src/router/`、`src/config/axios/`、`src/hooks/`、`src/directives/`、`src/utils/`。其他已确认的页面业务目录：`bpm,crm,erp,fms,hrm,im,iot,mall,member,mes,mp,oa,pay,pms,report,wms,Error,IFrame,Redirect`；它们不属于本次 20 项 AI/企业上下文复用主范围，不声称逐页验收。特别注意 MES 的 `tool` 是制造工装域，不是 AI Tool。创作页、工作流、Skill、Memory 作相邻能力盘点，不另计 20 项；未来 ERP/CRM 等对接不因已有业务页面就认定 AI Tools 集成完成。

### 1.2 证据路径约定与分类

下文前端路径均相对于前端仓库；后端路径相对于后端仓库。为避免反复书写长路径，`J/` **明确等于** `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/`；`S/` 等于 `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/`；`I/` 等于 `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/`。`Controller` 路径带相对于上述前缀的文件及行号。API 采用前端相对 URL，不包含部署时的 base URL（管理端前缀按配置）。

- **完整实现**：该项基础功能已有实际页面/组件与调用逻辑，涉及后端时找到对应 Controller 实现入口；不代表符合 StarCore 全部业务要求或测试通过。
- **部分实现**：原有界面或相邻 API 存在，但目标功能的关键业务语义不足，需扩展或另建业务界面。
- **未实现**：检索范围内未找到目标功能的独立实现；不能把普通字段选择、通用列表或后端接口当作该页面。
- **未验证**：静态证据不足以归类；与运行 NOT_VERIFIED 分开。所有行均无运行验证。
- A=直接复用候选（需通过接入验收），B=需要扩展，C=必须自研目标业务功能，D=禁止重复开发现有通用实现（横向约束，可与 A/B 重叠）。

## 2. 任务书规定的 20 项审查清单

| 编号 | 实现状态 | 功能 | 前端真实文件/组件、方法与行号 | API 文件及 HTTP / 路径 | 后端真实入口与复用边界 | 复用 |
|---|---|---|---|---|---|---|
| FE-01 | 完整实现 | AI 助手列表 | `src/views/ai1/home/index.vue:132` (`AiHome`) 加载可用 Agent，`home/components/AgentList.vue:75` (`AiHomeAgentList`)；`src/views/ai1/agent/my/index.vue:176,215` (`AiAgentConfig`) 个人配置及发起聊天；`agent/market/index.vue:109,131` (`AiAgentMarket`) 市场 | `src/api/ai1/agent/index.ts:49,89,94`：GET `/ai1/agent/my-page`, `/market-page`, `/simple-list`（后两项同前缀） | `J/controller/admin/agent/AiAgentController.java:55-59,107-119` → `getAgentPage/getUsableAgentList`；可用列表、个人列表和市场是真实功能；企业成员/部门/授权筛选另扩展 | A（列表展示）/B（企业语义） |
| FE-02 | 部分实现 | AI 聊天页面 | `src/views/ai1/session/my/index.vue:276,316-339,650-737` (`AiSession`)；`session/components/SessionMessageInput.vue:82-101,117-146` (`AiSessionMessageInput`)，`SessionMessageList.vue:18-32,203` (`AiSessionMessageList`)；输入、附件、模型选择、停止、重新生成 | `src/api/ai1/session/index.ts:25,35` POST `/ai1/session/create-my`、PUT `/ai1/session/update-model-my`；`session/message/index.ts:184-202` POST `/ai1/session/message/send-stream` | `J/controller/admin/session/AiSessionController.java:55-72`、`AiSessionMessageController.java:51-55` → `sessionService.createSessionMy/updateSessionModelMy`、`sessionMessageService.sendSessionMessageStream`。通用会话工作台真实存在；企业执行 Run/Step、知识路由进度及审批未形成工作台 | B，保留通用聊天 |
| FE-03 | 完整实现 | SSE 接收 | `src/views/ai1/session/my/index.vue:756-841,845-932,992-1028` `runStream/createStreamHandlers/submitStop/confirmStop`；解析事件、增量更新、续传、停止确认；另有 `src/views/infra/sse/index.vue` 设施演示 | `src/api/ai1/session/message/index.ts:88-146,170-219`：POST `/ai1/session/message/send-stream`, `/resume-stream`, `/stop-my`；GET `/my-list`（回读）；`src/api/infra/sse/index.ts:17-32` 独立基础 SSE 配置/演示/关闭 | `J/controller/admin/session/AiSessionMessageController.java:42-71`，`J/service/session/AiSessionMessageServiceImpl.java:73,184-194,204`；已有对话级 SSE 事件和续传接口，不是新任务事件协议；生产多实例恢复未验证 | A/D（会话客户端）/B（Run 事件） |
| FE-04 | 完整实现 | Markdown 渲染 | `src/views/ai1/session/components/SessionMessageParts.vue:17-31` (`AiSessionMessageParts`) → `src/components/MarkdownView/index.vue:2,13-65` (`MarkdownView`)；内容响应式渲染、净化输出；文档预览另复用 | 无独立 Markdown API；内容由 `src/api/ai1/session/message/index.ts:128-145,155-156,202` SSE/历史取得 | 同 FE-02/03 会话接口；Markdown 为本地显示，不需要新增后端渲染服务。保留默认关闭原生 HTML 与净化策略，浏览器验收未运行 | A/D |
| FE-05 | 完整实现 | 代码块渲染 | `src/components/MarkdownView/index.vue:34-56,61-85`：语言标记、`highlight.js`、回退转义、复制原文；`SessionMessageParts.vue:166-170` 代码区横向滚动 | 无独立 API；沿 FE-04 的消息内容传输 | 同 FE-04；实现为代码**展示**，不是代码执行。无需新写高亮器或复制组件 | A/D |
| FE-06 | 完整实现 | 表格渲染 | `src/components/MarkdownView/index.vue:39-65` 使用默认 MarkdownIt 解析；`src/views/ai1/session/components/SessionMessageParts.vue:173-194` 明确 table/th/td 布局、横向滚动 | 无独立 API；消息 SSE/历史（FE-04） | 基础 Markdown 表格有渲染链和样式；不是业务数据表格、图表或可编辑报表，实际浏览器效果未验证 | A/D |
| FE-07 | 完整实现 | 对话历史 | `src/views/ai1/session/SessionList.vue:143-176,194-220` 日期分组、置顶排序、标题编辑；`session/my/index.vue:381-456,522-550` 加载/切换/改名/置顶/删除/历史回读；`session/manager/index.vue:129`、`SessionDetail.vue:105` 管理查询 | `src/api/ai1/session/index.ts:30,45,50,55` PUT `/ai1/session/update-my`，DELETE `/delete-my`，GET `/my-list`, `/page`；`session/message/index.ts:155-166` GET `/ai1/session/message/my-list`, `/list`, `/page` | `J/controller/admin/session/AiSessionController.java:61-105`、`AiSessionMessageController.java:42-48,77-94`；真实请求而非浏览器假数据，消息落库见 `AiSessionMessageServiceImpl.java:173-179`。跨企业上下文/历史保留策略需适配 | A/B |
| FE-08 | 部分实现 | 引用展示 | `src/views/ai1/session/components/SessionMessageSources.vue:94-141,191-238` (`AiSessionMessageSources`) 按知识库与文档、分段分组，网页来源切换；`session/my/index.vue:574-588,898-901` 来源栏及 refs 赋值；`SessionMessageList.vue:228-245` 来源就绪判定 | `src/api/ai1/session/message/index.ts:33-70,128-145,155-156` `chunks/webSearchPages`，SSE refs 与 GET `/ai1/session/message/my-list` | `J/controller/admin/session/AiSessionMessageController.java:45-55`，`AiSessionMessageServiceImpl.java:220-225`；已有引用 UI，未证明企业文档版本、页码/坐标、高亮定位和授权撤销后引用展示策略 | B |
| FE-09 | 部分实现 | 知识库管理 | `src/views/ai1/knowledge/my/index.vue:141,175,237-248` (`AiKnowledgeConfig`)；`knowledge/components/KnowledgeForm.vue:81-91,199-203,354-385` (`KnowledgeForm`)；`manager/index.vue:182,209`、`market/index.vue:118` | `src/api/ai1/knowledge/index.ts:76-136` GET `/ai1/knowledge/my-page`, `/page`, `/market-page`, `/get`, `/simple-list`；POST `/create-my`, `/rebuild-index`；PUT `/update-my`, `/update-public-status`, `/update-search-config`；DELETE `/delete-my`（同前缀） | `J/controller/admin/knowledge/AiKnowledgeController.java:59-158`，调用 `knowledgeService`。原表单绑定向量模型、检索和 Tika/Docling 解析配置；没有 StarCore 企业知识空间、跨企业 ACL/RAGFlow Dataset 管理链 | B（保留壳与管理交互，替换引擎相关契约） |
| FE-10 | 完整实现 | 文档上传 | `src/views/ai1/knowledge/my/document/form/index.vue:51-74,89` 三步导入；`UploadStep.vue:13-37,109,163-221` (`UploadStep`) 本地文件/URL，上传状态、成功/失败；`SplitStep.vue:496-511` 预览与提交；`src/components/UploadFile/src/useUpload.ts:12-81,92-101` 复用通用基础上传 | `src/api/infra/file/index.ts:31-45` GET `/infra/file/presigned-url`、POST `/create`, `/upload`；`src/api/ai1/knowledge/document/index.ts:155-160` POST `/ai1/knowledge/document/import-preview`, `/create-list` | `I/controller/admin/file/FileController.java`；`J/controller/admin/knowledge/AiKnowledgeDocumentController.java:75-96` → `previewKnowledgeDocumentImport/createKnowledgeDocumentList`。通用上传链与导入业务分离，文件成功不代表解析或发布成功 | A/D（上传）/B（企业导入） |
| FE-11 | 部分实现 | 文档解析状态 | `src/views/ai1/knowledge/my/document/form/ProcessStep.vue:29,89-136` `pollProcess/isFinished`；`document/index.vue:232,319-371` (`KnowledgeDocument`) 分页、重处理、重新分段、删除；`KnowledgeDocumentPreview.vue:43,136`、`KnowledgeDocumentImages.vue:178` | `src/api/ai1/knowledge/document/index.ts:126-147,170-199` GET `/ai1/knowledge/document/page`, `/get`, `/get-process-list`, `/preview`；POST `/reprocess`, `/rechunk`；DELETE `/delete`, `/delete-list`；GET `/ai1/knowledge/document-image/list` | `J/controller/admin/knowledge/AiKnowledgeDocumentController.java:40-72,107-139`、`AiKnowledgeDocumentImageController.java:41-55`。原有解析/索引状态轮询；RAGFlow 任务 ID、进度、错误映射、审批发布状态需要独立适配 | B |
| FE-12 | 完整实现 | 模型管理 | `src/views/ai1/model/index.vue:7,186,230,270-288` (`AiModel`)；`ModelForm.vue:204,380,423-426`；`ProviderList.vue:139,193`，`ProviderForm.vue:159,206-209`，`ProviderTestForm.vue:52`，`ModelImportForm.vue:99-126`，`components/ModelSelect.vue:81` | `src/api/ai1/model/index.ts:43-82` GET `/ai1/model/page`, `/simple-list`, `/get`，POST `/create`, `/test`，PUT `/update`，DELETE `/delete`；`model/provider/index.ts:26-69` `/ai1/model-provider/{page,simple-list,get,create,update,delete,test,remote-model-list,import-model-list}`（GET 查询、POST 新建/测试/导入、PUT 更新、DELETE 删除） | `J/controller/admin/model/AiModelController.java:36-92`、`AiModelProviderController.java:37-109`；支持供应商/模型配置、测试、远程模型导入；企业配额、计价、凭证策略及模型接入真实联调未验证 | A/B |
| FE-13 | 部分实现 | Agent 管理 | `src/views/ai1/agent/AgentForm.vue:62-105,146-192,251,332-359` (`AiAgentForm`)；`AgentDraftForm.vue:43,81`；`agent/my/index.vue:176,222`，`agent/manager/index.vue:187,214` (`AiAgent`)；关联 Skill、MCP、知识库、模型 | `src/api/ai1/agent/index.ts:54-82,99-119` GET `/ai1/agent/get-my`, `/page`, `/admin-simple-list`；POST `/create-my`, `/generate-draft`；PUT `/update-my`, `/update-public-status`；DELETE `/delete-my`；关联的 simple-list 分别见 skill/mcp/knowledge API | `J/controller/admin/agent/AiAgentController.java:62-104,131-162`；基础配置及发布管理已有真实入口；目标的企业/部门成员级使用授权、版本和执行治理缺失 | B/D（不再另造基础 Agent 编辑器） |
| FE-14 | 部分实现 | Prompt 管理 | `src/views/ai1/agent/AgentForm.vue:99-106,274-283,338-359` 系统指令 `systemPrompt` 随 Agent 保存；`AgentDraftForm.vue:81` 草稿生成；`src/views/ai1/skill/file/SkillFileEditor.vue:83,171,213` 有 Markdown Skill 文件编辑，并非 Prompt 版本库 | `src/api/ai1/agent/index.ts:18,59-64,79` POST `/ai1/agent/create-my`, `/generate-draft`，PUT `/update-my`；`src/api/ai1/skill/index.ts:115,140` GET `/ai1/skill/file/get`，PUT `/update-content` | `J/controller/admin/agent/AiAgentController.java:80-104`；`J/controller/admin/skill/AiSkillFileController.java:49-54,87-92`。未找到独立 Prompt 页/API、版本发布/回滚/审计 UI，现有字段不能当 Prompt 管理平台 | B（编辑交互）/C（版本库） |
| FE-15 | 完整实现 | MCP 管理 | `src/views/ai1/mcp/my/index.vue:146,168,199` (`AiMcpConfig`)；`McpForm.vue:225,305,375,512-515` (`AiMcpForm`)；`components/McpToolTable.vue:29`、`McpPreview.vue:28,50`；`manager/index.vue:185,218`、`market/index.vue:69,103` | `src/api/ai1/mcp/index.ts:52-108` GET `/ai1/mcp/{page,my-page,market-page,get,get-my,simple-list}`；POST `/create-my`, `/test-connect`；PUT `/update-my`, `/update-public-status`；DELETE `/delete-my` | `J/controller/admin/mcp/AiMcpController.java:48-155` → `mcpService`；连接配置/测试、清单预览、个人配置及市场均有真实调用。企业工具授权、集成凭证、执行审计另治理，不等同 MCP Server 已部署或通过连接测试 | A/B/D |
| FE-16 | 部分实现 | 工具管理 | `src/views/ai1/mcp/components/McpToolTable.vue:29`、`McpForm.vue:375` 展示 MCP 工具；`src/views/ai1/session/components/SessionMessageTool.vue:23-28,48,84` (`AiSessionMessageTool`) 展示单次工具调用；`src/views/ai1/agent/AgentForm.vue:147-192` 关联 Skill/MCP。未找到 `src/views/ai1/model/tool/index.vue` 或 `src/api/ai1/.../tool` 独立 AI Tool 管理模块 | `src/api/ai1/mcp/index.ts:33-48,108` POST `/ai1/mcp/test-connect`、工具快照；`src/api/ai1/session/message/index.ts:7-24` `toolCall` 流/历史。没有配套 TS CRUD API | `J/controller/admin/model/AiToolController.java:28-79` 有 `/ai1/tool/{create,update,delete,get,page,simple-list}` → `toolService.*`，但不是已有前端管理页。`sql/mysql/ruoyi-vue-pro.sql:4242` 指向缺失的旧菜单组件。统一 Java Adapter/AI Tool 登记、权限、审批和日志管理目标仍缺 | C（统一工具前端）/B（复用已有展示） |
| FE-17 | 部分实现 | AI 使用统计 | `src/views/ai1/usage/index.vue:26-51,66` (`AiUsage`)；`components/UsageSummaryCard.vue:101-137`、`UsageTrendChart.vue:159`、`UsageDetailTable.vue:125`；`home/components/AiHomeUsage.vue:167`；`requestlog/index.vue:144-150,230`，`RequestLogStatistics.vue:68` | `src/api/ai1/usage/index.ts:106-126` GET `/ai1/usage/{summary-my,summary,trend,page}`；`requestlog/index.ts:42-55` GET `/ai1/request-log/{page,get,statistics}` | `J/controller/admin/usage/AiUsageController.java:60-87` → `J/service/usage/AiUsageServiceImpl.java:92-94,152-160,200-206,243`；`J/controller/admin/requestlog/AiRequestLogController.java:46-70`。已有请求/会话/Token/缓存覆盖等统计，未知值不应当作 0；缺企业配额、货币价格与费用归集闭环 | B（保留统计组件） |
| FE-18 | 部分实现 | 企业切换 | `src/views/Login/components/LoginForm.vue:215-245` 登录租户选择；`src/layout/components/TenantVisit/index.vue:26-45` `handleChange` 访问租户切换、关闭其他标签、刷新当前页；`ToolHeader.vue:63-64,232` 按 `system:tenant:visit` 门控；`src/views/system/tenant/index.vue:200,225` (`SystemTenant`) 是租户管理 | `src/api/login/index.ts:64-83` GET `/system/tenant/get-id-by-name`, `/get-by-website`, `/system/auth/get-permission-info`；`src/api/system/tenant/index.ts:46-47` GET `/system/tenant/simple-list`；切换以 `src/utils/auth.ts:102-115` 本地状态及 `src/config/axios/service.ts:67-89` 请求上下文实现，无现有企业成员切换 API | `S/controller/admin/tenant/TenantController.java`、`S/controller/admin/auth/AuthController.java`；访问租户是有权限的管理访问，不是用户加入多个企业并切换身份、权限、缓存、正在运行任务。需统一企业上下文 | B/C |
| FE-19 | 未实现 | 部门切换 | `src/views/system/dept/index.vue:126,148` (`SystemDept`) 部门列表；`DeptForm.vue:68,110,132-137,166-174` (`SystemDeptForm`) 组织树、CRUD；`src/store/modules/user.ts:25,45` 单 `deptId`。全 `src` 搜索部门/企业切换调用与选择组件：未见业务级部门上下文切换入口；部门筛选/表单选择非身份切换 | `src/api/system/dept/index.ts:17-53` GET `/system/dept/{simple-list,list,get}`，POST `/create`，PUT `/update`，DELETE `/delete`, `/delete-list`；未见成员可选部门/切换上下文的 API | `S/controller/admin/dept/DeptController.java` 有部门管理，与用户多部门切换无关。需自研该业务流程及上下文，复用部门树/选择组件，不重做部门 CRUD | C |
| FE-20 | 部分实现 | 权限控制 | `src/permission.ts:62-102,127` 初始化/动态路由；`src/store/modules/user.ts:63-87,116-131` 用户、权限、角色菜单缓存及登出清理；`src/store/modules/permission.ts:40-66` 动态菜单；`src/directives/permission/hasPermi.ts:24-30`、`hasRole.ts:4-25`、`src/utils/permission.ts:9-28` 指令及函数；例如 `session/manager/index.vue:79`、`requestlog/index.vue:169` 真实按钮权限 | `src/api/login/index.ts:79-84` GET `/system/auth/get-permission-info`；系统菜单/角色管理 API 在 `src/api/system/permission/index.ts` 等；`src/config/axios/service.ts:80-89,195-231` 通用鉴权、续期 | `S/controller/admin/auth/AuthController.java`；业务 Controller 如 `AiKnowledgeController.java:136-138`、`AiKnowledgeChunkController.java:65-68` 有后端校验调用。菜单/按钮是显示控制，不等于企业、部门、知识库、文档级 ACL、实时撤权和检索过滤。服务端授权为权威 | A/D（通用 RBAC UI）/B（资源权限） |

## 3. 高价值真实调用链及复用注意事项

### 3.1 会话与 SSE：已有完整的基础流式交互，不应重复建设

1. `src/views/ai1/home/index.vue:86-105,132-142` 首页 → `AiSession`；`agent/my/index.vue:215`、`agent/market/index.vue:131` 配置列表或市场按 Agent 进入。`session/my/index.vue:322-384` 加载可用助手与会话。
2. `SessionMessageInput.vue:129-146` 发送/停止事件 → `session/my/index.vue:650-737`：首次建会话、可保存模型选择、本地先插入临时 user/assistant 消息。`stream` 事件回填助手消息 ID（859-865），不能把临时 ID 当持久化 ID。
3. `src/api/ai1/session/message/index.ts:88-146` `openSessionStream` 使用 POST fetch-event-source、认证和租户请求上下文、JSON 事件解析、AbortController；`sendSessionMessageStream/resumeSessionMessageStream`（184-219）对应 `J/controller/admin/session/AiSessionMessageController.java:51-71` → `AiSessionMessageServiceImpl.java:73,173-194,204`（消息插入、流打开和停止服务）。
4. `session/my/index.vue:845-926` 分派事件；`delta` 按 partId 追加文本、`part` 按 ID 替换工具等结构化片段、`refs` 整体替换引用、`usage` 更新用量、`done/error` 终态；`SessionMessageList → SessionMessageParts → MarkdownView` 响应式显示，`SessionMessageReasoning/SessionMessageTool` 展示思考、工具信息。这里的“打字机”是收到增量立即更新，不应声称已有独立按字符定时器。Markdown 重新计算的长回答性能、移动端滚动稳定性未测。
5. `runStream`（756-841）记录事件 ID 并在断线后有限次数（287-289：3 次、基数 500ms）续传；`createStreamHandlers`（849-856）以 `streamSeq` 拒绝旧会话事件；`getSessionMessageList`（522-550）发现生成中消息可恢复。`submitStop/confirmStop`（992-1028）发停止请求后继续接收，并以历史回读确认终态，不将浏览器关闭直接视为任务已停止。`api/.../message/index.ts:150-182` 停止请求进行中协调。服务端续传 `sessionStreamRuntime.open(messageId,lastEventId)` 的实际可靠性需 SSE 专项/集成验收。

现有协议与任务书目标事件对比（**协议不能直接混同**）：

| 目标事件 | 当前前端对应 | 结论 |
|---|---|---|
| run_started | stream（助手 messageId） | 类似起始标识，没有证明独立 Run ID |
| step_started / step_completed / step_failed | part（工具调用等） | 部分展示基础，非通用步骤事件状态机 |
| token | delta | 可复用；增量是文本片段不一定单个 token |
| citation | refs | 可复用展示，需企业引用结构 |
| completed | done | 有会话终态；需独立任务终态语义 |
| error | error | 有错误分支 |
| heartbeat | ping（API 类型注释 `session/message/index.ts:74`，页面其他事件忽略） | 存在协议名称；心跳断线判定/实际行为 NOT_VERIFIED |

现有 `lastEventId` 为会话消息续传游标；是否具备跨进程长期事件日志、可靠去重和重放不由前端代码证明。目标只补 Run/Step 投影、事件适配、互斥/恢复契约，不另做基本 HTTP 流客户端与对话 UI。基础设施 SSE 演示 `src/api/infra/sse/index.ts` 和 AI 消息流不是同一个业务协议。

### 3.2 知识与文件：前端保留管理与阅读，知识处理由 RAGFlow 承担

`KnowledgeForm` 管理原业务元数据、检索参数；原生 `KnowledgeApi` 有个人、市场、控制台三种视图。`KnowledgeForm.vue:89-91,199-203,311` 将 embedding 及 Tika/Docling 配置耦合到原引擎。**不能原样把这些表单和 RAGFlow 配置并列成两套权威来源。**

真实导入链：`knowledge/my/document/form/index.vue:51-74,89` 三步 → `UploadStep.vue:109,188-211` 上传得到 URL → `src/components/UploadFile/src/useUpload.ts:39-65` 按配置走预签名客户端传输并登记或后端上传 → `SplitStep.vue:403,442,496,511` 分段估算/预览/导入预览/批量提交 → `KnowledgeDocumentApi` → `AiKnowledgeDocumentController.java:75-96` 和 `AiKnowledgeChunkController.java:120-136` → 原知识文档/索引服务。`ProcessStep.vue:88-136` 根据返回文档 ID 查询处理结果（初次 2s、未结束 3s、异常 5s，卸载清定时器）；处理完成和失败都算轮询终止，**不是审核发布成功**。长期失败的退避、挂起控制及离开页面时在途请求的生命周期需验证。

可保留文件上传模块、文件列表、导入步骤壳、处理状态标签、预览组件、引用面板。原 `knowledge/my/retrieval/index.vue:474,551,582,617` 直接调用原分段检索/对比和搜索配置，`knowledge/my/chunk/index.vue:142,172-183` 直接维护原分段；它们只能作为检索诊断/分段展示交互参考，不能与 RAGFlow 独立维护另一套向量索引。`KnowledgeDocumentPreview.vue:136` 请求预览，`KnowledgeDocumentImages.vue:178` 请求图片；需要通过业务文档 ID 和授权后的短期访问方式适配。目标文档版本、密级、审核、有效期、归档、企业/部门/文档 ACL、共享授权和撤销状态未形成完整前端业务交互，需要自研；不新造基础文件上传组件。

### 3.3 模型、Agent、Prompt、MCP、Tools 与统计

- **模型**：`model/index.vue` 将 `ProviderList/ModelForm/ModelImportForm/ProviderTestForm` 组合；ModelApi 与 ModelProviderApi 路径不同但 Controller 一一对应。保留模型选择与供应商管理，企业可用模型列表、调用配额和敏感字段生命周期由后端治理；报告不记录任何凭证值。
- **Agent**：`AgentForm.vue:332-334` 并行取 Skill/MCP/知识库 simple-list，338-359 读写个人 Agent，`agent/manager/index.vue:214` 控制公开状态；前端现有 `systemPrompt` 是 Agent 字段，不能假设有独立 Prompt 库，Skill 文件也不是 Prompt 版本。保留个人/管理/市场布局，改为企业业务授权下的助手使用与发布。
- **MCP/Tools**：`McpForm.vue:305,375,512-515` 有读取、连接测试、创建、更新真实调用；`McpToolTable` 是工具快照展示。`AiToolController` 后端 CRUD 并不证明有可操作的工具管理页面。新增面向企业统一 Java Adapter + AI Tools 的治理 UI 时应复用 MCP 工具预览和消息工具卡片；不要因后端有 Tool 接口就宣称已支持 ERP 授权、参数审批、审计和外部系统接入。
- **统计**：`UsageSummaryCard.vue:101-127` 清楚区分 Token 缺失与已知 0、缓存覆盖样本；`UsageApi` 与 `RequestLogApi` 独立，`AiUsageServiceImpl` 汇总 mapper 数据而非本地拼假统计。保留该语义、摘要卡与趋势/明细；企业/部门/用户成本分摊、币种、预算、模型费率与计量准确性需后续定义。当前不存在以货币金额为准的完整费用闭环证据。
- **相邻模块**：`src/views/ai1/memory/manager/index.vue:134,172-190` 与 `MemoryForm.vue:57,79` → `src/api/ai1/memory/index.ts:20-55` → `J/controller/admin/agent/memory/AiAgentMemoryController.java:52-111`，可用作记忆 UI 基础；`src/views/ai1/skill/file/SkillFileTree.vue:135,189-255` 与 `SkillFileEditor.vue:171,213` → `src/api/ai1/skill/index.ts:107-145` → `AiSkillFileController.java:40-96`；`workflow/form/index.vue:118,176-178`、`WorkflowDesign.vue:142`、`workflow/index.vue:125` → `src/api/ai1/workflow/index.ts:3-24` → `J/controller/admin/workflow/AiWorkflowController.java:29-74`，证明 CRUD/工作流测试入口，不证明企业执行任务持久化、取消、人工审批或恢复。以上非额外计数。

### 3.4 统一企业上下文与授权：前端 presentation 不可作为权威

当前链：LoginForm 选择登录租户 → `auth.ts` 存放 tenantId → `axios/service.ts:80-89` 请求附带相应上下文 → `getInfo()`（`src/api/login/index.ts:79-84`）→ `userStore.setUserInfoAction` → `permissionStore.generateRoutes` → `permission.ts:91` 动态注册 → `v-hasPermi/v-hasRole` 控制按钮。访问租户组件是独立管理访问状态，并非企业成员登录身份。`TenantVisit/index.vue:29-35` 仅更新访问上下文、关其他标签、刷新当前页；`user.ts:82-87` 菜单和权限采用登录用户缓存；`useCache.ts:41-45` 用户缓存删除与访问租户关联。此处没有企业切换后各业务模块权威重载的证据。

需要统一的企业上下文切换一致性（概念要求，非冻结设计）：后端确认用户合法企业及部门成员关系 → 发布当前业务上下文 → 重新获取权限与菜单、清理/隔离旧上下文的数据缓存和在途流 → 当前上下文重新读取助手、知识库、文档、会话及统计。会话 SSE 的 API 自行构造 fetch headers（`session/message/index.ts:88-107`），未复用 axios 的访问租户上下文和 refresh-token 处理（`axios/service.ts:67-89,195-231`）；后续设计应确保普通 REST、SSE 与文件访问具有一致的身份/企业语义，不能单纯依赖现有标签刷新。不得以按钮隐藏或客户端传来的上下文作为服务端授权依据。实际授权效果、撤销生效时限、历史引用处理均待专项防御性验收。

## 4. 双仓库对接的静态阻塞与优先级

| ID | 优先级 | 证据 | 对复用/验收影响 | 建议（本轮不修改） |
|---|---|---|---|---|
| FRONT-01 | P0 | 后端 `yudao-server/pom.xml:107` 的 `yudao-module-ai1-springai` 依赖被注释 | Controller 存在不代表默认 server 启用 AI 模块；AI 页面运行可达性 NOT_VERIFIED | T01 前明确独立接入环境和启用模块的范围；先完成构建和路由可达性验证 |
| FRONT-02 | P0 | `sql/mysql/ruoyi-vue-pro.sql:4191,4242,6838,6840,6842,6844` 中 6 个旧菜单 component 值：`ai1/model/provider/index`、`ai1/model/tool/index.vue`、`ai1/agent/plaza/index`、`ai1/skill/plaza/index`、`ai1/mcp/plaza/index`、`ai1/knowledge/plaza/index`；前端跟踪树均无对应文件。`src/utils/routerHelper.ts:101-118,199,233` 组件解析缺失返回 `undefined` 并记录诊断 | 若这些菜单实际下发，则存在菜单/视图不一致；不能宣称登录一定失败或旧菜单已启用。供应商改为 `model/ProviderList.vue` 等组合；四个市场现由 `remaining.ts:1096-1140` 静态隐藏路由提供。工具 CRUD 页缺失 | 先核对实际数据库菜单、菜单角色分配、组件路径与 route name；区分旧菜单迁移和真实未实现页面 |
| FRONT-03 | P0 | 默认 MySQL 初始化 SQL 未检出 `CREATE TABLE ... ai1_*`；`J/dal/dataobject/...` 映射 `ai1_agent` 等；AI1 模块测试 DDL 存在，见 §5 | 已有系统初始化脚本和测试表结构不证明生产 AI 表齐备，页面 API 可能不能完成持久化 | DB/API 专项确认实际生产建表来源；本轮不建表 |
| FRONT-04 | P0 | §3.4 租户访问与企业成员上下文不同，REST/SSE 独立请求路径 | 企业隔离与撤销不能用 UI 证明，风险和验收要求独立于通用复用 | 先确认企业/部门身份与权限权威、上下文和失效传播契约 |
| FRONT-05 | P1 | §3.2 知识表单、分段导入与检索绑定原知识引擎 | 若同时维护原索引与 RAGFlow，容易形成重复处理/状态与数据权威不一致 | 确定唯一企业业务文档权威与 RAGFlow 处理投影；保留上传/列表/预览等可复用模块 |
| FRONT-06 | P1 | Prompt/Tool 专页缺失；会话事件与目标 Run/Step 协议不同（FE-14/16、§3.1） | 不宜以已有聊天、工具快照替代执行治理 | 只新增目标业务模块，复用深度较高的消息、渲染、流传输、列表/表单、统计组件 |

## 5. 数据与测试证据（不是测试通过）

后端实际实体映射：`J/dal/dataobject/agent/AiAgentDO.java:26` → `ai1_agent`；`session/AiSessionDO.java:20` → `ai1_session`；`session/AiSessionMessageDO.java:31` → `ai1_session_message`；`knowledge/AiKnowledgeDO.java:24`、`AiKnowledgeDocumentDO.java:26`、`AiKnowledgeChunkDO.java:17`、`AiKnowledgeDocumentImageDO.java:15`；`model/AiModelDO.java:27`、`AiModelProviderDO.java:22`、`AiToolDO.java:16`；`mcp/AiMcpDO.java:23`；`skill/AiSkillDO.java:18`、`AiSkillFileDO.java:17`；`requestlog/AiRequestLogDO.java:33`；`workflow/AiWorkflowDO.java:15`。使用 `@TableName` 证据，不把 DO 映射当实际 DB 存在。

`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:86,116,133,153,189,206,230,253,268,287,311,337,376,399` 分别包含请求日志、Skill、Skill 文件、Agent、会话、消息、MCP、记忆、模型供应商、模型、知识库、文档、分段、图片的测试表。**测试 DDL 不是生产迁移脚本**。`sql/mysql/ruoyi-vue-pro.sql` 存在对应系统菜单、组织、角色、租户及文件相关建表，AI1 生产初始化来源待 DB/API 专项闭合。

| 验证项 | 静态证据/实际环境 | 状态 |
|---|---|---|
| 前端测试清单 | 对跟踪文件检索 `tests/`、`__tests__/`、`*.spec.*`、`*.test.*` 及常见测试框架文件名，未找到；`package.json:7` 起 scripts 有 `ts:check`、`build:*`、`lint:*:check`，无显式 test script | 未发现前端自动化测试入口；不能断言所有可能的外置测试不存在 |
| 后端测试清单 | 同一基线 AI1 `src/test/` 含 108 个 `*Test.java`，例如 `AiAgentServiceImplTest.java`、`AiSessionMessageServiceImplTest.java`、`AiSessionStreamRuntimeTest.java`、`AiSessionTaskRecoveryIntegrationTest.java`、`AiKnowledgeDocumentServiceImplTest.java`、`AiMcpServiceImplTest.java`、`AiToolCallbackRecorderTest.java`、`AiUsageServiceImplTest.java` | 仅确认存在；NOT_TESTED，不代表前端功能通过 |
| TypeScript / lint / 前端构建 | 本专项仅静态检查；汇总验证另在同 SHA 的隔离快照实际完成锁文件安装、生产构建，类型检查两次失败（16,892 条诊断）；未运行 lint | 构建 PASS / 类型检查 FAIL / lint NOT_TESTED；详见 `SOURCE-AUDIT-TEST-REPORT.md` TV-07~10 |
| 浏览器、路由、对话模型、MCP、RAGFlow、文件存储联调 | 未启动应用，未调用 API；无实际联调结果 | NOT_VERIFIED |
| 企业身份、权限撤销、授权查询、SSE 恢复可靠性 | 仅前端和入口静态证据；无运行验收 | NOT_VERIFIED |

后续最小验收建议（非本轮执行）：启用确认的 AI 模块及可用数据库后核对登录菜单和路由；构建/type check；分别检查普通聊天、历史/引用、停止与断线恢复、Markdown/代码/表格的浏览器表现、批量上传和状态更新、模型管理/MCP 的授权配置、统计缺失值语义；跨企业和部门切换以服务端授权、历史缓存隔离、流式连接一致性为验收依据。不把编译成功当业务验收。

## 6. 正式复用建议（前端范围）

### DIRECT_REUSE（直接复用候选）

- 登录认证 UI、用户/角色/菜单管理、动态路由、按钮权限基础；共用 `Dialog/ContentWrap/Pagination/DictTag`、树和选择组件等；通用 `axios` 请求封装。
- `AgentList/MarketCard`、`SessionList/SessionMessageInput/SessionMessageList/SessionMessageParts`、`MarkdownView` 与代码复制/表格样式；已有会话级 SSE 客户端（适配目标企业上下文后）。
- 通用 `UploadFile/useUpload`，文件预览与文档列表交互；`ModelSelect/ProviderList/ModelForm`，`McpForm/McpPreview/McpToolTable`，基础统计图表/摘要卡。这些已有真实接口关联，仍须对接验收，不能宣称可直接上线。

### EXTEND（需要扩展）

- 对话工作台：保留基础会话与 append/replace 事件消费，增加企业 Run/Step、独立任务恢复投影和授权引用；将上下文语义统一到 REST/SSE/上传。
- 知识库与文档管理：保留多步导入及列表、预览、检索诊断交互，替换原生引擎配置/处理状态/分段 API，后端通过 RAGFlow Adapter 提供业务语义。
- Agent、模型与 MCP：企业/部门可用范围、授权关联、凭证与执行审计；保留原个人/控制台/市场模块中符合目标的交互；公开市场开关不是精细共享 ACL。
- Usage/RequestLog：补企业、部门维度、预算及可审计费用口径；保留已有 Token 未知值语义。

### SELF_DEVELOP（必须自研目标业务前端）

- 企业成员切换、多部门选择上下文（复用选择器与布局）；集团/企业资源授权、知识库和文档 ACL 配置、共享与撤销；企业知识空间、文档版本/密级/审核/发布/归档；Prompt 版本管理与发布；统一业务 Tool/Adapter 登记、使用审批与审计；多步骤 AI Run 工作台、任务状态和恢复交互、基于授权的引用定位以及费用治理。依赖后端企业模型、权限权威、RAGFlow 适配、任务执行事件和工具治理契约，须 T01 后决策。

### DO_NOT_DUPLICATE（禁止重复开发）

已有模块不可因企业品牌改变而另造：登录/身份基础、RBAC 菜单和按钮组件、部门树/租户 CRUD、通用请求与文件上传、Markdown/代码块/表格渲染、会话列表/输入框/消息组件、基础流式接收与停止/续传界面、模型选择与供应商配置、MCP 配置与工具快照展示、通用统计卡与图表。只扩展企业业务语义；不得用第二套知识索引/对话框架与既有基础设施并行争夺权威。这些横向模块不与 20 项互斥计数混算。

## 7. 统计与交付结论

| 静态实现分类 | 数量 | 编号 |
|---|---:|---|
| 完整实现 | 9 | FE-01、03、04、05、06、07、10、12、15 |
| 部分实现 | 10 | FE-02、08、09、11、13、14、16、17、18、20 |
| 未实现 | 1 | FE-19 |
| 未验证（无法静态分类） | 0 | 无 |
| 合计 | 20 | FE-01 至 FE-20 |

**同一 20 项的运行验证另计：20/20 NOT_VERIFIED，0 项功能验收 PASS。** 统计仅依据 §2 逐行分类；“完整实现”是现有基础功能的静态实现程度，不是 StarCore 目标整体完成度。

建议保留现有 Vue3 管理端作为基础，尤其复用现成的 Agent 列表、会话 UI、消息流、Markdown、来源栏、上传、管理表单、模型供应商及 MCP/Token 统计。首要事项不是重写界面，而是确认 AI 模块启用、菜单路由及生产 SQL 基线，然后统一企业权限/上下文与 RAGFlow 业务接口，补齐执行治理。完成此专项报告后等待产品所有者确认，不进入业务开发、不修改前端或后端业务源码、不改数据库、不运行测试、不调用业务 API，不独立进行 Git 提交或推送。
