# DEV-TECH-004-01 独立 QA 验收报告

**复现与分类取证：PASS。前端原生类型门禁：FAIL。** 在与 Developer 独立的干净快照中，冻结离线安装退出 `0`，`pnpm run ts:check` 退出 **`2`**。本轮得到 **16,892 条诊断、1,951 个文件、8 种错误码**。逐条诊断及续行均与 Developer 原始日志相同，不是只对上汇总数。

## 验收范围与输入

- 验收定义：管理仓 `eef3456193a9700001f93df520e94bd6102b6d82` 的 `docs/development/MASTER-TASK-BACKLOG.md:219`，文件 Git blob `d2a104c0c3dbd3566d7d69ed80966070db053365`。本报告对“复现并归类类型债”作技术验收判断，不改任务状态，不代表发布批准。

- 前端 `wangbin-enterprise-ai-web`：提交 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，tree `7374b3046e53987a19e1bb2f604ba933402b5c42`；使用 `git -c core.autocrlf=false archive` 导出，不采用现有工作目录。ZIP 注释等于提交号；ZIP SHA-256 `85e260bbf7c58aa1ba6383ff81fbd03990a493fc26c61ff6aa886d46bfc555ea` 与 Developer 一致。

- Windows 原生 Node **v24.22.0**（Corepack 0.36.0）、pnpm **10.28.0**、vue-tsc **3.3.9**、TypeScript **6.0.3**、Vue 3.5.41、Vite 8.2.1。`.node-version` / `.nvmrc` 写的是 `22.22.1`；本轮为复现 Developer 使用相同的 `24.22.0`，满足 `engines.node` 的 `>=24.11.0` 分支，不声称验证了 Node 22。Git 2.53.0.windows.3、Python 3.14.9。

- 锁文件 SHA-256 `0779d595fa2a7c62772b25c1bf9dff02a736a728d853aa6facca6046515f02a8`，与指定提交的 blob 字节一致。`package.json` SHA-256 `e3805f8fd4931aed073a5a125569ded963c4d4685d86aa6c3f3f5268c6100744`；`tsconfig.json` SHA-256 `142c3333a523872bffe0c88f341af0978610554e5424bde6733ffa886ff66ec9`。工作区配置等 7 个文件均校验 Git 字节，前后未变。

- 初始无 `node_modules`、tsbuildinfo、`src/types/auto-imports.d.ts` 和 `src/types/auto-components.d.ts`。仅从既有离线缓存复制 pnpm 发行包及 store 的 `v10/files`、`v10/index` 至 QA 专属目录；没有复用安装树或 Developer 可写缓存。检查前无增量文件、无两份生成声明；检查后仅前者出现于 `node_modules/.cache/vue-tsc/`，两份声明仍不存在。快照中 `node_modules` 以外 3,558 个文件的相对路径及字节前后一致；原前端仓前后均为同一提交、工作区干净。

## 原生命令与结果（2026-12-02，UTC）

| 命令（`<store>` 是 QA 专属离线 store） | 开始–结束 | 耗时 | 子进程退出码 |
|---|---|---:|---:|
| `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <store>` | 09:13:11–09:14:09 | 57.92 s | **0** |
| `pnpm run ts:check` | 09:14:09–09:15:55 | 106.14 s | **2** |


`pnpm` 由指定 Node 调用其 Corepack launcher。`ts:check` 原样展开为：

```text
node --max_old_space_size=8192 ./node_modules/vue-tsc/bin/vue-tsc.js --noEmit --incremental --tsBuildInfoFile node_modules/.cache/vue-tsc/tsconfig.tsbuildinfo
```

标准输出和标准错误直接写到同一文件，不经过过滤器、管道或截行；取实际子进程退出码，不取 QA 封装脚本的退出码。未在类型检查前执行 Vite 或构建。

## 独立分类

每个含文件、行列、`error TS…:` 的诊断首行计一条；续行保留在上一条中。按实际文件路径归属，不等同于缺陷数或根因数。下列坐标取自 QA 原始日志。

