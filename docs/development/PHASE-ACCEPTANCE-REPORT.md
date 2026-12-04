# 阶段验收记录

**2026-12-04｜T04 已开工，阶段未签收。** 所有者确认五项知识治理规则并授权本地工程验证。PMS 同库移动的源码编译单列，不替代 T04 的企业成员、权限、真实原件、版本和审计验收；未运行业务流程。T05 需求确认尚未触发。

**2026-12-03｜T02 未签核。** [本机实测](evidence/t02/local-runtime-2026-12-03.md)证明固定版 RAGFlow 单租户可完成从建库到命中原文块，基础 MySQL 可恢复到独立目标。未证明 StarCore 的企业授权与撤权、失败回退或 6 条真实页面流程。`QA-001` 仍 OPEN；T03 未进入。以下以日期标识的旧记录保留当时结论。

## MGMT-BASELINE-01｜第一轮文档静态核验（2026-12-02）

对象为工程管理材料，不签署 T02 技术准入或生产验收。下列是已针对输入文件/工作任务表执行的静态检查；与页面交互、安全效果、独立业务 QA 分开。

基线：后端 `20d4e23af17f421b86d95c9639a45903802be632`、前端只读 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`。逐份清单使用输入 Git blob 的前 12 位标识，可凭基线和路径完整恢复；不是部署镜像 digest。

| T01 规划文档 | 读取行数 | 输入 blob（缩写） |
|---|---:|---|
| [AI-AGENT-AND-ROUTING-DESIGN.md](../product-plan/AI-AGENT-AND-ROUTING-DESIGN.md) | 181 | `c01b45f3d986` |
| [AI-RUN-STEP-DESIGN.md](../product-plan/AI-RUN-STEP-DESIGN.md) | 262 | `9fbba589b892` |
| [ARCHITECTURE-DECISION-RECORDS.md](../product-plan/ARCHITECTURE-DECISION-RECORDS.md) | 41 | `85303a3c6f74` |
| [DEVELOPMENT-ROADMAP.md](../product-plan/DEVELOPMENT-ROADMAP.md) | 51 | `987f6ae30b89` |
| [ENTERPRISE-TOOLS-AND-MCP-DESIGN.md](../product-plan/ENTERPRISE-TOOLS-AND-MCP-DESIGN.md) | 271 | `6030078cd273` |
| [KNOWLEDGE-ARCHITECTURE.md](../product-plan/KNOWLEDGE-ARCHITECTURE.md) | 287 | `7020a6af65e4` |
| [MODULE-BOUNDARY.md](../product-plan/MODULE-BOUNDARY.md) | 85 | `8337d440cb22` |
| [OPEN-QUESTIONS.md](../product-plan/OPEN-QUESTIONS.md) | 57 | `db6ade218f4c` |
| [PRODUCT-REQUIREMENTS.md](../product-plan/PRODUCT-REQUIREMENTS.md) | 136 | `6f5d1d5f8f04` |
| [PROJECT-MASTER.md](../product-plan/PROJECT-MASTER.md) | 70 | `e6119f467c8c` |
| [RAGFLOW-INTEGRATION-DESIGN.md](../product-plan/RAGFLOW-INTEGRATION-DESIGN.md) | 264 | `7615d3931c2e` |
| [REQUIREMENT-TRACEABILITY.md](../product-plan/REQUIREMENT-TRACEABILITY.md) | 117 | `9a9bc620a6c3` |
| [REQUIREMENTS-BACKLOG.md](../product-plan/REQUIREMENTS-BACKLOG.md) | 179 | `ca03500d192c` |
| [SECURITY-AND-ACL-DESIGN.md](../product-plan/SECURITY-AND-ACL-DESIGN.md) | 280 | `e6b691c9f6bd` |
| [SSE-EVENT-ARCHITECTURE.md](../product-plan/SSE-EVENT-ARCHITECTURE.md) | 254 | `72c3510d797b` |
| [SYSTEM-ARCHITECTURE.md](../product-plan/SYSTEM-ARCHITECTURE.md) | 172 | `6eb50ca6c9c3` |
| [T01-ACCEPTANCE-PLAN.md](../product-plan/T01-ACCEPTANCE-PLAN.md) | 136 | `47f0bfd4cdc2` |
| [T01-STATUS.md](../product-plan/T01-STATUS.md) | 55 | `8421a6dafc4c` |
| [TECHNICAL-BASELINE-OPTIONS.md](../product-plan/TECHNICAL-BASELINE-OPTIONS.md) | 279 | `dbebb32a4944` |
| [TENANT-AND-ORGANIZATION-DESIGN.md](../product-plan/TENANT-AND-ORGANIZATION-DESIGN.md) | 189 | `fd488af97282` |

| 对照项目 | 实际观察 | 不代表 |
|---|---|---|
| 需求 / T01 backlog / 追溯 / AC | 四表 ID 各 102，唯一且相同，AC 对应正确，关键依赖 153 条无环；分期与本轮指令一致 | 102 项 AC 已运行 |
| 产品与技术门禁 | Q04～Q26 共 23 项仍未决定；V01～V08 共 8 项，含真实阻断与未测；ADR-001/002 沿用 | 首轮选项 A 自动获准 |
| 工程任务和依赖 | 142 个唯一 Task；两个文档中 265 条任务边一致且无环，阶段不倒序 | 已安排部署或存在实现提交 |
| 本轮变更类型 | 规则、任务和验收规范；无新增业务 SQL、表、字段、Java/Vue 或环境动作 | 数据库升级、AI1/PMS 装配、页面 QA |

独立业务 QA：本轮未执行。T00 历史构建/测试另见 [原始测试记录](../source-audit/SOURCE-AUDIT-TEST-REPORT.md)；历史 TS 失败本轮未复现。未进行浏览器截图、API 调用、引擎部署、撤权时效测量、企业系统联调或成本验证。静态检查不等于独立产品 QA；不标任何开发 Task 为 COMPLETED。

**交付包静态复核：** 对 `docs/development/` 的 12 份文档逐份检查表格列数、围栏、行尾、相对文件链接及 Task 引用；288 处相对链接可定位。核对 29 处前端路径引用与文档所列 pnpm 脚本。后端全仓文件系统（不含 `.git`、含未跟踪和忽略路径）的 `.sql` 集合等于 Git 跟踪的 59 个历史路径，与 T00 输入提交无 SQL 差异；没有创建唯一业务 SQL 的占位文件。这里不评价 Markdown 图形渲染、浏览器交互或真实数据库行为。

## 管理基线时的分阶段签核快照（保留当时结果）

| 阶段 | 必要证据 | 本轮签核结果 |
|---|---|---|
| T02 | 获批候选、版本/许可核验、隔离环境、单文件变更和恢复规范、装配与 TS 修复计划；实际修复/装配另按授权提供原生检查及交互回执 | 未进入；不签核 |
| T03 | 真实角色完成跨企业/多部门切换、任职和资源授权；界面/API 对同一成员范围一致 | 未进入；不签核 |
| T04 | 由两家企业用各自正常账号走完版本审核、发布、显式共享、撤销、恢复，核文件和历史来源 | 未进入；不签核 |
| T05 | 记录固定版本/镜像、请求实际范围、候选→复核→模型输入、撤权时点、引用、失败重试与对账证据；V03/V04 对实际放行范围通过 | 未进入；不签核 |
| T06 | 助手和知识路由、多轮、取消、恢复、SSE 重放和计量逐项实证；实时业务提示合同未接入 | 未进入；不签核 |
| T07 | 逐系统真数据对账、审计、来源时间；有副作用任务另外核审批、幂等与未知回执。无约系统标阻断 | 未进入；不签核 |
| T08 | 逐页真实操作及截图、路由/API/权限、TS/lint/build、恢复/异常各态；成本可按原币、费率和回执复算 | 未进入；不签核 |
| T09 | 安全、数据恢复与授权、性能/质量有签核证据；Wiki/图谱分别标明能力及限制；核实际交付范围 | 未进入；不签核 |

## 阶段正式报告填写约定

**2026-12-02，T02 第三轮：阶段未通过。** [`DEV-TECH-004-03` 独立裁决](evidence/t02/DEV-TECH-004-03/qa.md)：已提交前端的命令行门禁 PASS，但必要的 6 条真实页面流程均 NOT_TESTED，叶项 BLOCKED、QA-001 OPEN。AI1/PMS 正式 DDL 与许可、精确依赖的维护与回退、隔离实例和恢复证据仍缺。当前不签 T02、不启动 T03。

**2026-12-02，T02 第二轮仍不签核。** 前端 `DEV-TECH-004-02` 独立 QA 通过的是缺失符号修复、原生类型、lint 和构建；7 个受影响文件的页面交互没有回执。`DEV-TECH-001-02` 公开资料核查通过、叶任务与生产准入阻断；不切换、不声称能恢复。见[本轮状态](DEVELOPMENT-STATUS.md)。

**T02 首批技术 QA（2026-12-02），阶段不签核。** `DEV-TECH-001-01`、`DEV-TECH-004-01`、`DEV-TECH-005-01` 分别仅在固定坐标、类型失败复现、固定发行物范围内取得独立 PASS；`DEV-TECH-006-01` 独立 BLOCKED。见[分项回执及下一任务](DEVELOPMENT-STATUS.md)。没有接数据库、打开业务页或启动引擎；在线获取的公开制品元数据不是已部署实例的检索验收。`AC-TECH-004` 不因复现成功而通过，`AC-TECH-006` 的恢复未测，T03 未进入。

**2026-12-02，T02 启动：已进入取证，未通过阶段验收。** 读取固定输入的 T01 20 份规划、T00 原始 12 份审查和 1 份收尾、管理基线 12 份；没有重做 T00。四项独立工作见[开发状态](DEVELOPMENT-STATUS.md)。本次没有数据库或业务 API 设计交付；后续物理数据库和接口设计须由独立评审者检查。未执行的浏览器、企业隔离、检索、恢复等验收不记为 PASS。

记录批准人、范围和 Task 白名单，冻结前后端/数据库/服务版本，列必要任务和各自 QA 证据、验收者、缺陷回归、页面截图、已执行 SQL 版本、回退/恢复回执，以及未覆盖项。按事实给出通过/不通过及下一阶段准入建议。未运行或关键证据缺失不签通过；必要项未通过不准随意跨阶段。

每轮班报采用固定字段：当前阶段、当前 Task ID、已完成、进行中、BLOCKED、QA 结果、前端页面、SQL 文件变更、新增表/字段、Git 分支、本地 Commit、远端 HEAD、工作区状态、下一项任务。Git 回执是同步证据，不取代阶段签核。
