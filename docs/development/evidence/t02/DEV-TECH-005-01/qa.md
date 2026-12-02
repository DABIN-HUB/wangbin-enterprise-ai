# DEV-TECH-005-01｜独立 QA：锁定引擎发行物

**裁决：PASS，仅限本叶项。** 固定 Git ref、主镜像 index、两个平台 manifest、版本化 API 与部署依赖声明都有可重放证据。本项交付的是可按摘要引用的验证候选，不是可信构建证明或生产批准。**DEV-TECH-005-02 的任务依赖满足，执行许可未满足；不启动实例。**

管理基线 `eef3456193a9700001f93df520e94bd6102b6d82`，被测工程基线 `119a5006c9eb5eaaf9060562c7b09c0779e587e0`。判据：`docs/development/MASTER-TASK-BACKLOG.md:202–209`、`ROLLING-EXECUTION-V1.md:632–663`、`docs/product-plan/T01-ACCEPTANCE-PLAN.md:118`、`ARCHITECTURE-DECISION-RECORDS.md` 的 ADR-012。两提交间本叶项从 `NOT_STARTED` 到 `IN_PROGRESS` 为调度记录，不是开发验收结果。独立 QA 观察日：2026-12-02，时间均为 UTC。

## 1. 固定对象与合同

QA 独立执行匿名 `git ls-remote`，同时查询 tag 及其 peeled ref；09:11 只返回 `refs/tags/v1.0.0` → `db1cd5929a7885a3074547791f5ecc4d2f891739`，未另列 peeled ref。09:12:18 的 GitHub Release 正文链接到这个完整提交。网页的 Verified 标记指 **Git 提交**；QA 未作独立的 Git 签名验证，更不能把它当作容器签名。

09:12:17–18 发起八次匿名 GET，用 `read()` 取得原始字节，先比较每份文件的 tag 与完整 SHA 两个地址，再对照 `../rag/receipt.json` 的 `*-tag` / `*-sha` 字段。八次均为 HTTP 200；四对字节相同，长度和 SHA-256 与开发回执相同。以下行号是**原始源文件**行号，不是网页渲染行号。

| 发行文件 | 字节数 | 两种地址的原始字节 SHA-256 |
|---|---:|---|
| `docker/.env` | 25,552 | `8731af638c0960dd4b7ef8af2f7916e64f4685eaa78d2b8be21c62e58b367832` |
| `docker/docker-compose.yml` | 2,361 | `5bbd9546b0ef160295d0103301142034aa9cbb83822f988e36ed19681ad47cd7` |
| `docker/docker-compose-base.yml` | 17,795 | `e0dce509980c2058c1887c1102218adf320a298bcf8dbeb201c6910c6027ad25` |
| `docs/references/http_api_reference.md` | 240,523 | `ebee54323df39e03489699e5b198df48a95f39b3a21ef1d4042086c5284133fb` |

- `docker/.env:36–58,321` 是**上游公开发行模板**：默认 CPU、Elasticsearch、MySQL；主镜像为 `infiniflow/ragflow:v1.0.0`。`docker/docker-compose.yml:2,6–13` 引入 base 并通过 `RAGFLOW_IMAGE` 选主镜像，MySQL 的 `depends_on` 条件标明 `required: false`。未读取本地环境文件。
- `docker/docker-compose-base.yml:2–5,266–273,330–331,352–361,411–412`：默认搜索配置解析为 `elasticsearch:8.11.3`；元数据 `mysql:8.0.40`；对象服务虽名 `minio`，实际声明 `pgsty/silo:RELEASE.2026-08-06T00-00-00Z`；缓存/检查点 `apache/kvrocks:2.16.0`，队列 `nats:2.14.2`。OpenSearch、Infinity、TEI 等是可选配置；例如该 Infinity tag 带 x64，不能从主镜像 arm64 推导整栈可用。所选依赖镜像各自的 digest、模型制品、镜像内软件清单和分发许可**没有**核定。
- `docs/references/http_api_reference.md:62,529,1018,1364,1580,2434` 对应迁移、建 Dataset、上传 Document、回读列表/状态、提交解析、取回 chunks；固定版路径包括 `POST /api/v1/datasets`、`POST /api/v1/datasets/{dataset_id}/documents`、`POST /api/v1/datasets/{dataset_id}/chunks`、`POST /api/v1/retrieval`。仅确认合同来源与动作，不是任何一次业务调用；HTTP 200、业务成功码和异步作业完成要分别检查。

## 2. 容器身份：从原始字节到平台描述符

固定引用：`docker.io/infiniflow/ragflow@sha256:ed8dff41a7530ed8fb037fe7479a7c535429d42fa8d00aec28b54bcbc056934d`。原任务未预置已批准的 digest，此值是可重放的**观测锚点**。独立解析 `../rag/index.raw.json` 及 `child-0.raw.json`、`child-1.raw.json`，不重新序列化，不运行开发者的 `verify.py`。索引是 `application/vnd.oci.image.index.v1+json`，647 字节；恰有以下两个平台：

