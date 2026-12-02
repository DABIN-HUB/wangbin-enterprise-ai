# DEV-TECH-004-03｜开发复验：提交门禁与页面回归条件

**2026-12-02 · Developer，非独立 QA 签认。** CLI：指定提交通过全量原生门禁；页面：6 条页面流程、7 个消费者均 **NOT_TESTED**。没有业务实例登录、页面截图或服务端操作结果。QA-001 保持 OPEN。

## 一、提交上的实测

| 复验输入 | 证据 |
|---|---|
| 前端提交 / Git tree | `ff3979a93cb959ac1e33298b91a5da298c3c6b7b` / `abc7d93e0b09a3dc75d1a299c84850dd934b01cd` |
| 独立 ZIP | `git -c core.autocrlf=false archive --format=zip --output=<private-archive> ff3979a93cb959ac1e33298b91a5da298c3c6b7b`；ZIP 注释等于提交，SHA-256 `0bf23e957347fa4f0227d981c4d943bb5bb49df1d086197a1ff4d7cc0f2f1cc6` |
| 覆盖 | 导出后逐文件重算 Git blob，与提交 `git ls-tree -rz` 的 3,560 个成员和全路径对应；冻结安装后、全部门禁后跟踪字节均 0 处不符。没有使用工作树覆盖；旧 QA 的 11 个原件仅用于对照（2 个字节相同，9 个行尾差异）。|
| 安装及工具 | 全新独立目录；仅复制 pnpm 发行包及 store 的 files/index，未用旧 node_modules、声明、增量文件或构建物。私有 home/cache/store，Corepack 禁网络、pnpm offline。Node v24.22.0，pnpm 10.28.0，vue-tsc 3.3.9，TS 6.0.3，Vue 3.5.41，Vite 8.2.1；`pnpm-lock.yaml` 与 Git blob 原字节 SHA-256 `0779d595fa2a7c62772b25c1bf9dff02a736a728d853aa6facca6046515f02a8`。|
| 判据 | 管理 `f18024ed38ccd101266f096497eca168675bef08`：总账 213–221、前端规范 §4/§5、QA-001、阻塞表 TECH-006；`T01-ACCEPTANCE-PLAN.md:117` AC-TECH-004。-02 独立证据 `8d2335197516ddb5307a8d429aa9f4513f1568cf`，与本轮身份分开。|

所有命令在上述新导出目录运行，命令由固定 Node 的 Corepack 调起。下表时间为外层实测秒数；退出码为实际子进程。`logs/` 保留完整未过滤合并 stdout/stderr，摘要可分享，原始日志留本地。

| 步骤 / 原生命令 | 退出码 | 秒 | 原始日志 SHA-256 |
|---|---:|---:|---|
| install · `pnpm install --offline --frozen-lockfile --ignore-scripts --store-dir <isolated-store>` | 0 | 72.52 | `b0fa7bac2baea5dda59a09e1f634044a12aade569646c8a386aab87cd3c70305` |
| cold · `pnpm run ts:check` | 0 | 102.39 | `44f31020c3aa974d7cd5141de1920df7f28dd1859dee78d5c093c37a8017d503` |
| repeat · `pnpm run ts:check` | 0 | 82.02 | `44f31020c3aa974d7cd5141de1920df7f28dd1859dee78d5c093c37a8017d503` |
| eslint · `pnpm run lint:eslint:check` | 0 | 51.02 | `61df83bffc7d0cacfc1118550cfe9dc06cc3aa35b53d309b53d3f2371e03cb95` |
| style · `pnpm run lint:style:check` | 0 | 125.77 | `86c2a2d8adba191f738d965f0960051328c348a6bcb39e851661d152ee6ffaf7` |
| format · `pnpm run lint:format:check` | 0 | 106.15 | `566e76038eb9277d7af0090b8ae00a6c6b4c0900346735814149acba21156632` |
| build-prod · `pnpm run build:prod` | 0 | 95.64 | `852a2460c053ecc5e446ed384ac14ff2661918c0d3411f1bed1b9275fe10766b` |

