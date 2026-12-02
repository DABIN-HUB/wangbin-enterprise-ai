# DEV-TECH-004-01：原生前端类型检查基线

**复现与分类已执行；类型门禁 FAIL，QA-001 仍未解决。** 2026-12-02 在全新固定提交副本中实际运行 `pnpm run ts:check`，退出 **2**；**16,892 条诊断**，涉及 **1,951 个文件**。以下各项均从本轮未过滤日志统计，而非沿用 T00。未修复代码、调整校验项或启动 Vite；未运行 lint、生产构建、页面、服务或数据库验收。

## 输入与执行

- 仓库：`wangbin-enterprise-ai-web`；commit `ffe3dfc35e63a9396f77233b0751ff84b5f04810`；使用 Git archive 并校验 ZIP 注释内的提交号。`pnpm-lock.yaml` SHA-256 `0779d595fa2a7c62772b25c1bf9dff02a736a728d853aa6facca6046515f02a8` 与提交中原始 blob 字节一致。
- Windows 原生 Node **v24.22.0**，通过该 Node 安装下的 Corepack 调用 **pnpm 10.28.0**；锁定安装后的 vue-tsc **3.3.9**、TypeScript **6.0.3**、Vue **3.5.41**、Vite **8.2.1**。
- 全新解包时无 `node_modules`、两份生成声明及 tsbuildinfo。只从既有隔离缓存复制包存储和 Corepack 工具，不复制旧依赖安装树、增量缓存或声明，不下载新包。固定锁文件，沿用 T00 禁用安装生命周期脚本的口径。Git 预检发现主机 `core.autocrlf=true` 会转换锁文件的换行；正式副本以单次 `git -c core.autocrlf=false ...` 重新导出，未改 Git 配置。
- 原仓执行前后均为同一 HEAD、工作区干净；检查后逐个比对归档内 3,558 个文件，字节均未变动。先前未执行类型检查的换行预检副本不计入结果。

| 本轮命令（原生 launcher） | UTC 时间 | 实际退出码 | 耗时 |
|---|---|---:|---:|
| `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <isolated-store>` | 08:45:48–08:46:50 | 0 | 62.23 s |
| `pnpm run ts:check` | 08:46:50–08:49:43 | **2** | 172.42 s |

`package.json:11` 原样展开为 `node --max_old_space_size=8192 ./node_modules/vue-tsc/bin/vue-tsc.js --noEmit --incremental --tsBuildInfoFile node_modules/.cache/vue-tsc/tsconfig.tsbuildinfo`。原生脚本未增删参数。关闭终端着色并非必要条件；本轮以子进程文件句柄原样合并 stdout/stderr，没有 grep、截行或流水线退出码。检查后原生 vue-tsc 生成了自己的 tsbuildinfo，两份声明仍不存在。

## 按错误码（互斥）

| 诊断码 | 条数 | 观测类别 | 本轮样例：源文件(行,列)；原日志行 |
|---|---:|---|---|
| `TS2304` | 16,840 | 未找到符号（例：`computed`） | `src/App.vue(13,21)`；L5 |
| `TS18046` | 24 | 值的类型为 `unknown`（例：`item`） | `src/views/ai1/creation/drama/project/form/AssetStep.vue(272,45)`；L1545 |
| `TS2339` | 14 | 类型没有该属性或方法（例：字符串与字符串数组的联合类型没有统一的 `join`） | `src/components/UploadFile/src/UploadFile.vue(216,21)`；L970 |
| `TS2345` | 9 | 实参类型不兼容（例：可能为 `undefined` 的值传给 `string[]`） | `src/components/UploadFile/src/UploadImgs.vue(173,29)`；L981 |
| `TS2322` | 2 | 赋值类型不兼容（例：`{}` 不能赋给 `number`） | `src/views/ai1/knowledge/my/retrieval/index.vue(444,48)`；L2421 |
| `TS18048` | 1 | 值可能为 `undefined`（例：`selected`） | `src/components/Icon/src/IconSelect.vue(185,82)`；L655 |
| `TS2538` | 1 | 索引类型不合法（例：`symbol`） | `src/views/bpm/oa/leave/create.vue(168,14)`；L3059 |
| `TS2554` | 1 | 参数个数不符（应传 1 个，实传 0 个） | `src/views/ai1/creation/speech/my/components/SpeechDetailDrawer.vue(168,9)`；L2153 |

每个 `error TS数字:` 诊断首行计 1 条，续行不计；不是独立缺陷数。对全量原始字节中的错误码另行计数，与逐行文件定位统计一致，没有未归类首行。以文件实际路径归属，不由目录推断根因。

