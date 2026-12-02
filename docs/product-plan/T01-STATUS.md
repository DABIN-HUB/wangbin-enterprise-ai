# T01-STATUS — 需求与架构规划交付状态

## 1. 本轮已授权与不允许事项

产品：StarCore Enterprise AI / `wangbin-enterprise-ai`。T00 收尾后进入 T01 文档工作，未获准 T02 及以后实施。后端 `F:/ideaWorkSpace/wangbin-enterprise-ai`，前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web`。T00 后端/前端源码输入 SHA 分别为 `d957cce0acec0d61e370a554de6ff415ca7bdf5c`、`ffe3dfc35e63a9396f77233b0751ff84b5f04810`。T01 入口时二者源码未变且工作区干净；后端已存在 T00 文档提交 `d77c8db9beb0f4f7400195311c67c5670cdc4d57`，T00 收尾 commit `3689b3f04367d2271f5117cb419ef61b07da17fc`，后端规划分支 `docs/t01-product-plan` 从该收尾提交创建。前端只读。禁止修改 Java、Vue、SQL、POM、模块启用、生产数据库/接口、部署引擎、实际业务开发、模型尝试或生成正式候选包。

## 2. 已确认/待确认的需求和技术事实

- **已确认 ADR-001 / SEC-004**、**ADR-002 / SEC-005**，同一 ID 已录入正式需求基线、决策、追溯和关闭事项；不会再询问集团是否默认共享或普通企业是否默认独立部署。技术可行性待验证，不等于产品方向未确认。
- T00 收尾实查 12 份原文档/commit blob，PMS 16 表、16 DO/Mapper/使用 Service 核对及 62 个路由，229 审查项、55 复用包和实际历史测试。已生成并本地提交 `../source-audit/T00-FINAL-REVIEW.md`；T00 状态 `OWNER_REVIEW_REQUIRED`。没有重跑测试；T00 55 个选定用例和构建记录仍适用其原输入 SHA，前端两次 16,892 条 TS 诊断仍 FAIL；真实应用/数据/引擎测试 NOT_TESTED。
- 规划基线定义 **102** 个唯一需求（95 REQUIRED，2 CONFIRMED，5 PROPOSED），P0=54/P1=47/P2=1；派生的待办、追溯与 102 个未来 AC-ID 一一对应，关键依赖 153 条；所有业务实现未开始。此数量是规划叶条目，不是 T00 229 审查项或产品上线数量。
- Q04~Q26 共 23 个真正开放产品选择，V01~V08 独立技术门禁，详 `OPEN-QUESTIONS.md`；不将技术未知请用户确认。Q25/Q26 来自技术专题的部署平台和模型数据许可政策，已合并进入唯一问题台账。当前没有自动批准任何新方案。T00 清单整体、PMS 唯一业务域候选、组织基数、身份、多部门策略、审批、首期范围/费用等仍待所有者答复。

## 3. 实际文档完成状态

| 文件 | 责任 / 交付检查 |
|---|---|
| PROJECT-MASTER.md | 总纲及 28 项目标映射 |
| PRODUCT-REQUIREMENTS.md | 唯一 102 需求基线 |
| REQUIREMENTS-BACKLOG.md | 102 工作项/依赖分期 |
| REQUIREMENT-TRACEABILITY.md | 102 需求/来源/设计/验收映射与 ADR |
| DEVELOPMENT-ROADMAP.md | T02~T09 阶段依赖、进退门禁 |
| SYSTEM-ARCHITECTURE.md | 总体、组件、部署、知识流、AI 时序与数据权威 |
| MODULE-BOUNDARY.md | 真实源码复用、职责、前端、计量费用 |
| TENANT-AND-ORGANIZATION-DESIGN.md | 七类角色、关系及权限概念 |
| KNOWLEDGE-ARCHITECTURE.md | 唯一权威及业务/处理状态 |
| RAGFLOW-INTEGRATION-DESIGN.md | 版本和接口证据、统一服务待验证 |
| AI-AGENT-AND-ROUTING-DESIGN.md | 意图/知识/数据源路由和 AI1 复用 |
| AI-RUN-STEP-DESIGN.md | 业务执行状态/证据与复用 worker |
| SSE-EVENT-ARCHITECTURE.md | 实时事件、去重/回放与前端 |
| ENTERPRISE-TOOLS-AND-MCP-DESIGN.md | 业务 Adapter，Tools 和 MCP 按需 |
| SECURITY-AND-ACL-DESIGN.md | 业务权限、显式跨企共享与模型上下文控制 |
| TECHNICAL-BASELINE-OPTIONS.md | 候选运行基线、生产 DDL、前端债务 |
| ARCHITECTURE-DECISION-RECORDS.md | 两项明确 ACCEPTED，其余候选/强制约束分离 |
| OPEN-QUESTIONS.md | 23 个开放产品问题 + 8 技术门禁，两项已关闭方向 |
| T01-ACCEPTANCE-PLAN.md | 文档门禁与未来业务验收合同 |
| T01-STATUS.md | 本状态账本 |

## 4. 风险、门禁和验收结果

P0：定制 AI BOM 的维护/配套和合法生产 AI1/PMS DDL 缺、默认装配未启用、RAGFlow 的实际部署及授权隔离待实证、企业身份及唯一权威域需批准；前端类型失败不可跳过。P1：实际业务 Tool API 合同未提供、模型用量与费用、Run/Step 状态和恢复、多实例、受控 MCP、前端 UI 和运维；详 V01~V08 及验收证据。

版本研究：v1.0.0（`db1cd5929a7885a3074547791f5ecc4d2f891739`）是 RAGFlow 首选验证候选，v0.27.2 为独立环境备选；已建立固定版本 API/部署文献证据，真实镜像、处理、授权、撤权和安全门禁仍 NOT_TESTED/BLOCKED。技术专题复算两次历史 TS 日志均为 16,892，其中 TS2304 为 16,840；自动导入类型声明缺失/生成顺序是首要排查方向而非已验证修复。定制 BOM 仅具元数据和历史局部编译证据，不批准生产。

静态复核：20 份指定非空 Markdown；102 个唯一需求、102 条逐一对齐的 backlog/traceability/未来 AC-ID，153 条有效关键依赖（无循环）；各主责设计含对应 ID，24 个 Mermaid 图代码块、文件链接及表格列数/围栏结构检查通过。图的实际渲染未验证。两份技术专题来源编号与 Sources 一一匹配，主要版本/公开入口有官方来源证据。复核纠正 TECH-005 主责冲突、前端/费用主责 ID 省略和专题重复问题编号。历史 7 份 Surefire XML 复算 55 tests、0 failures/errors/skipped；没有重新执行构建或测试。

当前状态：`OWNER_REVIEW_REQUIRED`（文档审核稿，Git 交付以实际提交及精确远端回执为准）。文档静态检查与生产行为分离。未验证结果不得改成 PASS。T02 实施准入仍需所有者审核及必要真实证据；不自动开始 T02 或业务功能开发。

## 5. Git 交付界线

T00 收尾只本地 commit，未推送原审查分支。T01 按任务书创建独立文档分支，预计只向指定产品仓 `origin` 的 `docs/t01-product-plan` 普通 push（规划及必要 T00 收尾/证据文档历史），不推送 main 或原审查分支，不合并、不 rebase、不 force。最终内容以实际 commit 和精确远端分支 ref 回读为准；本文件不自引用其未来 commit SHA。远端 main 入口复查等于 T00 源码输入。若发布条件不满足，记录真实阻塞并不声称已推送。前端保持 HEAD 与工作区不变。

## 6. 后续停止点

完成文档后只汇报和提出 OPEN-QUESTIONS.md 中待所有者决定的首轮问题（按已确定前置），不重问 ADR-001/002。用户审核并明确批准前保留待审核稿；后续逐项同步答复，不开始 T02 数据库设计、正式接口或业务代码。