- **类型通过：** 冻结安装后冷跑前，两份声明及指定 tsbuildinfo 均不存在。未预构建；原 `ts:check` 内先生成声明再执行完整 `vue-tsc --noEmit --incremental`。冷跑和保留增量的重复跑均 0 诊断、0 涉及文件；两份完整日志各四行，只有空行及启动命令。生成的 `src/types/auto-imports.d.ts` 两次及构建后均为 `64a9b77601e09c6389c9b183b7f808cf74c84ec18c342f7e987ab722fc359e93`；`auto-components.d.ts` 各检查点均不存在。
- **三项 lint 分别通过：** 原生 ESLint 检查 src，Stylelint 检查原样式 glob，Prettier 检查原文件 glob。没有 `--fix` 或 `--write`；原生格式 glob 不覆盖 `build/**/*.mjs`，不扩大解释为每种文件均被 lint。
- **生产构建通过：** `dist-prod/index.html` SHA-256 `b4964806191a524009c1ef3f2afa745c47666070c53e19b17656bea3ea6e43c4`。保留未来 Vite native config loader 兼容、构建配置中 NODE_ENV、压缩后 chunk 超过 2000 kB 三类提示（完整日志行 5、13、3018）。构建不是部署或页面回归。排除依赖及构建输出，结束比提交仅多上述自动导入声明。正式前后端工作树结束时均干净，HEAD 不变。
- **其余类型债：** 只读取 -02 旧 A/B/候选的完整日志并校验其 SHA；不再运行旧 A/B。A：16,892 条，其中 TS2304 为 16,840 条。逐条复核其余 52 条，分布 TS18046×24、TS18048×1、TS2322×2、TS2339×14、TS2345×9、TS2538×1、TS2554×1；这些条目均未在 B 中报告。B 只剩 9 条 TS2304（8 个 ElMessageBox 调用、1 个 ElTree 类型引用）。旧候选冷/热与**本轮精确提交**冷/热都是 0，但不是同一轮执行。52 条是随声明、推断恢复而消失的诊断，不是 52 个业务修复。逐条对照摘要指纹及旧日志 SHA 见 `summary.json`。

## 二、受影响页面：均为 NOT_TESTED

以下是**回归条件，不是执行结果**。七个既有 `.vue` 消费者归到六个业务页面入口；短剧的新建/详情、知识库的库/目录/文档是同一流程的路由状态，不按路由数多算页面。八处运行时 `ElMessageBox` 调用，另有一处纯类型 `ElTree`。路径说明：卡内未写 `src/` 的 `router/`、`api/` 相对于前端 `src/`，业务组件相对于 `src/views/`；后端 Controller、Service 按类名和行号定位于管理提交。源码能确认调用和预期，不证明角色菜单已下发、接口已装配或权限生效。

共同前置：核实际实例所部署的前后端版本；用正式登录流程和角色真实菜单进入，保留路由/组件映射。`src/permission.ts:82–91` 与 `src/store/modules/permission.ts:39–50` 表明动态路由来自角色菜单。静态隐藏路由、SQL 种子、URL、HTTP 200 不证明可用。各卡列出的 API 为源码逻辑路径，**不是批准访问的地址**。各卡正常/空/加载/失败/无权及截图、浏览器错误、服务端读回均未观察；本次浏览器和业务请求均为零。

### 1｜AI 短剧 · 从空白画布开始 — NOT_TESTED

`src/views/ai1/creation/drama/project/form/index.vue`

入口：角色菜单「我的短剧」→ 新建（`AiDramaProjectCreate`）→「从空白画布开始」。这是个人草稿，不是发起生成任务。需要有该入口的已登录测试用户、可创建并回读自己的隔离项目名额；另备无此数据范围的对照身份。创建接口取登录用户，`get-detail-my` 校验所有者；不据此杜撰按钮权限码。
- 取消关闭后不创建、不跳转；空白、去空格后超过 64 字须被校验拦住。有效名称确认后仅创建一次，收到真实新 ID，转 `AiDramaProject?canvas=1`，刷新仍能回读本人草稿并呈现空白画布。不点模型生成；单列草稿清理许可。
- 源码：`ai1/creation/drama/my/index.vue:9–10,28–31`；表单 `:219–244`、`:123`；`router/modules/remaining.ts:1187–1208`。`api/ai1/creation/drama/project/index.ts:101–114` → POST `/ai1/drama/project/create`、GET `/ai1/drama/project/get-detail-my`；`AiDramaProjectController:58–62,88–95`。

### 2a｜AI 技能文件页 · 文件树 — NOT_TESTED

`src/views/ai1/skill/file/SkillFileTree.vue`

