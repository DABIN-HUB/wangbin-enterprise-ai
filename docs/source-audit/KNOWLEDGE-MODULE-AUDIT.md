# 星核企业 AI 知识平台 — 知识库 / RAG 专项静态源码审查

- 阶段：T00-SOURCE-AUDIT / 任务书第 5 节
- 日期：2026-12-02（中国标准时间）
- 后端：`F:/ideaWorkSpace/wangbin-enterprise-ai`，输入 HEAD `d957cce0acec0d61e370a554de6ff415ca7bdf5c`，分支 `docs/t00-source-audit`
- 前端：`F:/ideaWorkSpace/wangbin-enterprise-ai-web`，输入 HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，分支 `main`
- 基线：同目录 `SOURCE-BASELINE-REPORT.md`，本地版本声明 `2026.11-jdk25-SNAPSHOT`，不是正式版本选型结论。
- 方法：只读工作树，核对 Controller、Service/Impl、Mapper/DO、VO、索引与解析实现、Agent/Session 调用方、配置/POM、SQL、前端 API 与页面、既有测试源码。未启动应用、没有调用接口、未连接数据库、未运行构建/测试或外部模型、未进行攻击验证；所有运行结论均为 `NOT_TESTED`。未改业务源码及 SQL。

## 1. 结论摘要

当前版本**同时存在两套知识系统**，不能把它们合并描述成已经实现企业级 RAG。汇总验证在相同 SHA 隔离快照完成 AI1/PMS 独立编译，`AiKnowledgeRankFusionTest` 9 个既有局部测试通过（见 `SOURCE-AUDIT-TEST-REPORT.md` TV-05/06/13），不证明实际文档、OCR、向量/外部引擎或授权运行通过。

1. `yudao-module-ai1-springai` 下的 `ai1/knowledge`：面向个人所有权及公开市场的 AI 知识库。真实具备导入去重、异步解析、分段、图片提取/OCR、向量索引、可选 Elasticsearch 全文索引、混合召回及重排、召回调试页、Agent 工具调用和引用登记；不是仅依赖 Spring AI。`AiModelServiceImpl.getOrCreateVectorStore` 实际选择 **SimpleVectorStore**，Qdrant、Redis、Milvus 只是可替代实现/注释选项。Docling/Elasticsearch 配置默认关闭，不能声称部署即支持所有处理模式。
2. `yudao-module-pms` 下的 `pms/kb`：面向人的协作知识库。已有库成员（用户/部门）、内容权限组、个人分组、文件夹、富文本及附件文档、标签、分享、收藏、评论、点赞、浏览、回收恢复和模板，是比 AI 个人库更贴近企业业务管理的候选基础。PMS 权限不能自动传递到 AI 检索，没有发现两套知识库之间的持久映射或 RAGFlow 集成。PMS 的关键字文档搜索是关系库查询，不是 AI 混合检索。
3. **推荐优先评估 PMS 作为唯一业务知识管理域**，把原 AI 知识库管理/解析/索引从 RAGFlow 路线的生产主链中隔离；保留现有模型、会话、工具装配、引用 UI、文件和 RBAC 基础，扩展企业权限、生命周期及 RAGFlow Adapter。不是再建一个完整的 PMS 克隆，也不是同时让 PMS、AI1、RAGFlow 各自拥有独立可编辑的业务知识库。
4. 两个 Maven 模块在当前默认 reactor 和 server 依赖中均被注释（`pom.xml:31,35`；`yudao-server/pom.xml:107,149`）。本地测试 SQL 有实际 DDL，但 `sql/` 各正式初始化脚本未找到这些知识业务表的 CREATE TABLE；仅看到部分字典/菜单静态数据。因此当前基线并非可直接运行的完整知识平台，数据库初始化与启用条件列为后续验证门槛。

## 2. 证据路径约定与状态口径

以下前缀是确切仓库相对路径宏，`前缀/文件:行号` 按此展开，不是虚构的类名路径。除 W 开头外均在后端。

| 前缀 | 实际路径 |
|---|---|
| A | `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1` |
| AC | `A/controller/admin/knowledge` |
| AK | `A/service/knowledge` |
| AD | `A/dal/dataobject/knowledge` |
| AM | `A/dal/mysql/knowledge` |
| AT | `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1` |
| AS | `yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql` |
| P | `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms` |
| PC | `P/controller/admin/kb` |
| PK | `P/service/kb` |
| PD | `P/dal/dataobject/kb` |
| PM | `P/dal/mysql/kb` |
| PS | `yudao-module-pms/src/test/resources/sql/create_tables.sql` |
| F | `yudao-framework` |
| I | `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra` |
| W | 前端仓库根 |
| WA | `W/src/api/ai1/knowledge` |
| WV | `W/src/views/ai1/knowledge` |
| WP | `W/src/views/pms/kb` |
| WQ | `W/src/api/pms/kb` |
| CFG | `yudao-server/src/main/resources/application.yaml` |

状态四选一，按任务书逐项登记；**完整实现**=在所述原生业务范围内有可追踪的静态实现链，不等于全企业需求满足或运行 PASS；**部分实现**=有基础、适用范围/接入/契约不足；**未实现**=限定搜索范围未找到目标能力实现；**未验证**=静态证据不足以判断。复用分类 `DIRECT_REUSE`（已有基础候选，仍须运行验证）、`EXTEND`（已有能力改造）、`SELF_DEVELOP`（业务或 Adapter 需新增）、`DO_NOT_DUPLICATE`（避免二次建设通用设施或引擎）。每项主分类一项；若完整实现但未来由 RAGFlow 接管，仍按现有源码状态而非推荐路线判定。5.5 五项为适配检查，不代表已完成接入。

### 2.1 审查统计（由下方 KB-01 至 KB-52 明细计数）

| 专项 | 项目数 | 完整实现 | 部分实现 | 未实现 | 未验证 |
|---|---:|---:|---:|---:|---:|
| 5.1 知识库管理 | 11 | 7 | 4 | 0 | 0 |
| 5.2 文档管理 | 16 | 12 | 2 | 2 | 0 |
| 5.3 RAG | 12 | 9 | 3 | 0 | 0 |
| 5.4 知识权限 | 8 | 1 | 6 | 0 | 1 |
| 5.5 适配评估 | 5 | 3 | 1 | 1 | 0 |
| 合计 | 52 | 32 | 16 | 3 | 1 |

主复用分类：`DIRECT_REUSE` 3 项、`EXTEND` 32 项、`SELF_DEVELOP` 3 项、`DO_NOT_DUPLICATE` 14 项（合计 52 项）。5.5 为适配检查，存在能力与前面部分检查有关联，不以此统计为独立功能数量。仅统计静态实施程度；52 项运行均 `NOT_TESTED`。

## 3. 知识库管理（任务书 5.1）

