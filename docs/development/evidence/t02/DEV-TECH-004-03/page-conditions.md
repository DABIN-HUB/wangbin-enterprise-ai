# TECH-004 / AC-TECH-004 / DEV-TECH-004-03｜逐页回归条件

2026-12-02，独立 QA 对提交作源码核对，**未操作业务系统**。六卡是待执行的验收条件，不是六次页面测试。前端源码 `ff3979a93cb959ac1e33298b91a5da298c3c6b7b`，服务端及要求 `f18024ed38ccd101266f096497eca168675bef08`，部署版本无回执。每卡实际：**NOT_TESTED**；测试角色未托管，实例、获准对象及副作用范围未交；运行步骤、实际截图、业务请求及回读均为零。前端路径相对前端根；下列 HTTP 路径只标识代码契约，不是访问地址。

**所有卡适用的验收要求：** 依据 `FRONTEND-DEVELOPMENT-STANDARDS.md:55–65`，记录原任务、前后端部署版本、环境/租户及测试角色别名、执行人/时间；由真实角色菜单进入，核对对应组件、路由和按钮，而不是打开一个隐藏 URL 即通过。正常、空、加载、失败、无权限五态分别保存触发方式、期望、可见实际结果、脱敏截图位置；空结果不能替代错误态。按授权取浏览器错误、请求业务结果及刷新读回；有权角色与只读/无权角色按实际许可区分，核直接打开页也取不到受限内容、服务端拒绝相关未获准操作。下文不是扣除未测试状态的清单：六卡五态目前**全部未测**。受控加载/失败条件也须由所有人允许，不以模拟响应或绕过权限取证。

`src/permission.ts:82–91`、`src/store/modules/permission.ts:39–50`：动态菜单由角色菜单生成并注册。管理源码 `sql/mysql/ruoyi-vue-pro.sql:6831,6839,3519,4315,4557,5298` 分别给短剧、技能、请假、告警、仓库、知识库候选菜单/组件映射；不是这些菜单在某一环境已下发。下列后端类定位于上述管理提交。7 个被改 `.vue` 的完整路径、Git 内容 SHA-256 和调用行另见 `qa-summary.json`。

## 1. AI 短剧空白画布｜NOT_TESTED

- 入口与范围：映射 `ai1/creation/drama/my/index`（种子「AI 短剧制作」）→ 我的项目「新建项目」→ `AiDramaProjectCreate`「从空白画布开始」。使用有该菜单、可建本人草稿的身份和独立对象；准备对另一受限草稿无读权的对照。不得把菜单名称当成硬编码按钮权限。
- 预期：取消不创建、不跳转；空白及 trim 后超过 64 的名称被拦，合法边界（含 64）仅创建一份。POST `/ai1/drama/project/create` 返回新 ID；进 `AiDramaProject`（`canvas=1`）并 GET `…/get-detail-my` 刷新回读本人新项目。以创建后的空白画布、空项目列表、列表/详情加载、创建或读回失败、有权/无权的受控对象分别取证。不得触发模型生成；草稿的保留/清理单独授权。
- 依据：`src/views/ai1/creation/drama/my/index.vue:7–10,27–32`、`project/components/MyList.vue:43,50,133`、`project/form/index.vue:26,123,154,219–244`（后二者相对 `src/views/ai1/creation/drama/`）；`src/router/modules/remaining.ts:1187–1208`；`src/api/ai1/creation/drama/project/index.ts:101–114`；`AiDramaProjectController:58–62,88–95` 按登录用户创建和检查详情所有者。

## 2. AI 技能文件管理（树＋编辑器）｜NOT_TESTED

