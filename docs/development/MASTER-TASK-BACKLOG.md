# 唯一开发任务总账

需求定义只读 [PRODUCT-REQUIREMENTS](../product-plan/PRODUCT-REQUIREMENTS.md)；T01 的 [分期索引](../product-plan/REQUIREMENTS-BACKLOG.md) 不登记开发进度。下列记录是执行的唯一来源，不是新的需求或批准。每行是可独立拒收的交付物；同一需求的全部适用行及原 AC 均须通过。

## 读一条任务的方法

记录主键为 `DEV-原需求ID-序号`。一条任务卡 = **同节需求/优先级/阶段/原 AC + 下列剖面（含源码和复用等）+ 本行交付及用例、依赖、状态、SHA**。行内特殊说明优先。可凭 Task ID 在本文件内唯一定位。业务用例为未来独立 QA 输入→观察，不是实测。每个 Task 还须按 [验收清单](MODULE-ACCEPTANCE-CHECKLIST.md) 留下回执及实际代码 SHA，开发自测不能置 COMPLETED。

未来业务切片：后端把本行操作接入所列服务并做服务端裁决；前端把相同动作接入剖面管理/使用入口，交付可操作界面，而非仅开发接口。只读页不强配 CRUD，有业务价值的策略必须可配置；操作行不是必须新增一个 HTTP endpoint。先补对应 API/路由/字段合同再实现；外部路径无真实合同时不填写。数据库栏是需要核对的业务对象，不是建表授权；纯查询优先复用已有持久化，确有缺口仅走 `sql/starcore-enterprise-ai.sql`，不上测试夹具。权限/异常剖面加上本行动作形成负向用例。

状态：NOT_STARTED / IN_PROGRESS / BLOCKED / QA_FAILED / QA_PASSED / COMPLETED。`—` 表示无对应实现或取证交付提交；不填无关管理提交。按 [V1.0](ROLLING-EXECUTION-V1.md)，T02 未签退。2026-12-04 所有者授权独立开展 T03 首批；T04 获准先实施已确认且不依赖未定权威的部分，T05 仅在 T04 完成且遗留审查无问题后确认需求。没有任务依赖也不等于拥有资源或生产授权。完成时分别登记后端/前端 SHA、独立 QA 结论及回执；不适用一仓需说明，不制造空提交。

## 已存在的源码定位及执行剖面

### ORG

后端定位：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dept/DeptServiceImpl.java`。 前端定位：`src/views/system/tenant/index.vue`（前端仓库）。

- 复用：租户及部门树，不重写租户实现。前端实现/配置入口：组织管理：集团/企业、归属及停用。
- 持久化核对：集团、企业归属及变更历史。权限：组织管理员限所辖企业。异常：关系冲突拒绝写入，保留旧映射。

### MEM

后端定位：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java`。 前端定位：`src/views/system/user/index.vue`（前端仓库）。

- 复用：登录账号与现有角色分配。前端实现/配置入口：企业成员、任职、角色有效期与工作上下文。
- 持久化核对：账号关联、成员及任职有效期。权限：企业管理员管理；成员仅可切自己的有效身份。异常：失效/切换失败不保留旧上下文授权。

### ACL

后端定位：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java`；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java`。 前端定位：`src/views/pms/kb/document/KnowledgeContentPermissionForm.vue`（前端仓库）。

- 复用：RBAC、内容权限与已有授权弹窗。前端实现/配置入口：统一权限/共享策略及资源访问说明。
- 持久化核对：授权动作、范围、决策或失效证据。权限：资源管理员限可授范围；读取需当前成员及资源动作。异常：无有效依据拒绝，不把拒绝原因变成资源枚举。

### LIB

后端定位：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryServiceImpl.java`；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java`。 前端定位：`src/views/pms/kb/library/index.vue`（前端仓库）。

- 复用：候选 PMS 库、成员及组交互。前端实现/配置入口：空间、库及成员管理。
- 持久化核对：所有方、成员关系、库业务状态。权限：库管理员/企业管理员限所辖库。异常：所属企业无效或库不存在时不变更。

### DOC

后端定位：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentServiceImpl.java`；`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/api/file/FileApiImpl.java`。 前端定位：`src/views/pms/kb/document/index.vue`（前端仓库）。

- 复用：PMS 文档及 Infra 原件服务。前端实现/配置入口：文档中心：元数据、版本、密级、审核与发布。
- 持久化核对：版本、原件关联、生命周期记录。权限：按文档动作分别判定上传、审批、发布、读取。异常：保留旧有效版本，逐项报告失败，不外露原件地址。

### TAX

后端定位：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeFolderServiceImpl.java`；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentLabelServiceImpl.java`。 前端定位：`src/views/pms/kb/label/index.vue`（前端仓库）。

- 复用：PMS 目录和标签。前端实现/配置入口：文档目录 / 库内标签管理。
- 持久化核对：目录路径、标签绑定及移动记录。权限：库内内容维护人。异常：跨归属移动或冲突不改原路径。

### BIN

后端定位：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/recycle/PmsKnowledgeRecycleServiceImpl.java`。 前端定位：`src/views/pms/kb/recycle/index.vue`（前端仓库）。

- 复用：回收站及恢复入口。前端实现/配置入口：回收站 / 保留和清理政策。
- 持久化核对：回收、恢复及清理回执。权限：资源管理员，清理动作另授权。异常：缺保留政策或清理回执则不报永久删除。

### PROJ

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/AiKnowledgeIndexServiceImpl.java`；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentServiceImpl.java`。 前端定位：`src/views/pms/kb/document/index.vue`（前端仓库）。

- 复用：PMS 业务版本；AI1 索引只作旧链路盘点，不接生产文档。前端实现/配置入口：索引管理：连接引用、投递、处理状态、重试与对账。
- 持久化核对：业务版本到外部投影、任务、配置版本及回执。权限：知识管理员限所辖库；服务连接仅授予指定管理角色。异常：超时或漂移标未知，不覆盖业务发布状态。

### SEARCH

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/tool/knowledge/AiKnowledgeSearchToolProvider.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/search/AiKnowledgeSearchServiceImpl.java`。 前端定位：`src/views/ai1/knowledge/my/retrieval/index.vue`（前端仓库）。

- 复用：AI1 搜索工具入口及既有检索交互，不保留第二生产引擎。前端实现/配置入口：授权检索、策略或引文详情；配置仅授权管理员。
- 持久化核对：使用已有映射、检索策略版本与裁决证据。权限：检索须有效成员、当前文档许可与模型准用。异常：无权不召回；来源不明不进模型；无结果不同于不可用。

### AGENT

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiToolServiceImpl.java`。 前端定位：`src/views/ai1/agent/manager/index.vue`（前端仓库）。

- 复用：Agent 定义、回调与编辑交互。前端实现/配置入口：助手工作台：模板、路由规则、词典、Prompt 或预览。
- 持久化核对：助手/策略/Prompt 版本关联，避免复制历史消息。权限：助手管理员配置，员工只运行获权版本。异常：未发布或非法分类不执行，缺业务条件转澄清。

### CHAT

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionServiceImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/memory/AiAgentMemoryServiceImpl.java`。 前端定位：`src/views/ai1/session/my/index.vue`（前端仓库）。

- 复用：Session、Message、Memory 和现有对话 UI。前端实现/配置入口：员工对话、上下文、历史及引文。
- 持久化核对：复用会话消息；评估所用授权版本和证据引用。权限：限当前企业的会话所有者或明确授权人。异常：过期引文及已撤权记忆不复用。

### MODEL

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/framework/ai/core/model/AiModelFactoryImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelProviderServiceImpl.java`。 前端定位：`src/views/ai1/model/index.vue`（前端仓库）。