| ID | 状态 | 检查项 | 调用链、数据库、页面证据 | 缺口与复用 |
|---|---|---|---|---|
| KB-01 | 完整实现 | 创建 | `AC/AiKnowledgeController.java:67-71` → `AK/AiKnowledgeServiceImpl.java:68-73,171-197` → `AM/AiKnowledgeMapper.java` → `AD/AiKnowledgeDO.java:24-128`、AS:311-335；`WV/components/KnowledgeForm.vue:382-385` → `WA/index.ts:99-104`。PMS `PC/library/PmsKnowledgeLibraryController.java:71-76` → `PK/library/PmsKnowledgeLibraryServiceImpl.java:55-69`，建库、成员、模板，PS:312-343。 | EXTEND：业务建库候选 PMS；补企业归属及外部引擎映射。 |
| KB-02 | 完整实现 | 编辑 | `AC/AiKnowledgeController.java:73-78` → `AK/AiKnowledgeServiceImpl.java:76-93,96-110` → `AM/AiKnowledgeMapper.java:40-48`；模型/模式变化触发索引重建。PMS `PK/library/PmsKnowledgeLibraryServiceImpl.java:74-85` 管理员检查及公开转私有。 | EXTEND：业务元数据与引擎配置分离。 |
| KB-03 | 完整实现 | 删除 | `AC/AiKnowledgeController.java:95-100` → `AK/AiKnowledgeServiceImpl.java:115-130` 校验所有权/Agent 引用，清理文档、索引及图片；PMS `PK/library/PmsKnowledgeLibraryServiceImpl.java:89-111` → 回收站。`WV/my/index.vue:248`、`WP/library/index.vue:245-250`。 | EXTEND：业务回收、恢复及外部索引同步，保留引用策略。 |
| KB-04 | 部分实现 | 分类 | AI1 `AD/AiKnowledgeDO.java:36-128` 未见分类字段；PMS `PD/library/PmsKnowledgeGroupDO.java:29-49`、`PmsKnowledgeGroupRelationDO.java:28-50`；`PK/library/PmsKnowledgeGroupServiceImpl.java:56-120,197-258`；`WP/library/index.vue:299-307`。 | EXTEND：已有个人分组，不等于企业统一分类体系。 |
| KB-05 | 完整实现 | 用户关联 | AI1 建库从当前用户填 `userId`，默认不公开（`AK/AiKnowledgeServiceImpl.java:68-72`）；PMS 创建成员、成员表 `PD/library/PmsKnowledgeLibraryMemberDO.java:30-54`、`PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:163-208`。 | DIRECT_REUSE：身份及所有者/成员关系基础。 |
| KB-06 | 部分实现 | 企业关联 | `AD/AiKnowledgeDO.java:28` 继承 `TenantBaseDO`，AS:333；PMS 库 PS:326 有 `tenant_id`。 | EXTEND：租户≠集团/法人/跨企业成员，业务企业关系未形成。 |
| KB-07 | 部分实现 | 部门关联 | AI1 不含 `deptId`；PMS `PD/library/PmsKnowledgeLibraryMemberDO.java:48`、`PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:208-242,325-334` 支持部门成员；`WP/library/KnowledgeMemberForm.vue:119-120,175-177`。 | EXTEND：当前部门匹配，缺多企业、多部门及继承策略。 |
| KB-08 | 部分实现 | 知识库授权 | AI1 所有者/启用公开/管理控制台 `AK/AiKnowledgeServiceImpl.java:275-355`；PMS `PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:74-146,208-242` 读写管理创建者权限及成员配置。 | EXTEND：用 PMS 权限为候选，不等于企业/角色/文档+检索 ACL 联通。 |
| KB-09 | 完整实现 | 列表 | `AC/AiKnowledgeController.java:59-64,105-126,144-148` → `AM/AiKnowledgeMapper.java:21-37`；`WV/my/index.vue:175`、`market/index.vue:118`、`manager/index.vue:182`。PMS `PK/library/PmsKnowledgeLibraryServiceImpl.java:120-138`。 | DIRECT_REUSE：分页、列表、公开市场 UI 模式。 |
| KB-10 | 完整实现 | 状态 | AI1 `AD/AiKnowledgeDO.java:54,76,114`，`AK/AiKnowledgeServiceImpl.java:295-303` 上架校验已完成文档；PMS `P/enums/kb/content/PmsKnowledgeDocumentStatusEnum.java:19-33` 和 `PK/library/PmsKnowledgeLibraryServiceImpl.java:98-106`。 | EXTEND：区分启停/公开/业务发布/引擎索引就绪。 |
| KB-11 | 完整实现 | 管理页 | `WV/my/index.vue:175,214-256`、`manager/index.vue:125-133,182,209`、`market/index.vue:118`，`WV/components/KnowledgeForm.vue:4-6,354,382-385`；PMS `WP/library/index.vue:160-177,208,299-307`。 | EXTEND：合并为一套业务管理入口；AI1 检索配置 UI 可改造。 |

## 4. 文档管理（任务书 5.2）

| ID | 状态 | 检查项 | 调用链、数据库、页面证据 | 缺口与复用 |
|---|---|---|---|---|
| KB-12 | 完整实现 | 文件上传 | `WV/my/document/form/UploadStep.vue:13-37,93-109,168-205` → `W/src/components/UploadFile/src/useUpload.ts:12-13,26-65` → `I/controller/admin/file/FileController.java:46-55` → `I/service/file/FileServiceImpl.java:147-192`；之后 AI1 `create-list` 接收文件信息。PMS `WP/document/KnowledgeFileUploadForm.vue:11-13,95`。 | DO_NOT_DUPLICATE：复用 infra 上传，企业私有附件需授权。 |
| KB-13 | 完整实现 | 批量上传/导入 | `UploadStep.vue:23` 多文件；`WV/my/document/form/SplitStep.vue:496-511` → `WA/document/index.ts:153-160` → `AC/AiKnowledgeDocumentController.java:75-96` → `AK/AiKnowledgeDocumentServiceImpl.java:119-155,171-223`（Redis 锁、事务、逐文件结果及异步）。 | EXTEND：复用批量交互及任务反馈；PMS/RAGFlow 一次业务登记。 |
| KB-14 | 完整实现 | 文件存储 | `FileController.java`（I/controller/admin/file）:46-74 → `I/service/file/FileServiceImpl.java:115-139,147-192,272-317`；`I/framework/file/core/client/FileClientFactoryImpl.java:26-36`。AI1 `AD/AiKnowledgeDocumentDO.java:52` 存 URL；图片 `AK/AiKnowledgeDocumentImageServiceImpl.java:149` 走文件 API。 | DO_NOT_DUPLICATE：文件服务及存储适配，明确原件归属、授权下载与清理。 |
| KB-15 | 完整实现 | 预览 | `WV/my/document/KnowledgeDocumentPreview.vue:4-47,136` → `WA/document/index.ts:147` → `AC/AiKnowledgeDocumentController.java:65-72` → `AK/AiKnowledgeDocumentServiceImpl.java:543-590` 原文/Markdown/解析摘要；图片 `AC/AiKnowledgeDocumentImageController.java:41-55`。 | EXTEND：解析预览非所有 Office 原件忠实渲染证明；适配引擎结果及授权访问。 |
| KB-16 | 完整实现 | PDF 解析 | `AK/index/AiKnowledgeIndexServiceImpl.java:114-118,675-720,724-784` → `AK/index/parse/AiKnowledgeBuiltinParser.java:80-113,119-158`，Tika 文本/PDFBox 图片；Docling 客户端 `AK/index/parse/docling/AiKnowledgeDoclingClient.java:153,239-260`。解析数据 AS:342-365。 | DO_NOT_DUPLICATE：RAGFlow 路线由引擎实现，复杂版面准确性未测试。 |
| KB-17 | 完整实现 | Word 解析 | 同解析分派；`AiKnowledgeBuiltinParser.java:80-113,166-221`（AK/index/parse），Docling docx 显式映射；`AT/service/knowledge/index/parse/AiKnowledgeBuiltinParserTest.java:115`。 | DO_NOT_DUPLICATE：交给引擎；旧 doc/复杂表格效果未验。 |
| KB-18 | 部分实现 | Excel 解析 | Tika 文本通用解析，`AK/index/AiKnowledgeIndexServiceImpl.java:114-118` 有 xlsx/CSV Docling 映射，`AK/index/parse/AiKnowledgeBuiltinParser.java:80-83`；未见面向工作表、单元格公式、表结构的专门业务管线。 | DO_NOT_DUPLICATE：RAGFlow 原件解析；用真实复杂 Excel 做质量验收。 |
| KB-19 | 部分实现 | 图片 OCR | `WV/components/KnowledgeForm.vue:210-237`；`AK/index/AiKnowledgeIndexServiceImpl.java:724-790` Docling OCR/表格/图片选项，`AK/AiKnowledgeDocumentImageServiceImpl.java:168-222` OCR 模型抽图文字后入分段；内置文本模式不等于扫描页 OCR。CFG:293-307 默认外部能力关闭。 | DO_NOT_DUPLICATE：引擎 OCR；保留模型管理，验证图片/扫描 PDF/中文质量。 |
| KB-20 | 完整实现 | 分块 | `AC/AiKnowledgeChunkController.java:120-136` → `AK/index/AiKnowledgeIndexServiceImpl.java:301-331,517-564` → `AK/index/splitter/AiKnowledgeChunkSplitter.java:64-180,219-295` AUTO/DELIMITER/REGEX/SMART；`WV/my/document/form/SplitStep.vue:19-76,403-442`；AS:351-356,376-397。 | DO_NOT_DUPLICATE：生产采用 RAGFlow 分块，预览控件可复用。 |
| KB-21 | 完整实现 | 向量化 | `AK/index/AiKnowledgeIndexServiceImpl.java:352-365,429-448,471-473` → `A/service/model/AiModelServiceImpl.java:556-575` 按 Embedding 模型构造 VectorStore，写入分段向量并回填 vectorId。 | DO_NOT_DUPLICATE：RAGFlow 为唯一生产索引写入方。 |
| KB-22 | 完整实现 | 索引 | 同向量写入；`AK/index/elasticsearch/AiKnowledgeKeywordIndexer.java:167-231,390-461` 全文写入/重建，`AK/AiKnowledgeServiceImpl.java:134-154`；`WV/my/index.vue:237`。 | DO_NOT_DUPLICATE：向量、全文索引都由同一引擎管理；旧索引无需在生产重复写。 |
| KB-23 | 完整实现 | 文档删除 | `AC/AiKnowledgeDocumentController.java:125-139` → `AK/AiKnowledgeDocumentServiceImpl.java:459-498` → `AK/AiKnowledgeChunkServiceImpl.java:174-186`、`AK/index/AiKnowledgeIndexServiceImpl.java:393-404`。PMS `PK/content/PmsKnowledgeDocumentServiceImpl.java:110-120` 回收。 | EXTEND：外部引擎删除一致性、原件保留/清理、引用可用性；见 §7。 |
| KB-24 | 完整实现 | 重新解析/重切 | `WV/my/document/index.vue:319-347` → `AC/AiKnowledgeDocumentController.java:107-121` → `AK/AiKnowledgeDocumentServiceImpl.java:407-452` CAS 待处理；`AK/index/AiKnowledgeIndexService.java:45-48` → `AiKnowledgeIndexServiceImpl.java:209-257`。 | EXTEND：适配引擎重新处理及状态对账。 |
| KB-25 | 完整实现 | 文档状态 | `AD/AiKnowledgeDocumentDO.java:83-100` / AS:346-350；`AK/index/AiKnowledgeIndexServiceImpl.java:225-257`；`AC/AiKnowledgeDocumentController.java:56-62` → `AK/AiKnowledgeDocumentServiceImpl.java:602-604`；`WV/my/document/form/ProcessStep.vue:105-136` 定时轮询。 | EXTEND：解析状态之外补审核、发布、撤回、过期/归档。 |
| KB-26 | 未实现 | 文档版本 | `AD/AiKnowledgeDocumentDO.java:74-96` replaceDocumentId/处理快照，`AK/index/AiKnowledgeIndexServiceImpl.java:249-252,337-346` 是覆盖成功后删除旧记录；`PD/content/PmsKnowledgeDocumentDO.java:46-115` 无历史版本实体。 | SELF_DEVELOP：保留可审计原件版本、版本索引映射及生效状态；覆盖/回收不等于版本。 |
| KB-27 | 未实现 | 文档审核 | AI1 `AD/AiKnowledgeDocumentDO.java:83-100` 是处理状态；PMS `P/enums/kb/content/PmsKnowledgeDocumentStatusEnum.java:21-24` 草稿/正常/模板/回收站；未见知识文档审批发布链。 | SELF_DEVELOP：业务审核发布策略，优先利用现有 BPM 基础，未在本专项验证 BPM 集成。 |

