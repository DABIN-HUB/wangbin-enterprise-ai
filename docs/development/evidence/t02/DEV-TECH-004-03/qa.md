# DEV-TECH-004-03｜独立 QA 签认（限定范围）

**2026-12-02 · CLI PASS；页级 NOT_TESTED；叶任务独立验收 BLOCKED；QA-001 OPEN。** 原因不是本次观察到页面失败，而是必须的真实页面回归没有合法执行条件。总账原行仍为 `IN_PROGRESS`，没有回写。此结论不验收整个 AC-TECH-004、T02、CI、部署或发布。

| 对象 | 本次独立裁决 | 判断依据 |
|---|---|---|
| 精确提交 CLI | **PASS** | 七次实际子进程均退出 0；冷、重复全量类型检查各 0 诊断。 |
| 页级 | **6/6 流程 NOT_TESTED** | 7 个源码消费者、8 处运行时弹框、1 处纯类型；静态复核了入口、权限、服务调用和回读，0 次真实交互、0 个业务请求、0 张实际截图。 |
| DEV-TECH-004-03 | **BLOCKED**，而非 QA_FAILED / QA_PASSED / COMPLETED | 总账 :215 要求受影响真实页面，:221 要求检查其他诊断及回归。CLI 条件已满足，真实页面条件未满足；`DEV-TECH-006-01` 独立阻塞至今无本轮准用回执。 |
| QA-001 | **OPEN** | 修复 SHA 和独立命令行复验已具备，缺陷卡还要求受影响页面实测签认；没有本次失败复现，不新建或重开一条缺陷。 |

判据固定于 `f18024ed38ccd101266f096497eca168675bef08`：`docs/product-plan/PRODUCT-REQUIREMENTS.md:126`、`T01-ACCEPTANCE-PLAN.md:117`、`OPEN-QUESTIONS.md:50`，`docs/development/MASTER-TASK-BACKLOG.md:213–221`、`QA-DEFECT-REGISTER.md` 的 QA-001 卡及第二轮追加、`FRONTEND-DEVELOPMENT-STANDARDS.md:40–65`、`BLOCKED-ITEMS.md:59`、`evidence/t02/DEV-TECH-006-01/qa.md`。以原件行文区分叶项 QA 裁决和账面状态。未用 Developer 自测作独立命令回执。

## 1. 提交身份与原生门禁

- 前端 `ff3979a93cb959ac1e33298b91a5da298c3c6b7b`，父 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，tree `abc7d93e0b09a3dc75d1a299c84850dd934b01cd`。QA 单独 `git -c core.autocrlf=false archive --format=zip`；ZIP 注释等于提交，SHA-256 `0bf23e957347fa4f0227d981c4d943bb5bb49df1d086197a1ff4d7cc0f2f1cc6`。未用工作树或旧候选覆盖。导出后、安装后冷跑前和全部命令后对 3,560 个路径重算 Git blob，均无缺失/错配。结束时除依赖和构建目录仅额外生成 `src/types/auto-imports.d.ts`。
- 锁文件 `pnpm-lock.yaml` 原始 SHA-256 `0779d595fa2a7c62772b25c1bf9dff02a736a728d853aa6facca6046515f02a8`。Windows，Node v24.22.0 / pnpm 10.28.0，vue-tsc 3.3.9、TypeScript 6.0.3、Vue 3.5.41、Vite 8.2.1。只有 pnpm 发行包与 store 的 files/index 从离线种子复制到新 QA 目录；用隔离 home/cache/store、禁 Corepack 网络及 pnpm offline；未复用旧安装、声明、增量或 dist，未执行 dev server 或预构建。
- 执行窗口 `2026-12-02T18:57:45+08:00` 至 `2026-12-02T19:04:22+08:00`（含准备和收尾）。下列均为实际子进程，stdout/stderr 原始合并日志相对 `logs/<步骤>.log`。完整命令和工具版本见 `qa-summary.json`。

| 步骤 | 命令 | 退出码 | 秒 | 原始日志 SHA-256 |
|---|---|---:|---:|---|
| install | `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <QA 私有离线 store>` | 0 | 48.83 | `35cd3e7d088e9c1b354ed7e253408ea41da53205490a2d3057f9c14b634adad3` |
| cold | `pnpm run ts:check` | 0 | 91.15 | `28515a826286292218aa6fd8829f1789a55b683b3027ba1c7a767e78fee561b6` |
| repeat | `pnpm run ts:check` | 0 | 38.05 | `28515a826286292218aa6fd8829f1789a55b683b3027ba1c7a767e78fee561b6` |
| eslint | `pnpm run lint:eslint:check` | 0 | 46.83 | `d49289296f3f4fc71b75534322bc9e21632e8a4445d347aeb6fad2c4a7cf1790` |
| style | `pnpm run lint:style:check` | 0 | 8.35 | `dc2cc01d1a6f857135f32858a7f38449f2466a57c13b69ad6dc55b8b2427fdc2` |
| format | `pnpm run lint:format:check` | 0 | 62.59 | `4c37945f4877403b4324a8f7432e704ccb0c9a8118bd2cdd7f2e167e5783c864` |
| build-prod | `pnpm run build:prod` | 0 | 61.32 | `7f61ad46e8194d43a37749a873de3f3238aa0dd7448ff04c2e9477290cd900a6` |