- 复用：模型工厂、供应商和模型表单。前端实现/配置入口：供应商、用途、模型、出站策略；服务端轮换密钥。
- 持久化核对：准用策略、模型配置版本和密钥引用（不登记明文）。权限：获授模型管理员；普通用户不得获取凭据。异常：能力或凭据缺失报不可用，不回显敏感字段。

### RUN

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/runtime/AiSessionStreamRuntime.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java`。 前端定位：`src/views/ai1/session/manager/index.vue`（前端仓库）。

- 复用：既有 worker、消息服务和会话停止/续传链。前端实现/配置入口：执行台：运行策略、步骤、检查点和历史详情。
- 持久化核对：耐久 Run、Step、Attempt、checkpoint/事件，按任务选必要部分。权限：发起/查询/取消/恢复分别验证主体及企业范围。异常：未知副作用先对账、终态不再重复提交。

### EVENT

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/runtime/AiSessionStreamRuntime.java`；`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/api/sse/SseSenderApiImpl.java`。 前端定位：`src/views/ai1/session/my/index.vue`（前端仓库）。

- 复用：业务流用现有 AI1 编码传输；不混入通用通知。前端实现/配置入口：对话时间线：实时、停止、断线重连及引用。
- 持久化核对：复用耐久事件和序列；页面不新建事件权威。权限：订阅/回放每次复查当前企业、Run 和关联资源。异常：断线显示可恢复；无授权不推送/补播。

### TOOL

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiToolServiceImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/tool/AiToolCallbackRecorder.java`。 前端定位：`src/views/ai1/session/components/SessionMessageTool.vue`（前端仓库）。

- 复用：AI1 工具回调、记录与详情组件。前端实现/配置入口：工具/企业连接/白名单管理，工作台只展示授权结果。
- 持久化核对：连接引用、注册版本、许可范围和外部回执。权限：工具管理员注册；调用检查成员、动作、对象及批准范围。异常：无合约不调用，超时或口径不明不编造数值。

### MCP

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/tool/mcp/AiMcpToolProvider.java`。 前端定位：`src/views/ai1/mcp/manager/index.vue`（前端仓库）。

- 复用：已有 MCP Client、发现能力与管理页。前端实现/配置入口：受控 MCP 连接和工具发布（Server 另批）。
- 持久化核对：连接、已批准工具范围、协议版本与审计。权限：仅获授连接管理员；外部身份不得继承本地服务特权。异常：未批准端点不开，异常连接停用且脱敏。

### AUD

后端定位：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/OperateLogServiceImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/requestlog/AiRequestLogServiceImpl.java`。 前端定位：`src/views/system/operatelog/index.vue`（前端仓库）。

- 复用：操作与模型请求日志入口。前端实现/配置入口：业务审计、保留策略与受权查询。
- 持久化核对：证据关联、保留期限以及脱敏查询投影。权限：指定审计角色、限定企业/业务范围。异常：事件缺失如实标记，不以原始敏感参数补日志。

### COST

后端定位：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/usage/AiUsageServiceImpl.java`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/util/AiUsageUtils.java`。 前端定位：`src/views/ai1/usage/index.vue`（前端仓库）。

- 复用：Token 用量及其与模型请求的关联。前端实现/配置入口：计量、有效费率、归集、预算及结算策略。
- 持久化核对：请求用量、有效价目、归属及预算规则。权限：费用管理员；员工不能查看无关部门或其他企业明细。异常：无用量/币种/价格显示未知或明确估算。

### UX

后端定位：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java`。 前端定位：`src/store/modules/permission.ts`（前端仓库）。

- 复用：现有动态路由、权限与界面状态。前端实现/配置入口：工作台公共交互、上下文提示及无障碍反馈。
- 持久化核对：原则复用后端权威，不为页面重建业务表。权限：页面按钮与后端动作权限一致。异常：路由失效清空敏感视图，错误可恢复。

### BASE

后端定位：`pom.xml`；`yudao-dependencies/pom.xml`。 前端定位：不适用（非业务页面）。

- 复用：实际 POM、依赖管理和原基线证据。前端实现/配置入口：纯平台准入，无企业业务页面。
- 持久化核对：无新业务 SQL；证据清单不建表。权限：技术负责人/运维评审，产品所有者裁定。异常：证据不足不冻结版本或部署。

### DDL

后端定位：`yudao-module-ai1-springai/pom.xml`；`yudao-module-pms/pom.xml`。 前端定位：不适用（非业务页面）。

- 复用：模块坐标及 T00 生产资料缺口。前端实现/配置入口：纯准入，无业务页面/外部写接口。
- 持久化核对：只核对合法生产交付，无新表或测试夹具。权限：所有者提供受权交付，技术和数据库负责人比对。异常：不从 DO、Mapper、测试脚本反推正式结构。

### MENU

后端定位：`yudao-server/pom.xml`。 前端定位：`src/views/system/menu/index.vue`（前端仓库）。

- 复用：默认模块装配、菜单/组件映射。前端实现/配置入口：受权装配验证既有菜单，不向企业管理员开放部署按钮。
- 持久化核对：获批菜单初始化时才登记单一 SQL。权限：平台装配负责人，页面另查菜单、按钮与业务资源权。异常：路由或模块不匹配保持关闭。

### TS

后端定位：`pom.xml`。 前端定位：`package.json`（前端仓库）。

- 复用：前端锁文件和原生脚本；无后端改动。前端实现/配置入口：仅前端类型债与现有页面回归，不增配置页。
- 持久化核对：无 SQL，类型检查不需要业务迁移。权限：开发/独立 QA；无用户 API 或业务授权变化。异常：保留完整失败诊断，不放宽检查。

### OPS

后端定位：`yudao-server/pom.xml`。 前端定位：不适用（非业务页面）。

- 复用：已审环境和运维规程；沿用既有基础设施。前端实现/配置入口：环境与基础设施仅平台值守；无普通企业配置页。
- 持久化核对：恢复/升级用获准隔离副本；无新业务 SQL。权限：仅获授权的运维与独立 QA，目标环境须明确。异常：缺样本、备份或预算时停止验收。

## 分期任务卡

## T02 技术准入与数据库基线

### TECH-002 · P0 · T02 · DDL

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V02、V05。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：许可记录、版本与 schema 交付清单 → 每模块核验结论；无业务接口、页面或 SQL 编写。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-002-01 | 核验 AI1 正式 DDL | 授权交付物、匹配版本、来源和迁移清单均可核对，缺任一阻断 AI1 | 无任务依赖；须阶段批准 | BLOCKED | — |
| DEV-TECH-002-02 | 核验 PMS 正式 DDL | 对独立 PMS 授权包核对版本和初始化顺序，测试 fixture 不算通过 | 无任务依赖；须阶段批准 | BLOCKED | — |

阻断原因：V02：各模块正式 DDL/许可缺件。见 [阻断登记](BLOCKED-ITEMS.md)。