### 4.1 导入、解析、分块、删除的实际顺序

- AI1：上传返回文件 URL → 导入预览/确认 (`AiKnowledgeDocumentServiceImpl.previewKnowledgeDocumentImport`, `createKnowledgeDocumentList`) → 校验 chunk rule、解析/计算哈希用于去重 → `AiKnowledgeDocumentLockRedisDAO` 保护库内导入，代理调用 `importDocuments` 在事务中复查去重及预期项、`documentMapper.insertBatch` → 提交后逐个 `processKnowledgeDocumentAsync(id,true)`（AK/AiKnowledgeDocumentServiceImpl.java:92-155,171-223,238-284）。来源可能是上传/远程文件；不能将 URL 当成已授权附件 ID。去重支持拒绝/跳过/覆盖，不是内容版本管理。
- 解析：`AiKnowledgeIndexServiceImpl.processKnowledgeDocument` 读库/文档，进入 PARSING/PROCESSING → `parseKnowledgeDocument` 通过 `AiKnowledgeParseCache` 执行解析，下载原文件并依配置选择内置或 Docling，Docling 不支持的后缀回落内置；`parse` 持久化 content、mdContent、哈希、页/表/元素/图片数量、parseSnapshot、engineMetadata（AK/index/AiKnowledgeIndexServiceImpl.java:209-295,667-790）。`AiKnowledgeDoclingClient.convertDocument` 提交异步 multipart 并轮询状态（AK/index/parse/docling/AiKnowledgeDoclingClient.java:38,153,260）。不含已验证的 OCR/所有格式准确率。
- 分块及索引：先清旧 chunk/索引，再 `AiKnowledgeChunkSplitter.split` 文本分块 → `AiKnowledgeChunkServiceImpl.createKnowledgeChunkList` 写关系库 → 图片图注及 OCR 生成图片 chunk → `indexKnowledgeChunkList` 向量写入、回填 ID、按模式写全文索引 → 完成或失败/清理（AK/index/AiKnowledgeIndexServiceImpl.java:301-365,429-448,253-257；AK/AiKnowledgeChunkServiceImpl.java:194-239）。全文写入异常与文档处理完成状态不完全等价。
- `replaceOldDocument` 新文档成功后删除旧文档，失败保留替换记录以重试；`rechunk` 用已有 parsed content，`reprocess` 再下载解析（AK/index/AiKnowledgeIndexServiceImpl.java:337-346；AK/AiKnowledgeDocumentServiceImpl.java:407-452）。
- PMS：`PmsKnowledgeDocumentController` 从登录人调用 `PmsKnowledgeDocumentServiceImpl.createDocument/updateDocument/getDocument`，结合库与内容权限校验后保存富文本/附件/目录和标签（PC/content/PmsKnowledgeDocumentController.java:79-133；PK/content/PmsKnowledgeDocumentServiceImpl.java:76-120,179-186）。回收服务管理库、文件夹和文档恢复/永久删除及过期回收清扫（PK/recycle/PmsKnowledgeRecycleServiceImpl.java:103-171,306-352）。未见这些动作触发 AI 文档解析索引或 RAGFlow；业务正常状态也不是索引就绪状态。

## 5. RAG 检索（任务书 5.3）