入口：「我的 Skills」→ 某个本人技能 →「文件管理」→ `AiSkillFile` 内嵌树（不是独立路由）。需本人可编辑技能、`ai1:skill:update`、可新建的目录和非锁定节点；对照只读市场/管理入口、锁定节点、非所有者。只读 query 只是显示条件；服务端另验权限及所有权。文件列表可能包含正文，只能用已批准的无敏感技能。
- 分别试新建文件、新建目录、重命名：空白拦截；取消时无写、树不变。有效名确认后创建使用正确父节点和类型；重命名仅改所选非锁定节点。按新列表和刷新结果核对，不能只看成功提示。删除、移动不属于这两个 prompt，不执行。
- 源码：`ai1/skill/my/index.vue:108,221–225`；`router/modules/remaining.ts:1085–1094`；树 `:12–30,139–157,205–247`；`api/ai1/skill/index.ts:109–131` → GET `/ai1/skill/file/list`、POST `…/file/create`、PUT `…/file/rename`；`AiSkillFileController:40–46,61–75,106–126`。

### 2b｜同一 AI 技能文件页 · 未保存离开 — NOT_TESTED

`src/views/ai1/skill/file/index.vue`

同一 `AiSkillFile` 的父页面与编辑器，不多算一页。需可从本人入口编辑的普通文件、可对照的已保存基线内容和编辑授权。列表、技能与文件详情都必须是真实接口的隔离记录。只读账号不能用于制造脏草稿。
- 改动但不保存，点返回/切换路由；「继续编辑」须留在原页、草稿及计数不丢。「离开」应只确认一次；重新打开后从服务端读到原值，不发保存请求；无脏数据离开不弹。刷新/关浏览器标签是原生 beforeunload 分支，不等于路由确认。独立的主动保存不是确认离开。
- 源码：文件页 `:23–35,56–62,78–119,121–129`；`SkillFileEditor.vue:169–172,184–196,199–215`；`api/ai1/skill/index.ts:53–55,109–116,138–141` → GET `/ai1/skill/get`、`/ai1/skill/file/list`、`/ai1/skill/file/get`；离开不应 PUT `/ai1/skill/file/update-content`。`AiSkillController:125–130`、`AiSkillFileController:40–58,87–93`。

### 3｜BPM 请假查询 · 取消本人流程 — NOT_TESTED

`src/views/bpm/oa/leave/index.vue`

入口：真实角色菜单「请假查询」→ 本人 RUNNING 行 →「取消」。需 `bpm:oa-leave:query` 与 `bpm:process-instance:cancel`、本人发起的可撤销非子流程、有效流程定义；须有流程终止和隔离通知范围许可，不能拿他人/生产流程试。只读或非本人作获准对照。
- 取消提示框或输入纯空白：不发撤销、流程仍运行。有效原因确认：DELETE `/bpm/process-instance/cancel-by-start-user`（流程实例 ID，不是请假单 ID）；页面刷新 GET `/bpm/oa/leave/page`，核请假和流程终态、取消入口消失。使用一次性流程，不假设可逆。
- 源码：列表 `:119–145,241–253`；`api/bpm/processInstance/index.ts:73–79`；`BpmOALeaveController:63–67`、`BpmProcessInstanceController:163–169`、`BpmProcessInstanceUpdateServiceImpl:262–287`。MySQL 菜单种子 `sql/mysql/ruoyi-vue-pro.sql:3519` 仅为组件映射线索。

### 4｜IoT 告警记录 · 处理 — NOT_TESTED

`src/views/iot/alert/record/index.vue`

入口：真实菜单「告警记录」→ 未处理行 →「处理」。需 `iot:alert-record:query` / `iot:alert-record:process`、合法可见的一次性未处理告警；页面初始化还读取告警配置、产品、设备简表，需按实际角色给相应可见范围。限制外部通知和联动，禁止连真实设备制造告警。
- 取消不提交，刷新仍未处理。有效备注确认：PUT `/iot/alert-record/process`（仅目标 id 和备注），GET `/iot/alert-record/page` 核状态、备注及处理按钮消失。另用只查角色核拒绝。不要把当前 prompt 没有非空校验写成已验证「空备注被阻止」。
- 源码：列表 `:153–175,278–296`；`api/iot/alert/record/index.ts:17–33`；`IotAlertRecordController:41–53`、`IotAlertRecordProcessReqVO:11–16`。菜单种子 `sql/mysql/ruoyi-vue-pro.sql:4315` 不代表实际下发。