### TECH-005 · P0 · T02 · BASE

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-TECH-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：固定版 Dataset/Document/处理/检索回执 → 合同差异表；纯准入不新开企业管理 API 或页面。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-005-01 | 锁定引擎发行物 | 用固定 tag/commit 核镜像 digest、API 文档与依赖，不能用 DEV 文档替代 | 无任务依赖；须阶段批准 | COMPLETED | 后端 `e6662a3795f3aa39042d38383777bffa14fcd8aa`（[发行物 QA](evidence/t02/DEV-TECH-005-01/qa.md)）；无前端变更 |
| DEV-TECH-005-02 | 验收选定版本基本合同 | 经授权环境串联 Dataset、Document、解析与检索回执，HTTP 200 不充当隔离验证 | DEV-TECH-005-01 | BLOCKED | [独立 QA：PARTIAL，单租户引擎正例通过](evidence/t02/local-runtime-2026-12-03.md)；[联调卡](evidence/t02/DEV-TECH-005-02/contract.md)要求的跨企业拒绝、空范围调用前拒绝及共享撤权负例未测。Java 客户端不是本次运行入口 |

### TECH-004 · P0 · T02 · TS

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V05。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：无后端/API/数据库/新页面；前端以现有 ts:check、ESLint、构建及受影响真实页面验证。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-004-01 | 复现并归类类型债 | 按锁文件、Node/pnpm 版本运行原生 ts:check，留未过滤诊断，按码和目录归并 | 无任务依赖；须阶段批准 | COMPLETED | 后端 `31f05d2fb491cb6fe397b8bee1bc15d5a764c842`（[复现 QA](evidence/t02/DEV-TECH-004-01/qa.md)）；前端输入 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，无修复提交 |
| DEV-TECH-004-02 | 处理主类缺失符号 | 对 TS2304 逐簇定位引用/声明边界，小批复核前后计数，不假设单一根因 | DEV-TECH-004-01 | COMPLETED | 前端 `ff3979a93cb959ac1e33298b91a5da298c3c6b7b`；后端证据 `8d2335197516ddb5307a8d429aa9f4513f1568cf`（[独立 QA](evidence/t02/DEV-TECH-004-02/qa.md)） |
| DEV-TECH-004-03 | 处理剩余类型债与准入 | 复核其他诊断及回归，原生 ts:check 成功且 lint/build 不被替代 | DEV-TECH-004-02 | BLOCKED | 被测前端 `ff3979a93cb959ac1e33298b91a5da298c3c6b7b`，本项无新前端实现；后端证据 `9a98edf4fa5d4bd722dc85d8d9fcee3d3602293a`（[独立 QA](evidence/t02/DEV-TECH-004-03/qa.md)：CLI PASS，6 条真实页面流程未测） |

### TECH-001 · P0 · T02 · BASE

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q19、Q25、V01。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：BOM 解析树、维护/回退决定 → 候选矩阵；无业务接口或页面。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-001-01 | 锁定生产候选依赖 | 用实际 POM/解析树比对 JDK、Boot 和两个定制 BOM，同一输入解析出相同坐标 | 无任务依赖；须阶段批准 | COMPLETED | 后端 `c0680552027d61940ae0faa65ee0c7bf934c9288`（[坐标 QA](evidence/t02/DEV-TECH-001-01/qa.md)）；无前端变更 |
| DEV-TECH-001-02 | 核验支持与退出路线 | 供应商、维护人、升级窗口及回退环境可查，缺支持承诺不记准入 | DEV-TECH-001-01 | BLOCKED | 后端阻断证据 `783b1f655524df4328e7478499ed4c372f3fa945`（[独立 QA](evidence/t02/DEV-TECH-001-02/qa.md)）；无实现提交 |

### TECH-006 · P0 · T02 · OPS

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q19、Q25。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：环境/服务许可清单 → 运维准入及备份、恢复回执；无企业业务 API/UI。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-006-01 | 核定环境权限和用途 | 列环境、资源所有人、脱敏样本、模型准用、凭证托管，缺授权不接真实数据 | 无任务依赖；须阶段批准 | BLOCKED | 后端 `60c1b8c4254a3b606241af4c70239dd512d656ad`（[阻断证据](evidence/t02/DEV-TECH-006-01/qa.md)，非完成提交）；无前端变更 |
| DEV-TECH-006-02 | 演练验证环境恢复 | 在获准隔离库备份并恢复到独立目标，对记录数、访问范围及失败回退取证 | DEV-TECH-006-01 | NOT_STARTED | [已独立恢复基础框架数据](evidence/t02/local-runtime-2026-12-03.md)，不代替原前置、应用访问范围或失败回退；本叶尚未正式放行 |

### KB-014 · P0 · T02 · LIB

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-014`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、V02。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：交付业务所有权决定及数据来源对照；无业务 API、页面或新增 SQL，不能借选型创建表。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-014-01 | 裁定唯一知识业务域 | 有可核对的合法生产交付和所有者决定，每个文档仅一个业务所有方，未批准不装配 | DEV-TECH-002-01、DEV-TECH-002-02 | BLOCKED | — |

阻断原因：Q06/V02：待业务域裁定及生产资料。见 [阻断登记](BLOCKED-ITEMS.md)。

### TECH-003 · P0 · T02 · MENU

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q19、V02、V05。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：模块装配清单、依赖顺序；既有菜单查询 → 组件/按钮/后端权限映射。实际启用需另批。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-003-01 | 隔离装配评审 | 用已许可 schema 核对模块依赖、默认关闭开关及停止条件，未授权不改 POM | DEV-TECH-002-01、DEV-TECH-002-02、DEV-TECH-001-01、DEV-TECH-001-02 | BLOCKED | — |
| DEV-TECH-003-02 | 核对菜单到组件闭环 | 逐一比对六处菜单路径、组件、按钮权限和 API，未来授权装配后实际打开对应页面 | DEV-TECH-003-01 | BLOCKED | — |

阻断原因：V02/V05：装配先决资料未齐。见 [阻断登记](BLOCKED-ITEMS.md)。

## T03 企业组织及权限

### ENT-001 · P0 · T03 · ORG

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q05。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：组织列表、归属查询/变更、停用；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-001-01 | 维护集团和企业归属 | 创建两个集团和独立主体，从集团页面可管理归属但不会新增内容读权 | 无任务依赖；须阶段批准 | IN_PROGRESS | [首批开发范围](T03-ORG-DIRECTORY.md)，业务流程未验收 |

### SEC-001 · P0 · T03 · MEM

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q07、Q10、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-001-01 | 解析当前主体 | 一次请求可定位有效成员、租户、部门和角色；身份不明不返回业务对象 | 无任务依赖；须阶段批准 | IN_PROGRESS | [首批开发范围](T03-ORG-DIRECTORY.md)，业务流程未验收 |

### ENT-010 · P0 · T03 · ORG

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-010`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q04、Q05、Q07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：所有者模型裁定、关系样例审查，无独立业务 API/UI/SQL；落实到 ENT-001～009 的受权入口。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-010-01 | 裁定隔离域模型 | 用独立企业、集团企业和历史归属案例核对获批基数及唯一性 | 无任务依赖；须阶段批准 | NOT_STARTED | — |

### ENT-002 · P0 · T03 · ORG

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：组织列表、归属查询/变更、停用；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-002-01 | 维护企业隔离域映射 | 有效映射可定位唯一许可上下文，停用或歧义映射的企业请求被拒绝 | DEV-ENT-001-01 | NOT_STARTED | — |

### ENT-009 · P0 · T03 · MEM

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q10。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-009-01 | 分派七类角色 | 对照矩阵验证读、管、批、成本，运维身份不自动读企业内容 | DEV-SEC-001-01 | NOT_STARTED | — |