| ID | 状态 | 检查项 | 调用链、数据库、页面证据 | 缺口与复用 |
|---|---|---|---|---|
| KB-28 | 完整实现 | RAG 检索流程 | `WV/my/retrieval/index.vue:474-478` → `WA/chunk/index.ts:153` → `AC/AiKnowledgeChunkController.java:140-147` → `AK/search/AiKnowledgeSearchServiceImpl.java:127-280` 召回、DB 复核、融合、重排、组装。Agent 工具亦调用此服务。 | EXTEND：业务检索入口及响应契约保留思路，底层换引擎。 |
| KB-29 | 完整实现 | Embedding | `AK/AiKnowledgeServiceImpl.java:171-180` 校验类型 → `A/service/model/AiModelServiceImpl.java:556-575` 构造 EmbeddingModel/VectorStore → `AK/index/AiKnowledgeIndexServiceImpl.java:429-448`。 | DIRECT_REUSE：模型管理/类型校验，不另建模型配置中心；引擎模型同步待定。 |
| KB-30 | 部分实现 | 向量数据库 | `A/service/model/AiModelServiceImpl.java:556-575` 当前 SimpleVectorStore；AI POM:186-206 引入 Qdrant/Redis/Milvus，其他返回路径被注释；CFG:148-158。 | DO_NOT_DUPLICATE：不能将依赖计为生产分布式向量库，RAGFlow 管理引擎存储。 |
| KB-31 | 完整实现 | 混合检索 | `AK/search/AiKnowledgeSearchServiceImpl.java:143-231` Hybrid 两路召回、融合/降级；`AK/search/fusion/AiKnowledgeRankFusion.java:35-101` RRF、加权融合；CFG:306-307 必须启用全文。 | DO_NOT_DUPLICATE：交给 RAGFlow；引擎质量、分数语义待验。 |
| KB-32 | 完整实现 | 关键词检索 | `AK/search/AiKnowledgeSearchServiceImpl.java:161,324-337` → `AK/index/elasticsearch/AiKnowledgeKeywordIndexer.java:323-356`；PMS `PK/content/PmsKnowledgeDocumentServiceImpl.java:277-292` 独立文档分页搜索。 | DO_NOT_DUPLICATE：RAG 全文走引擎；PMS 元数据搜索不需替换。 |
| KB-33 | 完整实现 | Reranker | `AK/AiKnowledgeServiceImpl.java:203-213` 校验重排模型；`AK/search/AiKnowledgeSearchServiceImpl.java:242-279,530-583` → `A/service/model/AiModelServiceImpl.java:504-515`；`WV/my/retrieval/index.vue:71,474-478`。 | DO_NOT_DUPLICATE：生产重排由引擎，现有模型配置和 UI 可适配。 |
| KB-34 | 完整实现 | Top K | `AD/AiKnowledgeDO.java:142-170`、`AK/search/AiKnowledgeSearchServiceImpl.java:113-143,242-279`；`AT/service/knowledge/AiKnowledgeVectorFlowTest.java:167`。 | EXTEND：保持参数语义，区分候选数、每库 K 和全局 K。 |
| KB-35 | 完整实现 | 相似度阈值 | `AD/AiKnowledgeDO.java:146` → `AK/search/AiKnowledgeSearchServiceImpl.java:337-344`，阈值用于向量召回而非关键词；`AT/service/knowledge/AiKnowledgeVectorFlowTest.java:156`。 | EXTEND：不同引擎/模型分数不可直接复用同阈值。 |
| KB-36 | 完整实现 | Chunk 管理 | `AC/AiKnowledgeChunkController.java:46-116` → `AK/AiKnowledgeChunkServiceImpl.java:60-239` → `AM/AiKnowledgeChunkMapper.java:22-86` / AS:376-397；`WV/my/chunk/index.vue:142,172,183` & `KnowledgeChunkForm.vue:81,97-100`。 | EXTEND：引擎 chunk 为处理结果，不再双写关系库分段；保留只读调试/受控编辑 UX。 |
| KB-37 | 部分实现 | 引用来源 | `A/tool/knowledge/AiKnowledgeSearchToolProvider.java:215-245` → `A/service/session/runtime/AiSessionMessagePartBuffer.java:260-265,343-352` → `AiSessionStreamRuntime.java:1214` 持久化 chunkIds；`A/service/session/AiSessionMessageServiceImpl.java:243-266` 重读关联；`W/src/views/ai1/session/components/SessionMessageSources.vue:128-132,191-224` 展示。 | EXTEND：可显示引用，但缺稳定业务文档版本/位置、引擎 ID、历史引用授权与快照政策。 |
| KB-38 | 完整实现 | 知识库与 Chat/Agent 绑定 | `W/src/views/ai1/agent/AgentForm.vue:195-207` → `A/service/agent/AiAgentServiceImpl.java:398-399,438,476` → `A/dal/dataobject/agent/AiAgentDO.java:157` 等绑定字段 → `A/service/session/runtime/AiSessionStreamRuntime.java:945-984,1006` 装配工具流式调用。 | EXTEND：复用 Agent 与会话编排，绑定统一业务库而非旧向量库。 |
| KB-39 | 部分实现 | 多知识库检索 | `A/tool/knowledge/AiKnowledgeSearchToolProvider.java:123-131,161-196,204-245` 求授权绑定集合、分别检索、合并按分数排序并去重/截断。 | EXTEND：有多库检索，不是跨异构模型分数校准、全局重排、企业语义路由或集团授权。 |

### 5.1 Chat 到检索的真实调用链

此版本使用 Agent 工具式 RAG，不是每次发聊天消息都固定执行向量搜索：

`AgentForm.vue` 配置 `knowledgeEnabled/knowledgeBaseIds` → `AiAgentServiceImpl` 绑定验证 → `AiAgentDO` → `AiSessionStreamRuntime` 根据 `AiToolProvider` 集合组装工具（945-984） → `AiKnowledgeSearchToolProvider.getToolCallbacks/getAuthorizedKnowledges` 获取当前调用人可用库（90-131） → 模型决定是否调用 `knowledge_search` → 当前上下文授权范围内逐库 `AiKnowledgeSearchServiceImpl.searchKnowledgeChunk` → `searchVector` / `searchKeyword` → `loadValidChunks`（377-397）重读关系库，过滤无效分段及未完成文档 → `AiKnowledgeRankFusion` / `rerank` → `buildItems/fillNeighbors/fillImages`（429-529）→ 结构化引用登记（239-245）→ `AiSessionStreamRuntime`（1214）保存 chunkIds 及消息 parts → SessionMessageSources 展示来源。

跨库检索按各库 Top K 召回后对分数合并，而不是天然具有全局可比分数。检索失败/未命中返回明确的工具反馈（ToolProvider:204-209）；后续应明确无授权、无命中、引擎不可用的业务策略，不应把它们都当正常无答案。当前引用持久化是 ID 与消息记录，不是独立不可变版本化证据库。

## 6. 知识权限（任务书 5.4，防御性评估）

| ID | 状态 | 检查项 | 源码证据与实有控制 | 缺口与复用 |
|---|---|---|---|---|
| KB-40 | 完整实现 | 访问其他用户知识库 | AI1 `AK/AiKnowledgeServiceImpl.java:275-291,306-355` 公开启用/所有者/管理读取策略；PMS `PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:74-146`。 | EXTEND：公开政策与部门/企业分享应明确授权，不直接迁移个人库市场规则。 |
| KB-41 | 部分实现 | 企业隔离 | AS:333,372,395,417，PS:326,341,359,383 等 tenant_id；租户拦截器与索引查询范围见 §6.1。 | EXTEND：租户隔离基础非已证明全链租户隔离；企业/集团层另行设计。 |
| KB-42 | 部分实现 | 部门隔离 | PMS 成员表及内容成员部 `deptId`，`PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:325-334`、`PK/content/PmsKnowledgeContentPermissionServiceImpl.java:195-235,237-302`；AI1 未对应部门权限。 | EXTEND：多部门与部门继承、检索 scope 联动。 |
| KB-43 | 部分实现 | 文档独立授权 | PMS `PD/content/PmsKnowledgeDocumentDO.java:58` 关联 `permissionId`，`PmsKnowledgeContentPermissionDO.java:35-45`、`PmsKnowledgeContentPermissionMemberDO.java:36-54`，`PK/content/PmsKnowledgeDocumentServiceImpl.java:179-186` 读权限；`WP/document/KnowledgeContentPermissionForm.vue:190-201,256-267`。 | EXTEND：已有内容 ACL，不与 AI1/RAGFlow 同步，缺企业/角色/版本粒度。 |
| KB-44 | 部分实现 | 检索权限过滤 | `A/tool/knowledge/AiKnowledgeSearchToolProvider.java:123-131,161-196` 执行时获可用库；`AK/search/AiKnowledgeSearchServiceImpl.java:337-344,377-397` 库/分段状态及文档完成复核；PMS 文档搜索 `PK/content/PmsKnowledgeDocumentServiceImpl.java:277-292` 可读库与 permissionIds。 | EXTEND：企业文档级授权需检索前确定 scope，检索后复核，覆盖邻居/图片/引用。 |
| KB-45 | 部分实现 | 删除同步索引 | `AK/AiKnowledgeDocumentServiceImpl.java:491-498` → `AK/AiKnowledgeChunkServiceImpl.java:174-186` → `AK/index/AiKnowledgeIndexServiceImpl.java:393-404,457-468`；数据库状态二次过滤减少失效结果。 | EXTEND：关系库事务与外部索引非同一原子事务；应有一致性修复、重试及对账，不能保证外部索引即时物理删除。 |
| KB-46 | 部分实现 | 权限撤销实时生效 | PMS `PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:208-242,261-275` 替换成员/退出，`PK/content/PmsKnowledgeContentPermissionServiceImpl.java:303-354` 更新权限；AI1 tool 执行重新计算可用库（123-131,161-196）。 | EXTEND：历史已生成正文、已加载引用、既有任务、文件 URL 缓存及外部索引的即时撤权未闭环。 |
| KB-47 | 未验证 | 直接 API 的访问控制完整性 | AI1 Controller 有 owner/readable 校验与个别管理 RBAC；PMS `PC/content/PmsKnowledgeDocumentController.java:79-133`、`PC/content/PmsKnowledgeContentPermissionController.java:51-67` 具 RBAC 与 Service ACL。 | EXTEND：本轮无运行验证，不能判定没有越权；仅列防御性检查边界，见 §6.1。 |