### 5｜MES 仓库 → 库区设置 · 批量混放 — NOT_TESTED

`src/views/mes/wm/warehouse/location/LocationForm.vue`

入口：仓库列表「库区」→ `MesWmLocation` → 某库区「修改」→ `LocationForm`。不是单个库位的普通保存。需 `mes:wm-warehouse:query` / `:update`、获准独占的测试库区、其下全部库位、同仓未选对照库区；先记录所有测试库位的两项原值，明确批量写及逐项恢复许可。
- 产品与批次分别测允许/不允许及取消。取消不发写请求；确认当下即 PUT `/mes/wm/warehouse-location/update-by-location-id`，不是等表单确定。分别传 `locationId` 与 `allowItemMixing` 或 `allowBatchMixing`。到库位列表/详情从服务端复读全部目标、未选字段及对照范围，不仅看 toast；由获准人员按基线恢复、复读。
- 源码：`mes/wm/warehouse/index.vue:93–96,201–206`；`router/modules/remaining.ts:1264–1287`；`warehouse/location/index.vue:93–95,125,205–210`；表单 `:64–95,235–254`；`api/mes/wm/warehouse/location/index.ts:52–60`。`MesWmWarehouseLocationController:97–105`、`MesWmWarehouseAreaServiceImpl:199–211`、`MesWmWarehouseAreaMapper:64–66`，读回 `/mes/wm/warehouse-area/page` 或 `/get`。

### 6｜PMS 知识库详情 · 侧栏选中同步 — NOT_TESTED

`src/views/pms/kb/document/KnowledgeLibrarySidebar.vue`

入口：有权知识库列表 → 库详情 → 侧栏目录/文档。`import type { ElTree }` 仅给树 ref 标注类型；没有新弹框、没有「取消/确认」分支。需 `pms:kb:library:query`、有读权限的库/目录/文档、经批准的不可见对照节点；不能只授菜单不给对象权限。页面还读标签列表。
- 点击合法目录/文档，核真实详情、路由、树展开/高亮一致；刷新、返回及切换节点，重新读到对应授权内容。无选择、空树不应伪造选中；未授权角色不应取得受限详情。`get(..., true)` 会请求登记浏览：要覆盖浏览记录的副作用，不可把操作写成绝对无写。无需新增/删改文档、发布或 RAGFlow。
- 源码：`pms/kb/library/index.vue:241`；`router/modules/remaining.ts:695–731`；`pms/kb/document/index.vue:11–20,169–207,268–273`；侧栏 `:45–53,140,163–175`。GET `/pms/kb/library/get`、`/pms/kb/folder/tree`、`/pms/kb/folder/get` 或 `/pms/kb/document/get`，详情带 `view=true`；`api/pms/kb/content/{folder,document}/index.ts`；`PmsKnowledgeFolderController:96–123`、`PmsKnowledgeDocumentController:111–124`。

### 解除页面阻塞：只需要非秘密材料

1. 环境/资源所有人给审批编号、隔离实例与租户别名、操作窗口和有效期、前后端部署版本、已装配模块与真实菜单映射；批准或明确排除出站、模型、设备和外部通知。不要求生产环境或全局资源授权。
2. 身份保管人给托管回执及有权/无权测试角色的别名、对象范围、允许操作。每卡分别交数据所有人批准的脱敏测试对象别名、可见与不可见样本和初始状态。不要发送账号密码、令牌、连接串、样本正文。
3. 写操作给一次性数据、允许的副作用、清理/恢复负责人及回读范围。尤其是 BPM 的终止、MES 全库区修改、PMS 的浏览记录。只释放已被批准的卡，不以其余资源可登录为依据。独立 QA 随后核实真实页面、按钮与 API 的成功/取消（适用时）、拒绝及刷新读回，用获准的空/加载/失败条件逐项取脱敏证据，签认后再由负责人判 QA-001。

**状态边界：** 管理基线总账 `:221` 仍为 `DEV-TECH-004-03 IN_PROGRESS`；页面执行受阻，不是页面测试失败。`DEV-TECH-006-01 BLOCKED`，不是资源一定不存在。`QA-001 OPEN`；未给 AC-TECH-004 整体、T02 阶段、CI、部署或发布签认。本轮不涉及服务启动、开发服务器与生成器并写、Node 22、生成故障注入或后端集成；未运行旧版 A/B，未改代码、检查范围、依赖、总账或 Git。