### ENT-003 · P0 · T03 · MEM

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-003-01 | 绑定人员与企业成员 | 同一账号分别入职两家企业，撤出其一不改变另一方有效成员记录 | DEV-ENT-002-01 | NOT_STARTED | — |

### ENT-004 · P1 · T03 · ORG

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：组织列表、归属查询/变更、停用；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-004-01 | 维护企业部门树 | 同企业新增、移动和停用节点后树正确，其他企业节点不出现在选择器 | DEV-ENT-002-01 | NOT_STARTED | — |

### ENT-006 · P0 · T03 · MEM

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-006-01 | 执行成员生命周期 | 入职、停用和退出事件可追溯且旧身份不再授权 | DEV-ENT-003-01 | NOT_STARTED | — |
| DEV-ENT-006-02 | 分配限期企业角色 | 修改角色范围和有效期后下一业务动作使用新范围 | DEV-ENT-003-01 | NOT_STARTED | — |

### ENT-007 · P0 · T03 · MEM

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q07、Q22、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-007-01 | 切换当前企业 | 合法切换后列表、历史和活动入口使用新成员；原企业延迟响应不在新页展示 | DEV-ENT-003-01、DEV-SEC-001-01 | NOT_STARTED | — |

### ENT-005 · P0 · T03 · MEM

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-005-01 | 维护多部门任职 | 加入两部门、选主部门再移除其一，成员详情和有效范围按获批规则变化 | DEV-ENT-003-01、DEV-ENT-004-01 | NOT_STARTED | — |

### SEC-002 · P0 · T03 · ACL

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q08、Q10、Q11、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：资源动作裁决、授权清单、签发/撤销、失效通知；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-002-01 | 组合功能权与资源权 | 同角色对已授权和未授权对象分别允许和拒绝，决策可解释 | DEV-SEC-001-01、DEV-ENT-006-01、DEV-ENT-006-02 | NOT_STARTED | — |

### ENT-008 · P1 · T03 · MEM

设计：[TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md)；原验收：`AC-ENT-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：成员/任职查询、授予/终止或当前上下文切换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-ENT-008-01 | 切换工作部门 | 视图显示有效部门和范围；不属于当前成员的选择不生效 | DEV-ENT-005-01 | NOT_STARTED | — |

## T04 知识管理

所有者已确认[14 项需求与 5 项政策的开发基线](T04-KNOWLEDGE-BASELINE.md)。以下 21 个任务及其直接依赖保留；开工不是签退，旧 PMS 源码不等于企业授权已装配。

### KB-001 · P1 · T04 · LIB

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：空间/库/成员读取、保存、停用或撤销；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-001-01 | 维护企业空间及成员 | 同一企业两个空间各建库，成员只见自己的可用空间 | DEV-ENT-002-01、DEV-SEC-002-01、DEV-KB-014-01 | NOT_STARTED | — |

### KB-002 · P1 · T04 · LIB

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：空间/库/成员读取、保存、停用或撤销；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-002-01 | 维护库与分类 | 授权内创建、改类、停用或删除库，业务状态与解析状态分别呈现 | DEV-KB-001-01 | NOT_STARTED | — |

### SEC-003 · P0 · T04 · ACL

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q08、Q11、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：资源动作裁决、授权清单、签发/撤销、失效通知；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-003-01 | 裁决空间库文档继承 | 父级授权与文档显式限制冲突时按批准的优先级裁决，未知范围拒绝 | DEV-SEC-002-01、DEV-KB-001-01、DEV-KB-002-01 | NOT_STARTED | — |

### KB-003 · P1 · T04 · TAX

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：目录/标签读取、移动或绑定；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-003-01 | 移动目录文档 | 同库移动保留版本来源，跨界移动被拒 | DEV-KB-002-01 | IN_PROGRESS | 后端 `992cf82` / 前端 `742f420`；版本来源和企业 ACL 流程未验 |
| DEV-KB-003-02 | 管理文档标签 | 增改、筛选、解除标签不改写历史文档引用 | DEV-KB-002-01 | NOT_STARTED | — |

### KB-004 · P1 · T04 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-004-01 | 登记单文件与原件 | 受支持格式记录原件标识及元数据，不支持格式有逐项错误 | DEV-KB-002-01 | NOT_STARTED | — |
| DEV-KB-004-02 | 批量导入批次 | 混合有效、无效和重复项返回各自结果，重提不多出业务原件 | DEV-KB-004-01 | NOT_STARTED | — |

### SEC-004 · P0 · T04 · ACL

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q05、Q09、Q11、Q23、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：资源动作裁决、授权清单、签发/撤销、失效通知；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-004-01 | 签发显式共享 | 同集团默认拒绝，登记所有方、接收企业、范围、有效期和状态后仅开放约定范围 | DEV-SEC-002-01、DEV-SEC-003-01、DEV-ENT-001-01 | NOT_STARTED | — |
| DEV-SEC-004-02 | 到期与撤销共享 | 过期及手动撤销都阻断新读取，授权及撤权人可追溯 | DEV-SEC-004-01 | NOT_STARTED | — |

### KB-005 · P1 · T04 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-005-01 | 搜索业务元数据 | 按目录、分类、标签找到授权文档，无内容显示空状态 | DEV-KB-004-01、DEV-KB-004-02、DEV-SEC-003-01 | NOT_STARTED | — |
| DEV-KB-005-02 | 受控预览与下载 | 同一文档预览与下载均按当前授权，权限到期不得再取原件 | DEV-KB-004-01、DEV-KB-004-02、DEV-SEC-003-01 | NOT_STARTED | — |

### KB-006 · P0 · T04 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、Q12。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-006-01 | 建立版本沿革 | 新版草稿与旧版有不同标识，可追踪原件，不替换当前有效知识 | DEV-KB-004-01、DEV-KB-004-02 | NOT_STARTED | — |

### KB-007 · P0 · T04 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、Q11、Q26。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-007-01 | 配置文档密级 | 变更后处理、检索及展示范围符合政策，未知密级不默认公开 | DEV-KB-004-01、DEV-KB-004-02 | NOT_STARTED | — |

### KB-011 · P0 · T04 · LIB

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-011`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、Q09、Q11、Q23。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：空间/库/成员读取、保存、停用或撤销；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-011-01 | 管理库成员和共享入口 | 主体、范围及期限与统一裁决一致，跨企使用显式共享程序 | DEV-SEC-003-01、DEV-SEC-004-01、DEV-SEC-004-02 | NOT_STARTED | — |

### SEC-007 · P0 · T04 · DOC

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q15、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-007-01 | 控制原件及衍生访问 | 撤权前后分别打开原件、预览、解析结果、引文，入口执行一致的当前权限策略 | DEV-SEC-003-01、DEV-KB-004-01、DEV-KB-004-02、DEV-KB-006-01、DEV-SEC-004-01、DEV-SEC-004-02 | NOT_STARTED | — |

### KB-008 · P0 · T04 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、Q12。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-008-01 | 提交版本审核 | 指定版本产生可追踪的申请及待办 | DEV-KB-006-01、DEV-KB-007-01 | NOT_STARTED | — |
| DEV-KB-008-02 | 审批或退回版本 | 拒绝后修订重提不成为已发布，决定和人员可查 | DEV-KB-008-01 | NOT_STARTED | — |