- 入口：映射 `ai1/skill/my/index`（种子「Skills 配置」）→ 本人技能「文件管理」→ `AiSkillFile`。`SkillFileTree.vue` 嵌在 `file/index.vue`，共一页、两个改动消费者、三处弹框。准备本人可写技能、可编辑普通文件/目录及保存前基线；另备已授权的只读、非所有者及锁定节点对照。`readonly` 来自入口 query，仅控制显示；写操作还需 `ai1:skill:update` 和所有权。列表可含文件正文，只用获批的无敏感内容。
- 树：取消新文件/目录/重命名不写；纯空白名称不通过；确认后以目录、所选文件的父目录、无选中时根目录区分 parentId，区分 FILE/DIRECTORY；重命名只影响所选非锁定节点。POST `…/file/create`、PUT `…/file/rename` 后 GET `/ai1/skill/file/list` 回读并刷新，对照原节点。删除、移动不在这两处 prompt 范围。
- 离开：修改未保存普通文件后走页内返回或离开路由。「继续编辑」保留草稿、页址及计数；「离开」只确认一次，无 `PUT …/file/update-content`；重新进入 GET `…/file/get` 返回已存原值。无脏数据离开不弹；浏览器刷新/关闭是 `beforeunload`，不能替代路由分支。验证选目录/未选可编辑文件时的空编辑区、树与正文加载和失败、只读与非所有者的服务端边界；不为造空状态删除固定节点。
- 依据：`src/views/ai1/skill/my/index.vue:108,221–225`；`src/router/modules/remaining.ts:1085–1094`；`src/views/ai1/skill/file/` 下 `SkillFileTree.vue:12–30,139–157,205–247`、`index.vue:23–37,56–62,78–119,122–129`、`SkillFileEditor.vue:167–176,184–195,199–215`；`src/api/ai1/skill/index.ts:53–55,109–141`；`AiSkillController:125–131`、`AiSkillFileController:40–75,87–93,111–128`。

## 3. BPM 请假查询：取消本人流程｜NOT_TESTED

- 菜单候选 `BpmOALeave` → 本人运行中请假行 →「取消」。需 `bpm:oa-leave:query`、`bpm:process-instance:cancel`、允许撤销的流程定义、一次性本人发起且不是子流程的运行实例。另备只查角色；流程结束及可能的通知须获批，不碰其他人的真实流程。
- 弹框取消或仅空白原因：不发撤销，刷新仍运行。有效原因：DELETE `/bpm/process-instance/cancel-by-start-user`，body 的 `id` 是流程实例 ID 而非请假单 ID。重新 GET `/bpm/oa/leave/page` 并核对流程与请假终态、原因及取消入口消失；拒绝时不改变原实例。不以 toast 或按钮消失单独判成功。记录查询无匹配、列表加载、撤销或读回失败、权限拒绝；不要假定终止可回滚。
- 依据：`src/views/bpm/oa/leave/index.vue:119–142,192–199,241–253`；`src/api/bpm/leave/index.ts:38–40`、`src/api/bpm/processInstance/index.ts:73–79`；`BpmOALeaveController:63–68`、`BpmProcessInstanceController:163–169`、`BpmProcessInstanceUpdateServiceImpl:262–287,305–309`。

## 4. IoT 告警记录处理｜NOT_TESTED

- 菜单候选 `IotAlertRecord` → 当前可见、未处理的隔离告警 →「处理」。查询/处理分权 `iot:alert-record:query`、`:process`；初始化还读配置、产品和设备简表，其中配置简表检查 `iot:alert-config:query`。产品/设备简表不能据此臆造相同方法级权限。限制数据及联动范围；不连真实设备、不制造告警。
- 取消不提交且刷新仍未处理；确认时 PUT `/iot/alert-record/process` 的 `id`、`processRemark` 仅对应目标行；以 GET `/iot/alert-record/page` 回读状态、备注和处理入口消失。只查询角色可以看已授权列表，但不能处理。空列表、首次加载、简表/处理失败和拒绝分开留证。prompt 无非空校验，VO 的备注有文档标注但无 `@NotBlank`；不能把「空备注必被拒绝」当契约实测。
- 依据：`src/views/iot/alert/record/index.vue:153–175,249–256,278–296`、`src/api/iot/alert/record/index.ts:17–33`；`IotAlertRecordController:41–54`、`IotAlertRecordProcessReqVO:11–16`、`IotAlertRecordServiceImpl:46–52`、`IotAlertConfigController:96–101`、`IotProductController:171–176`、`IotDeviceController:179–191`。

## 5. MES 库区批量混放｜NOT_TESTED

