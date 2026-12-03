# Git 与交付记录

## 2026-12-03｜两仓唯一长期分支

`develop/starcore-enterprise-ai` 此前在两仓本地和 `origin` 均不存在。检查两个主目录和两个历史工作树均干净，并验证主目录旧 HEAD 是各自技术提交的祖先后，在主目录各建一次长期分支。普通 push 首次建远端 ref；以下为对该精确 ref 的首次回读，不是产品发布：

| 仓库 | 本地起点＝当时远端 HEAD | 回读时间（UTC+08:00） |
|---|---|---|
| 后端 | `ca5adfb13342ab68f73320c14a7eca1302d3f5ed` | 2026-12-03 08:45:47 |
| 前端 | `ff3979a93cb959ac1e33298b91a5da298c3c6b7b` | 2026-12-03 08:45:58 |

不创建空提交，不改历史 ref，不新增工作树。后续只向本仓上述长期分支同步；历次旧分支回执保留其观察日期。

## MGMT-BASELINE-01：文档交付，不是部署或发布

| 项目 | 证据/范围 |
|---|---|
| 后端 | `DABIN-HUB/wangbin-enterprise-ai`，分支 `docs/t01-product-plan`；输入本地/远端分支开始时均为 `20d4e23af17f421b86d95c9639a45903802be632` |
| 前端 | `DABIN-HUB/wangbin-enterprise-ai-web`，输入本地 `main` 为 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`；只读，不作本轮推送 |
| 允许变更 | 本轮仅 `docs/development/` 的 12 份 Markdown；无 SQL/Java/Vue/POM、测试、依赖或配置变更，不修改 main |
| 本轮输入状态 | 后端和前端工作区/索引开始时均干净；未依赖会话开始时的旧快照 |
| 输出回执 | 内容提交不能嵌入自身 SHA。提交后用下述路径日志取得内容提交，再以针对同一分支的远端查询取证；实际结果记录在本轮交付报告。未回读前不得标推送已核验。 |

```text
git log --diff-filter=A -1 --format=%H -- docs/development/MASTER-TASK-BACKLOG.md
git rev-parse HEAD
git ls-remote --heads origin refs/heads/docs/t01-product-plan
```

第一条定位本轮新增总账的提交，即使后来更新分支也仍可定位。第二、三条对比的是查询时的分支 tip，不能用未来 tip 倒推过去回执，也不能用本地 tracking ref 假装已读远端。

## 每轮 Git 门禁

**2026-12-02，T02 启动交付范围。** 上一轮后端 `docs/t01-product-plan` 实际推送并回读 `119a5006c9eb5eaaf9060562c7b09c0779e587e0`。从该提交另建隔离工作区 `dev/t02-technical-admission`。本次仅提交 V1.0 指令、原编号状态与调度记录；不把此管理提交填为四项技术任务的实现 SHA。前端 `main` 输入与远端回读均为 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，未改动前端源码，不作空提交或推送。启动提交可由 `git log --diff-filter=A -1 --format=%H -- docs/development/ROLLING-EXECUTION-V1.md` 定位。普通 push 后用 `git ls-remote --heads origin refs/heads/dev/t02-technical-admission` 核对同一分支；真实回执另记，不预填成功。

1. 查看双仓真实根、branch、HEAD、索引和未跟踪文件；核准 origin 的 fetch/push 目标，不输出认证信息。遇到未知修改先保护，禁止 reset/clean 清场。
2. 用 Task/需求、受权文件白名单和通过验证的精确内容定义提交；查新增业务 SQL 与测试目录、敏感材料、物理/暂存内容。只暂存允许文件，核对 staged 文件集和 `git diff --cached --check`。
3. 独立 QA 结论与 Git 交付分离。允许明确标识的失败备份，不能称合格候选。commit 后核 parent、实际文件范围、blob；普通 push 到精确目标。禁止 force push、rebase、merge，不自行打 tag 或发布。
4. 对相同远端执行 `git ls-remote --heads origin <精确引用>`，比较完整 SHA；超时先回读，非快进或不匹配停止，不通过强推解决。记下观察时间、仓库、分支、本地 SHA、远端 SHA、工作区及 QA 范围。

## 后续轮次回执字段

**启动提交回执（非功能交付）：** 2026-12-02 17:03:31 UTC+08:00，`git ls-remote --exit-code --heads origin refs/heads/dev/t02-technical-admission` 与本地 HEAD 均为 `eef3456193a9700001f93df520e94bd6102b6d82`，技术工作区干净。首次 push 遇 `Empty reply from server`；回读确认新 ref 不存在后，以单次 HTTP/1.1 设置普通 push 成功，新建上述分支，未强推、合并或发布。

阶段/Task；前后端仓库及分支；输入与实现 SHA；差异白名单；QA 证据与缺陷；普通 push 退出结果；完整远端 SHA 和观察时间；双仓工作区；上线状态（独立审批）。工程管理文档 SHA 与业务 Task 的实现 SHA 分栏记录。

### T02 第三轮独立复核｜提交版门禁与页面回归条件

第三轮 `DEV-TECH-004-03`：前端 `dev/t02-frontend-types` 未改文件、未新建提交，输入及回读远端均为 `ff3979a93cb959ac1e33298b91a5da298c3c6b7b`。后端 `dev/t02-technical-admission` 只交付本任务 6 份报告、摘要及指纹清单，普通 push 后于 2026-12-02 19:22:20 UTC+08:00 精确回读 `9a98edf4fa5d4bd722dc85d8d9fcee3d3602293a`。完整日志及含本机路径的原始回执留在仓外；没有代码合并、业务写入、部署或发布。

### T02 第二批独立复核｜前端修复与后端取证

第二批双仓回执见下列快照（各时间 UTC+08:00，均为普通 push 后精确回读，不是发布）：

| 2026-12-02 时间 | 仓库 / 分支 | 交付内容 | 本地提交＝当时远端 HEAD |
|---|---|---|---|
| 18:28:32 | 前端 `dev/t02-frontend-types` | DEV-TECH-004-02 的 11 个已验文件 | `ff3979a93cb959ac1e33298b91a5da298c3c6b7b` |
| 18:30:29 | 后端 `dev/t02-technical-admission` | DEV-TECH-004-02 证据与字节对照，非后端业务修改 | `8d2335197516ddb5307a8d429aa9f4513f1568cf` |
| 18:31:17 | 后端 `dev/t02-technical-admission` | DEV-TECH-001-02 阻断证据，非准入 | `783b1f655524df4328e7478499ed4c372f3fa945` |

前端上述提交以原 `main` 基线为父，未合并到 `main`；QA 实跑输入与 Git 物料见 [git-binding.json](evidence/t02/DEV-TECH-004-02/git-binding.json)。本轮无发布、真实接入或运行恢复。

### T02 首批独立复核｜后端逐项交付（历史快照）

下表均为 `dev/t02-technical-admission` 普通 push 成功后，对同一精确远端 ref 的实际回读；时间为 2026-12-02，UTC+08:00。每行 SHA 为该次本地提交及当时远端 HEAD，不表示最终分支永远指向该行。

| Task | QA 裁决 | 提交＝远端 HEAD | 回读时间 |
|---|---|---|---|
| DEV-TECH-001-01 | PASS（固定候选坐标） | `c0680552027d61940ae0faa65ee0c7bf934c9288` | 17:36:14 |
| DEV-TECH-004-01 | PASS（失败复现）；原生检查 FAIL | `31f05d2fb491cb6fe397b8bee1bc15d5a764c842` | 17:36:32 |
| DEV-TECH-005-01 | PASS（发行物）；无实例验收 | `e6662a3795f3aa39042d38383777bffa14fcd8aa` | 17:36:44 |
| DEV-TECH-006-01 | BLOCKED（资源未授权），仅交付证明缺口的材料 | `60c1b8c4254a3b606241af4c70239dd512d656ad` | 17:36:55 |

四项取证无前端改动；复现使用前端 `main` 的 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，本地与同名远端核对一致。随后从同一 SHA 新建前端隔离工作分支用于 `DEV-TECH-004-02`，不冒称已有前端修复提交。未合并、打标签或部署。Git 内报告为文本版本；复核原始字节应依各报告记录的原始 SHA-256 及保留的本地证据，不以 Git 行尾转换后的文本重新推定原始哈希。