| 错误码 | 条数 | 诊断含义 | QA 样例：源文件(行,列)；日志行 |
|---|---:|---|---|
| `TS2304` | 16,840 | 找不到名称 | `src/App.vue(13,21)`；L5 |
| `TS18046` | 24 | 值为 unknown | `src/views/ai1/creation/drama/project/form/AssetStep.vue(272,45)`；L1545 |
| `TS2339` | 14 | 类型上不存在属性 | `src/components/UploadFile/src/UploadFile.vue(216,21)`；L970 |
| `TS2345` | 9 | 实参类型不兼容 | `src/components/UploadFile/src/UploadImgs.vue(173,29)`；L981 |
| `TS2322` | 2 | 赋值类型不兼容 | `src/views/ai1/knowledge/my/retrieval/index.vue(444,48)`；L2421 |
| `TS18048` | 1 | 值可能为 undefined | `src/components/Icon/src/IconSelect.vue(185,82)`；L655 |
| `TS2538` | 1 | 类型不能用作索引 | `src/views/bpm/oa/leave/create.vue(168,14)`；L3059 |
| `TS2554` | 1 | 实参数量不符 | `src/views/ai1/creation/speech/my/components/SpeechDetailDrawer.vue(168,9)`；L2153 |


`TS2304` 占 99.69%，涉及 38 个缺失名称，前三项：`ref` 9,448、`computed` 1,564、`reactive` 1,158。其余 52 条分属 7 个错误码；不能把这 52 条当作补齐声明后的剩余数。声明缺失与主簇同时出现，但未做改变声明的对照实验，不能据此认定单一根因。

### 含诊断的全部目录组

`src/views` 按下一层业务目录分组，其他 `src` 文件按一级目录分组，根文件单列。各组互斥。“其他”是本组非 TS2304 诊断首行数。

| 目录组 | 文件 | TS2304 | 其他 | 诊断合计 |
|---|---:|---:|---:|---:|
| `src/views/mes` | 279 | 2,861 | 4 | 2,865 |
| `src/views/ai1` | 164 | 1,559 | 8 | 1,567 |
| `src/views/hrm` | 183 | 1,396 | 4 | 1,400 |
| `src/views/oa` | 153 | 1,142 | 0 | 1,142 |
| `src/views/mall` | 122 | 1,068 | 0 | 1,068 |
| `src/components` | 127 | 982 | 3 | 985 |
| `src/views/report` | 118 | 911 | 1 | 912 |
| `src/views/crm` | 108 | 875 | 0 | 875 |
| `src/views/fms` | 76 | 749 | 6 | 755 |
| `src/views/erp` | 62 | 724 | 0 | 724 |
| `src/views/pms` | 77 | 703 | 1 | 704 |
| `src/views/iot` | 93 | 668 | 8 | 676 |
| `src/views/system` | 69 | 575 | 0 | 575 |
| `src/views/bpm` | 43 | 471 | 1 | 472 |
| `src/views/infra` | 52 | 461 | 0 | 461 |
| `src/views/wms` | 39 | 354 | 16 | 370 |
| `src/layout` | 23 | 285 | 0 | 285 |
| `src/views/im` | 36 | 250 | 0 | 250 |
| `src/views/member` | 32 | 238 | 0 | 238 |
| `src/views/mp` | 40 | 226 | 0 | 226 |
| `src/views/pay` | 23 | 177 | 0 | 177 |
| `src/views/Login` | 10 | 102 | 0 | 102 |
| `src/views/Profile` | 6 | 27 | 0 | 27 |
| `src/views/Home` | 3 | 18 | 0 | 18 |
| `src/config` | 1 | 3 | 0 | 3 |
| `src/utils` | 3 | 3 | 0 | 3 |
| `src/views/Error` | 3 | 3 | 0 | 3 |
| `src (root)` | 1 | 2 | 0 | 2 |
| `src/directives` | 2 | 2 | 0 | 2 |
| `src/views/IFrame` | 1 | 2 | 0 | 2 |
| `src/views/Redirect` | 1 | 2 | 0 | 2 |
| `src/hooks` | 1 | 1 | 0 | 1 |
| **合计（32 组）** | **1,951** | **16,840** | **52** | **16,892** |

## 完整性、差异与证据指纹

- 两份原始日志各 16,910 行：16,892 个诊断首行 + 13 个续行（属于 9 条多行诊断）+ 5 个 pnpm 包装行/空行。未解释行、未分类首行均为 0；另按全文 `error TS…:` 标记独立计数，逐码相同。