### 6.1 安全边界与后续验收要求

- 认证/授权基础：`F/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/config/YudaoTenantAutoConfiguration.java:75-77,87-116` 注册 SQL 拦截器、上下文和安全过滤器；`.../tenant/core/db/TenantDatabaseInterceptor.java:41-81` 的判断不是单纯看是否继承 TenantBaseDO，已知表未标忽略亦受租户规则处理。`.../tenant/core/db/TenantBaseDO.java:14-19` 显式字段；`F/yudao-spring-boot-starter-mybatis/src/main/java/cn/iocoder/yudao/framework/mybatis/core/dataobject/BaseDO.java:24-54` 有审计时间、创建者及逻辑删除。文档/图片/PMS 多个 DO 继承 BaseDO 而 SQL fixture 有 tenant_id，不能仅凭继承断言没有租户过滤，也不能仅凭字段断言安全。部署配置 CFG:387-394 启用租户，实际 MyBatis、身份传播、异步任务及外部索引范围尚未验证。
- AI1 个人入口：`AiKnowledgeController` 用登录人和读/所有者判断；管理分页及公开状态有 `@PreAuthorize`（146,155）。文档、分段、图片和检索测试端点在 Controller 有父知识库所有权校验，批量文档操作也通过 Controller 的批校验（AC/AiKnowledgeDocumentController.java:40-169；AC/AiKnowledgeChunkController.java:46-147；AC/AiKnowledgeDocumentImageController.java:41-55）。不能将前端隐藏按钮替代服务端授权。需要确保所有未来 Adapter、任务、内部调用共享统一授权边界，而非依赖某个 UI/Controller 做过检查。
- AI1 检索实际使用存储范围和数据库状态复核。`AiKnowledgeKeywordIndexer.java`（AK/index/elasticsearch）:40,230-231,354-356 按共享索引的租户与知识库范围写/查；向量写入元数据、向量召回和关系库复核见 §5。该设计不是独立文档 ACL。应在任何模型上下文组装前由业务中台确定授权文档范围，并对命中内容、相邻段/图片、引用与历史查看统一复核。
- PMS：库成员读/写/管理与内容权限级别是独立业务授权，`PmsKnowledgeLibraryMemberServiceImpl` 和 `PmsKnowledgeContentPermissionServiceImpl` 提供复用候选；当前以单个部门身份为基础，个人成员优先；不等于集团/多部门/角色型 ACL。还应复核现有显式分享策略是否适合企业密级和跨企业分享，禁用或限制与企业策略不符的开放分享。
- 历史会话：已有会话归属检查和引用重读（`A/service/session/AiSessionMessageServiceImpl.java:184-206,243-266`）。历史引用及已经进入消息/模型上下文的内容不是可通过简单删除索引撤销的对象。应明确历史留存、不同权限下的展示及审计政策，不声称撤权可逆地收回全部已披露内容。
- 文件访问：`I/controller/admin/file/FileController.java:59-74,103-108` 提供文件和预签名相关入口；`I/service/file/FileServiceImpl.java:272-293` 支持签名 URL。企业文档预览/下载/解析任务应绑定授权业务记录、受控文件凭证及短期 URLs；源文件、解析结果、图片、缓存均需统一安全策略。不要将通用文件路径直接当业务读取权限。

### 6.2 风险登记（静态，非攻击验证）

| 等级 | 风险 | 依据 | 正式启用前的防御性门槛 |
|---|---|---|---|
| 高 | 业务文档权限与 RAG 未贯通 | PMS ACL、AI1 owner/public 和 RAG 检索是独立域 | 统一业务授权服务及可审计 scope，任何检索、引用、下载均沿用当前调用人范围。 |
| 高 | 撤权/删除及索引外部状态一致性 | `AiKnowledgeIndexServiceImpl:393-404,457-468` 与 `AiKnowledgeKeywordIndexer:261-301` 外部副作用；PMS 回收独立 | 业务撤权先停止可见性，外部操作可靠投递、幂等和对账，失败报警；验证后台任务与跨租户上下文。 |
| 高 | 上线配置/SQL 尚未齐全 | 根/server POM 注释；知识 DDL 在测试资源；Docling/ES 默认关闭 | 在独立测试环境完成依赖、生产 DDL 来源、必要服务、真实文档及权限验收；不把 fixture 当生产迁移。 |
| 高 | 原件/解析数据/引用安全边界不统一 | AI1 文档 URL、图片 URL、会话 chunkIds；PMS 独立附件与分享 | 统一身份、下载与引用授权；配置脱敏；验证缺失/撤销授权时均不披露正文。 |
| 中 | 检索质量、处理任务及索引状态不一致 | 可选全文、向量存储当前 SimpleVectorStore、异常降级、异步状态 | 真实规模/复合文档、故障恢复与检索准确性基准；生产引擎选择及容量验证。 |

本节仅给代码责任边界和修复/验收目标，不提供越权请求、攻击复现、漏洞利用或指向其他环境的操作。所有安全运行结果 `NOT_TESTED`。

## 7. RAGFlow 接入适配（任务书 5.5）

| ID | 状态 | 适配检查项 | 现有证据及判断 | 缺口与复用 |
|---|---|---|---|---|
| KB-48 | 完整实现 | 原知识库管理页面 | AI1 私有/公开/管理页、PMS 库成员和分组页面（KB-01、04、08、11）。 | EXTEND：优先选 PMS 业务页面，保留 AI1 检索设置及调试控件作参考，不并行两套可编辑库。 |
| KB-49 | 完整实现 | 原文档管理 | PMS 文件夹、富文本、文件、内容权限和回收；AI1 处理、分段、预览、状态 UI（§4）。 | EXTEND：PMS 业务管理 + infra 原件；AI1 处理列表 UI 转引擎适配，禁止双中心。 |
| KB-50 | 完整实现 | 原索引及替换边界 | `AK/index/AiKnowledgeIndexServiceImpl.java:352-477`、`AK/index/elasticsearch/AiKnowledgeKeywordIndexer.java:167-231,390-461`。 | DO_NOT_DUPLICATE：RAGFlow 接管解析、分块、向量/全文索引及引擎检索；原实现不再作为生产同一文档的并发管线。 |
| KB-51 | 未实现 | RAGFlow Adapter | 全仓 `git grep` 对跟踪的 `*.java/*.xml/*.yaml/*.yml/*.sql` 检索 `ragflow`（忽略大小写）无结果；现有界面为 `AiKnowledgeIndexService`/`AiKnowledgeSearchService`，不是 RAGFlow 适配器。 | SELF_DEVELOP：统一业务库/文档标识与外部 Dataset/Document/任务/引用契约，错误处理、权限及可靠同步。 |
| KB-52 | 部分实现 | 两套知识库重复维护控制 | 存在 AI1 `ai1_knowledge*` 和 PMS `pms_knowledge*` 独立 DO/Mapper/Controller/API/页面及测试 SQL，未找到同步映射；§1、§8。 | EXTEND：选定业务权威域并限制旧入口，RAGFlow 仅处理投影；不再自建第二套 RAG 引擎。 |

