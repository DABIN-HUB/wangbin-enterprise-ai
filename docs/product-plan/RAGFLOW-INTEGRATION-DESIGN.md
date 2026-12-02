# RAGFlow 集成设计与固定候选版本证据（T01）

- 产品：StarCore Enterprise AI（`wangbin-enterprise-ai`）。研究日期：2026-12-02（中国标准时间）。
- 状态：**候选版本固定用于技术验证，`OWNER_REVIEW_REQUIRED / RUNTIME_NOT_TESTED`**。P0-03 / TECH-005 的文献研究不等于技术准入关闭。无已验证 RAGFlow 实例，本轮不部署、不调用服务、不下载运行镜像、不开发 Adapter、不变更 SQL/POM/业务代码。
- 输入基线：后端 `3689b3f04367d2271f5117cb419ef61b07da17fc`（`docs/t01-product-plan`），前端 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`（`main`）；两者入口 Git 状态干净，后端相对于 T00 源输入只增加审查文档。T00 源码证据见 [知识专项](../source-audit/KNOWLEDGE-MODULE-AUDIT.md)、[复用决策](../source-audit/PROJECT-REUSE-DECISION.md)、[T00 收尾](../source-audit/T00-FINAL-REVIEW.md)。
- 产品方向服从 [ADR-001/002](ARCHITECTURE-DECISION-RECORDS.md)，需求 ID 采用 [PRODUCT-REQUIREMENTS](PRODUCT-REQUIREMENTS.md)，本文不另立平行需求表或改变已确认决定。以下 `DOC` 为固定版本官方文档或发布配置的静态证据，`DESIGN` 为推荐方案，`VERIFY` 为未来受控环境验证，`BLOCKED` 为证据不足时不准入。所有外部运行验收仍为 `NOT_TESTED`。

## 1. 选型建议和证据边界

推荐 **`infiniflow/ragflow:v1.0.0`，Git tag `v1.0.0`、完整 commit `db1cd5929a7885a3074547791f5ecc4d2f891739`**，以官方 1.0 GA release 和该 tag 的 API 文档为合同基线，不引用 DEV/main 作为固定版契约。[1][2][5]

官方发布于 2026-11-06，读取到的 GitHub Release 标记 Latest；官方 Release notes 明确其为 GA，经过三轮 RC。[1][13] 这是本次可复核的候选锚点，不是生产 SLA、镜像 digest、漏洞审计、长期支持、真实 API 兼容或最终采用批准。

| 候选 | 发布/固定证据 | 取舍 | 建议 |
|---|---|---|---|
| v1.0.0 | 2026-11-06，GA，commit 如上；Go 重构，NATS 队列、Kvrocks 缓存/检查点、arm64 镜像、统一内置/管线解析；开源 DeepDoc 当前仅 CPU。[1][2][13] | 新部署可直接按新合同，避免为旧版兼容层开发；大版本刚 GA，真实稳定性、容量和 ACL 未验证。 | 首选验证，非生产批准。 |
| v0.27.2 | 2026-09-10，`a024bea0cd93f39e6652a42bf84dd20c55bc560b`；有独立 release 和 tag API。[3][4][7] | 前代正式版，旧客户端/部署参考；迁移到 1.0 不可逆，故不能拿新数据库直接切回旧容器。[1][13] | 备选独立验证环境；不与 1.0 生产双写，不自动回退。 |
| v1.0.0-rc1/2/3 | 2026-09-29、10-16、10-30；正式 GA 前预览。[13] | 非首选；例如 rc1 的 Team/Me 不支持，rc2 记录恢复此能力，不能将不同阶段能力混写。[13] | 不纳入首批候选。 |
| DEV/nightly | 非固定正式版；模板存在 nightly 注释选项。[11] | 接口、依赖及构件身份会漂移。 | 不接纳为生产基线。 |

### 1.1 版本差异与兼容策略

| 契约 | 0.27.2 同 tag | 1.0.0 同 tag | 适配原则 |
|---|---|---|---|
| Dataset 创建 | 文档列出 `chunk_method`、`parse_type`、`pipeline_id`，支持 `description`、`avatar` 等请求字段。[7] | `parse_type` 必填；内置为 `1` + `parser_id`（通用 `general`），管线为 `2` + `pipeline_id`；旧 `chunk_method` 不用于创建，部分其他字段移到独立更新入口。[5][6] | 使用 1.0 专属 DTO，禁止沿用旧请求形状。 |
| parser_config | 旧创建合同包含 parser config。[7] | Dataset parser config 按组件作用域，旧扁平键不映射；Document PATCH 章节仍列文档级旧式字段。[5][6] | 分开实现 Dataset 和 Document DTO；以回读及合同验证确认真实生效，不强行统一字段。 |
| REST alias | 旧文档有兼容层保留的 deprecated aliases。[7] | 明确删除部分旧 aliases；错误认证及校验语义变化。[5][6] | 只绑定固定版 canonical path；严格检查 HTTP + business code；避免按英文提示文本分支。 |
| 架构/数据升级 | 前代架构 | 上游说明 0.27.2 → 1.0 启动迁移自动执行且不可逆。[1][13] | 升级先一致性备份、验迁移和恢复；回退恢复全套旧数据，不能仅换镜像。 |

固定的是代码/文档版本，不代表已经拥有镜像或验证其内容。候选部署前须核对镜像实际 digest、架构、版本输出、依赖镜像 digest、配置和模型版本；获取 SBOM/安全维护渠道、按企业准入做依赖与许可证核对。tag 的根 LICENSE 为 Apache-2.0。[12] 该事实仅覆盖该仓库许可文本，非镜像全部第三方组件、模型权重、搜索引擎或商业分发许可证明。模型/中间件许可证、运行环境供应与维护周期尚待核准。不得仅以厂商 GA、基准宣传或 GitHub 标记推论企业准入通过。

## 2. 功能边界和角色

**业务域候选 PMS** 是知识库、文档、原件关联、版本、审批、发布、撤回、归档和 ACL 的唯一权威（ADR-008 待所有者最终确认）。RAGFlow 是任务书明确的唯一生产 RAG 引擎；只持有解析、OCR、分块、Embedding、向量/关键词索引、重排、检索及原始命中投影。StarCore 负责投影管理、授权决策、可靠任务、模型调用、引用与审计；它不是第二套解析/向量算法平台。AI1 的 Agent/Session/ChatModel/ToolCallback/Memory/SSE 继续拥有对话和模型上下文，不调用 RAGFlow 的 Chat/Agent/聊天历史作为第二产品。实时 ERP 等业务数据走企业 Tools/Adapter，不把授权业务查询变成无时效保证的 RAG。

| 角色 | 业务权限与范围（DESIGN，最终动作粒度由 ACL 设计确定） |
|---|---|
| 集团超级管理员 | 集团级管理不自动读取子企业文档；跨企业共享只能根据 ADR-001 显式授权。 |
| 企业/部门管理员 | 当前企业有效成员范围内的授权管理、审批或查询；部门权限不自动扩展至其他部门。 |
| 知识库管理员 | 经授权的库与文档版本维护、发布投影、重处理、异常重试；不能自行提升密级或越企业共享。 |
| 普通员工 / AI 助手管理员 | 员工仅可读当前有效授权；助手管理员可配置业务库候选和助手，但模型及助手配置不授予个人知识权。 |
| 系统运维管理员 | 管理候选服务健康、配置、指标、密钥与故障任务；无默认企业正文读权。引擎管理操作与用户检索隔离，必要人工运维需独立授权审计。 |

输入：经过认证的当前企业成员上下文、已审批业务库/文档版本、原件授权引用、内容/配置摘要、索引期望状态、检索问题与服务端授权范围。输出：业务可见的投影状态及失败/待对账原因、经复核的命中和业务引用、可审计 Run/Step 事件；对前端不泄露引擎凭证、内部存储位置及未经授权原文。

### 2.1 逻辑数据流（设计示意）

```mermaid
flowchart TD
    U[企业用户 / 管理员] --> S[StarCore 身份 企业上下文与 ACL]
    S --> P[PMS 候选业务知识域]
    P --> F[Infra 权威原件及不可变版本]
    P --> O[已发布版本 期望状态与耐久任务]
    F --> A[RAGFlow Adapter]
    O --> A
    A --> R[统一 RAGFlow 服务]
    R --> E[引擎解析 OCR 分块 Embedding 混合索引]
    R --> T[状态回读及对账]
    T --> P
    U --> Q[AI1 Agent Session 与知识路由]
    Q --> S
    S --> C[服务端授权业务版本及投影范围]
    C --> A
    R --> H[候选命中 仅服务端内存]
    H --> V[映射与当前 ACL 再复核]
    S --> V
    V --> Z[版本化引用 安全模型上下文]
    Z --> M[AI1 ChatClient ChatModel]
    M --> J[Run Step 消息 SSE]
    J --> U
