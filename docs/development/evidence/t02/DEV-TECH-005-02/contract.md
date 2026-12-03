# DEV-TECH-005-02｜固定版 RAGFlow 联调对照卡

**用途：** 在隔离环境验证 `AC-TECH-005` 的基本接口合同。制卡时业务请求为 0；后续[本机单租户原生 API 实测](../local-runtime-2026-12-03.md)覆盖建库、上传、解析、限域检索和块引用。该运行与 StarCore 企业权限验收分开；本卡不新增对外 API，不改变 ADR-001/002。

**输入：** RAGFlow `v1.0.0`，源码提交 `db1cd5929a7885a3074547791f5ecc4d2f891739` 中的 `docs/references/http_api_reference.md`（原文 240,523 字节，SHA-256 `ebee54323df39e03489699e5b198df48a95f39b3a21ef1d4042086c5284133fb`）。以下行号为原始 Markdown 的 1 起始行号。镜像与平台摘要另见[固定发行物](../DEV-TECH-005-01/qa.md)；未证明该镜像由该源码提交构建。StarCore 侧责任见[集成设计 §§4–7](../../../../product-plan/RAGFLOW-INTEGRATION-DESIGN.md)。

**何时能执行：** 须有实例及版本、隔离域与目标平台、允许的操作和期限、角色托管、样本与关联企业、引擎依赖和模型/出站范围的非秘密批件；新建、上传、解析、保留及清理各按获批范围做。不符时不连接，不切换为其他发行版。引擎操作限获准服务端，不能用员工浏览器或实际密钥演示。选一个已批准且应产生可定位命中的文档版本。下列 `D`、`X` 分别表示本次实际回读的库和文档 ID，不是预置样本。

| 顺序 | 引擎文档合同（省略统一前缀 `/api/v1`） | 实测时如何判定，何时停止 |
|---|---|---|
| 建库及回读 | `POST /datasets`：指定 `name`、内置模式 `parse_type=1` 与 `parser_id=general`；记录返回的 `data.id`，再 `GET /datasets?id=D`（529–685、865–946）。 | 按唯一 ID 核对实际库及批准的模型配置；由 StarCore 将该库的所属企业、业务库及索引代次与这个 ID 绑定。名称相同或引擎 `permission=me` 不能证明所有权或企业 ACL。 |
| 上传并绑定版本 | `POST /datasets/{D}/documents?type=local`：multipart `file`。上传响应示例为 `data[].id`、`dataset_id`；`GET /datasets/{D}/documents?id=X` 的列表示例使用 `data.docs[].knowledgebase_id`（1018–1129、1364–1507）。 | 单次只上传获准的一个版本；要求两步均指向 `D`，文档唯一匹配 `X`。StarCore 比对原件摘要、业务版本和代次。对象不明即停；超时先对账，不按名称认领，不自动重传。 |
| 解析及分块 | 内置模式 `POST /datasets/{D}/chunks`，body 中 `document_ids=[X]`。按上一步回读 `run`，再 `GET /datasets/{D}/documents/{X}/chunks`（1414–1425、1580–1644、1863–1950）。 | HTTP 与业务码各记一项，受理不等于就绪。文档对 `run` 筛选项定义 `0/UNSTART`、`5/SCHEDULE`、`1/RUNNING` 为未完成，`2/CANCEL`、`4/FAIL` 不放行；记录实例实际返回的值和类型。仅 `3/DONE` 对应的成功终态且存在属于 `X` 的可用预期块才继续；超时、类型语义未知、空块或对象错配均不进入检索。 |
| 限定范围检索与引用 | `POST /retrieval`，`question`、`dataset_ids=[D]`、非空 `document_ids=[X]`；明确 `include_knowledge_compilation=false`、`use_kg=false`。返回示例有 `data.chunks`、`data.doc_aggs`、`data.total`（2434–2467、2503–2537、2570–2610）。 | 范围只来自服务端当前授权；正例须命中预期样本。逐块核库/文档/块，回查有效业务版本、代次和权限。聚合的文档名、计数等也不能泄露越界对象。引用落到该版本及实际定位；`positions` 为空不造页码。版本切换后，新请求仅用已验的新代次，不把旧引用重定向到新块。 |

**每一步分别判定。** 先看 HTTP 状态，再看业务 `code` 是否为 `0`；需要返回对象时，还须核 `data` 的结构与绑定。请求失败、超时、缺字段、无法确认成功或对象不符，都不进入下一步；解析受理仍需独立回读终态。通用响应约定见原文 10–54 行。

**固定版实现补充（非运行结果）：** 上表引用的是固定文档示例。相同提交的 `internal/handler/document.go` 在 `mapDocumentListItem` 输出 `dataset_id` 和 `ingestion_status`；`COMPLETED` 为此格式的成功终态，`CREATED`、`SCHEDULED`、`RUNNING`、`STOPPING` 不视为完成，`FAILED`、`STOPPED` 不放行。不能将一套格式的库 ID 与另一套格式的状态拼起来判定。`internal/service/chunk/chunk.go` 生成的块 `id` 与 `chunk_id` 应一致。每页以过滤前的实际返回行数和分页偏移核对 `total`；超出末页的空页可接受，但不能作为已找到预期块的证据。

**隔离判据属于 StarCore，不是上游承诺。** 用各自获准的身份核对有权正例、同集团未显式共享的跨企业拒绝、空或不明范围、撤权后的新请求与在途结果。空范围应在引擎调用前拒绝，不能省略过滤退为整库。检索、重排任一阶段不能证明限域就停止；响应返回后、送入模型前再核当前 ACL。撤权后还要复核缓存、历史引用及模型输入；不可用真实模型调用代替出站批准。不得将未授权内容放入模型上下文、SSE、日志或错误消息。

**回执最小集：** 每步记时间、批准号、脱敏角色/对象关联号、有效版本及 ACL 修订、HTTP 状态、业务 `code`、绑定/终态、实际观察和差异；负例分清“未调用引擎”与“已调用但结果为空”。受控回读证据与保留/清理结果单列；不记录密钥、正文或可登录地址。任一步未执行标 NOT_TESTED，不以示例响应、这张卡或单次 HTTP 200 验收。