### 7.1 分工建议（未决策、未冻结）

| 能力 | 业务中台（建议） | RAGFlow（目标职责，版本/接口待实证） | 原生 AI1 处理 |
|---|---|---|---|
| 集团/企业/部门/用户、ACL | 业务身份与授权的权威来源；PMS 成员/内容权限及 system/tenant 基础扩展 | 仅接受经权限决策的 Dataset/Document 范围及必要安全隔离策略 | owner/public 不能替代企业 ACL |
| 知识库及文档生命周期 | PMS 候选库/文档/标签/文件夹/回收；补密级、版本、审核、发布、归档及撤权 | 只存处理、检索所需投影；按业务有效状态同步 | 停止以独立 AI1 库 CRUD 作为第二业务入口 |
| 原件存储 | infra 现有文件服务，按业务版本关联及授权 | 处理所需可控原件输入及解析结果 | 不重复存业务权威原件 |
| 解析 OCR、切块、向量化、索引及重排 | 审核/提交任务、采集状态、质量验证、监控和对账 | 目标处理及检索引擎 | 不继续为同文档运行原 Docling/Tika、VectorStore、ES 全套管线 |
| 检索及路由 | 识别业务范围并做授权，适配多库请求、无结果与失败策略、引用授权复核 | 执行授权范围内的召回与排序 | `AiKnowledgeSearchService` 契约和 `AiKnowledgeSearchToolProvider` 编排可作为改造入口 |
| 模型/对话/引用 | 保留模型供应商管理及 Agent/Session 运行基础，统一安全上下文与用户可见证据 | 引擎 embedding/rerank 配置、命中及来源信息 | 保留现有引用 UI/登记机制，扩展为业务版本关联 |

建议调用边界（只作分工示意，不是 API 设计）：

```text
PMS候选业务知识域 + 企业ACL + infra原件
                │ 已批准业务文档/版本 + 可靠任务及状态对账
                ▼
           RAGFlow Adapter ─── RAGFlow（Dataset/Document/处理/检索）
                ▲
当前用户 → Agent/Session → 业务权限与知识路由 → 授权范围内检索
                │
                └→ 引用/答案登记、展示与复核
```

必须确认每个业务文档版本的外部投影、期望状态、实际处理状态、失败状态和删除状态，而不是把本地完成直接等同于 RAGFlow 成功。RAGFlow 数据集粒度（企业/知识库/密级等）、文档级过滤及权限撤销能力、可否稳定引用页/块、异步任务协议、模型配置、容量、部署版本一律 `NOT_VERIFIED`：本次未获得固定 RAGFlow 版本/源码/运行实例，不对实际 API 或产品特性作未经核验承诺。若后续实证某种引擎粒度不能保证授权检索，必须调整隔离策略或阻止上线，不允许仅依赖前端或最终回答过滤。严禁在本阶段开发 Adapter、创建业务表、替换引擎或冻结 schema。

## 8. 数据持久化、接口和页面盘点

### 8.1 SQL 与实体关系（实际存在的是测试 DDL）

检查 `sql/` 19 个正式初始化及 Quartz/辅助脚本（含 9 个数据库方言初始化）。搜索 `CREATE TABLE` 与 `ai1_knowledge*` / `pms_knowledge*` 组合未找到业务 DDL；扩展搜索捕获字典等静态记录，不能算表。对应真实测试 DDL 如下。正式部署补齐方案和生产索引需另行审查；没有访问数据库。AS 四核心表主键 id、tenant_id、deleted、审计字段齐全，所列 AI1 fixture 表定义无额外唯一索引/外键/普通索引声明。PMS 表同样含 id、tenant_id、deleted 与审计字段；部分互动/回收/分组表有普通索引。Mapper 命名与其 DO 对应（AM、PM）。

| 表 | 测试 SQL 行 | 主要业务关联/字段 | 实际使用 Mapper/Service |
|---|---|---|---|
| ai1_knowledge | AS:311-335 | user_id, status, public_status, embedding/rerank/ocr_model_id, search_index_status, search/parse/dedup_config | AM/AiKnowledgeMapper.java / AK/AiKnowledgeServiceImpl.java |
| ai1_knowledge_document | AS:337-374 | knowledge_id, url, content, md_content, process_status, process_metadata, chunk_rule, content_hash, replace_document_id | AM/AiKnowledgeDocumentMapper.java / AK/AiKnowledgeDocumentServiceImpl.java |
| ai1_knowledge_chunk | AS:376-397 | knowledge_id, document_id, content, vector_id, tokens, status, sort, content_hash, source | AM/AiKnowledgeChunkMapper.java / AK/AiKnowledgeChunkServiceImpl.java |
| ai1_knowledge_document_image | AS:399-419 | knowledge_id, document_id, chunk_id, page_no, caption, ocr_text, url | AM/AiKnowledgeDocumentImageMapper.java / AK/AiKnowledgeDocumentImageServiceImpl.java |
| pms_knowledge_library | PS:312-328 | name, open_status, status, delete_user_id/time | PM/library/PmsKnowledgeLibraryMapper.java / PK/library/PmsKnowledgeLibraryServiceImpl.java |
| pms_knowledge_library_member | PS:330-343 | library_id, user_id 或 dept_id, level | PM/library/PmsKnowledgeLibraryMemberMapper.java / PK/library/PmsKnowledgeLibraryMemberServiceImpl.java |
| pms_knowledge_folder | PS:345-361 | library_id, parent_id, permission_id, status | PM/content/PmsKnowledgeFolderMapper.java / PK/content/PmsKnowledgeFolderServiceImpl.java |
| pms_knowledge_document | PS:363-385 | library_id, folder_id, parent_id, permission_id, type, content, label_ids, status | PM/content/PmsKnowledgeDocumentMapper.java / PK/content/PmsKnowledgeDocumentServiceImpl.java |
| pms_knowledge_content_permission / _member | PS:387-414 | library_id, open_status, open_level / permission_id, user_id, dept_id, level | PM/content/PmsKnowledgeContentPermissionMapper.java、PmsKnowledgeContentPermissionMemberMapper.java / PK/content/PmsKnowledgeContentPermissionServiceImpl.java |
| pms_knowledge_library_template | PS:44 起 | name, description, documents, status, sort | PM/library/PmsKnowledgeLibraryTemplateMapper.java / PK/library/PmsKnowledgeLibraryTemplateServiceImpl.java |
| pms_knowledge_document_comment | PS:416-430 | document_id, user_id, main_id, reply_user_id, content | PM/interaction/PmsKnowledgeDocumentCommentMapper.java / PK/interaction/PmsKnowledgeDocumentCommentServiceImpl.java |
| pms_knowledge_recycle_record | PS:432-455 | library_id, type, entity_id, delete_user_id, delete_time；4 个普通索引 | PM/recycle/PmsKnowledgeRecycleRecordMapper.java / PK/recycle/PmsKnowledgeRecycleServiceImpl.java |
| pms_knowledge_favorite | PS:457-480 | library_id, type, entity_id, user_id；5 个普通索引 | PM/interaction/PmsKnowledgeFavoriteMapper.java / PK/interaction/PmsKnowledgeFavoriteServiceImpl.java |
| pms_knowledge_document_like | PS:482-497 | document_id, user_id；2 个普通索引 | PM/interaction/PmsKnowledgeDocumentLikeMapper.java / PK/interaction/PmsKnowledgeDocumentLikeServiceImpl.java |
| pms_knowledge_view_record | PS:499-520 | library_id, type, entity_id, user_id；4 个普通索引 | PM/interaction/PmsKnowledgeViewRecordMapper.java / PK/interaction/PmsKnowledgeViewRecordServiceImpl.java |
| pms_knowledge_document_share | PS:522-540 | document_id, share_user_ids, token, status, close_user_id/time；普通索引 | PM/interaction/PmsKnowledgeDocumentShareMapper.java / PK/interaction/PmsKnowledgeDocumentShareServiceImpl.java |
| pms_knowledge_document_label | PS:542-553 | name, color | PM/content/PmsKnowledgeDocumentLabelMapper.java / PK/content/PmsKnowledgeDocumentLabelServiceImpl.java |
| pms_knowledge_group / _group_relation | PS:555-593 | user_id, name, sort, type；user_id, group_id, library_id, sort；普通索引 | PM/library/PmsKnowledgeGroupMapper.java、PmsKnowledgeGroupRelationMapper.java / PK/library/PmsKnowledgeGroupServiceImpl.java |