### KB-009 · P0 · T04 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、Q12。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-009-01 | 发布与撤回有效版本 | 仅有效版本可用，撤回阻断新读取 | DEV-KB-008-01、DEV-KB-008-02 | NOT_STARTED | — |
| DEV-KB-009-02 | 到期与归档 | 成功解析不能抵消业务失效，时点与历史决定可查 | DEV-KB-009-01 | NOT_STARTED | — |

### KB-010 · P1 · T04 · BIN

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-010`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、Q18。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：回收记录读取、恢复、清理回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-010-01 | 回收与恢复文档 | 回收后不可用于检索，恢复重新检查审核和处理状态 | DEV-KB-009-01、DEV-KB-009-02 | NOT_STARTED | — |
| DEV-KB-010-02 | 按策略清理 | 先核保留期及清理授权，再分别查原件、索引回执与历史引用 | DEV-KB-010-01 | NOT_STARTED | — |

## T05 统一 RAGFlow 与授权检索

### RAG-001 · P0 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-001-01 | 配置统一引擎连接 | 授权运维保存连接引用并显示验证状态，租户界面不暴露密钥和部署控制 | DEV-TECH-005-01、DEV-TECH-005-02、DEV-KB-002-01、DEV-SEC-004-01、DEV-SEC-004-02 | NOT_STARTED | — |
| DEV-RAG-001-02 | 绑定库到 Dataset | 从业务库查到唯一有效投影和所有方；映射不确定不投递 | DEV-RAG-001-01 | NOT_STARTED | — |

### RAG-002 · P0 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-002-01 | 投递受权文档版本 | 同一版本重复提交产生一个可追踪投影，外部超时留下待对账状态 | DEV-RAG-001-01、DEV-RAG-001-02、DEV-KB-006-01 | NOT_STARTED | — |

### RAG-011 · P0 · T05 · SEARCH

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-011`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权范围构造、检索、逐项复核、引文解析；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-011-01 | 构造最小授权范围 | 用合法企业和文档集合核对实际引擎过滤；空集不发调用 | DEV-RAG-001-01、DEV-RAG-001-02、DEV-SEC-003-01、DEV-SEC-004-01、DEV-SEC-004-02 | NOT_STARTED | — |

### RAG-003 · P1 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-003-01 | 派发解析任务 | 仅向 RAGFlow 投递可处理版本；AI1 不对该版本建立第二套索引 | DEV-RAG-002-01 | NOT_STARTED | — |

### RAG-012 · P0 · T05 · SEARCH

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-012`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q26、V03、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权范围构造、检索、逐项复核、引文解析；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-012-01 | 复核每个返回块 | 给获准环境配置可见和失效的版本，模型接收前逐条确认映射和权利，无法确定则剔除 | DEV-RAG-011-01、DEV-RAG-002-01 | NOT_STARTED | — |

### RAG-004 · P1 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-004-01 | 验收 OCR | 以获准图片和扫描件核对可辨文本、页码及低质量标记 | DEV-RAG-003-01 | NOT_STARTED | — |
| DEV-RAG-004-02 | 验收复杂布局与分块 | 以表格、标题、跨页样本核对块来源和结构丢失情形 | DEV-RAG-003-01 | NOT_STARTED | — |

### RAG-005 · P1 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q26、V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-005-01 | 绑定索引模型配置 | 索引记录关联已许可 Embedding 及策略版本，变更可生成受控的重处理目标 | DEV-RAG-003-01 | NOT_STARTED | — |

### RAG-006 · P1 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q12、V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-006-01 | 采集外部处理进度 | 实际状态、观察时间及错误分类可见；超时或未知不显示完成 | DEV-RAG-003-01、DEV-RAG-002-01 | NOT_STARTED | — |

### SEC-005 · P0 · T05 · SEARCH

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权范围构造、检索、逐项复核、引文解析；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-005-01 | 核验统一引擎授权闭环 | 同一固定实例上比对请求范围、返回后裁决与实际模型输入，未授权或未映射内容不出现 | DEV-SEC-004-01、DEV-SEC-004-02、DEV-RAG-001-01、DEV-RAG-001-02、DEV-RAG-011-01、DEV-RAG-012-01 | NOT_STARTED | — |

### RAG-013 · P0 · T05 · SEARCH

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-013`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q15、V03、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权范围构造、检索、逐项复核、引文解析；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-013-01 | 映射可追溯引文 | 回答定位实际使用的版本和页或块；来源失效不替换成新版引用 | DEV-RAG-012-01、DEV-KB-006-01 | NOT_STARTED | — |

### RAG-008 · P0 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-008-01 | 隔离失效投影 | 撤回立即阻断新回答，不等待远端清理 | DEV-KB-009-01、DEV-KB-009-02、DEV-RAG-002-01 | NOT_STARTED | — |
| DEV-RAG-008-02 | 核对清理回执 | 远端未确认删除时显示待处理及重试，而非假定删除 | DEV-RAG-008-01 | NOT_STARTED | — |

### RAG-009 · P1 · T05 · SEARCH

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权范围构造、检索、逐项复核、引文解析；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-009-01 | 统一检索入口 | 有权查询返回带来源的命中，空结果、失败和权限拒绝明确区分 | DEV-RAG-011-01、DEV-RAG-012-01、DEV-RAG-005-01 | NOT_STARTED | — |

### KB-012 · P1 · T05 · PROJ

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-012`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-012-01 | 复核处理质量异常 | 版本面板可区别失败、重复、未知；重试或人工复核不误发布 | DEV-RAG-006-01 | NOT_STARTED | — |

### RAG-007 · P1 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q12、V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-007-01 | 按版本重新处理 | 授权重处理可追溯次数和配置，失败不改变业务有效版本 | DEV-RAG-006-01 | NOT_STARTED | — |

### RAG-010 · P1 · T05 · SEARCH

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-010`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q26、V03。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权范围构造、检索、逐项复核、引文解析；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-010-01 | 配置多库混合召回 | 分别验证授权库的向量与关键词来源，未经验证的异构分数不直接比较 | DEV-RAG-009-01 | NOT_STARTED | — |
| DEV-RAG-010-02 | 配置重排策略 | 固定 Reranker 比较样本先后与缺模型行为，保留原始来源及参数版本 | DEV-RAG-010-01 | NOT_STARTED | — |

### RAG-014 · P0 · T05 · PROJ

设计：[RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)；原验收：`AC-RAG-014`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q12、V03、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接引用、投递、状态查询、重试、对账（适用行动）；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RAG-014-01 | 幂等重试投递 | 一次受控超时后重试，确认同一目标未重复建索引 | DEV-RAG-002-01、DEV-RAG-006-01、DEV-RAG-008-01、DEV-RAG-008-02 | NOT_STARTED | — |
| DEV-RAG-014-02 | 双向对账与漂移处置 | 比对目标与外部现状，缺失、多余和未知各有处置回执，不恢复已撤权内容 | DEV-RAG-014-01 | NOT_STARTED | — |

### SEC-006 · P0 · T05 · ACL

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q15、Q23、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：资源动作裁决、授权清单、签发/撤销、失效通知；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-006-01 | 传播授权失效 | 分别观测缓存、在途任务、检索与引用的新操作，记录生效时间，不能确定时阻断 | DEV-SEC-004-01、DEV-SEC-004-02、DEV-SEC-005-01、DEV-RAG-014-01、DEV-RAG-014-02 | NOT_STARTED | — |

## T06 助手、路由与执行

### SEC-008 · P0 · T06 · TOOL

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q17、Q26、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-008-01 | 约束模型及工具动作 | 助手建议范围较宽时仍按主体、对象和动作取交集，范围不明不调用 | 无任务依赖；须阶段批准 | NOT_STARTED | — |

