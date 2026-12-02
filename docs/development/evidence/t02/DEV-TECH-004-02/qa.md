# DEV-TECH-004-02 独立 QA 验收（未提交候选）

**限定裁决：PASS。** 2026-12-02，独立 QA 在 Windows 原生环境重放。主类缺失符号逐簇定位成立；在同一锁版本、没有自动组件声明的候选上，原生类型检查冷跑和重复跑均为 0 错误。以下是独立观测，不是转述 Developer 自测。

## 契约与身份

- 冻结管理提交 `89a2ee005d3868934561b61ab9db9bbb9d4466af`；`MASTER-TASK-BACKLOG.md:220` 仅要求逐簇定位与前后计数；`:221` 是下一叶任务。产品 TECH-004、AC-TECH-004、前端规范 §4、QA-001 关闭条件、前一叶独立 QA 均已对照；管理文件的 Git blob 见配套 JSON。
- 前端父提交 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，tree `7374b3046e53987a19e1bb2f604ba933402b5c42`；QA 自行从该提交导出 ZIP：`85e260bbf7c58aa1ba6383ff81fbd03990a493fc26c61ff6aa886d46bfc555ea`；锁 SHA-256 `0779d595fa2a7c62772b25c1bf9dff02a736a728d853aa6facca6046515f02a8`，等于 Git blob 原始字节。
- 候选为此归档加 `dev/t02-frontend-types` 的 11 个未提交文件（含 2 个新增模块）。对冻结副本、工作树及实际执行树逐文件重算 raw SHA-256；开始及结束核对，无暂存，无漂移。候选聚合 `e530fafb727c779d41f3ab5982beb2c629aa0487e81f903999968d787958ea0e`，编码 `path<TAB>raw_sha256<LF>` 按相对路径排序；全部成员见 JSON。Git HEAD 不是修复提交。
- Node v24.22.0、pnpm 10.28.0、vue-tsc 3.3.9、TypeScript 6.0.3、Vue 3.5.41、Vite 8.2.1、Rollup 4.60.3、unplugin-auto-import 21.0.0、Element Plus 2.14.4。只复制 pnpm 发行包和 store 的 files/index 到 QA 私有位置，两棵树分别冻结离线安装，均未复用 node_modules 或生成物。

## 原生重放

| 阶段 | 实际命令 | 子进程退出 | 秒 | 原始日志 SHA-256 |
|---|---|---:|---:|---|
| install-ab | `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <QA-store>` | 0 | 52.93 | `205e22f8c50e63ca3f8745bdf6287fbf6aca611e202a6f65b0a6fceca1b25128` |
| A | `pnpm run ts:check` | 2 | 86.50 | `a77dc583c8dda485169c034d4f190b7b214f206304fecf095903cdf9c06ec971` |
| generate-B | `node <QA>/probe.mjs` | 0 | 1.20 | `49e1fec4a08604da4c5c97a562711a2754a915a13616c8d140450c7c3abae7b5` |
| B | `pnpm run ts:check` | 2 | 92.84 | `61ce61f5ce19b18cf931715216f0923cd4aad3b24fe0c9fb28bc68d143ee4449` |
| install-candidate | `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <QA-store>` | 0 | 48.00 | `a791d86ffe97ac84a417b912040300b76b85e3d29d51c02e5ae2bc8a25c2d303` |
| cold | `pnpm run ts:check` | 0 | 88.31 | `9dc62ecbe694b33d2638929a69917801c926387d7c40064d2c64dfd891098601` |
| repeat | `pnpm run ts:check` | 0 | 38.04 | `9dc62ecbe694b33d2638929a69917801c926387d7c40064d2c64dfd891098601` |
| lint-eslint-check | `pnpm run lint:eslint:check` | 0 | 55.35 | `708a6fc9e4d860cac063ed54904067ef46ecc49775d9bf4217c3723945555ac0` |
| lint-style-check | `pnpm run lint:style:check` | 0 | 9.20 | `0d6417fb3412195029e16cb0189b2a732f68679c0e7ab57ef3157d86ae6c0641` |
| lint-format-check | `pnpm run lint:format:check` | 0 | 71.10 | `7a546cc1cb3b54551b5634a24f1c6b4ee43c2b3cc441d866b1143bcea9e96572` |
| build-prod | `pnpm run build:prod` | 0 | 60.85 | `ff9d2bb08643db04d4031fcbf8ebdc5474c65416dcf0f9da892f895f578ad5dd` |

A/B 同一工作目录、同一安装、同一原生脚本；A 的增量文件在进入 B 前清掉。逐文件与归档比对：A 无差异，B 仅新增 `src/types/auto-imports.d.ts`。两臂均无 auto-components、无预构建或 dev server。B 用原配置 AST 读取静态导入，交给原锁定插件生成，不拷贝候选声明。候选另从零安装，冷跑前两份声明和 tsbuildinfo 均不存在；重复跑保留冷跑产物。
B、候选冷跑、重复跑的自动导入声明 SHA-256 相同：`64a9b77601e09c6389c9b183b7f808cf74c84ec18c342f7e987ab722fc359e93`。全程无自动组件声明；构建后候选源码（不含依赖/构建产物）比 11 文件候选只多上述声明。生产产物 `dist-prod/index.html` SHA-256 `f1557e5ecf91500939d7736fa2f32deb67c7adc11d9d1f310320fc3e3ea6131c`。