```

部署上普通企业共享同一受控 RAGFlow 服务（ADR-002），不以每企业单独实例为默认方案；禁止浏览器、终端员工和模型直接调用 RAGFlow 原始接口。引擎内部数据库、文件和索引不是 StarCore 权限查询 API。

## 3. 部署、模型和运维证据

1.0.0 Quickstart 的建议起点为 4 核 CPU（x86-64/ARM64）、16 GB RAM、50 GB 空闲磁盘，Docker >=24.0.0、Compose >=2.26.1 及 BuildKit；模型、数据规模和并发会改变配置需求，构建时有依赖镜像访问要求。[8] 这是官方入门建议，不是企业 sizing。建议首期 Linux/容器专用节点：预构建镜像文档支持 Linux x86-64/ARM64，默认 ES 要求宿主机 `vm.max_map_count` 至少 262144，部署前须更换示例凭据。[8] 实际操作系统、CPU、存储、RPO/RTO、网络和并发预算待容量验收，禁止用该数字直接承诺 SLA。

| 层 | tag 配置观测（不是运行清单） | StarCore 推荐边界 |
|---|---|---|
| RAGFlow 服务 | `docker/docker-compose.yml` 引入 base；`ragflow-cpu` 使用 `RAGFLOW_IMAGE`，`.env` 指向 `infiniflow/ragflow:v1.0.0`。[9][11] | 外部 HTTP REST，仅私网、服务端连接；业务服务与引擎独立资源限额，不修改 StarCore JDK25/Boot4.1.2 基线。 |
| 文档搜索存储 | `DOC_ENGINE` 默认 elasticsearch，`STACK_VERSION` 8.11.3；另列 Infinity、OpenSearch 等选项，不等于所有后端均行为一致。[10][11] | 先验证默认 ES，过滤/向量/重排支持和性能绑定该 backend；不直接重用 AI1 ES 索引。 |
| 引擎元数据 | `DB_TYPE`/metadata profile 默认 mysql；base 镜像 mysql:8.0.40。[10][11] | 与 StarCore 业务 MySQL 分库、分账户和资源隔离；不得跨引擎数据库做业务事务。 |
| 文件对象存储 | base 名为 `minio` 的服务实际 image 为 `pgsty/silo:RELEASE.2026-08-06T00-00-00Z`，有独立数据卷。[10] | 引擎仅存处理投影；业务原件仍在 Infra。不要把服务名误认为相同版本 MinIO 二进制。 |
| 缓存/检查点、任务队列 | release 明示 Kvrocks、NATS；base 定义 `apache/kvrocks:2.16.0`、`nats:2.14.2` 及卷；Compose CPU 服务连接 Kvrocks。[1][9][10] | 不复用 AI1 Redis 消息流作为引擎内部队列，不把引擎内部状态当业务可靠任务记录。 |
| 模型 | `.env` 注释说明 v0.22+ 镜像不含 embedding 模型，TEI CPU/GPU 服务为可选；Quickstart 需要运行时 LLM 与 embedding 模型。[8][11] | 配置固定 provider/model/dimension/version；具体模型 ID、算力、可达性、价格与数据出境/保密许可待确认。 |

模型建议：同一检索批次统一 Embedding 模型、索引代次和分数语义。缺省使用中文与企业术语验证集挑选 embedding 和 reranker；不凭文档范例固定实际供应商。`embedding_model` 的文档字段格式为 `model_name@model_factory`；更新 Dataset API 要求 `chunk_count=0` 方能换 embedding，而 UI 配置指南描述了有 chunk 时的兼容性检查且不会自动重嵌入，两类接口的条件不能混同。[5][16]

采用新投影代次全量重建、验后切换，排除混合向量代次；重排在同一引擎已授权结果集合内，禁止将异构模型的原始分数无校准进行全局排名。DeepDoc/扫描 OCR、复杂表格及多栏版面是待验能力，CPU 路线须实测，不能仅因为存在 GPU profile 选项便声称 DeepDoc GPU 可用。[1][8][16]

运维设计：密钥保存在服务端受控秘密管理设施，分环境、用途和可用权限配置，定期轮换且不入日志/浏览器；引擎 UI 仅授权运维，管理/文件/模型/搜索存储及依赖服务仅私网访问，采用受控 TLS、最小权限与默认拒绝网络策略。对引擎及模型出站设允许范围，不开放任意 URL 摄取或未经业务审批的连接器。记录 API 延时、分页对账差异、任务积压/年龄、失败率、解析吞吐、容量、检索质量、模型调用与费用归属；日志最小化/脱敏。备份覆盖业务版本和 ACL、映射/任务、引擎元数据、对象、索引与必要任务状态；一致性恢复演练后需重新跑对账及 ACL 复核，恢复期间不开放未知代次检索。以上均为设计，不是已配置服务或实测。

## 4. 固定版本 HTTP API 契约（DOC，非本产品新公共 API）

优先使用 tag `docs/references/http_api_reference.md`[5]，与显示 1.0.0 的官网 HTTP API[6]交叉核验版本/迁移与通用约定。以下所有 URL 都是该 tag 文档已有路径，省略部署 base URL；请求与响应字段为支持本设计的子集，并非完整 JSON Schema。

所有调用由服务器持有 `Authorization: Bearer` API key；JSON 通信和文件 multipart 按对应章节；检查 HTTP 状态、`code`（0 表示业务成功）、`message` 和有效 `data` 结构。通用分页为正整数 page、page_size 1–100、默认 30。即使 HTTP 200 或投递 code 0，也不表示任务已经完成。[5][6] 对文档请求/例子不一致处不做臆测，真实字段/类型与错误语义须以固定构件验收。

| 业务动作 / 需求 | 1.0.0 路径及关键请求 | 文档响应/观察依据、需验证边界 |
|---|---|---|
| 创建库映射 RAG-001 | `POST /api/v1/datasets`；`name`, `parse_type`, `parser_id` 或 `pipeline_id`；`language`, `embedding_model`, `permission`, `parser_config` | `data.id` 等配置。名称重复可能被追加序号；不具业务幂等证据。见 [5] `Create dataset`。 |
| 库查询、更新、清理 RAG-001/014 | `GET /api/v1/datasets`（`id`, `name`, 分页、`include_parsing_status`）；`PUT /api/v1/datasets/{dataset_id}`；`DELETE /api/v1/datasets`（`ids`） | 库配置/计数与处理计数、修改/删除确认。参见 [5] `List datasets`, `Update dataset`, `Delete dataset(s)`；名称不是权威 ID，Adapter 不开放全量删除。 |
| 上传原件投影 RAG-002 | `POST /api/v1/datasets/{dataset_id}/documents`，`type=local` 或省略，multipart `file` | `data` 文档数组（示例 `id`, `dataset_id`, `run`, `name`, `size`），初始 UNSTART。参见 [5] `Upload documents`；首期每次只提交一个版本原件，逐项落映射；不允许 `web`/`empty` 作为业务生产入口。 |
| 查询状态 RAG-006 | `GET /api/v1/datasets/{dataset_id}/documents?id={document_id}`（列表支持分页、run/suffix 等） | `data.docs`；示例 `id`, `knowledgebase_id`, `run`, `status`, `chunk_count`, `progress`, `progress_msg`, `token_count` 等。参见 [5] `List documents`；不同接口 `knowledgebase_id`/`dataset_id`、进度和消息类型须验。 |
| 内置解析 RAG-003/004/005/007 | `POST /api/v1/datasets/{dataset_id}/chunks`，必填 `document_ids`；停止为同 path `DELETE`，body 同样 `document_ids` | 提交/停止 ack，不是任务完成证明；只针对内置解析模式。参见 [5] `Parse documents`, `Stop parsing documents`。 |
| 管线解析（后置可选） RAG-003/007 | `POST /api/v1/documents/ingest`，`doc_ids`, `run`（字符串 `1` 开始、`2` 取消）、`delete`（重跑前是否清理既有结果） | 提交 ack；管线版本单独验证，不与内置入口混用。参见 [5] `Ingest documents`。 |
| 配置/重新解析 RAG-007 | `PATCH /api/v1/datasets/{dataset_id}/documents/{document_id}`（如 `name`, `meta_fields`, `chunk_method`, `parser_config`）；按内置或管线解析入口重跑 | 保存解析配置不自动清旧 chunks 或重新解析；文档说明重新解析可重建结果。参见 [5] `Update document`、[15] `Parse Again`。全库 `POST /api/v1/datasets/{dataset_id}/documents/apply-parser-config` 只是同步保存的库配置，仍需重新解析，首期不自动使用。[5] |
| 外部停用/移除 RAG-008 | 文档 PATCH 的请求参数段列 `enabled` 1/0；`DELETE /api/v1/datasets/{dataset_id}/documents`，显式 `ids` | PATCH 示例返回 `status` 等；停用只是引擎可用性，非业务用户权限撤销。DELETE ack 需以回读确认，完整对象/索引/任务清理及删除时序未验证。参见 [5] `Update document`, `Delete documents`；[15] `Document List`。 |
| 查看命中块 RAG-004/013 | `GET /api/v1/datasets/{dataset_id}/documents/{document_id}/chunks`，可用 `id`, `page`, `page_size`；文档也列具体 chunk path | `data.chunks`，示例含 `available`, `id`, `document_id`, `content`, `positions`, `image_id`。参见 [5] `List chunks`；仅授权管理员诊断或当前用户授权引用，不能代替权限复核。 |
| 检索 RAG-009/010/011/012 | `POST /api/v1/retrieval`，`question`, `dataset_ids`, `document_ids`, `page`, `page_size`, `similarity_threshold`, `keywords_similarity_weight`, `knn_top_k`, `knn_num_candidates`, `rerank_candidates_count`, `rerank_id` 等 | `data.chunks`, `doc_aggs`, `total`。参见 [5] `Retrieve chunks`；只允许 Adapter 构造正向范围，不透传客户端提供的引擎 ID 或隐式默认范围。 |
| 引用 RAG-013 | 取 `retrieval` 返回 `chunks` | 示例含 `id`, `document_id`, `dataset_id`, `content`, `document_keyword`, `positions`, `image_id`, `similarity`, `term_similarity`, `vector_similarity`。参见 [5] `Retrieve chunks` Response；仅为字段存在证据，不证明页码语义或 ID 跨重处理稳定。 |

### 4.1 已观察关键语义、待验不一致

- Dataset `permission=me` / `team` 是引擎自己的用户/工作区管理权限，文档还出现 `tenant_id`；不能解释成 StarCore 企业、角色、部门及文档 ACL。[5][16] 默认候选 `me`，服务账户的权限范围及 token 生命周期需要单独验证，业务人员无引擎身份映射自动授权。
- 删除 Dataset/Document 的 1.0 文档均明确 `delete_all` 默认 `false`，本方案强制服务端显式 ID 并禁用全量删除选项；解析 API 可选 `user_id`，Ingest 章节说明该字段用于传递给 embedding 请求的 OpenAI user 字段，首期不转发业务个人身份数据。[5]
- 检索 `dataset_ids` 必需至少一个，`document_ids` 文档定义为在所选数据集内限定具体文档，默认空列表且要求所选文档采用同样的 embedding 模型。[5] 因此不把空文档列表当成安全的空集谓词，不允许 Adapter 发送缺失/空/未知授权范围。实际预过滤、规模、权限与排序行为必须另验。
- `metadata_condition` 具条件组过滤，不能作为 ACL 权威。`include_knowledge_compilation` 默认开启；本方案显式关闭编译衍生内容，`use_kg=false`，跨语种/关键词自动扩展/视觉增强仅在数据授权及副作用验证后按需启用。[5] 1.0 文档将编译衍生块的过滤语义与普通源块区分，不能据文档级限制推定所有衍生块的全部来源均在授权范围；本接口的 `use_kg=true` 亦不表示启用多跳图检索。[5] Wiki/Navigation/Graph 文档只证实存在 Artifacts 入口；归属、全来源授权、更新及撤销未经证明，不开放为首期 RAG 来源。[14]
- 1.0 文档的候选数与返回条数不是同一个量：`top_k` 为已废弃的 `knn_top_k` 参数别名，两者同传时后者优先；`knn_num_candidates` 目前仅 ES，且 >=`knn_top_k`；`rerank_candidates_count` >=`page*page_size`，关键词权重与向量权重需满足互补规则。[5] 应用使用明确的配置值及合理资源上限，检索质量验收后确定阈值；不复用 AI1 原分数阈值直接上线。
- 文档章节有潜在不一致：Dataset 新版 parser 组件设置与文档级 PATCH/上传/列表示例的旧字段并存；PATCH 的 Body 摘要遗漏后续参数段的 `enabled`；示例还含旧日期和 `progress_msg` 的不同形状。通用文档声明 message 非空而个别示例只有 code，删除 ack 示例没有 data。[5] 必须以目标镜像回包和实际保存/重解析结果验收，不将示例结构提升为稳定 ABI。若关键过滤字段、响应身份、停用或状态行为不能验证，则阻断相关能力。没有证据表明 HTTP API 支持业务版本 ID、幂等键、StarCore ACL、强一致删除或一次性原子跨系统变更；这些不是已存在的厂商功能。

## 5. 业务映射与状态模型（DESIGN，不冻结数据库字段）

| 逻辑记录 | 权威及关联约束 |
|---|---|
| DatasetBinding | `(ownerEnterprise, tenant, library, isolationPartition, targetService, projectionGeneration)` 对应一个确定 Dataset ID；相同外部 ID 不可跨不相容业务所有权/分区映射。保存引擎版本、模型/解析配置摘要、期望/观察状态。库名、组织名和可变 metadata 不是身份。 |
| DocumentProjection | `(ownerEnterprise, library, businessDocument, immutableVersion, binding, generation)` 对应一个外部 Document ID；保存原件 file reference、hash、配置摘要、处理代次、索引资格、回读时间。如果重处理需要新代次，可有隔离的暂存投影，**每个业务版本和可检索分区最多一个已激活代次**。 |
| IndexIntent/Task | 本地持久操作 ID、目标绑定、动作、期望状态和版本/代次、尝试次数、调度时间、租约/围栏、已观察结果、未知原因、审计关联；不假定远端具有同名 task ID。 |
| EvidenceReference | 本地不可变引用 ID → run/step/message、业务所有者/库/文档/版本、当时外部 dataset/document/chunk、索引代次、原件 hash、实际采用的摘录或受控证据快照及校验摘要、可用定位信息、授权/留存上下文。禁止将 RAGFlow 的 string ID 直接填入原 AI1 Long chunkIds。 |

推荐普通库按所有方企业 + 业务库映射一个 Dataset，必要时在同一服务下按经批准的等价授权分区或文档/发布投影拆分 Dataset；同一企业的多文档 ACL **不天然等于共用 Dataset 的所有文档均可检索**。跨企业分享引用原所有方的业务版本与投影，接收者获得经显式授权的动作范围而不是引擎复制库所有权；禁止默认全集团共用 Dataset。需要多投影时限定在一个引擎内、保持业务权威唯一；不能无审计复制派生内容或让不同投影并行产生互相矛盾的发布状态。

### 5.1 两条互相独立的状态轴

业务状态（建议）：草稿 → 待审 → 已批准 → 已发布 → 撤回/过期/归档/回收；修改形成新不可变版本，发布只激活指定版本。业务发布不等于索引就绪。引擎状态（DOC）：文档列表 `run` 定义 `0/UNSTART`, `1/RUNNING`, `2/CANCEL`, `3/DONE`, `4/FAIL`, `5/SCHEDULE`。[5] Adapter 归一化为待上传、已登记、已排队、处理中、已报告完成、失败、已取消、未知、待停用/删除、删除已确认；处理状态和删除状态分开记录，如原件不存在、网络超时、未知枚举不能映射 DONE。远端报告 DONE 后仍需验证绑定、有效版本、配置代次、索引存在和质量门限，才能标记可供检索；`progress==1`、非零 chunk、命令成功均不能单独证明可用。业务状态不由引擎反向改写；前端应区分待处理、已发布但搜索未就绪、实际错误及最后观察时间。

### 5.2 上传、解析、重跑、撤回和对账

1. 管理者在业务域上传受控文件、登记内容版本及 hash，并按当前企业 ACL 审核发布。只允许业务授权原件；富文本/Wiki 转出固定版输入，附件边界、编码、图片及定位规则须验证。不对用户输入 URL 直接发起引擎抓取。
2. 业务事务提交版本/授权及期望状态，同时可靠记录投递意图（outbox/持久任务方案待 T02 详细设计）；网络调用在事务之外。创建/回读 DatasetBinding 后上传单版本文件，业务操作先占唯一任务键，核验外部返回 `id`、归属、版本，再提交解析。网络成功但本地未写回时先标 UNKNOWN，核查外部原件标识和实际目标；无法唯一确认则隔离/人工处理，不自动重复创建。
3. Worker 限流、按目标与代次串行危险变更、指数退避带抖动；对已知瞬时故障有界重试，配置/权限/文件格式错误需人工纠正；不盲重试可能已提交的写操作，超时先回查。观察 list document run 与 chunk/config 信息；使用当前期望状态和 fencing token 提交进度，防止旧任务覆盖新发布/撤回。失败、取消和未知均可审计，提供人工重跑入口及原因。
4. 重新解析：获得操作授权和有效配置，先隔离旧代次的更新影响；推荐为同一业务版本建立待验证的处理代次，验后原子切换业务可用投影并清旧。禁止将同名旧版本覆盖或把旧引用重定向为新 chunks。若未来选择原位重解析，期间将此投影从检索范围排除，直到重处理并复核完成。配置应用与实际重解析必须分别确认。
5. 撤回、失效、回收及共享撤销从业务提交点起立即阻断后续许可（见 §6），不以远端删除 ack 作为授权提交点。仅某成员/接收企业撤权时其他授权仍有效，不能全局停用或删原件；文档全局撤回时排除投影并投递引擎停用/删除按保留策略。删除操作必须显示指定 ID 且限制单目标/授权批次，禁止任何全量清空命令进入常规业务链。外部删除、取消解析、索引实际消失、对象清理和发送中检索是不同验收点。保留 tombstone 和对账记录，旧 worker 不得重新激活。
6. 周期对账按服务身份、绑定和分页查询预期/实际 Dataset、Document、状态、配置、索引和任务；发现缺失/冗余/孤立/旧代次/错误归属及时隔离及报警，不能把未知外部 ID 自动认领到当前企业。分级决定补建、重处理、停用、删除或人工审核。引擎不可用时继续保存业务记录/待同步状态，知识回答显示不可用，不切换旧 AI1 索引为后备生产引擎，不把网络失败当无命中。

## 6. 企业隔离与权限（P0，SEC-004/005、RAG-008/011/012）

### 6.1 已确认方向，不再提问

- ADR-001：集团下属企业默认隔离，集团关系及平台管理权均不自动授予知识读权。跨企业授权明确记录业务资源所有方、接收企业、范围、有效期、授权状态；撤销及失效传播可审计；缺失/不明默认拒绝。
- ADR-002：统一部署，StarCore 是业务授权权威；Adapter 用服务器端实际授权构造检索范围，外部返回再次复核，未授权正文不能进入任何模型上下文。RAGFlow 身份、Dataset `permission` 和 metadata 均不能替代企业 ACL。

### 6.2 防御性授权闭环

**检索前**：认证人员在有效企业成员上下文中发起查询；路由器可以建议库但不能赋权。ACL 服务交集当前用户/成员、部门、角色、文档/版本授权、密级、发布、有效共享记录和实际可用投影，从服务器生成正向允许集合；按 Dataset 及同模型/代次分组，文档粒度明确、非空、可映射。优先每个确定 Dataset 及其对应允许的 Document 集合调用（避免组合语义未证实）。授权不可判定、映射缺失、批次过大/超时或引擎范围不可证实时停止相关检索；不得自动去掉文档限制或以整个库作回退。检索参数、模型、衍生内容、候选容量及作用域在服务端白名单内。安全边界包含全部处理步骤和可能接收文档内容的 reranker/模型；目标版本的 prefilter 必须证明，不只是返回后丢弃。

**检索后、任何模型/工具输出/流式事件前**：隔离原始候选结果，逐条检查 `(dataset_id, document_id, generation)` 在此次允许集合，当前业务版本生效并有当前 ACL；验证来源完整性、权限代次及文件关联；对失效、超域或无法解释身份的响应整体停止使用并记录不含原文的异常信息。RAGFlow 召回、重排、源聚合、图片/邻居块、缓存、Run/Step 事件、工具结果、审计日志均不得越过该边界。不把未经复核的正文放入 AI1 prompt、消息记忆、模型调用记录、SSE 或提供给外部模型。模型不拥有任意检索 API 访问能力。

**撤权与竞态**：授权更新与业务 ACL revision 同事务；撤销成员/角色/共享或撤回文档后，许可快照过期并失效相关缓存与在途步骤。在检索前、命中复核时、构造 context/最终发送前及恢复/历史展示时应用可信的当前授权；无法取得当前版本、状态或传播受阻时 fail closed。设计使用按权限版本/会话范围的上下文缓存键，跨企业切换清空当前上下文且不复用旧 memory；对已在途执行停止后续敏感输出、撤销证据读取并记录竞态。已被用户/外部模型接收的内容无法逆向收回，不承诺“瞬时擦除已披露内容”；严格提交/模型发送边界、最大撤权传播时延、故障行为和历史正文政策待验证与批准。禁止仅靠 TTL 或最终答案过滤。

### 6.3 同一服务内的隔离降级决策

| 条件 | 选择（需验证） | 代价/是否允许上线 |
|---|---|---|
| 目标 backend 证明文档授权正向限定、执行阶段隔离及复核可闭环 | 一所有方企业+业务库 Dataset，显式 Document 集合 | 减少 Dataset 数；需验证规模与正确性（尚未验证）。 |
| 文档粒度不能可靠保证或组合范围/容量不足 | 同一 RAGFlow 服务内切分经批准的等价 ACL/发布分区，必要时每文档版本隔离投影；只查询完全授权分区，所有数据仍经结果复核规则 | 增加对象/索引成本、映射和 ACL 变化时重迁移；必须先验证分区内全部内容确为当前授权，不能靠名称或 metadata 替代。 |
| 两种策略均不能形成可信 prefilter、授权撤销或外部模型边界 | 停止该资源接入/知识检索；P0 BLOCKED，提交所有者评估补救 | 不私自更换产品方向为默认每企业专属实例、不放宽 ACL。 |

## 7. 检索、引用与现有源码接合

1. AI1 Agent/Session 接收问题；意图/知识路由按当前用户 ACL 决定允许的知识范围。纯业务查询走授权 Tools；涉及两类信息时分别获取并标记查询时间、来源。无授权、不明范围、不可用、无相关证据四类业务结果明确区分；无授权向用户提供最少必要信息，不暴露资源是否存在。
2. Adapter 窄接口概念能力：绑定/查询 Dataset，受控上传版本、启动/停止、查询状态、清理、检索、回读证据、对账；外部协议 DTO / 错误归一化留在适配层，不暴露到业务控制器。业务服务负责上下文、ACL、授权范围、目标代次和记录；不直接依赖第三方 ORM 或共享 RAGFlow 数据库。此处不是已编写 Java 接口或正式 HTTP API 设计。
3. 多库按分组受控召回；同模型/配置及同分数语义才合并校准排序；否则分组展示或经已验证的统一排序策略仅对授权命中进行比较。去重键使用业务版本+投影代次+块证据；限制总字符数、token 预算、单库和全局返回量，不用超宽召回代替路由。无相关结果不得凭空补知识。
4. 引用不是引擎 `chunk.id` 的永久链接。将实际用于回答的已授权内容登记为业务证据 ID，关联不可变原件版本和当时的引擎代次、定位/摘录及 hash；`positions` 示例可为空/内容不充分，不推定 PDF 页码或坐标含义。定位能力按文档格式验收；无可靠定位显示无法定位，不生成虚假页码。历史原件/证据快照按留存政策加密、按当前 ACL 校验每次读取，允许审计场景与员工查看分离。撤回或原件依法清除时显示不可访问/证据已销毁状态，不重绑定到新版本；历史消息正文和引用缓存也按当前历史访问政策处理。引擎删除不自动删除或保护 StarCore 历史消息。

| T00 可复用源码定位（以专项报告的路径宏展开） | 本轮接合方案与缺口 |
|---|---|
| PMS `PmsKnowledgeDocumentServiceImpl`（`service/kb/content`）:76/94/110/179 的 create/update/delete/getDocument；`PmsKnowledgeContentPermissionServiceImpl`:127/136/145/154 和库成员 Service；KB-26/27/43/44 | EXTEND：现有服务有业务 CRUD/内容权限，不是不可变版本或完整发布状态；补成员/多部门/跨企业 ACL、版本生效与投影任务。仍待 PMS 最终权威确认。 |
| Infra `FileApi` / `FileApiImpl`、`FileServiceImpl`；KB-12/14/15 | DO_NOT_DUPLICATE：业务原件存储复用；补版本化原件引用及受权读取，禁止直接暴露引擎文件地址。 |
| AI1 `tool/knowledge/AiKnowledgeSearchToolProvider.java`:92/123/161/194；`AiKnowledgeSearchServiceImpl`；KB-28/38/39/44 | EXTEND：复用 ToolProvider 与检索装配、调试交互，接入业务范围及 Adapter。旧 `getAuthorizedKnowledges` 非企业 ACL；替换生产旧知识库绑定/搜索链，不直接透传旧库 ID。 |
| AI1 `AiKnowledgeIndexServiceImpl`、`AiKnowledgeKeywordIndexer`、`AiModelServiceImpl`:572（当前 SimpleVectorStore）；KB-16~22/30~33/50 | DO_NOT_DUPLICATE：禁用同生产文档版本旧解析/OCR、切块、向量/关键词索引及旧检索；不删原源码，不另建第二 RAG。保留现有模型配置和 UI 逻辑候选。 |
| AI1 `AiSessionStreamRuntime`、`AiSessionMessageDO`:83（List<Long> chunkIds）、`AiSessionMessageServiceImpl`、`SessionMessageSources.vue`；KB-37、SSE 专项 | EXTEND：复用 Agent/Session、消息事件、引用展示，增加业务引用 ID 与证据映射，兼容历史旧数据但不能将旧 chunkId 当新引擎 ID。业务 Run/Step/耐久索引任务不等同 Redis 回复任务。 |
| 仓库检索 `git grep -li ragflow -- '*.java' '*.xml' '*.yaml' '*.yml' '*.sql'` 本轮无匹配；KB-51 | SELF_DEVELOP：Adapter、授权 scope、状态映射、对账和业务证据。AI1/PMS 仍默认未装配、正式 DDL/使用权待独立门禁。 |

## 8. 需求与未来验收矩阵（全项现阶段 NOT_TESTED）

下列编号复用正式需求定义，不是新增编号。未来获授权的隔离环境使用无真实敏感数据的常规授权业务样本、固定构件及可审计对账，分别记录 API 合同、业务、权限、故障恢复、模型与成本证据；本阶段只进行文档静态检查，无漏洞验证、攻击复现或运行实验。

| ID | 验收点 / 阻断条件 | 必留验收证据 |
|---|---|---|
| RAG-001 | 正常多企业多库业务配置唯一关联 Dataset 与所有方，目标隔离范围明确；不能映射则阻断 | tag/digest、配置回读、业务映射表及范围验收记录 |
| RAG-002 | 文件 hash/版本/外部 Document 对应；重复任务或超时回查不会产生第二业务权威 | 版本和返回 ID、关联及未知状态对账 |
| RAG-003 | 正常上传/投递/处理，AI1 旧索引未参与同一生产版本 | API 回包、处理及调用记录 |
| RAG-004 | 代表中文制度、扫描 PDF、多栏/跨页表、DOCX、XLSX、图片、富文本导出；支持范围按实际质量阈值确认 | 每格式人工标注基准、OCR/表格/分页/块正确率、未支持项 |
| RAG-005 | 固定模型 ID、维度、配置代次，向量和全文索引；模型变更先重建、复核后切换 | 配置回读、索引状态和新旧代次一致性 |
| RAG-006 | 排队、运行、完成、失败、取消及未知正确反映，不把传输成功当完成 | 状态转移时间线、样本回包和告警 |
| RAG-007 | 重解析后新代次可检索、旧版本引用保持；异常不会误激活 | 代次、状态、有效引用和配置变更记录 |
| RAG-008 | 业务撤回后停止新检索使用；停用、删除、源保留、索引清理分开对账；授权撤销不误删其他授权人的原件 | 业务授权状态、外部回读和清理/重试记录 |
| RAG-009 | 授权正常检索、无相关证据与引擎失败分别响应 | 已授权命中、错误/无命中响应及调用计量 |
| RAG-010 | 多库同模型检索、混合检索和重排按可验证分数语义及质量目标；异构模型处理明确 | 固定样本 Recall@K/排序人工基准、模型组合、延迟/费用 |
| RAG-011 | 服务端正向范围和执行时限制有证据；空/无效/不明授权范围不接入引擎；不超出许可范围的数据处理与模型调用 | 授权决策记录、固定版本合同观察及范围证明（包括重排/衍生内容边界） |
| RAG-012 | 每个进入模型上下文的块都能证明当前有效 ACL、映射、版本、来源；缺失或不一致停止使用 | 经过脱敏的上下文证据清单、复核/拒绝记录、当前 ACL revision |
| RAG-013 | 使用的实际业务版本和定位可追溯；重处理、归档、撤权后历史访问规则正确 | 证据 ID 对应关系、原件摘要、不可定位/不可访问标识 |
| RAG-014 | 调度重启、超时、失败、旧代次、目标漂移、对账与恢复不会冒充成功或复活失效版本 | 任务历史、期望/实际差异、修复记录及恢复后当前授权 |
| SEC-004 | 跨企业显式共享有效时仅范围内可读；撤销/过期/模糊状态无访问，授权来源可审计 | 正常业务授权与撤销事件；历史会话/缓存失效观察 |
| SEC-005 | 统一部署，权限权威与处理引擎分开，发送给所有模型的内容仅为已授权来源；关键能力缺证据即 BLOCKED | 架构配置、运行合同及授权流水、分区策略验收与隔离评审 |
| TECH-005 | 本文固定候选 tag+commit、版本化契约及依赖文档；正式采用须取得构件 digest、独立验收、容量、维护、许可及安全意见 | 版本/镜像清单、真实请求回包、技术门禁签署；本轮仅文献研究 |

### 8.1 P0 风险/下一阶段工作包

| 风险 | 状态 | 关闭条件 |
|---|---|---|
| V03 版本与 1.0 大改动、文档不一致 | DOC 已建立，镜像运行未测 | 固定部署构件，受控逐接口确认请求/回包、字段和状态及错误语义；不得混用旧版本。 |
| Dataset/Document 实际过滤与预排序范围、两种隔离路线、授权缓存与撤销 | P0 BLOCKED | 可证明未授权数据不进入检索处理范围或任何模型上下文；异常时 fail closed；覆盖常规权限生命周期和恢复场景。 |
| 文档版本、PMS 正式 DDL、审核与文件 ACL | P0 BLOCKED，独立门禁 | 业务权威与合法生产 schema、版本和 ACL 设计获批，真实数据面正确。 |
| 任务是否产生副作用、物理清理和引用留存 | 设计候选，VERIFY | 幂等与未知状态、在途撤销、恢复/清理、历史授权验收通过；确认 SLA/留存。 |
| 模型/存储/容量、费用/部署运维/许可证 | 未验证 | 固定各构件及模型，资源与数据安全、许可审查和真实样本质量/压力/恢复验收通过。 |

后续只在所有者批准的验证阶段：先锁构件和隔离环境 → 正常 Dataset/Document 合同 → 文档质量与模型 → 授权 scope 和前后复核/撤销 → 可靠任务、恢复及引用 → 性能与成本/运维审查。任一 P0 失败不进入生产知识发布；无批准不进入 T02/业务开发。需要所有者确认的细节为候选版本最终采用及资源预算、统一服务内分区成本策略、PMS 唯一业务权威、模型/数据出境、历史证据和删除留存/传播时限、质量门槛与容量指标；ADR-001/002 已确认方向不列为待选项。开放问题统一由 OPEN-QUESTIONS 管理，不独立创建第二套决策编号或状态。

## 9. 官方文献观测记录

2026-12-02 本轮以只读公开网页获取官方 GitHub release/commit、对应 tag 的 raw API/config/license、官网明确标记 1.0.0 的文档正文，以下为实际返回正文的核查位置（网页 reader 行号为本次提取定位，可用标题/字段复查；不是源码行号）。已获得下列内容的读取证据，未进行 HTTP API 实例请求、raw response bytes 哈希、tag 签名独立验证、镜像下载或真实运行。正式引用以同 tag raw 为优先；官网只作同版本文档辅助。先前 T00 DEV HTTP API 文档仅历史背景，不作为合同。具体 API 的证据边界见 §4。

| 来源 ID | 已观察正文定位与支持范围 |
|---|---|
| [1] | Release v1.0.0：网页 109–147（tag/release/链接短 SHA）；148–191（架构、升级、限制）。 |
| [2] | GitHub commit 页面标题及 URL 完整 `db1cd5929a7885a3074547791f5ecc4d2f891739`，与 [1] 的提交链接短 SHA 对应。 |
| [3] | Release v0.27.2：109–149（tag/release/链接短 SHA、新特性）。 |
| [4] | GitHub commit 页面标题及 URL 完整 `a024bea0cd93f39e6652a42bf84dd20c55bc560b`，与 [3] 短 SHA 对应。 |
| [5] | tag raw HTTP API：0–75 通用/迁移；487–617 创建，680–852 删除/更新/列库；947–1077 上传/应用配置；1081–1205 文档 PATCH；1230–1394 查询；1397–1639 删除/解析/管线/停止；1727–1779 列块；2263–2439 检索请求、参数和响应。 |
| [6] | 官网 HTTP API：4、51–115 页面版本、响应结构、1.0 迁移说明。 |
| [7] | v0.27.2 tag raw HTTP API：7–50 响应及过时别名；467–489 创建 Dataset 请求字段。 |
| [8] | 1.0.0 Quickstart：47–57 依赖/硬件；85–89 镜像匹配与 DeepDoc CPU；131–142 数据集/embedding 配置。 |
| [9] | tag docker-compose.yml：0–50 引用 base、CPU service、image、环境和 Kvrocks。 |
| [10] | tag docker-compose-base.yml：0–42 ES/OpenSearch；257–265 MySQL；320–335 对象服务；341–381 Kvrocks；398–414 NATS。 |
| [11] | tag docker/.env：24–52 doc engine / metadata / profile、ES；294–310 image/可选 embedding 服务。仅记录公共配置身份，不复制密码。 |
| [12] | tag LICENSE：开头第 0–4 行 Apache License Version 2.0。 |
| [13] | 官网 Releases：50–64 GA 日期与升级；65–121 RC 与 v0.27.2 日期。 |
| [14] | Dataset Overview：81–84 定义；98–102 Artifacts、Logs 和配置职责。 |
| [15] | Files: Dataset Document Management：82–94 列表及启用；122–157 解析/状态/重跑。 |
| [16] | Configuration：81–104 权限、Embedding/解析；119–140 Parser/OCR；286–291 Indexer。 |

所有 [n] 为本任务来源账本的编号，具体 URL 如下。未观察到的运行特征均保留在 VERIFY/BLOCKED 列，不能从本表推断安全或性能通过。

## Sources

[1] https://github.com/infiniflow/ragflow/releases/tag/v1.0.0 — RAGFlow v1.0.0 release
[2] https://github.com/infiniflow/ragflow/commit/db1cd5929a7885a3074547791f5ecc4d2f891739 — v1.0.0 release linked commit
[3] https://github.com/infiniflow/ragflow/releases/tag/v0.27.2 — RAGFlow v0.27.2 release
[4] https://github.com/infiniflow/ragflow/commit/a024bea0cd93f39e6652a42bf84dd20c55bc560b — v0.27.2 release linked commit
[5] https://raw.githubusercontent.com/infiniflow/ragflow/v1.0.0/docs/references/http_api_reference.md — v1.0.0 tag HTTP API source document
[6] https://ragflow.io/docs/v1.0.0/http_api_reference — HTTP API (1.0.0 rendered)
[7] https://raw.githubusercontent.com/infiniflow/ragflow/v0.27.2/docs/references/http_api_reference.md — v0.27.2 tag HTTP API source document
[8] https://ragflow.io/docs/v1.0.0 — Quickstart 1.0.0
[9] https://raw.githubusercontent.com/infiniflow/ragflow/v1.0.0/docker/docker-compose.yml — v1.0.0 compose
[10] https://raw.githubusercontent.com/infiniflow/ragflow/v1.0.0/docker/docker-compose-base.yml — v1.0.0 compose dependencies
[11] https://raw.githubusercontent.com/infiniflow/ragflow/v1.0.0/docker/.env — v1.0.0 env template
[12] https://raw.githubusercontent.com/infiniflow/ragflow/v1.0.0/LICENSE — v1.0.0 LICENSE
[13] https://ragflow.io/docs/v1.0.0/release_notes — Release notes 1.0.0
[14] https://ragflow.io/docs/v1.0.0/dataset_overview — Dataset Overview 1.0.0
[15] https://ragflow.io/docs/v1.0.0/files_dataset_document_management — Files: Dataset Document Management 1.0.0
[16] https://ragflow.io/docs/v1.0.0/dataset_configuration — Dataset Configuration 1.0.0