### SEC-010 · P0 · T06 · AUD

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-010`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q10、Q18、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权审计查询/保留策略与到期处置；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-010-01 | 查询脱敏业务审计 | 以主体、资源、Run 关联决策和操作并验证审计角色与普通员工结果不同 | 无任务依赖；须阶段批准 | NOT_STARTED | — |

### AI-001 · P1 · T06 · AGENT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-001-01 | 配置意图类别 | 制度、业务、混合和未知样例可区分，不确定时转澄清 | 无任务依赖；须阶段批准 | NOT_STARTED | — |

### AI-002 · P1 · T06 · AGENT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-002-01 | 配置领域词典与实体 | 同义词、多领域和缺实体样本可分别命中、保留候选或提示补充 | 无任务依赖；须阶段批准 | NOT_STARTED | — |

### SEC-009 · P0 · T06 · MODEL

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q17、Q26、V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：供应商/模型元数据、用途配置读取/保存、密钥轮换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-009-01 | 托管与轮换凭据 | 授权管理员轮换后仅服务端使用新值，员工界面、响应和日志不含原值 | DEV-SEC-001-01 | NOT_STARTED | — |

### AI-005 · P1 · T06 · CHAT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：会话与历史、上下文组装、引文查询或澄清回复；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-005-01 | 发起多轮澄清 | 缺时间、对象或口径时只询问必要条件，不透露无权内容 | DEV-AI-001-01、DEV-AI-002-01 | NOT_STARTED | — |

### AI-007 · P1 · T06 · CHAT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：会话与历史、上下文组装、引文查询或澄清回复；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-007-01 | 打通 AI1 原生对话 | 在获准装配下实际建立会话和多轮消息，沿用 Agent、Model、Memory、工具回调和 Worker | DEV-TECH-003-01、DEV-TECH-003-02 | NOT_STARTED | — |

### AI-003 · P0 · T06 · AGENT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-003-01 | 组合规则与结构化分类 | 不合法的模型分类降级，不能增加可调用资源范围 | DEV-SEC-001-01、DEV-SEC-002-01、DEV-AI-001-01、DEV-AI-002-01 | NOT_STARTED | — |

### AI-008 · P0 · T06 · AGENT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-008-01 | 管理员发布助手 | 模板修改不改变运行使用的已发布配置 | DEV-AI-007-01、DEV-SEC-002-01 | NOT_STARTED | — |
| DEV-AI-008-02 | 授权使用助手 | 使用者只能选择获准助手，绑定资源还需分别复核 | DEV-AI-008-01 | NOT_STARTED | — |

### AI-009 · P1 · T06 · MODEL

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q26、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：供应商/模型元数据、用途配置读取/保存、密钥轮换；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-009-01 | 配置供应商与模型 | 不同用途按企业、密级与能力选择准用模型；不可用时不静默出站 | DEV-AI-007-01、DEV-SEC-009-01 | NOT_STARTED | — |

### RUN-001 · P0 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q13、Q22、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-001-01 | 建立业务 Run | 同一会话的业务任务有独立 ID、发起者、状态及终态查询 | DEV-AI-007-01、DEV-SEC-001-01 | NOT_STARTED | — |

### COST-001 · P1 · T06 · COST

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-COST-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q24、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：用量读取、有效费率、成本归集或预算决策；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-COST-001-01 | 采集请求真实用量 | 把厂商回执关联模型和 Run，缺计量显示未知，估算不混入实报 | DEV-AI-007-01 | NOT_STARTED | — |

### RUN-002 · P0 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-002-01 | 记录执行步骤与 Attempt | 按依赖执行且失败、跳过和未知分开，同一步的多个尝试不覆盖 | DEV-RUN-001-01 | NOT_STARTED | — |

### RUN-003 · P0 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q13、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-003-01 | 接入会话 Worker | 单回复沿用 AI1 的流与取消机制，业务记录关联原有消息，无第二聊天队列 | DEV-RUN-001-01、DEV-AI-007-01 | NOT_STARTED | — |

### RUN-009 · P1 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q13、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：审批后的基数/生命周期样例契约，无独立 API/UI/SQL；实现和页面复用 RUN-001/003。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-009-01 | 裁定会话与任务基数 | 验证获批的普通消息与独立任务关系，未批准复杂多 Agent 不加入实施 | DEV-RUN-001-01 | NOT_STARTED | — |

### AI-010 · P1 · T06 · AGENT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-010`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-010-01 | 维护 Prompt 发布版本 | 草稿审阅后生效，运行绑定发布版本 | DEV-AI-008-01、DEV-AI-008-02 | NOT_STARTED | — |
| DEV-AI-010-02 | 回滚 Prompt | 选择旧版恢复后新 Run 使用指定版本，历史 Run 仍保留原引用 | DEV-AI-010-01 | NOT_STARTED | — |

### AI-011 · P1 · T06 · CHAT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-011`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q15。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：会话与历史、上下文组装、引文查询或澄清回复；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-011-01 | 隔离多轮记忆 | 切企业或撤权后重建上下文，不采入失效的历史正文 | DEV-AI-008-01、DEV-AI-008-02、DEV-ENT-007-01 | NOT_STARTED | — |
| DEV-AI-011-02 | 控制上下文预算 | 长对话截取后仍保留可追溯边界，超限按已批准策略处理 | DEV-AI-008-01、DEV-AI-008-02、DEV-ENT-007-01 | NOT_STARTED | — |

### RUN-004 · P0 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q18、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-004-01 | 持久化步骤事件与证据 | 结果流过期后授权用户仍可查已提交事件顺序及脱敏证据 | DEV-RUN-002-01 | NOT_STARTED | — |

### EVT-004 · P1 · T06 · EVENT

设计：[SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md)；原验收：`AC-EVT-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权订阅/续传、游标、历史页与权威终态查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-EVT-004-01 | 连接 AI1 流与业务时间线 | 普通通知与业务事件分通道消费，不重复实现编码/连接层 | DEV-RUN-003-01 | NOT_STARTED | — |

### RUN-005 · P0 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q22、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-005-01 | 保存检查点 | 已完成步骤可从最后确认的位置识别 | DEV-RUN-004-01 | NOT_STARTED | — |
| DEV-RUN-005-02 | 从失败恢复 | 从确认点恢复不重复已执行步骤，外部状态未知先对账 | DEV-RUN-005-01 | NOT_STARTED | — |

### RUN-006 · P0 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q16、Q22、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-006-01 | 取消运行 | 停止后前端与服务端一致显示部分结果和已取消步骤，不冒称外部已撤单 | DEV-RUN-002-01、DEV-RUN-003-01、DEV-RUN-004-01 | NOT_STARTED | — |

### RUN-008 · P1 · T06 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q18、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-008-01 | 检索运行历史 | 授权用户能查历史、失败原因和部分结果，其他成员不可读 | DEV-RUN-004-01 | NOT_STARTED | — |

### EVT-001 · P1 · T06 · EVENT

设计：[SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md)；原验收：`AC-EVT-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q13、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权订阅/续传、游标、历史页与权威终态查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-EVT-001-01 | 推送真实业务事件 | 按实际发生的步骤、引文、文本、心跳和完成更新；终态对齐权威查询 | DEV-RUN-002-01、DEV-RUN-004-01 | NOT_STARTED | — |

### EVT-002 · P0 · T06 · EVENT

