# PROJECT-MASTER — 星核企业 AI 知识平台项目总纲

**产品 ID：** `wangbin-enterprise-ai`，名称：StarCore Enterprise AI / 星核企业 AI 知识平台。产品所有者：用户；开发负责人：Hermes。当前阶段为 **T02 技术准入**。2026-12-02 所有者以 T01 为唯一需求基线，发布[滚动执行指令 V1.0](../development/ROLLING-EXECUTION-V1.md)；技术验证不等于生产批准。进度和已验证范围见[开发状态](../development/DEVELOPMENT-STATUS.md)。以下规划及 T01 当时的交付结论保留，不替代当前总账。

## 一、产品定位与最终范围

为企业内部员工及管理者提供自然语言访问企业授权的知识、业务数据、业务工具、跨系统综合分析与可追溯执行。不是开放公众机器人，不是简单向量搜索，不是另建 ERP/CRM/MES/WMS/OA。业务系统仍拥有各自实时业务权威；StarCore 拥有企业身份、成员、知识所有权、授权、生命周期、助手和业务执行治理。一份知识文档版本只有一个业务权威，RAGFlow 是唯一生产知识处理/RAG 引擎。

范围映射任务书 28 项最终目标：

| 任务书目标 | 需求域（权威定义 PRODUCT-REQUIREMENTS.md） |
|---|---|
| 1~6 多集团、企业、租户、部门、人员多企业/多部门 | ENT-001~010、SEC-001/002 |
| 7~12 空间、库、各级授权、文档 ACL、版本和生命周期 | KB-001~014、SEC-003/004/006/007 |
| 13~18 助手、意图路由、多库、会话、引用 | AI-001~012、RAG-001~014 |
| 19~20 执行步骤和 SSE | RUN-001~009、EVT-001~005、FE-004 |
| 21~25 Tools/MCP、ERP/CRM/MES/WMS/OA、实时查询和综合分析 | TOOL-001~009、AI-006/012、SEC-008/009 |
| 26~28 任务审批恢复、费用和审计治理 | RUN-001~009、COST-001~004、SEC-010/011、TECH-007/008 |
| 横向工程条件 | FE-001~006、TECH-001~008、T00 已有及待验证证据 |

用户角色：集团超级管理员、企业管理员、部门管理员、知识库管理员、普通员工、AI 助手管理员、系统运维管理员。每个访问动作须基于服务端当前身份、企业成员及资源授权；平台配置权不是业务内容读权。七类具体推荐矩阵与待确认角色边界见组织/安全设计。

## 二、实际工程与证据

| 仓库 | 工作区/基线 |
|---|---|
| 后端 | `F:/ideaWorkSpace/wangbin-enterprise-ai`；`DABIN-HUB/wangbin-enterprise-ai`；T00 输入 `d957cce0acec0d61e370a554de6ff415ca7bdf5c` |
| 前端 | `F:/ideaWorkSpace/wangbin-enterprise-ai-web`；`DABIN-HUB/wangbin-enterprise-ai-web`；T00 输入/当前 main `ffe3dfc35e63a9396f77233b0751ff84b5f04810` |
| T00 审查/收尾 | `d77c8db9beb0f4f7400195311c67c5670cdc4d57`、`3689b3f04367d2271f5117cb419ef61b07da17fc`；`../source-audit/T00-FINAL-REVIEW.md` |
| 后端真实版本 | `v2026.11(jdk25)` / `2026.11-jdk25-SNAPSHOT`，JDK25、Boot4.1.2、定制 Spring AI `2.1.0-jdk25-preview-20261119` |
| 前端真实版本 | `2026.11-snapshot`，Vue3.5.41；Node24.22.0/pnpm10.28.0 为 T00 验证用环境 |

T00 已复核 229 项检查，55 个复用决策包，101 张映射表及 678 个 API 方法/691 展开路径；55 个已有局部测试通过、AI1/PMS 独立编译成功、默认后端构建和前端产物成功；前端类型检查 FAIL（两次 16,892 条诊断），AI1/PMS 正式生产 DDL 缺，默认装配尚未启用。均为固定源 SHA 的实际历史证据，T01 没有重跑/修复/部署。运行时授权、索引、外部工具、全部应用行为全部待验证。

## 三、已确认方向与推荐方案