冷跑前 `auto-imports.d.ts`、`auto-components.d.ts`、指定 tsbuildinfo 均不存在。`ts:check` 自身先调用生成器，经 `&&` 执行原全量 `vue-tsc --noEmit --incremental`。冷/热各 4 行启动输出，无诊断、无未归类输出、0 个报错文件；第二次保留增量。生成的自动导入声明冷/热/构建后均为 `64a9b77601e09c6389c9b183b7f808cf74c84ec18c342f7e987ab722fc359e93`，各观察点均无自动组件声明。提交 diff 未改 `tsconfig.json`、锁文件或 lint/format 检查范围；原配置 `strict: true`，原有细项例外不据此宣称已加严。三项 lint 是原脚本独立检查，无 `--fix` 或 `--write`；不能将原 Prettier glob 解释为包含 `build/**/*.mjs`。

`dist-prod/index.html` 本次 SHA-256 `b4964806191a524009c1ef3f2afa745c47666070c53e19b17656bea3ea6e43c4`，与 Developer 本轮同一入口文件相同；未比较全 dist 的可重复性，亦不要求与旧候选逐字节一致。`logs/build-prod.log:5,13,3018` 保留未来 Vite native 配置加载器兼容提示、NODE_ENV 配置提示、部分 chunk 压缩后超过 2000 kB 的警告；未静音，不影响本次退出 0 的构建裁决。

## 2. 剩余类型债（历史对照，不是本轮运行 A/B）

核对前叶证据提交 `8d2335197516ddb5307a8d429aa9f4513f1568cf` 的 `qa.md`、`qa-summary.json`、`git-binding.json`，以及与提交中哈希一致的本地原 A/B/候选冷、热日志。旧 A：16,892 条，1,951 个文件，其中 16,840 条 TS2304；含 13 个诊断续行。独立按路径/行列/码/消息/续行重取另 **52 条（28 个文件）**：TS18046×24、TS18048×1、TS2322×2、TS2339×14、TS2345×9、TS2538×1、TS2554×1。52 条有序记录指纹 `0d5e0ff9cc8c3b6ea26a06b0fd9d5b30e702b088c93cfe8d566e90b8afbfeec0`，与 Developer 摘要一致。相同安装的历史 B 只增加自动导入声明，这 7 种码不再报告，剩 9 条 TS2304；旧候选冷/热均 0。本轮只执行已提交版本，冷/热也为 0。声明恢复和推断变化解释这些诊断不再出现，**不是 52 个业务修复**。旧候选 11 个改动成员仅 2 个与 Git 原件字节相同，另 9 个的差异可完全由 CRLF/LF 解释；两份身份不能互换。

## 3. 六个真实业务入口：验收条件已核，行为未验

| 页面及改动部位 | 必核结果（未来实测预期） |
|---|---|
| AI 短剧／空白画布 | 取消或非法名不建项目；有效名只建本人草稿并刷新回读，不触发生成。 |
| AI 技能文件管理／树＋父页 | 文件、目录、重命名分别核取消、父节点与服务端回读；脏稿继续编辑不丢、确认离开不保存且不二次弹框。只读展示不是所有权判断。 |
| BPM 请假查询／取消本人流程 | 只用允许撤销的一次性非子流程；取消/空原因不终止，有效原因按流程实例 ID 撤销，再查业务与流程终态。 |
| IoT 告警记录／处理 | 取消不写；有效备注只处理目标，刷新查状态和备注；只查角色不能处理，不假设空备注必被拒绝。 |
| MES 仓库→库区编辑／产品、批次混放 | 确认立即批量写所选库区**全部库位**，取消不写；逐项核两字段、对照范围和恢复结果，不是普通表单保存。 |
| PMS 知识库详情／目录侧栏 | 纯类型 ElTree 无弹框；目录/文档切换、刷新、返回时核高亮、路由及授权详情。`view=true` 可登记浏览，读权限不等于无副作用。 |

每页的生产组件/行号、真实菜单候选/路由、API 与服务端契约、角色/数据、五态及副作用见同目录《page-conditions.md》。菜单种子、隐藏路由、登录页、静态页面、模拟结果、HTTP 200 和打包截图均不充当业务证据。六页均无正常/空/加载/失败/无权限实测；不把缺证写成六个功能缺陷。

**按卡复审**：环境所有人给非秘密批准号、隔离实例/租户别名、前后端部署提交和模块/真实菜单、有效期；身份保管人给托管回执和有权/只读/无权角色别名；数据所有人给逐卡对象范围、初始状态、可见与不可见的对照、允许动作/副作用、清理或恢复责任及读回。BPM 需终止许可，MES 需整库区和恢复许可，PMS 需浏览记录许可。只释放有材料的卡，不索取秘密。取得批准后，独立从真实菜单逐项取证并复核相应接口实际拒绝和刷新读回，再判断叶项和缺陷。

## 4. 留存与未测边界

- `qa-summary.json`（UTF-8）：`20a93550f9972b9e52d0f6c820d51bfe558eff6f2f3d17ac7699b481d2edd746`；`page-conditions.md`（UTF-8）：`8ad05faac8838d3398807022e970f70724555f26bfad5323b5cc1df42310038c`；`raw-logs.sha256`：`ca63bc8bef6e238bb73d019068720c06504405b7e006c15898a1d586b91e5013`。原始日志本地 `logs/` 共 7 份，上表是各自 SHA-256；`cli.json` 为带本机路径的原始计时/执行回执，不作为对外摘要。
- 已校验 Developer 的 MD、JSON 和各日志 SHA；冻结材料未改动。正式前后端工作树起止 HEAD 和分支相同，`git --no-optional-locks status --porcelain=v1 -uall` 均空。均为仓外操作，无源码/锁/依赖清单/总账改写，无 Git 写入。未启动服务、未登录、未探端口、未连 DB/ERP/模型，不做并发开发服务器/生成器、其他 Node 版本、故障注入或部署推断。