设计：[SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md)；原验收：`AC-EVT-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权订阅/续传、游标、历史页与权威终态查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-EVT-002-01 | 处理事件重复与缺口 | 重复序号只展示一次，缺口触发回补，补齐后顺序一致 | DEV-RUN-004-01 | NOT_STARTED | — |

### AI-004 · P1 · T06 · AGENT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-004-01 | 生成可解释路由 | 多库或业务源只在有效集合内选择且可说明规则，不把置信度当准确率 | DEV-AI-003-01、DEV-RAG-009-01 | NOT_STARTED | — |

### AI-012 · P0 · T06 · CHAT

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-012`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q15、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：会话与历史、上下文组装、引文查询或澄清回复；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-012-01 | 展示依据与实时口径 | 在回答中能区分来源事实、计算、推断与未知，实际可用引文可打开 | DEV-RAG-013-01、DEV-AI-004-01 | NOT_STARTED | — |

### EVT-003 · P0 · T06 · EVENT

设计：[SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md)；原验收：`AC-EVT-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q22、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权订阅/续传、游标、历史页与权威终态查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-EVT-003-01 | 授权重连与回放 | 重连时核当前权限，并在撤权后停止受限事件，不回放未授权历史 | DEV-SEC-006-01、DEV-RUN-001-01、DEV-EVT-002-01 | NOT_STARTED | — |

## T07 企业系统与工具

### TOOL-009 · P1 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-009`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q14、V06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：逐系统签核只读白名单；未经批准无外部 API；发布态接入工具注册管理，不另建通用注册。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-009-01 | 签署首期能力白名单 | 逐操作标注只读/副作用、系统责任人和合同范围，无批准不暴露能力 | DEV-SEC-008-01 | NOT_STARTED | — |

### TOOL-006 · P1 · T07 · MCP

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q17。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接/发现、白名单、发布与调用审计；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-006-01 | 治理 MCP 客户端 | 对准用连接发现工具，断开状态清晰；日志不含认证值 | DEV-AI-007-01、DEV-SEC-009-01 | NOT_STARTED | — |

### TOOL-003 · P0 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-003-01 | 注册与发布工具 | 只有已发布且授权版本能加入助手，历史调用可以反查实际版本 | DEV-SEC-008-01、DEV-AI-008-01、DEV-AI-008-02 | NOT_STARTED | — |

### RUN-007 · P0 · T07 · RUN

设计：[AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md)；原验收：`AC-RUN-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q14、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运行/步骤查询、获授权的状态迁移与回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-RUN-007-01 | 发起人工审批 | 高风险动作等待获权人员确认，关联 Run/Step、不提前调用 | DEV-RUN-002-01、DEV-SEC-008-01 | NOT_STARTED | — |
| DEV-RUN-007-02 | 审批后的恢复 | 拒绝、过期或撤权不执行，通过后重查权限及回执再继续 | DEV-RUN-007-01 | NOT_STARTED | — |

### TOOL-004 · P0 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-004-01 | 验证业务参数与范围 | 按合同验证缺字段、单位和成员范围；未授权或无合同不向外部发送 | DEV-SEC-008-01、DEV-SEC-009-01、DEV-TOOL-003-01 | NOT_STARTED | — |

### TOOL-008 · P0 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-008-01 | 记录调用失败和回执 | 超时、限流、数据缺项分别呈现，保留时间和授权记录而不是猜业务结果 | DEV-TOOL-003-01、DEV-RUN-004-01 | NOT_STARTED | — |

### TOOL-001 · P1 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q14、V06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-001-01 | 接入首个已签 ERP 只读操作 | 把获准真实查询的字段、单位和时点与 ERP 同笔回执比对；合约以外能力不可用 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |

阻断原因：V06：ERP 合同未提供。见 [阻断登记](BLOCKED-ITEMS.md)。

### TOOL-002 · P1 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q14、V06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-002-01 | 接入CRM只读合同 | 按CRM独立签署的只读接口核对主体、范围、原始业务值、单位和时间；缺约只阻断本系统 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |
| DEV-TOOL-002-02 | 接入MES只读合同 | 按MES独立签署的只读接口核对主体、范围、原始业务值、单位和时间；缺约只阻断本系统 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |
| DEV-TOOL-002-03 | 接入WMS只读合同 | 按WMS独立签署的只读接口核对主体、范围、原始业务值、单位和时间；缺约只阻断本系统 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |
| DEV-TOOL-002-04 | 接入OA只读合同 | 按OA独立签署的只读接口核对主体、范围、原始业务值、单位和时间；缺约只阻断本系统 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |
| DEV-TOOL-002-05 | 接入财务只读合同 | 按财务独立签署的只读接口核对主体、范围、原始业务值、单位和时间；缺约只阻断本系统 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |
| DEV-TOOL-002-06 | 接入项目系统只读合同 | 按项目系统独立签署的只读接口核对主体、范围、原始业务值、单位和时间；缺约只阻断本系统 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-009-01 | BLOCKED | — |

阻断原因：V06：对应系统合同未提供。见 [阻断登记](BLOCKED-ITEMS.md)。

### TOOL-007 · P1 · T07 · MCP

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q17。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：连接/发现、白名单、发布与调用审计；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-007-01 | 条件开放 MCP Server | 单独批准后以外部身份调用同一 Adapter 并查审计；无批准证明入口未开放 | DEV-TOOL-003-01、DEV-TOOL-004-01、DEV-TOOL-006-01 | BLOCKED | — |

阻断原因：Q17：外部 Server 未获单独批准。见 [阻断登记](BLOCKED-ITEMS.md)。

### TOOL-005 · P0 · T07 · TOOL

设计：[ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md)；原验收：`AC-TOOL-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q14、V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TOOL-005-01 | 治理写操作 | 单项批准后核对审批、幂等键和外部回执；未知不二次提交，未经批准保持关闭 | DEV-TOOL-004-01、DEV-RUN-007-01、DEV-RUN-007-02 | BLOCKED | — |

阻断原因：Q14/V06：副作用操作未获逐项批准。见 [阻断登记](BLOCKED-ITEMS.md)。

### AI-006 · P1 · T07 · TOOL

设计：[AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md)；原验收：`AC-AI-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V06。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：注册/授权查询、按批准合同执行并取得来源回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-AI-006-01 | 查询实时业务问题 | 用批准系统回执比对数值、时间及单位，不拿知识索引替代 | DEV-AI-004-01、DEV-TOOL-001-01 | BLOCKED | — |
| DEV-AI-006-02 | 合并多源分析 | 所用来源各有口径与时点，部分系统不可用时标缺失，不编造合计 | DEV-AI-006-01 | BLOCKED | — |

阻断原因：V06：无获准真实来源。见 [阻断登记](BLOCKED-ITEMS.md)。

## T08 前端整合与成本

### FE-001 · P1 · T08 · UX

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-FE-001`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：当前成员上下文、菜单和资源授权查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-FE-001-01 | 联通企业工作台 | 实际切换企业和部门，菜单、列表、角色与活动入口同步切到获准上下文 | DEV-ENT-007-01、DEV-ENT-008-01 | NOT_STARTED | — |