上述关联为代码中的逻辑关联，非已核验物理外键。Agent 绑定和消息引用另有 `A/dal/dataobject/agent/AiAgentDO.java:157`、`A/dal/dataobject/session/AiSessionMessageDO.java:78-83`（JSON chunkIds），不能与 PMS permissionId 自动关联。测试 SQL 是初始化 fixture；索引性能/唯一性及生产 DDL 完整性 `NOT_VERIFIED`。

### 8.2 AI1 实际 API 清单（四个 Controller 的 33 个路由：11 + 12 + 9 + 1）

以下为 Controller 相对路径，实际管理路由由框架统一 admin 前缀装配（`F/yudao-spring-boot-starter-web/src/main/java/cn/iocoder/yudao/framework/web/config/YudaoWebAutoConfiguration.java:49-74`）。`CommonResult<T>` 对应 `code/msg/data`（`F/yudao-common/src/main/java/cn/iocoder/yudao/framework/common/pojo/CommonResult.java:20-37`）。列表 PageResult，创建 Long 或批次响应，修改/删除 Boolean；请求体为 Controller 指定 VO（`AC/vo`）。表中前缀与子路径拼接；仅管理权限列明显式 RBAC，其他标明实际业务校验，不代表匿名可访问。

| Controller/前缀及行 | Method / 子路径 | 请求及响应概要 | 权限边界 / 前端 API |
|---|---|---|---|
| AiKnowledgeController `/ai1/knowledge` :59-78 | GET my-page; POST create-my; PUT update-my | PageReqVO→Page<RespVO>；SaveReqVO→Long/Boolean | 登录人/本人；WA/index.ts:84,99,104 |
| 同上 :80-100 | PUT update-search-config; POST rebuild-index; DELETE delete-my | UpdateSearchConfigReqVO 或 id→Boolean | 本人；WA/index.ts:117,126,131 |
| 同上 :105-126 | GET market-page; GET simple-list | PageReqVO→Page；无参→列表 | 公开启用/可用；WA/index.ts:89,136 |
| 同上 :133-159 | GET get; GET page; PUT update-public-status | id / PageReqVO / id+publicStatus→RespVO/Page/Boolean | readable/ai1:knowledge:query/update；WA/index.ts:79,94,109 |
| AiKnowledgeDocumentController `/ai1/knowledge/document` :40-72 | GET page; GET get; GET get-process-list; GET preview | PageReqVO、id、ids、id+type→文档页/详情/状态列表/PreviewRespVO | 所属库；WA/document/index.ts:126-147 |
| 同上 :75-96 | POST import-preview; POST create; POST create-list | ImportPreviewReqVO→List；CreateReqVO→Long；CreateListReqVO→CreateListRespVO | 所属库；WA/document/index.ts:155,160；单文件后台入口复用批量，当前 TS 未单列 create |
| 同上 :99-121 | PUT update; POST rechunk; POST reprocess | UpdateReqVO/id/ids→Boolean | 所属库；WA/document/index.ts:165-176 |
| 同上 :125-139 | DELETE delete; DELETE delete-list | id/ids→Boolean | 所属库；WA/document/index.ts:183-189 |
| AiKnowledgeChunkController `/ai1/knowledge/chunk` :46-68 | GET get; GET page | id/ChunkPageReqVO→ChunkRespVO/Page | 所属库；WA/chunk/index.ts:107,112 |
| 同上 :72-116 | POST create; PUT update; PUT update-status; DELETE delete | ChunkSaveReqVO/ChunkUpdateStatusReqVO/id→Long/Boolean | 所属库；WA/chunk/index.ts:117-132 |
| 同上 :120-147 | POST split; POST split-estimate; POST search | ChunkSplitReqVO/ChunkSearchReqVO→分段列表/估算/SearchRespVO | 所属库；WA/chunk/index.ts:139-161 |
| AiKnowledgeDocumentImageController `/ai1/knowledge/document-image` :41-55 | GET list | documentId→图片列表 | 所属库；WA/document/index.ts:198-199 |

### 8.3 PMS 业务 API + 真实 UI 对应

下述路由均以 `/pms/kb/` 为前缀，控制器位于 PC 下，除特别说明主要采用 `pms:kb:library:query/create/update/delete` 服务端 RBAC；成员和内容是否可见仍由对应业务 Service 计算，而非仅菜单权限。

| 业务 | Controller/行与路由 | 对应 Service/前端 |
|---|---|---|
| 库 | `library/PmsKnowledgeLibraryController.java:71-108` library/create,update,delete,get,page | `PK/library/PmsKnowledgeLibraryServiceImpl.java:55-138`；`WQ/library/index.ts:39-67`；`WP/library/index.vue:160-177,208,250` |
| 成员 | `library/PmsKnowledgeLibraryMemberController.java:53-74` library-member/list,update-list,exit | `PK/library/PmsKnowledgeLibraryMemberServiceImpl.java:201-275`；`WQ/library/member/index.ts:23-37`；`WP/library/KnowledgeMemberForm.vue:119,175` |
| 分组 | `library/PmsKnowledgeGroupController.java:44-101` group/create,update,update-sort,delete,list,get,move | `PK/library/PmsKnowledgeGroupServiceImpl.java:56-120,197-258`；`WQ/library/group/index.ts:20-51`；`WP/library/index.vue:299-307` |
| 模板 | `library/PmsKnowledgeLibraryTemplateController.java:47-95` library-template/create,update,delete,get,simple-list,page | template 独立权限字符串；`WQ/library/template/index.ts:27-54`、`WQ/library/index.ts:49-51`；`WP/library-template/index.vue` |
| 文件夹 | `content/PmsKnowledgeFolderController.java:64-117` folder/create,update,delete,move,get,tree | `PK/content/PmsKnowledgeFolderServiceImpl.java`；`WQ/content/folder/index.ts:48-74`；`WP/document/KnowledgeFolderForm.vue`、`KnowledgeLibrarySidebar.vue` |
| 文档 | `content/PmsKnowledgeDocumentController.java:79-133` document/create,update,delete,move,get,search-page | `PK/content/PmsKnowledgeDocumentServiceImpl.java:76-186,277-292`；`WQ/content/document/index.ts:77-107`；`WP/document/KnowledgeFileUploadForm.vue:95`、`KnowledgeDocumentDetail.vue`；`WP/search/index.vue:125` |
| 内容 ACL | `content/PmsKnowledgeContentPermissionController.java:51-67` content-permission/get,update | `PK/content/PmsKnowledgeContentPermissionServiceImpl.java:127-354`；`WQ/content/permission/index.ts:25-34`；`WP/document/KnowledgeContentPermissionForm.vue:190-267` |
| 标签 | `content/PmsKnowledgeDocumentLabelController.java:58-104` document-label/create,update,delete,get,list,document-page | `WQ/content/document/label/index.ts:13-43`；`WP/label/KnowledgeLabelForm.vue`、`KnowledgeLabelManageDialog.vue` |
| 回收 | `recycle/PmsKnowledgeRecycleController.java:52-105` recycle/library-list,content-list,content-detail,content-preview,restore,permanent-delete | `PK/recycle/PmsKnowledgeRecycleServiceImpl.java:103-352`；`WQ/recycle/index.ts:42-77`；`WP/recycle/index.vue`、`WP/document/KnowledgeRecyclePanel.vue` |
| 评论/点赞/收藏/历史 | `interaction/PmsKnowledgeDocumentCommentController.java:51-71` document-comment；`PmsKnowledgeDocumentLikeController.java:29-42` document-like；`PmsKnowledgeFavoriteController.java:40-72` favorite；`PmsKnowledgeViewRecordController.java:29-33` view-record | `WQ/interaction/comment/index.ts:18-32`、`like/index.ts:4-10`、`favorite/index.ts:5-25`、`view-record/index.ts:12-14`；`WP/document/KnowledgeDocumentComment.vue`，`WP/favorite/index.vue`、`WP/recent/index.vue` |
| 分享 | `interaction/PmsKnowledgeDocumentShareController.java:47-89` document-share/open,update-member-list,close,get,get-by-token | `WQ/interaction/share/index.ts:27-58`；`WP/document/KnowledgeDocumentShareDialog.vue`、`WP/document/share/index.vue`。公开分享策略需产品重新确认。 |

