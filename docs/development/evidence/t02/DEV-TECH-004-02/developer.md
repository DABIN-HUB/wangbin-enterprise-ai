# DEV-TECH-004-02 Developer 交付

开发者验证：**PASS**。TS2304 16,840 → 9 → 0；冷跑及重复运行原生 `ts:check` 均退出 0。独立 QA、Git 交付及任务关闭尚未执行。

- 前端工作树 （隔离工作树），分支 `dev/t02-frontend-types`，初始干净，HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`；改动未暂存/提交，不能将 HEAD 当作候选源码身份。
- 来源归档 SHA-256 `85e260bbf7c58aa1ba6383ff81fbd03990a493fc26c61ff6aa886d46bfc555ea`，pnpm 锁 SHA-256 `0779d595fa2a7c62772b25c1bf9dff02a736a728d853aa6facca6046515f02a8`；原 QA store 的内容对象和 pnpm 发行包复制到本次私有目录，不复用安装树。Node v24.22.0、pnpm 10.28.0、vue-tsc 3.3.9、TS 6.0.3。
- 验证使用同一 Git 归档；A/B 在同一路径、同一离线安装和相同原生脚本上比较，两臂执行前均无增量缓存。B 只从原配置及锁定插件生成自动导入声明；源码树（除 node_modules）逐文件比对，仅新增这一个文件。两臂均没有自动组件声明，不先运行 Vite 服务/生产构建。

## 根因与修复

原生 `ts:check` 直接执行 vue-tsc；Vite 原本只在非构建模式下生成自动导入声明，这些文件被 Git 忽略，而 `tsconfig.json` 已包含 `src`。问题是干净检出时文件不存在，不是 include 范围不足。A 与历史 QA 原始日志逐行比较，仅启动器工作路径（第 2 行）不同。

**单变量结果**：B 消失 16,831 条 TS2304，涉及 36 个静态声明符号；历史 52 条其他码的诊断也全部消失。逐条保留位置、代码、消息、续行及重复条目做多重集对照，B 相比 A 新增 0 条。这里证明的是诊断随声明变化，不将 52 条报成独立已修的业务缺陷。

|声明边界|名称数|A TS2304|B TS2304|候选|
|---|---:|---:|---:|---:|
|Vue 值 API|27|14,591|0|0|
|Vue 类型 Ref/PropType|2|74|0|0|
|Vue Router|4|338|0|0|
|项目 useMessage/useI18n/required|3|1,828|0|0|
|Element Plus 值 ElMessageBox|1|8|8|0|
|Element Plus 类型查询 ElTree|1|1|1|0|

|错误码|A|B|候选冷跑|重复|
|---|---:|---:|---:|---:|
|TS18046|24|0|0|0|
|TS18048|1|0|0|0|
|TS2304|16840|9|0|0|
|TS2322|2|0|0|0|
|TS2339|14|0|0|0|
|TS2345|9|0|0|0|
|TS2538|1|0|0|0|
|TS2554|1|0|0|0|

主要符号（A → B）：`ref` 9,448 → 0、`computed` 1,564 → 0、`reactive` 1,158 → 0、`useMessage` 1,082 → 0；剩余 `ElMessageBox` 8 → 8、`ElTree` 1 → 1。完整 38 个名称、目录交叉表及所有剩余坐标见配套 JSON。

生产修复把原导入配置抽成唯一数据源。`ts:check` 先用项目已有的 Rollup 和 unplugin-auto-import 生成覆盖式声明，再用 `&&` 原样执行完整 vue-tsc，生成失败不会被吞掉。生成不打包业务代码。对按需 resolver 尚未发现的引用，6 个消费者显式导入真实 ElMessageBox；ElTree 只用于 `typeof`，使用类型导入。没有改模板、交互、权限、类型检查范围、依赖版本、锁文件、组件声明策略或业务逻辑。

另从原始归档新建候选树，仅覆盖下面 11 个工作树文件的实字节，重新冻结离线安装。冷跑之前两份声明、tsbuildinfo 均不存在；第二次保留生成物及增量状态。B、候选冷跑和重复运行的 auto-imports SHA-256 同为 `64a9b77601e09c6389c9b183b7f808cf74c84ec18c342f7e987ab722fc359e93`。两次候选均为 0 条诊断。

## 实跑门禁与本机原始证据

|阶段 / 脚本|退出|秒|合并原始日志 SHA-256|
|---|---:|---:|---|
|`install-A` / `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <private-store>`|0|51.99|`6cfbd0994025bdc5244f4ddd5fc562a518b181c342e930d9c54097891d501de6`|
|`install-candidate` / `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <private-store>`|0|45.59|`ead75eabf51431ccfe459c9c6a6782221270f76d2c13b0722efe9caf83d08737`|
|`generate-B` / `node <evidence>/probe.mjs`|0|1.83|`30f326713cb4f7c85ad6815aa9cf1a60a3a024196a73c8aca04e48072da02232`|
|`A` / `pnpm run ts:check`|2|92.11|`4e856c28a32d59d01ec06237cc69bd224fec581a83cb5c6a300135bddfeaa947`|
|`B` / `pnpm run ts:check`|2|98.07|`7a4e0a5c746cdd2d995b638ee9117268b9195f4e4ec3b4418976bac80f766b10`|
|`cold` / `pnpm run ts:check`|0|88.26|`daa35e9aa9e096df22d55c0ce56b5498e3bf00729036c0c89df2e169d3236bdf`|
|`repeat` / `pnpm run ts:check`|0|36.59|`daa35e9aa9e096df22d55c0ce56b5498e3bf00729036c0c89df2e169d3236bdf`|
|`lint-eslint-check` / `pnpm run lint:eslint:check`|0|55.53|`3d21f21e1a38a9537632b1c0d3c9b9ba4b29cf7faaad3a9a0c121a769cd8afa6`|
|`lint-style-check` / `pnpm run lint:style:check`|0|9.38|`87984ed6bc41f0953771da0c95157642eb9ec642875333a7b2fd1596d8507e34`|
|`lint-format-check` / `pnpm run lint:format:check`|0|71.59|`2c0dc8d56aae4f273654b912abc10ff2a0292cc86fbf7b5834f880354422ee96`|
|`build-prod` / `pnpm run build:prod`|0|61.1|`8617fc632e1cbf49fa46eba068eb21e04aa375c7511615b020cc10dc8fd738f9`|

每份日志在 `t402/<阶段>.log`，同名 `.json` 记录原始命令、UTC 时间、字节量与实际子进程退出码。没有使用 `--fix`。生产构建产生 `dist-prod/index.html`；有 Vite 对未来 native config loader 的兼容性提示、构建模式的环境配置提示、压缩后部分 chunk 超过 2000 kB，未抑制。构建通过不替代类型或页面验收。

## 工作树白名单（原始 SHA-256）

聚合 SHA-256：`e530fafb727c779d41f3ab5982beb2c629aa0487e81f903999968d787958ea0e`（排序后逐行 `path<TAB>raw_sha256<LF>`）。下列 11 个文件在执行候选与正式工作树中逐一校验一致；只有 `autoImports.mjs`、`generateAutoImports.mjs` 为新增。

- `build/vite/autoImports.mjs` — `85c04f292c4b5fd609ebf346745e4e45d183e4f867c7a152ee7d3cbde78276a0`
- `build/vite/generateAutoImports.mjs` — `d3c1b0676b7f291f4f668daf2c07d2f933d28a66219049b8588e181b6bcdc320`
- `build/vite/index.ts` — `06c91a8f19802f1971f07a8192b19b80df4f0a07ffeadcc22b284ba5b56a24c3`
- `package.json` — `7d510c432bcb2590239c2823169f6edce76e05956d3b33b4c153f760f1b1f5a1`
- `src/views/ai1/creation/drama/project/form/index.vue` — `369f46f1320ae94295ad83136d14b3fabe2b2355ffc44ff403b7b3456220ffd1`
- `src/views/ai1/skill/file/SkillFileTree.vue` — `c7248b134a3c8283ca436f8313c1f3d444e2ae0960097a3dccc6e2c7f40e4aa9`
- `src/views/ai1/skill/file/index.vue` — `74b2d02da5af3f8c61dca9ef8e5766fd65f77cc0f1ab3802cc42cba78f7abb8c`
- `src/views/bpm/oa/leave/index.vue` — `143508cfdf2bcb3bc414385fcc0420d12eb29bc1a78ffc1037d19e6fa792f612`
- `src/views/iot/alert/record/index.vue` — `de7550a17f0721f0be0f72d24329e625b9aec7e25299b5480b1744ed3d797ede`
- `src/views/mes/wm/warehouse/location/LocationForm.vue` — `5dc690fb425be39944ba86f552a41960aa1644e73ee7238e5a941cddadc54142`
- `src/views/pms/kb/document/KnowledgeLibrarySidebar.vue` — `068cc2982d8b23b32c9558d8aa5d7c61d410774f994d0b90c5b2441a845a5fc0`


开发者未提交源码或关闭缺陷。上述日志在仓外；原始 Developer 报告 SHA-256 `c42bb68656fe198e038568adadac17ceaa0944e1ec1b5ee27a14d8a05629851b`。详见 [summary.json](summary.json)。