| 平台 | manifest 字节 | manifest digest | config 字节 | config digest |
|---|---:|---|---:|---|
| linux/amd64 | 4667 | `sha256:206e3cdf760d7482cc881964b500ddda1541550877117ef4d737221ddddb6eea` | 11991 | `sha256:bbcad2aa2e88b418353116aa172ec368df570b83f0e3b746a7930d7c224e9e33` |
| linux/arm64 | 4667 | `sha256:57cd1e6e12f135e21e40a5916fcb3929ceb238699b39260d59a2495a745a1d3a` | 11998 | `sha256:2259bc76b14f0b3871166f041190242a9a2af9c52559b96a15d8559c898c0898` |

09:12:17 的 Docker Hub tag GET（200）返回同一 index digest 及两套平台/digest。09:13:26 发起 Registry GET：按 tag、按 digest 两份 index、两份子 manifest 均为 200；本次字节逐一等于留存文件，HTTP `Docker-Content-Digest` 等于本地 SHA-256。两个子项同时满足父描述符的 digest、size、mediaType，对应小 config 经 307 后返回 200；对每份 config 重算 digest、字节数并核 OS/arch。每个平台仅**列出** 23 个层描述符，未请求层。两份 config 仅见 version 标签 `24.04`、无应用 revision 标签；不是 RAGFlow 版本或来源不符的反证。

**差异与证据不足分开处理。** 开发在 08:44 直连 Hub 超时、GitHub ref/commit API 为 403，随后 08:46–47 匿名出口成功；QA 在匿名 HTTPS 出口得到上述 200。网页读取器未取到 Hub 响应，这不是 tag 不存在。历史与本次 Release HTML 字节数 347347/347367，Hub JSON 字节数 1133/1132，原始响应并非逐字相同；逐字段对照的 commit 链接、tag/index digest、平台及子 digest 一致，不能用动态页面散列判镜像漂移。此次固定源码/OCI 字节未见 mismatch。

**签名来源：UNKNOWN。** 08:50 的开发回执及 QA 09:13:26 的匿名查询均显示 index 和两个子 manifest 的 Registry referrers 为 200、列表为空；GitHub 针对 index 的 attestation 查询本次 09:13:35 为 403。均非对所有签名渠道的否定。若准入要求证明 commit 构建了该镜像，须由可信发布者给出并验签：源码仓库及完整 commit 匹配、subject digest 匹配固定 index 或明确的平台制品；不能用同名 tag、短 SHA 或 GitHub 提交签名代替。该证明不是总账第 208 行的静态验收项。

## 3. 证据定位与复核

本批次只读开发件 `../rag/DEV-TECH-005-01.md`，4830 字节，SHA-256 `c0ba820f6af60c6cd39d81ca29901fcac1db983cc983f89d09f0fb5cd2a63f12`；`receipt.json`、`registry-receipt.json`、`provenance-receipt.json` 分别记 Git/文档、Registry、来源查询的请求目标、状态和 UTC 时间。公开定位：`https://github.com/infiniflow/ragflow/releases/tag/v1.0.0`；四份文件在 `https://raw.githubusercontent.com/infiniflow/ragflow/<ref>/<发行文件>`；Hub `https://hub.docker.com/v2/repositories/infiniflow/ragflow/tags/v1.0.0`；Registry 根 `https://registry-1.docker.io/v2/infiniflow/ragflow`，相对端点为 `manifests/<tag 或 digest>`、`blobs/<config digest>`、`referrers/<digest>`。只使用匿名元数据通道，不留 token、签名跳转地址、完整环境或 config。

实际执行的命令（哈希命令于开发证据 `rag/` 中只读运行）：
```sh
GIT_TERMINAL_PROMPT=0 GCM_INTERACTIVE=never git -c credential.helper= -c http.followRedirects=false ls-remote --exit-code --tags https://github.com/infiniflow/ragflow.git 'refs/tags/v1.0.0' 'refs/tags/v1.0.0^{}'
sha256sum DEV-TECH-005-01.md index.raw.json child-0.raw.json child-1.raw.json receipt.json registry-receipt.json provenance-receipt.json
```
独立 Python 检查用 `Path.read_bytes()`、`hashlib.sha256`、`json.loads` 比较父子描述符，并用 `urllib.request` 对上述响应作原始字节、头部和平台比对；树与在线 readback 断言均通过。原始文件摘要见上表，在线观察时间与方法如上。

## 4. 下游如何使用此裁决

- **现在可以：** 将此固定引用及 API/依赖表用于编写 `DEV-TECH-005-02` 的隔离验收用例。复取 tag 时如 digest 或平台描述符不同，保留双方观察并阻断变更；不得自动选 latest、DEV 或其他版本。
- **现在不可以：** 运行 `DEV-TECH-005-02`，或将 `AC-TECH-005`、V03 的实例部分、T02、生产标为通过。先由所有人核准隔离实例、实际平台与依赖摘要、测试身份/数据和模型及出站范围。再按 Dataset → Document → 解析终态 → 检索/引用留回执，验证授权正例、跨租户拒绝和撤权。部署、实际 ACL、供应链安全、许可证、容量与恢复均未验收。