- 对两份日志按顺序逐条比较 `[文件, 行, 列, 码, 首行消息, 全部续行数组]`，保留重复、大小写、缩进和顺序。两份原始日志的哈希不同；逐行对照只有第 2 行的 pnpm 工作路径不同。两份有序诊断流的 SHA-256 同为 `ede48db2f241acb0eb408eef41b246ffdeae74428cf10dba7f750f2aae656cab`（逐记录紧凑 UTF-8 JSON，记录后 LF）。

- QA 从原始字节重算：8 项错误码、32 个模块（含文件数与各码计数）、858 个直接父目录 × 错误码、38 个缺失名称及全部 52 条非 TS2304 的位置，均与 Developer JSON 一致。Developer Markdown 的错误码表、目录表及 JSON 代表性坐标也独立复核。全部诊断文件属于固定归档。完整直接父目录交叉表保存在 QA 本地 `qa-audit.json`。

下表均为原始文件的 SHA-256。路径基于本机 `$S = $env:LOCALAPPDATA + '/hermes/cache/scratch'`：`QA` = `$S/qt401/r1`，`DEV` = `$S/starcore-r01-2c59femy/types`。日志只在本地留存，不随报告分发。

| 本地证据文件 | 字节 | SHA-256 |
|---|---:|---|
| `QA/install.log` | 5,941 | `e2ba27f07341764c8c9ec3cfc9ab5a5176aba0006efcba0e40d04d690ff12019` |
| `QA/ts-check.log` | 1,706,622 | `bdf0146c511f688c9ac2531905e6ff3e242d116bafbaf6a7fe77cffa2879953e` |
| `QA/run.json` | 3,682 | `b36d3b38146ba2d52f5219922dec60b01cd99ff80d4fe86b6d260b0684da572b` |
| `DEV/ts-check.log` | 1,706,647 | `66b5cb8733df160f10604d8fd1566d56e773dad1f3531af6559cd608b0e8d28a` |
| `DEV/DEV-TECH-004-01-summary.json` | 125,361 | `8cf4ef695113fcc589b60a7f6c32f6d721fbfe3dd4a10ce0bcafeabcfa9f02e5` |
| `DEV/DEV-TECH-004-01-report.md` | 9,281 | `b4c98f51eaa2baaec082651f426d48d135ab9c551ba22aa4ec96f7fe2c683294` |
| `QA/qa-audit.json` | 136,225 | `3925612fa7fc1cac1992b479f8d9e98bd2e5ee29d1f96ba2f8d20fa5c0af9e04` |
| `$S/qt401/run-qa.py` | 5,969 | `4f5a76cf438f34448a6a920b5ad85c24290502b05ee2f6bed91494afd9bad0ce` |
| `$S/qt401/reconcile.py` | 8,424 | `888fc5f415434d7b8343c52b0bd77cc465ff13f2a7e8d493d4e206efb7b16873` |

## 本机重放（PowerShell）

从任意目录执行。已有证据可只执行最后一行的校验器并传 `r1`；完整重跑须使用新的、尚不存在的运行目录名。需要上述源仓固定提交、`NVM_HOME` 下的指定 Node 和原有只读离线种子缓存；缺少时停止，不改用联网安装。

```powershell
$S = Join-Path $env:LOCALAPPDATA 'hermes/cache/scratch'
$qa = Join-Path $S 'qt401'
Get-FileHash -Algorithm SHA256 "$qa/r1/ts-check.log", "$qa/reconcile.py", "$qa/run-qa.py"
python "$qa/run-qa.py" r2
if ($LASTEXITCODE -ne 0) { throw 'QA runner failed; inspect run.json and logs' }
python "$qa/reconcile.py" r2
```

## 裁决边界

| 对象 | 裁决 | 依据 |
|---|---|---|
| DEV-TECH-004-01 复现与分类验收 | **PASS** | 在独立固定快照重现失败；保留完整输出，分类及逐条诊断与 Developer 证据一致。 |
| 前端原生 `ts:check` / QA-001 | **FAIL** | 原生退出 2；不能据“成功复现”关闭 QA-001 或宣称类型门禁通过。 |
| DEV-TECH-004-02 / -03、lint、生产构建、页面与发布验收 | **NOT_TESTED** | 本轮未修源码、未生成声明作对照、未编写测试、未启动服务、未作 Git 交付。 |