- 仓库设置 →「库区」→ `MesWmLocation` → 目标库区「编辑」→ `LocationForm` 批量设置；`mes:wm-warehouse:query` / `mes:wm-warehouse:update`。只给获准独占库区、其下完整库位清单、未选对照库区、可写和只查角色；保存各库位的两项原值及逐项恢复许可。
- 产品/批次各自测试允许、不允许、取消；取消不写，确认**当时**就 PUT `/mes/wm/warehouse-location/update-by-location-id`，不等外层表单保存。query 为 `locationId` 加所选一项 `allowItemMixing` 或 `allowBatchMixing`。从 `MesWmArea` 经 `/mes/wm/warehouse-area/page`（覆盖分页）或 `/get` 回读全部目标，核另一字段与对照库区未变；获准人员恢复并逐项复读。空库区、加载、批量写/读回失败、只查权限拒绝分别记录。不拿非授权库位做测试，不将全库区重设为一个值当作异构原值的恢复。
- 依据：`src/views/mes/wm/warehouse/index.vue:93–96,201–206`，`location/index.vue:93–96,125,205–216`、`location/LocationForm.vue:64–95,235–254`（后二者相对同仓库页目录）；`src/router/modules/remaining.ts:1264–1287`；`src/api/mes/wm/warehouse/location/index.ts:52–60`、`area/index.ts:27–40`；`MesWmWarehouseLocationController:97–105`、`MesWmWarehouseAreaServiceImpl:199–211`、`MesWmWarehouseAreaMapper:64–66`、`MesWmWarehouseAreaController:70–87`。

## 6. PMS 知识库详情侧栏｜NOT_TESTED

- 知识库列表 → 库详情 → 侧栏目录/文档。`PmsKnowledgeLibraryDetail`、`PmsKnowledgeFolderDetail`、`PmsKnowledgeDocumentDetail` 复用一父页面。修改为 `import type { ElTree }`，仅给树实例 ref 标注类型，无运行时弹框，取消/确认不适用。需 `pms:kb:library:query` 及库成员/内容读权；准备可见节点、空库和经批准的不可见节点对照。只读角色不需要文档写权。
- 切换目录/文档，核地址、当前内容、父级展开、选中高亮；刷新和返回后重新一致，首页无选中、空树不留下旧高亮。GET `/pms/kb/library/get`、`/pms/kb/folder/tree`、`/pms/kb/document-label/list`；目录/文档 `…/get` 带 `view=true`。成功读到详情后后端可登记浏览，**只读内容不等于无副作用**；授权须覆盖浏览记录。不新建、发布、删除、索引文档。树/详情加载、失败不可伪装空树；有菜单但无对象权限者不能取得受限正文或名称。同时核真实拒绝，不凭 UI 隐藏。
- 依据：`src/views/pms/kb/library/index.vue:239–242`、`src/router/modules/remaining.ts:695–731`、`src/views/pms/kb/document/index.vue:11–21,137–148,169–208,268–273`、`KnowledgeLibrarySidebar.vue:44–53,140,163–175`；`src/api/pms/kb/content/folder/index.ts:47–55`、`document/index.ts:76–81`；`PmsKnowledgeLibraryController:95–102`、`PmsKnowledgeFolderController:96–123`、`PmsKnowledgeDocumentController:111–127`、`PmsKnowledgeFolderServiceImpl:197–204`、`PmsKnowledgeDocumentServiceImpl:179–187`。

## 按卡解除阻塞（非秘密材料）

1. 环境/模块所有人：审批编号，隔离实例与租户别名、部署前后端提交、模块装配、实际角色菜单映射、操作窗口及有效期；明确外部通知/设备/模型等是否排除。
2. 身份保管人和数据所有人：给托管回执、可操作与对照角色别名、批准的对象范围、初态、预期及必要读回；不交密码、令牌、连接串、可登录账号或样本正文。
3. 写与附带写分别批准：短剧草稿、技能节点、BPM 一次性终止、告警处理、MES 全目标库位及恢复、PMS 浏览记录。列允许动作、负责人、恢复/保留要求及完成后读回。未授权的卡继续阻塞。取得材料只释放对应卡供独立执行，不自动通过；六卡实测后再按缺陷关闭条款复审。