- **ADR-001 / SEC-004：** 集团内企业默认隔离，集团关系不自动赋权，明确记录所有方、接收企业、授权范围、有效期、状态，撤销审计及失效传播；不明/未授权拒绝。
- **ADR-002 / SEC-005：** 统一 RAGFlow 服务、普通企业不默认独立实例，StarCore 权威身份/所有权/ACL，Adapter 仅授权范围检索并复核结果；未授权内容不进入模型上下文。具体 Dataset、Document、缓存与安全隔离须固定实际版本验证，不能安全实现则阻断，不擅改方向。
- 任务书给定：唯一生产 RAG 引擎，禁止原 AI1 索引双写；保留 AI1 模型/Agent/Session/工具及 Redis 流式设施；新增企业业务 Run/Step，非重写聊天；优先 Java Adapter + Spring AI Tools，外部受控 MCP Server 按需。
- 推荐未决定：PMS 为唯一企业业务知识管理底座、一企业一主租户隔离域、人员统一身份+企业成员、只读业务工具优先、当前 JDK25 基线作生产验证候选。详 `OPEN-QUESTIONS.md`，不得自动批准。

## 四、规划文档导航及各自权威

| 文件 | 使用方式 |
|---|---|
| PRODUCT-REQUIREMENTS.md | 唯一需求定义、状态、来源、验收标准；102 个需求 ID |
| REQUIREMENTS-BACKLOG.md | 按阶段工作项和关键依赖派生，不单独修改需求 |
| REQUIREMENT-TRACEABILITY.md | 来源/审查证据到设计、阶段、验收的双向矩阵 |
| DEVELOPMENT-ROADMAP.md | 分期、依赖、进入/退出、停止和回退；不授权实施 |
| SYSTEM-ARCHITECTURE.md | 总体逻辑、部署和组件/数据职责、流程图 |
| MODULE-BOUNDARY.md | 组件责任、交互、前端体验、成本等横向模块与复用限制 |
| TENANT-AND-ORGANIZATION-DESIGN.md | 概念组织、成员与七类角色 |
| KNOWLEDGE-ARCHITECTURE.md | PMS 候选唯一业务权威、生命周期/版本与治理 |
| RAGFLOW-INTEGRATION-DESIGN.md | 固定候选版本及官方证据、投影/受控检索与未测门禁 |
| AI-AGENT-AND-ROUTING-DESIGN.md | 保留 AI1，规则+结构化分类+授权路由 |
| AI-RUN-STEP-DESIGN.md | 业务执行领域模型与耐久状态、异常、取消 |
| SSE-EVENT-ARCHITECTURE.md | 通用通知与 AI 会话流，业务时间线、恢复与重放 |
| ENTERPRISE-TOOLS-AND-MCP-DESIGN.md | 合法业务 Adapter、Tool 管理及按需外部接入 |
| SECURITY-AND-ACL-DESIGN.md | 资源与动作授权、跨企业规则、失效传播、安全门禁 |
| TECHNICAL-BASELINE-OPTIONS.md | 技术选型证据、DDL 来源许可、前端技术债与运行条件 |
| ARCHITECTURE-DECISION-RECORDS.md | 仅已有真实确认标 ACCEPTED；候选决策分离 |
| OPEN-QUESTIONS.md | 唯一开放产品问题与技术门禁记录；不重复询问 ADR |
| T01-ACCEPTANCE-PLAN.md | 文档门禁及后续可观察验收规格，不是执行结果 |
| T01-STATUS.md | 本轮文档静态复核、Git 回执边界、未决与停止状态 |

## 五、实施管理原则

阶段审批逐步进行：T00 审查复核、T01 需求/架构所有者审核、之后仅在明确批准时进入 T02。之后各阶段从身份/权限到知识、RAGFlow、AI1、Tools、前端和生产合规逐步推进；规划目的是可审阅和依赖清楚，不是批量实施授权。所有技术候选、许可和实际接口均固定证据再使用，不以未验证生产表、模型、引擎或工具履约。失败按实记录、优先复用而不重复开发，未取得授权合同的业务集成只保留规划而不接入真实系统。

本轮文档、图、概念模型和未来验收项不构成正式数据库 DDL、外部接口实现、构建或产品发布；Git 文档分支普通交付且不合并/变基/强推。等待产品所有者逐项审核，不能把文档数量当作产品完成度。
