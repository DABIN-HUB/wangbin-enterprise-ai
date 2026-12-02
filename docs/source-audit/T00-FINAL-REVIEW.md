# T00 源码专项审查收尾复核

**产品：** StarCore Enterprise AI / `wangbin-enterprise-ai`。**状态：`OWNER_REVIEW_REQUIRED`**。本次完成审查交付核验，不宣称业务通过、生产可用或产品所有者已批准全部复用结论。所有者已授权进入 T01 需求/架构文档阶段，尚未授权 T02 或任何业务实施。

## 1. 当前基线与保护

双仓入口实查：后端 `F:/ideaWorkSpace/wangbin-enterprise-ai`，`docs/t00-source-audit` HEAD `d77c8db9beb0f4f7400195311c67c5670cdc4d57`，干净；origin/main `d957cce0acec0d61e370a554de6ff415ca7bdf5c`，等于 T00 源码输入；远端无审查分支。前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，main 本地与 origin/main `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，干净。实际 diff 证明后端输入到审查提交只有 12 份新增文档，其他文件差异为空。源码基线不变，JDK25/Boot4.1.2/`2026.11-jdk25-SNAPSHOT`/定制 preview Spring AI，而非 JDK21/Boot3.5。

## 2. 逐文件实质复核

本次读取/解析全部 12 个非空 Markdown，检查实际工作树与 T00 commit blob 的一致性，核对标题、明细、源证据、范围与状态。简列归一化前的 commit blob SHA256 前 12 位及真实行数以便重核。

| 文档 | 行数 | SHA256 前缀 | 核验内容与结论 |
|---|---:|---|---|
| SOURCE-BASELINE-REPORT.md | 69 | 7ec1de1617c1 | 实际源路径、ZIP、Git、官方 tag、Maven/前端、测试库存存在 |
| AI-AGENT-AUDIT.md | 135 | 3abdda6639b7 | AG-01~40、真实 Agent/Session/模型/工具调用链及缺口 |
| KNOWLEDGE-MODULE-AUDIT.md | 311 | fe0078795931 | KB-01~52，AI1/PMS 两域、Adapter 目标边界、SQL/API/UI |
| SSE-STREAMING-AUDIT.md | 335 | bb306da7b46a | SSE-01~50、通用与 AI 流分立、消息与业务事件差异 |
| MCP-TOOLS-INTEGRATION-AUDIT.md | 162 | 9a53fb23eb43 | MCP-01~34、Client/Server/Tools 实现与缺口 |
| TENANT-PERMISSION-AUDIT.md | 277 | 3ff95feff22d | TEN-01~16、PER-01~17、租户与 RBAC/协作权限证据 |
| FRONTEND-REUSE-AUDIT.md | 186 | 4d14ac1855b8 | FE-01~20、页面与接口、菜单与类型检查债务 |
| DATABASE-API-AUDIT.md | 3129 | d8d40373647a | 实体、字段、约束、调用与路由；§8 PMS 完整补录 |
| REUSE-CATALOG.md | 86 | 36ac8fed5eb0 | 四类独立章节、55 决策包、全 229 编号覆盖 |
| PROJECT-REUSE-DECISION.md | 97 | 81047c89eeb1 | 20 个决策回答、逻辑架构和风险；非冻结 |
| SOURCE-AUDIT-TEST-REPORT.md | 58 | 32126128dd37 | TV-01~13 实际命令、退出码和范围 |
| SOURCE-AUDIT-STATUS.md | 90 | 421bced881c1 | 统计、文档索引、状态与 Git 范围；已为 OWNER_REVIEW_REQUIRED（任务书较早 IN_REVIEW 描述已过时） |

## 3. PMS 补审与统计复核

重新从 `yudao-module-pms/src/test/resources/sql/create_tables.sql` 提取 `pms_knowledge_*` CREATE TABLE，实际 16 个；`src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb` 16 DO 的 `@TableName` 集合与 DDL 完全一致；`dal/mysql/kb` 有 16 对应 Mapper，逐个 Mapper 类名在 `service/kb` 下 16 个 ServiceImpl 的源码中有使用，且表名/DO 在 DB 报告中存在。`controller/admin/kb` 原声明 62 个映射方法，与报告 §8 的 14 Controller / 62 方法相符。它们是测试 DDL + 静态源码调用证据，非生产 schema 或有效 ACL 的运行证据。未启用模块。

原库存+补录：Git 跟踪 SQL 59，9 方言、101 实体映射（37 AI1、48 system/infra/demo、16 PMS kb），98 Controller、678 API 方法（本轮报告实际提取 678 路由表行）、691 路径（含别名）、387 VO/DTO/BO。未发现 T00 约定审查范围中需要改动的计数遗漏；外部库和其他非目标模块不在全量 API 审计范围。

| 专项 | 总数 | 完整实现 | 部分实现 | 未实现 | 未验证 |
|---|---:|---:|---:|---:|---:|
| AG | 40 | 18 | 17 | 5 | 0 |
| KB | 52 | 32 | 16 | 3 | 1 |
| SSE | 50 | 26 | 22 | 1 | 1 |
| MCP | 34 | 15 | 16 | 2 | 1 |
| TEN | 16 | 10 | 4 | 2 | 0 |
| PER | 17 | 6 | 8 | 2 | 1 |
| FE | 20 | 9 | 10 | 1 | 0 |
| 合计 | 229 | 116 | 93 | 16 | 4 |

重新从明细行解析，编号无重复；REUSE-CATALOG 的 A=12、B=18、C=14、D=11 共 55 决策包（并非 229 个独立功能），引用集合恰等于 229 个明细 ID；20 个架构问题均有回答。静态一致性复核通过，具体源证据以专项报告为准；A/D 是候选和禁止复制约束，不是生产验收。

## 4. 历史测试观测与未测边界

本次没有重跑测试或部署。重读 T00 scratch，确有 7 个 Surefire XML，汇总 55 tests / 0 failures / 0 errors / 0 skipped，与 TV-03/05/06 一致；实际前端 dist-prod/index.html 及后端/AI/PMS 编译日志、前端两次 TS 日志仍在。TV-03/04 默认 reactor 成功、TV-05 AI 独立编译、TV-13 PMS 独立生产编译、TV-07/09 前端安装与生产构建成功。TV-08/10 两次 ts:check 均失败；16,892 条诊断，不能替代类型检查。未验证：模块装配启动、正式生产 DDL 与使用权、数据库/模型/真实 API、RAGFlow/外部 MCP、端到端租户 ACL、流式多实例/恢复、真实成本。仍保留 BLOCKED/NOT_TESTED，不补造结果。

## 5. 产品决定与未决事项

继承 T00 的实际审查基线及复用证据。所有者在 T01 追加指令中明确 ADR-001 跨企业知识显式授权及默认隔离、ADR-002 RAGFlow 统一服务部署且以 StarCore Adapter 执行授权范围与结果复核，这两个方向已确认，不再问。对应正式需求 ID/ADR/追溯/开放问题状态由 `../product-plan/` 文档落实。T00 四类清单、PMS 作为唯一业务域、生产技术基线的最终采用、角色与成员细节、发布/运行恢复/成本等仍按 T01 所有者审核门槛处理。两项已确认 ADR 不意味着 Dataset/Document 过滤与实际隔离已验证；若技术无法满足须阻断上线，不改产品方向。

## 6. 收尾结论与授权界线

12 份原报告通过本轮完整性和一致性复核；PMS 补审有效，统计可复算，已核对实际 Git 和历史测试。当前 T00 状态保持 `OWNER_REVIEW_REQUIRED`。本文件只作为额外收尾文档提交于原审查分支，不单独 push。T01 使用专用文档分支，并将所需审查证据与规划文档纳入经授权的普通文档交付；不修改源码、SQL、POM、前端、不部署、不进入 T02 或业务功能开发。最终交付 SHA 由 Git 实际回执记录。