| 错误码 | A | B | 候选冷 | 重复 |
|---|---:|---:|---:|---:|
| TS18046 | 24 | 0 | 0 | 0 |
| TS18048 | 1 | 0 | 0 | 0 |
| TS2304 | 16840 | 9 | 0 | 0 |
| TS2322 | 2 | 0 | 0 | 0 |
| TS2339 | 14 | 0 | 0 | 0 |
| TS2345 | 9 | 0 | 0 | 0 |
| TS2538 | 1 | 0 | 0 | 0 |
| TS2554 | 1 | 0 | 0 | 0 |
| **总诊断数** | **16,892** | **9** | **0** | **0** |

A 涉及 1,951 个文件、38 个缺失名称；13 个诊断续行全部纳入。按文件、行、列、码、消息和所有续行作多重集比较（保留重复），A→B 原样保留 9，消失 16,883，新增 0；B→冷跑消失 9，新增 0；冷→重复无变化。A 与前叶 QA 完整日志按行仅第 2 行启动路径不同；A/B/冷/重复有序诊断分别与对应 Developer 原始日志相等。完整未过滤合并日志只在本地，核对结果、32 个目录组、38 个名称和全部 9 个坐标在 JSON。

| 声明边界 | 不同名称 | A TS2304 | B TS2304 | 候选冷/重复 |
|---|---:|---:|---:|---|
| Vue value | 27 | 14,591 | 0 | 0/0 |
| Project value | 3 | 1,828 | 0 | 0/0 |
| Vue type | 2 | 74 | 0 | 0/0 |
| Router value | 4 | 338 | 0 | 0/0 |
| ElMessageBox | 1 | 8 | 8 | 0/0 |
| ElTree | 1 | 1 | 1 | 0/0 |

36 个静态名称恢复后，16,831 条 TS2304 和原先 7 种其他码共 52 条一起消失。后者是本次对照中不再报告的诊断，**不是**另外 52 个独立业务缺陷已修。B 剩余 9 条在 7 个业务文件，均能在基线对应源码行列定位。

## 代码质量与边界

- **代码质量：限定 PASS。** `autoImports.mjs:2–15` 保留原 Vue/Router 预设和 5 项项目导出，含真实值 `useI18n/useMessage/useTable/required/DICT_TYPE`；声明的 `typeof import` 指向真实导出，`Ref/PropType` 为 Vue 类型重导出。`generateAutoImports.mjs:7–11` 驱动锁定插件生命周期，入口是无应用依赖的配置模块，不打包业务。`package.json:11` 的 `&&` 保留原 vue-tsc 全命令；生成器与检查器均无返回成功兜底。失败传播按源码审查，未作故障注入。
- 已将 7 个 Vue 文件分别与原归档全文对照：去掉新增导入并还原一个合并声明后，统一行尾的文本逐字相等。6 个消费者的 8 处 prompt/confirm 使用真实 `ElMessageBox` 值；`KnowledgeLibrarySidebar.vue:140,163` 用 `import type { ElTree }` 只服务于 `typeof`，不新增运行时组件。未改模板、处理函数、权限、路由或依赖声明。
- 未收窄检查、扩大 ignore、改锁或新增业务 @ts-ignore/any；`tsconfig.json` 仍启用 strict，包含 src，既有细项保持原样。生成 d.ts 的 `@ts-nocheck`/类型重导出注释来自锁定插件原生输出，不是修复对业务代码禁检。三项 lint 的入口和范围未变：ESLint 针对 src；Prettier 的 build glob 不含新增 .mjs，不把原生 lint PASS 说成它检查过每个新文件。生成器另经实际运行和本次审阅。
- **resolver 兼容边界：** `build/vite/index.ts:52–73` 保留原动态 Element Plus resolver、样式与组件策略。锁定插件在 transform 时才收集动态名字，默认 append；候选生成器 `generateAutoImports.mjs:7–10` 明确 overwrite 同一路径、只处理静态配置。因此它不会保留先前仅由开发服务器发现的额外全局声明。当前 9 个已知位置已显式导入，冷/重复证据成立；不保证活跃 Vite/IDE 并发写入、历史动态全局或所有模板类型兼容。未观察到本契约内的阻断缺陷；没有运行服务器来验证并发。
- 构建保留警告：Vite 配置对未来 native loader 的兼容提示、`.env` 中 `NODE_ENV=production` 提示、压缩后 chunk 超过 2000 kB。均未抑制；对应构建日志行号见 JSON。构建退出 0 只判构建，不代替类型或页面。

## 未测与签认

- 原生 `ts:check`、ESLint、Stylelint、Prettier、`build:prod` 分别通过；技术签认仅绑定这 11 个未提交字节及上述工具链。
- **QA-001 保持 OPEN。** 无修复提交 SHA、无受影响页面交互回归。`DEV-TECH-004-03`、AC-TECH-004 整体、阶段、CI、Node 22、浏览器/权限、后端、真实服务、部署及发布均不据此验收；未改正式工作树、总账、冻结证据或 Git。

本版保留独立 QA 原裁决；命令回执与成员见 [qa-summary.json](qa-summary.json)。仓外签认原件 SHA-256 `5996c7221256caa0835355608b19ffa4cdca1bc0b0b4bac9438a5fa9e3cd9e34`。签认发生在提交前；后续 Git 对照见 [git-binding.json](git-binding.json)。