**主簇 TS2304：** 16,840 条（99.69%），共 38 个不同缺失名称。前七项：`ref` 9,448、`computed` 1,564、`reactive` 1,158、`useMessage` 1,082、`onMounted` 842、`useI18n` 673、`watch` 579。`build/vite/index.ts:51–80` 配置 Vue、Router 和项目 hooks，只有 `!isBuild` 时配置输出两份声明；`.gitignore:31` 忽略 `auto-*.d.ts`；`tsconfig.json:30` 已包含 `src`。原生 `ts:check` 只调用 vue-tsc，没有前置生成步骤。本轮全新安装后、检查前/后均缺 `src/types/auto-imports.d.ts` 和 `src/types/auto-components.d.ts`。这是下一任务应先验证的解释；不是全部 TS2304 同根或生成后消除多少条的证明。

**其余 52 条：** 分属七种诊断码。JSON 保留各条原始日志行号和源码坐标；本轮未生成声明作 A/B，推断链可能改变其他报错，不能把 52 条当作修复声明后的错误总数。

## 按目录 / 模块（全量、互斥）

`src/views/<域>` 单列，其他 `src/<一级目录>` 单列，`src` 根文件另列。完整直接父目录 × 错误码见 JSON `by_exact_parent_directory`，完整模块 × 错误码见 `by_module`；表中“其他”是本模块所有非 TS2304 首行之和。

| 诊断所属目录 | 有诊断文件数 | TS2304 | 其他 | 合计 |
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
| **合计** | **1,951** | **16,840** | **52** | **16,892** |

## 证据与复核

归档 SHA-256：`85e260bbf7c58aa1ba6383ff81fbd03990a493fc26c61ff6aa886d46bfc555ea`。下表为本轮文件身份；不同路径的重新执行会在日志中写入不同工作目录或耗时，不要求重跑日志逐字节相同。

| 文件（相对本轮证据目录） | 用途 | 字节 | SHA-256 |
|---|---|---:|---|
| `install.log` | 原始安装输出，仅本地留存 | 6001 | `270db980112be47c5a01b395a3544e7a67dd1f367352c73906fa3c26f7dd9dcf` |
| `ts-check.log` | 完整未过滤诊断，仅本地留存 | 1706647 | `66b5cb8733df160f10604d8fd1566d56e773dad1f3531af6559cd608b0e8d28a` |
| `DEV-TECH-004-01-summary.json` | 脱敏汇总：8 个错误码、32 个目录组、858 个直接父目录，另含缺失名称、样例与 52 条非 TS2304 位置 | 125361 | `8cf4ef695113fcc589b60a7f6c32f6d721fbfe3dd4a10ce0bcafeabcfa9f02e5` |

复跑（Windows PowerShell 模板；替换尖括号，所有输出、可写 store 与工具缓存均在新的隔离目录，预置只包含 pnpm 10.28.0 的兼容 Corepack 缓存和冻结锁文件对应的离线包存储）：

```powershell
$sha = 'ffe3dfc35e63a9396f77233b0751ff84b5f04810'
$repo = '<frontend-repository>'; $run = '<new-empty-existing-scratch-directory>'
$nodeDir = '<Node-24.22.0-directory>'; $node = "$nodeDir/node.exe"; $cp = "$nodeDir/node_modules/corepack/dist/corepack.js"
$env:Path = "$nodeDir;$env:Path"; $env:COREPACK_HOME = "$run/corepack"; $env:COREPACK_ENABLE_NETWORK = '0'
$env:CI = 'true'
git -c core.autocrlf=false -C $repo archive --format=zip "--output=$run/frontend.zip" $sha
python -m zipfile -e "$run/frontend.zip" "$run/frontend"
Set-Location "$run/frontend"
& $node --version; & $node $cp pnpm --version
& $node $cp pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir "$run/pnpm-store"
if ($LASTEXITCODE -ne 0) { throw 'install failed' }
& $node $cp pnpm run ts:check
$checkExit = $LASTEXITCODE; "ts:check exit=$checkExit"
```

本轮完整复跑封装为本地 `run-baseline.py`（依赖本机隔离缓存，拒绝复用已有快照）。复核本轮原始字节及目录联表，可在本轮证据目录运行：

```powershell
Get-FileHash -Algorithm SHA256 ./ts-check.log, ./install.log, ./DEV-TECH-004-01-summary.json
python ./classify.py
```

`classify.py` 先验证原始日志散列，再重算 JSON 并核对诊断条数、源码定位、模块/目录加总、输入归档及配置未变。未使用历史日志替代本轮；与 T00 TV-08/10 的历史错误码分布一致。原始日志、压缩源树、依赖、工具和工作目录只留在本地，不作为可发布材料。`DEV-TECH-004-02` / `-03` 未执行；独立 QA 未执行；类型门禁 **FAIL** 不被历史构建结果抵销。


**归档定位：** 上述文件名及脚本名相对原始 `types/` 取证目录。仓内 `summary.json` 为同一汇总的 LF 文本副本，不承诺与原始 Windows JSON 有相同字节摘要。未过滤的诊断仅本地留存。
