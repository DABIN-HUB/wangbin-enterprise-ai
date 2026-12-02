# StarCore Enterprise AI — T00 源码专项审查状态与验收索引

## 1. 本轮范围、来源和授权

- T00-SOURCE-AUDIT，产品 `wangbin-enterprise-ai`，只读原源码、配置、SQL、接口、测试，允许隔离构建与安全既有测试，只新增审查文档。
- Q1/Q2/Q3 已在会话确认：JDK25 后端指定实际产品仓、独立前端产品仓、后端审查分支只提交文档暂不 push、前端只读。
- 后端 `F:/ideaWorkSpace/wangbin-enterprise-ai`，审查输入 `d957cce0acec0d61e370a554de6ff415ca7bdf5c`；前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，输入 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`。
- 后端源版本 `2026.11-jdk25-SNAPSHOT`，下载包关联上游 `v2026.11(jdk25)` / `3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8`；官方版本线 `master-jdk25`；JDK25、Boot4.1.2、定制 Spring AI `2.1.0-jdk25-preview-20261119`，前端 `2026.11-snapshot`。精确证据见 `SOURCE-BASELINE-REPORT.md`。
- 后端审查分支 `docs/t00-source-audit`；本次不允许将文档 push 或合并。前端 main 不修改、不提交、不推送。

## 2. 实际审查统计

从 6 大专项及前端报告的 `| ID | 实现状态 | ...` 明细行解析，逐 ID 统计；完整实现仅指**所述窄能力静态调用链闭合**，不是整项企业目标或运行验收。部分实现含实质缺口或运行依赖无法闭合；未实现仅限已查相关源码；未验证不可据静态证据判定。跨专项可以从不同角度观察同一能力，本表不是功能去重总数。

| 专项 | 总检查项 | 完整实现 | 部分实现 | 未实现 | 未验证 |
|---|---:|---:|---:|---:|---:|
| AI Agent（AG-01~40） | 40 | 18 | 17 | 5 | 0 |
| 知识库（KB-01~52） | 52 | 32 | 16 | 3 | 1 |
| SSE（SSE-01~50） | 50 | 26 | 22 | 1 | 1 |
| MCP（MCP-01~34） | 34 | 15 | 16 | 2 | 1 |
| 多租户（TEN-01~16） | 16 | 10 | 4 | 2 | 0 |
| 权限（PER-01~17） | 17 | 6 | 8 | 2 | 1 |
| 六大专项合计 | 209 | 107 | 83 | 15 | 4 |
| 前端（FE-01~20） | 20 | 9 | 10 | 1 | 0 |
| 含前端合计 | 229 | 116 | 93 | 16 | 4 |

数据库/API 库存不是同一统计口径：覆盖全仓 59 个 SQL 文件（9 方言）；原范围 AI1/system/infra/demo + PMS 知识库补充合计 101 张实体映射（AI1 37、system/infra/demo 48、PMS kb 16），98 个 Controller/678 个 API 映射方法/691 个展开路径、387 个本地 VO/DTO/BO。复核 PMS 源文件计数 16 个 DO、14 个 Controller 和 62 个映射方法，与补充清单一致。未执行生产初始化或真实 API；不把表或路由数当业务测试数。

## 3. 四类复用主决策

`REUSE-CATALOG.md` 以按职责归并的决策包计算，不把 229 个检查项机械累加，也不把 A 的复用候选与 D 的禁止重复条款计成两套已存在功能。每个主 ID 唯一，检查编号引用覆盖 229/229 个明细 ID，所有被引用的编号存在；以各专项细节为证据。

| 分类 | 决策包数 | 主要含义 |
|---|---:|---|
| DIRECT_REUSE | 12 | 组织与权限基础、Agent/模型/会话/记忆/用量、PMS 基础、SSE、MCP Client |
| EXTEND | 18 | 企业成员及权限、知识/文档与引擎适配、运行事件、Prompt/引用、工具治理、部署和类型门禁 |
| SELF_DEVELOP | 14 | 企业多成员/多部门、跨企业 ACL、文档生命周期、RAGFlow Adapter、知识/业务路由、业务 Run/Step 与耐久事件、引用证据、ERP Adapter、工具确认/审计、费用、知识治理 |
| DO_NOT_DUPLICATE | 11 | 登录/用户/RBAC/Redis/文件、基础 SSE、模型/Agent/Tools/MCP 协议、RAG 引擎与渲染 |
| 合计 | 55 | 分类建议待所有者确认，不等同可上线能力数 |

## 4. 实际构建/测试验证状态

完整命令、退出码、证据和未测边界见 `SOURCE-AUDIT-TEST-REPORT.md`。实际在双仓 Git archive 的隔离快照完成；不修改源树。

| 验证 | 结果 |
|---|---|
| 默认 Maven reactor | 22/22 SUCCESS；`test`（选定用例）、`install -Dmaven.test.skip=true` exit 0 |
| AI1 单独编译 | 590 生产 Java 文件及 142 测试 Java 文件编译；exit 0；源码存在而不是默认装配 |
| PMS 单独生产编译 | 281 生产 Java 文件，exit 0；未执行 PMS 业务测试 |
| 7 类已有局部测试 | Surefire XML 55 tests / 0 failures / 0 errors / 0 skipped；仅已选方法，不是全量测试 |
| 前端依赖安装及 `build:prod` | Node24.22.0、pnpm10.28.0，锁文件安装和构建 exit 0，实际 dist-prod/index.html |
| 前端 `ts:check` | 两次 FAIL；16,892 条 TS 错误诊断（不是独立缺陷数）；通过生产构建不能覆盖该失败 |
| 真实数据库、应用启动、API、浏览器、外部模型、RAGFlow、MCP 实网 | NOT_TESTED/BLOCKED；未连接外部系统/初始化 SQL |
| 企业权限/跨企业/缓存/知识检索/流恢复及运行安全 | 防御性静态分析；端到端 NOT_TESTED，不构造攻击或利用验证 |

## 5. 核心结论与剩余阻塞

推荐**有条件**继续当前 JDK25/Spring Boot/Spring AI 版本作为后续需求及架构设计候选，非冻结。应优先复用 AI1 Agent/Session/Model/MCP 和 Redis worker/结果流；通用 SSE 与 AI 流已是两条独立通道。业务 Run/Step 与耐久事件新增在上层。PMS 是已有的第二套业务协作知识库，应优先评估为唯一业务权威域，RAGFlow 唯一解析/索引/检索引擎；现有 AI1 原知识库不应继续作为同一文档的第二权威。集团多企业多部门及显式文档 ACL、路由与 Java Adapter 补的是新业务，不重复基础设施。

阻塞与待审核：

- P0 生产 AI1/PMS DDL 和使用权、默认模块启用、菜单路径与类型检查、RAGFlow 版本/部署/ACL 与实际接口；需取得匹配版生产脚本和环境，不用 fixture 替代。官方 AI 安装指南所列旧版 SQL 不能作为当前 `ai1_` 表的生产证据。
- P0 企业成员与集团/部门规则、知识库/文档权限权威和撤权传播（含任务/缓存/引用/文件）；真实企业接入前必须验证。PMS 候选应详细审核复用范围，不假定其权限已与 AI1 联通。
- P1 模型供应商、真实 tool calling、MCP Server 认证、RAGFlow 处理准确性、多实例/恢复、业务执行状态语义与副作用、计量与费用；定制 preview 依赖的维护及安全化运行。
- `UNKNOWN/NOT_TESTED` 项保留；没有正式设计、DB 建表、实现、修复、候选包或部署行为。详细决策门槛见 `PROJECT-REUSE-DECISION.md`。

## 6. 任务书交付文档索引

所有文件位于后端 `F:/ideaWorkSpace/wangbin-enterprise-ai/docs/source-audit/`（中文，技术名保留）。

| 编号 | 文件 | 内容与状态 |
|---:|---|---|
| 1 | [SOURCE-BASELINE-REPORT.md](SOURCE-BASELINE-REPORT.md) | 源码基线/ZIP/版本/Git/技术栈 |
| 2 | [AI-AGENT-AUDIT.md](AI-AGENT-AUDIT.md) | 40 项静态能力/链 |
| 3 | [KNOWLEDGE-MODULE-AUDIT.md](KNOWLEDGE-MODULE-AUDIT.md) | 52 项/AI1 与 PMS/RAGFlow 分工 |
| 4 | [SSE-STREAMING-AUDIT.md](SSE-STREAMING-AUDIT.md) | 50 项/通用和 AI 会话流 |
| 5 | [MCP-TOOLS-INTEGRATION-AUDIT.md](MCP-TOOLS-INTEGRATION-AUDIT.md) | 34 项/Client、Server 及企业工具 |
| 6 | [TENANT-PERMISSION-AUDIT.md](TENANT-PERMISSION-AUDIT.md) | 16 租户+17权限明细，防御性静态 |
| 7 | [FRONTEND-REUSE-AUDIT.md](FRONTEND-REUSE-AUDIT.md) | 20 项前端复用与真实构建边界 |
| 8 | [DATABASE-API-AUDIT.md](DATABASE-API-AUDIT.md) | 101 张实体、98 个 Controller、678 个方法、691 个路径；包含 PMS 补审 |
| 9 | [REUSE-CATALOG.md](REUSE-CATALOG.md) | 55 个主决策，四类独立章节 |
| 10 | [PROJECT-REUSE-DECISION.md](PROJECT-REUSE-DECISION.md) | 20 项决策回答及推荐逻辑架构 |
| 11 | [SOURCE-AUDIT-TEST-REPORT.md](SOURCE-AUDIT-TEST-REPORT.md) | 实际命令、退出码、55 个用例、前端类型 FAIL |
| 12 | SOURCE-AUDIT-STATUS.md | 本索引/统计/阻塞/Git/阶段门禁 |

## 7. Git 与本轮关闭条件

初始后端 main 固定 `d957cce…`，已创建独立 `docs/t00-source-audit` 分支。收尾复查两个产品 origin/main 分别已与上述后端、前端输入 SHA 一致；外部状态变化非 T00 push。Q3 仍只允许本地文档 commit，不允许 push/merge/rebase。最终提交时按十二份文档显式 allowlist stage，核对实际 staged tree，比较审查 commit 与输入 HEAD 的文件路径，确保仅文档新增，前端 HEAD/状态不变。本文件所在提交 SHA 由 `git log -1` 读取，不在文件中自引用。最终交付以实际提交回执为准。

审查内容状态：`OWNER_REVIEW_REQUIRED`（静态专项、构建/选择性既有测试及 PMS DB/API 补审已完成，已知证据缺口和类型检查失败留存，不是生产验收）。文档本地提交结果以最终 Git 回执为准；实际部署可用性仍 `BLOCKED/NOT_TESTED`。未经所有者审核四类清单，不开始 T01 架构冻结或业务开发。