### 8.4 配置、依赖与现有测试

- `yudao-dependencies/pom.xml:98-99` 声明 Spring AI 2.1.0-jdk25-preview-20261119 / Spring AI Alibaba 1.1.2.2-jdk25-20261119；`yudao-module-ai1-springai/pom.xml:75-103,186-219,233-235` 为模型、向量、Tika、PDFBox 声明；不能因为 Maven 有依赖就认为可运行。
- CFG:148-158 vectorstore；CFG:292-311 文档解析/图片/Elasticsearch，Docling `enabled=false`、Elasticsearch `enabled=false`；`script/ai-knowledge/docker-compose.yml` 为 Docling + Elasticsearch 可选部署。所有凭据值不记录。未检查部署中的实际服务开放情况。
- AI 知识相关测试类文件共 20 个（`AT/service/knowledge` 和 `AT/tool/knowledge` 下匹配 `*Knowledge*Test.java`），另 PMS 有知识业务相关测试（`yudao-module-pms/src/test/java/cn/iocoder/yudao/module/pms` 下 `service/kb`、`controller/admin/kb`）。下面仅是代表性测试源码，不是运行结果。

| 测试源码 | 可核查测试方法示例及依据 | 本轮运行 |
|---|---|---|
| AT/service/knowledge/AiKnowledgeServiceImplTest.java:107,138,171,181 | 建库默认值、Docling 配置、模型类型、OCR 模型校验 | NOT_TESTED |
| AT/service/knowledge/AiKnowledgeDocumentServiceImplTest.java:185,204,217,230,241 | 导入预览、内容/文件名去重 | NOT_TESTED |
| AT/service/knowledge/AiKnowledgeChunkServiceImplTest.java:94,114,129,146,175 | 新建/校验/排序/更新向量关联 | NOT_TESTED |
| AT/service/knowledge/AiKnowledgeDocumentImageServiceImplTest.java:96,122,133,147,170 | 图片保存/上限/归档/失败处理 | NOT_TESTED |
| AT/service/knowledge/AiKnowledgeVectorFlowTest.java:141,156,167,174,187 | 库内范围、阈值、Top K、停用、更新向量 | NOT_TESTED |
| AT/service/knowledge/index/AiKnowledgeIndexServiceImplTest.java:170,210,230,245,256 | 文档处理、状态、重切与缓存 | NOT_TESTED |
| AT/service/knowledge/index/parse/AiKnowledgeBuiltinParserTest.java:73,91,104,115,154 | PDF/Word/PPT 图片及限制 | NOT_TESTED |
| AT/service/knowledge/index/parse/docling/AiKnowledgeDoclingClientTest.java:131,144,163 | 提交流程及解析选项 | NOT_TESTED |
| AT/service/knowledge/index/parse/docling/AiKnowledgeDoclingResultParserTest.java:67,83,111,125 | 内容元数据、图片、解析结果 | NOT_TESTED |
| AT/service/knowledge/index/elasticsearch/AiKnowledgeKeywordIndexerTest.java:206,214,223,252 | 可用性、批量索引及分词 | NOT_TESTED |
| AT/service/knowledge/index/splitter/AiKnowledgeChunkSplitterTest.java:71,81,87,96,108 | 分段策略及规则校验；另 5 个 splitter 测试类 | NOT_TESTED |
| AT/service/knowledge/search/AiKnowledgeSearchServiceImplTest.java:206,238,249,261,290 | 配置覆盖、有效候选、Top K | NOT_TESTED |
| AT/service/knowledge/search/fusion/AiKnowledgeRankFusionTest.java:37,60,71,89,100 | RRF、加权、单路退化 | NOT_TESTED |
| AT/tool/knowledge/AiKnowledgeSearchToolProviderTest.java:111,124,131,148 | 工具注册/授权范围/参数 | NOT_TESTED |

现有测试源码不能证明真实模型/数据库/Docling/Elasticsearch/浏览器、异步上下文、多租户安全及 RAGFlow 已通过。因此本专项没有任何运行 PASS。后续测试阶段应使用固定版本、真实受控样本文档，分别验证服务启动/生产 DDL、解析质量、检索召回与引用、授权及撤权的一致性、失败恢复；本阶段不执行。

## 9. 四类复用清单（本专项候选，不冻结）

| 类别 | 候选能力 | 证据/适配重点 |
|---|---|---|
| DIRECT_REUSE | 现有用户身份/文件关联基础、分页列表、模型供应商与模型类型管理 | KB-05/09/29；供统一业务域使用，先完成必要运行验证。 |
| EXTEND | PMS 库及内容管理、用户/部门 ACL、分组、回收、模板；AI1 导入预览/处理状态/检索调试、Agent 知识绑定、引用 UI | KB-01–11、13、15、23–25、28、34–39、40–49、52；扩展多企业权限、业务授权范围、引擎同步、版本化引用，保持既有 API 行为兼容。 |
| SELF_DEVELOP | RAGFlow Adapter、文档版本/审核发布、企业级授权编排及知识路由/一致性任务 | KB-26/27/51 与 KB-06/08/44–46 的缺口；PMS 不是零起点，复用现有 ACL 机制并补全企业业务语义。 |
| DO_NOT_DUPLICATE | infra 通用文件上传/存储、模型客户端与基础对话设施；生产解析/OCR、切块、向量/关键词索引、融合/重排 | KB-12/14/16–22/30–33/50；采用 RAGFlow 路线时不为同一业务重复建引擎或重复索引。 |

## 10. 待产品所有者确认的决策与阻塞

1. 统一业务域是否以现有 PMS 知识库为候选底座（推荐），以及 PMS 与产品其他项目管理功能如何保持边界？不要仅以 AI1 模块名选业务域。
2. 已有或未来 AI1/PMS 知识内容是否需要迁移、哪些公开分享策略保留？在迁移阶段是否需要短期只读兼容；不得形成永久双写。
3. 企业与租户、集团、成员多部门关系如何定义，知识库与内容授权的优先级/继承/跨企业共享边界是什么？密级与发布权限如何叠加？
4. RAGFlow 固定版本、部署方式、可接受文档/检索 API、文档级授权能力及引用稳定性尚无本地实证。后续独立做受控引擎适配验证，再决定 Dataset 隔离粒度。
5. 原件及引擎派生数据保留、删除、版本、历史对话引用、已发布/撤权后历史正文的访问策略需要产品决策。业务同步可靠性先于正式启用。
6. 当前默认构建未启用两模块，缺生产知识表 DDL 核验、外部服务运行验证；不在本报告内修改。正式启动、全量 API/权限、真实文档效果均 `NOT_TESTED`。

本报告只完成知识库/RAG 专项静态审查，不替代 AI Agent、SSE、多租户/权限、数据库/API 等专项，不批准 T01 架构冻结或业务开发。等待产品所有者审核。
