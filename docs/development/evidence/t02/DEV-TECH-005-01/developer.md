# DEV-TECH-005-01｜RAGFlow v1.0.0 发行物核验

**结论：Git 标签指向已核对、镜像标签的摘要已分别核对；二者之间的构建来源未证实；不批准生产。** 目标固定为 `infiniflow/ragflow:v1.0.0` 和 `db1cd5929a7885a3074547791f5ecc4d2f891739`，不替换候选。基线原先没有预期镜像 digest；以下是观测值，不是与已批准 digest 的比较。后续若复核发现漂移，单独阻断，不以同名 tag、latest 或替代版本放行。

## Git 与版本化合同

GitHub 公开 `git ls-remote` 精确返回 `refs/tags/v1.0.0` → `db1cd5929a7885a3074547791f5ecc4d2f891739`；查询同时包含 `refs/tags/v1.0.0^{}`，没有单列 peeled ref；最终提交就是 ref 本身。公开 Release 链接指向同一完整 SHA，commit 页面已读取。未独立验证 Git 签名。`receipt.json` 保留命令、UTC 观察时间、返回状态、逐文件来源、锚点与原始响应摘要。

下列文件各自用 **tag 与完整 commit 两种地址 GET**，每一对原始字节相同。发行模板指定 `RAGFLOW_IMAGE=infiniflow/ragflow:v1.0.0`，CPU 服务使用该变量并包含 base compose；HTTP API 文档含 1.0 迁移、Create dataset、Retrieve chunks 等章节。此项只固定文档合同，不证明运行服务遵守合同。

| 文件 | 字节数 | tag 与 commit 的同一响应摘要 |
|---|---:|---|
| `docker/.env` | 25552 | `sha256:8731af638c0960dd4b7ef8af2f7916e64f4685eaa78d2b8be21c62e58b367832` |
| `docker/docker-compose.yml` | 2361 | `sha256:5bbd9546b0ef160295d0103301142034aa9cbb83822f988e36ed19681ad47cd7` |
| `docker/docker-compose-base.yml` | 17795 | `sha256:e0dce509980c2058c1887c1102218adf320a298bcf8dbeb201c6910c6027ad25` |
| `docs/references/http_api_reference.md` | 240523 | `sha256:ebee54323df39e03489699e5b198df48a95f39b3a21ef1d4042086c5284133fb` |

## Registry 身份

匿名 Registry 请求的 OCI index (`application/vnd.oci.image.index.v1+json`) 为 **647 字节**，固定引用为 `docker.io/infiniflow/ragflow@sha256:ed8dff41a7530ed8fb037fe7479a7c535429d42fa8d00aec28b54bcbc056934d`。按 tag 与按上述 digest 的 GET 得到相同字节；本地 SHA-256、Registry 的 `Docker-Content-Digest` 和 Docker Hub tag 元数据一致。两份子 manifest 均为 `application/vnd.oci.image.manifest.v1+json`；其原始字节、长度、返回头分别与父描述符匹配，少量配置元数据亦符合子 manifest 的 digest 和长度，并确认目标平台。

| 平台 | manifest 字节数 | 平台 manifest digest | config digest（不用于代替 manifest） |
|---|---:|---|---|
| linux/amd64 | 4667 | `sha256:206e3cdf760d7482cc881964b500ddda1541550877117ef4d737221ddddb6eea` | `sha256:bbcad2aa2e88b418353116aa172ec368df570b83f0e3b746a7930d7c224e9e33` |
| linux/arm64 | 4667 | `sha256:57cd1e6e12f135e21e40a5916fcb3929ceb238699b39260d59a2495a745a1d3a` | `sha256:2259bc76b14f0b3871166f041190242a9a2af9c52559b96a15d8559c898c0898` |

## 构建来源与边界

`commit → 镜像字节`：**UNKNOWN**。公开配置指向该镜像标签，但不是构建签名。两平台查到的 OCI version 标签为 `24.04`，未观察到可将应用映射到该 Git SHA 的 revision 标签。Registry 对 index 及两个平台 digest 的 referrers 请求都返回空列表；GitHub 匿名 attestations 请求返回 HTTP 403。这不证明别处没有签名。后续若要求来源闭环，需验证可信发布者签名的构建证明（commit 和 subject digest 同时匹配）。

GitHub 匿名 ref/commit API 返回 403；使用精确 Git 远端 ref 和公开网页补证。初次直连 Docker 元数据超时，成功的 registry 观察来自配置的匿名 HTTPS 出口，两条记录分别保留。没有获取镜像层、拉取完整镜像、部署、启动或访问业务实例；不覆盖依赖镜像、许可证、安全、容量或运行验收。

## 可复核证据

- `receipt.json`：Git、配置及 API 文档；`registry-receipt.json`：registry 成功请求；`provenance-receipt.json`：来源查询边界。均含 UTC 时间和请求位置；未保存 bearer、重定向签名参数或完整 config/env。
- `index.raw.json`、`child-0.raw.json`、`child-1.raw.json`：未重新序列化的原始 registry 响应；直接对文件运行 `sha256sum` 即可复算，不要格式化后再算。
- 运行 `python verify.py` 可离线复核回执与上述三份原始字节。采集脚本为 `collect.py`、`registry_route.py`、`provenance.py`，重新采集宜用新的目录保留原始观察。
- 上游定位：`https://github.com/infiniflow/ragflow/releases/tag/v1.0.0`；`https://hub.docker.com/v2/repositories/infiniflow/ragflow/tags/v1.0.0`；`https://registry-1.docker.io/v2/infiniflow/ragflow/manifests/sha256:ed8dff41a7530ed8fb037fe7479a7c535429d42fa8d00aec28b54bcbc056934d`。其余地址逐项列在 JSON 回执。


**归档定位：** 上述文件名相对本地原始 `rag/` 证据目录。完整回执和原始 manifest 按原始字节保存于仓外。报告不声称所有配套依赖已锁定，不声称 commit 与镜像受签名绑定。