### FE-006 · P1 · T08 · UX

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-FE-006`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：当前成员上下文、菜单和资源授权查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-FE-006-01 | 核对多尺寸与可访问交互 | 在窄/宽屏验证键盘、焦点及引文返回 | DEV-FE-001-01、DEV-TECH-004-01、DEV-TECH-004-02、DEV-TECH-004-03 | NOT_STARTED | — |
| DEV-FE-006-02 | 处理页面异常态 | 实际触发空、加载、失败、无权，拒绝或超时不残留上次敏感数据 | DEV-FE-001-01、DEV-TECH-004-01、DEV-TECH-004-02、DEV-TECH-004-03 | NOT_STARTED | — |

### COST-002 · P1 · T08 · COST

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-COST-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q24、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：用量读取、有效费率、成本归集或预算决策；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-COST-002-01 | 维护版本费率 | 同一回执按已生效币种、费率及计量单位可复算，缺价不报零 | DEV-COST-001-01 | NOT_STARTED | — |

### COST-003 · P1 · T08 · COST

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-COST-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q16、Q24、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：用量读取、有效费率、成本归集或预算决策；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-COST-003-01 | 归集授权成本维度 | 按企业、部门、助手、模型和任务核对明细到汇总，未分配项显式列出 | DEV-COST-002-01 | NOT_STARTED | — |

### FE-005 · P1 · T08 · COST

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-FE-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：用量读取、有效费率、成本归集或预算决策；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-FE-005-01 | 整合模型与费用视图 | 有费用权限者可下钻授权维度，普通员工看不到非授权明细 | DEV-AI-009-01、DEV-COST-003-01 | NOT_STARTED | — |

### COST-004 · P1 · T08 · COST

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-COST-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q16、Q24、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：用量读取、有效费率、成本归集或预算决策；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-COST-004-01 | 配置预算告警或限制 | 以获批预算规则对临界值检验告警或硬限制，不让估算冒充结算 | DEV-COST-003-01 | NOT_STARTED | — |
| DEV-COST-004-02 | 核对多币种口径 | 保留原币、汇率来源和结算周期，缺输入不合并出虚假总额 | DEV-COST-004-01 | NOT_STARTED | — |

### FE-003 · P1 · T08 · AGENT

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-FE-003`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：配置草稿/发布、分类与路由决策、已发布版本查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-FE-003-01 | 联通助手配置和使用 | 从有权配置发布进入员工会话，再打开授权历史，沿用现有组件 | DEV-AI-008-01、DEV-AI-008-02、DEV-AI-010-01、DEV-AI-010-02、DEV-AI-011-01、DEV-AI-011-02 | NOT_STARTED | — |

### FE-002 · P1 · T08 · DOC

设计：[MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md)；原验收：`AC-FE-002`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：文档/版本查询、原件引用、适用生命周期命令及回执；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-FE-002-01 | 整合知识管理全流程 | 从空间上传版本、审核发布再撤回，能分别查看业务、处理和权限状态 | DEV-KB-009-01、DEV-KB-009-02、DEV-KB-011-01、DEV-KB-012-01 | NOT_STARTED | — |

### EVT-005 · P1 · T08 · EVENT

设计：[SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md)；原验收：`AC-EVT-005`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V07。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权订阅/续传、游标、历史页与权威终态查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-EVT-005-01 | 增量渲染与滚动 | 长回复中的 Markdown、代码和表格随增量渲染，阅读旧段落不被强制拉回 | DEV-EVT-001-01、DEV-EVT-003-01 | NOT_STARTED | — |
| DEV-EVT-005-02 | 停止及重连呈现 | 停止或重连后文本和引文与权威消息一致，已失效引文不显示正文 | DEV-EVT-005-01 | NOT_STARTED | — |

### FE-004 · P1 · T08 · EVENT

设计：[SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md)；原验收：`AC-FE-004`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：按阶段准入和已批准合同。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：授权订阅/续传、游标、历史页与权威终态查询；实际新增行为和 API 的输出由下行指定。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-FE-004-01 | 整合执行时间线 | 实看步骤、引用、工具详情、取消及恢复 | DEV-EVT-001-01、DEV-EVT-003-01、DEV-RUN-007-01、DEV-RUN-007-02 | NOT_STARTED | — |
| DEV-FE-004-02 | 接通审批交互 | 针对真实等待步骤操作，复查审批记录及事件，不凭弹窗本地置为成功 | DEV-FE-004-01 | NOT_STARTED | — |

## T09 治理与生产验收

### SEC-011 · P0 · T09 · AUD

设计：[SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md)；原验收：`AC-SEC-011`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：V04。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：复用现有授权入口和恢复副本，交付验收证据而非新增服务/表/页面。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-SEC-011-01 | 验收跨边界隔离 | 授权样本覆盖 API、缓存、异步和 UI 的允许与拒绝 | 无任务依赖；须阶段批准 | NOT_STARTED | — |
| DEV-SEC-011-02 | 复核恢复和留存后的访问 | 恢复副本及过期数据分别复查引用和内容，缺证范围不接生产 | DEV-SEC-011-01 | NOT_STARTED | — |

### TECH-007 · P1 · T09 · OPS

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-007`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q18、Q19、Q25、V01。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：运维变更、监控、备份及恢复回执；仅受限运维入口，无企业业务 API。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-007-01 | 编排升级和回退 | 前后两版在授权副本核对读取、迁移和回退边界，回退不可行时标明恢复点 | DEV-TECH-006-01、DEV-TECH-006-02 | NOT_STARTED | — |
| DEV-TECH-007-02 | 监控与恢复演练 | 用真实故障告警、恢复点、恢复耗时及权限复核检验运维手册 | DEV-TECH-006-01、DEV-TECH-006-02 | NOT_STARTED | — |

### TECH-008 · P1 · T09 · OPS

设计：[TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md)；原验收：`AC-TECH-008`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q25、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：批准的负载/样本输入 → 容量、质量与成本实测报告；无业务 API 或新页面。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-TECH-008-01 | 固定容量和质量目标 | 所有者确定负载、数据集、预算及成功阈值，无目标不判定达标 | DEV-TECH-006-01、DEV-TECH-006-02、DEV-SEC-011-01、DEV-SEC-011-02 | NOT_STARTED | — |
| DEV-TECH-008-02 | 采集真实容量质量样本 | 按获准场景记录分位延迟、并发、失败、引用质量和成本，对各目标逐项裁定 | DEV-TECH-008-01 | NOT_STARTED | — |

### KB-013 · P2 · T09 · DOC

设计：[KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md)；原验收：`AC-KB-013`（[验收原文](../product-plan/T01-ACCEPTANCE-PLAN.md)）。关联产品/技术证据：Q06、V08。

后端/接口清单（仅列适用逻辑动作，非已发布 URI）：按能力单独评估；样本、来源和有效性产生验收报告，未经确认不新增对外接口或持久化结构。

| Task ID | 功能/新增交付 | 独立测试用例与本行验收标准（行为→可观察结果） | 直接依赖 Task ID | 状态 | Commit SHA |
|---|---|---|---|---|---|
| DEV-KB-013-01 | 评估知识质量 | 授权样本逐文档记录质量缺陷及处理 | DEV-RAG-013-01、DEV-SEC-011-01、DEV-SEC-011-02 | NOT_STARTED | — |
| DEV-KB-013-02 | 评估 Wiki 产物 | 验证产物来源、ACL 及审核发布；固定版不支持时明确记录 | DEV-RAG-013-01、DEV-SEC-011-01、DEV-SEC-011-02 | NOT_STARTED | — |
| DEV-KB-013-03 | 评估图谱导航 | 核对节点来源、失效可见性与版本支持，不以图示代替运行证据 | DEV-RAG-013-01、DEV-SEC-011-01、DEV-SEC-011-02 | NOT_STARTED | — |
