# DEV-TECH-001-02｜独立 QA 回执（2026-12-02）

| 对象 | 裁决 | 可据此决定什么 |
|---|---|---|
| 公开文档与精确制品复核 | **PASS（限下列事实，含 §3 修正）** | 3 个 BOM POM、3 个真正入选的代表 JAR 均与前叶摘要相同；2 个模型源码样本与指定文档提交逐字节相同。可归档这些事实，不能据此签署支持、重建或运行兼容。 |
| 本叶 `DEV-TECH-001-02` | **BLOCKED** | 社区项目可识别；针对本企业、本平台、两个精确 fork 的补丁承接、批准的升级窗口与可用回退环境均无可查签认。退出卡能用于拒绝变更，尚不能用于执行切换。 |
| `TECH-001` / V01 生产准入 | **BLOCKED / NO-GO** | `AC-TECH-001` 的兼容、恢复演练均 **NOT_TESTED**，Q19 待所有者书面决定。不改总账，不签父任务，不启动或切换。 |

## 1. 冻结输入与边界

独立 QA，以只读 Git 对象（不是浮动工作树）及匿名公开发行物核验。管理基线 `89a2ee005d3868934561b61ab9db9bbb9d4466af`：`docs/development/MASTER-TASK-BACKLOG.md:225,231–232`（前叶完成，本叶账面 IN_PROGRESS）；`docs/product-plan/T01-ACCEPTANCE-PLAN.md:114`；`docs/product-plan/TECHNICAL-BASELINE-OPTIONS.md:53–82,210`。本回执把“独立复核已交付”与“叶任务验收通过”分开。

- Developer 冻结件（本目录，原始文件字节）：`developer.md` SHA-256 `36de062d09ba3eb9524565171fa7e7f696d7bcf51110256c169071d45c232387`；`evidence.json` SHA-256 `872f74e380d531e0511159676da28481476e68a39fddde61c66907572f419c19`。均与给定基准相同，未改写。
- 前叶证据提交 `c0680552027d61940ae0faa65ee0c7bf934c9288`，目录 `docs/development/evidence/t02/DEV-TECH-001-01/`。`comparison.json` 的 Git blob 内容 SHA-256 `69704595bf2a266d756092b2a8edd9a33baafd1c1aaad27f7d3720a1a1365b6c`；仅将 LF 转 CRLF 得 `45bc113412d3bbd15633499b9a7cd830752df845b8742a082426d86cf6fe5c52`，解释前叶回执的 ZIP 内文件口径，本轮未重验 ZIP。`qa.md` 的 Git blob 内容 SHA-256 `8afdbd9f6ecafd04b80abfc4164fd8f7f55c13d5146cd83d0f4ef2ad2159fb28`。两文件在管理基线与前叶提交间字节相同。
- 前叶实际解析业务源码 `119a5006c9eb5eaaf9060562c7b09c0779e587e0`。其 QA 第 13、26、29–43、45–61 行记录：Windows amd64，Oracle Corporation OpenJDK `25+36-3489`，Maven `3.6.3`，有效 source/target `25/25`；该轮是解析，不是已打包、启动或运行。两树摘要引用前叶比较表（server `bd365ef3066d5cb685a3d4dda8c2534c64d6b11e6b8a7af6bf9c7195c9e30fe6`，AI1 `dc994c9a05946a523bcec43391fbc43a477aaaf0d554c74a4d5067af4166aee1`），**本轮没有重跑 Maven**。

## 2. 可采信的证据

根据前叶 `bomImports[*].coordinate` 和 `modules.ai1.originsAndSelectedJars[*].managed + selectedPaths` 构造 Central 路径（不是从候选 BOM 猜选中 JAR）。独立 GET 原始响应体、算 SHA-256，与前叶 `pomSHA256` / `jarSHA256` 以及冻结 JSON 交叉对照。Boot 核心在 server 也命中相同摘要。两 fork 的代表 starter 都是 AI1 直接 compile；前叶全 scope 下 AI1 分别选中 52、3 个该组节点，默认 server 为 0、0。BOM 仅为管理 POM，本表不是 55 个 fork 节点全量验签或最终包清单。

| 公开读回编号 | 精确坐标 G:A:type:V | 字节数 | 本轮 SHA-256（均匹配前叶） |
|---|---|---:|---|
| H01 | `org.springframework.boot:spring-boot-dependencies:pom:4.1.2` | 141,480 | `3ebfa36de39b9231236456542b09daa0d071b6f4780209323dbe6795a4522124` |
| H02 | `cn.iocoder.spring-ai:spring-ai-bom:pom:2.1.0-jdk25-preview-20261119` | 54,101 | `a112cbbebada93f163660b58eea2d276e101d0e0cd4ba913186a2b2bf22e80d3` |
| H03 | `cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-bom:pom:1.1.2.2-jdk25-20261119` | 5,703 | `71bd3641d0718f0b2982cb7b200d8b7ca2814bfa2512c8e6bde770a7be78af2f` |
| H04 | `org.springframework.boot:spring-boot:jar:4.1.2` | 1,392,971 | `1fbf6443a301eb9a098bd024149c0edc6578b073f75da8c98bc1af84c43a8f59` |
| H05 | `cn.iocoder.spring-ai:spring-ai-starter-model-openai:jar:2.1.0-jdk25-preview-20261119` | 2,322 | `69dadc607c1a012e3da1fc87d507f7c67ff7cf4f591fb1f315020dbd4e64b4d8` |
| H06 | `cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-starter-dashscope:jar:1.1.2.2-jdk25-20261119` | 2,510 | `816037d47a9814dfd3e58010213e0ff4b8205c60a967248791fd02795fe5b780` |

发行者 README（H21/22，各第 19、27 行）将以下两条 2026-11-19 发行线配在 Boot 4.1.2 上，Central 两个 BOM 目录也显示该日（H36/37）。POM 的组织字段分别列 Broadcom、Alibaba Cloud，许可证字段均声明 Apache 2.0；仓库指向芋道社区、两份 BOM 均无 `scm/tag`（H02/03）。这些不是上游官方发行或上游为 fork 提供服务的证明，也不构成整包许可审核。

| fork | 可核的说明提交 / 生产者所述上游 | 独立源码抽样（未转码、未改换行） |
|---|---|---|
| `cn.iocoder.spring-ai:2.1.0-jdk25-preview-20261119` | 说明 `10e2f42da488e6f09974a883871d50f4f8ff1ab0`；Spring AI 上游 `4cce4caa9653092624b20ae1113633b3ad97d256`，按 SHA 可读 POM（H21/23/25/27）。 | OpenAI starter POM → 同版 `spring-ai-openai`（H19）。该模型 `sources.jar` 的 40 个 Java 中比较 1 个 `OpenAiChatModel.java`（H30/31），90,513 字节，SHA-256 `740fb474838498f19ce2a4f53ea63f64dafee6b6fc6e7de9c695496da8cf5f99`。 |
| `cn.iocoder.spring-ai-alibaba:1.1.2.2-jdk25-20261119` | 说明 `59ab3e10679dc48862a211b7bb47d8f71d49b188`；Alibaba main `17e26ff6fe951d605771c1845229ca3edb043634`，extensions `72fcf8ae1b89fdc22d771f8d6a5c30a8271550fb`，须分别追溯（H22/24/26/28/29）。 | DashScope starter POM → 同版 `spring-ai-alibaba-dashscope`（H20）。该模型 `sources.jar` 的 137 个 Java 中比较 1 个 `DashScopeChatModel.java`（H32/33），34,325 字节，SHA-256 `4747c53ca55ee50dcbf1aa66697e0451b3a2e5ad31c0aa232a9f3f6ed07ea9b8`。 |

两个 starter 自身的源码包只有 LICENSE、pom.xml，无 Java 文件（H34/35）；不能拿空 starter 样本充数。两个说明提交的根 POM 还是 `2.1.0-jdk25-SNAPSHOT`、`1.1.2.2-jdk25-SNAPSHOT`。兼容说明有开发阶段未发布措辞，不能推翻 Central 已存在的精确发行物，也不能给出构建 SHA。H36–39 均列出 `.asc`，本轮没有验签或确认签名人，目录未见具名构建证明；不是断言维护者从无私下证明。未获二进制→构建 SHA/输入、完整 diff、补丁覆盖、SBOM/NOTICE 或可验证重建。不能把抽样一致提升为整个二进制来自该提交，更不能推导已回补某项上游修复。

独立 `git ls-remote`：仅查两公开平台的 `refs/heads/*` 与 `refs/tags/*`；GitHub/Gitee 的同仓输出相同。Spring AI 两边各 15 行、Alibaba 各 21 行（含解引用行），均无 `20261119` 发布 tag，有较晚 tag。范围是查询时远端广告，不能证明 tag 从未存在，分支头、说明提交和后来 tag 均非旧版的发版证明。另查 Boot 官方：`v4.1.2` tag 对象 `11ad5188414fac995b419fac35ac2de4d1096c28` → commit `634e6fd6bc2e475d745c0bdceb8e775864f7f2ec`；`v2.7.14` 对象 `e4acba14ed0c86c696fa515570b8491aa7b63393` → `e538ddb3655fa742400324bfb4f4fb91db420315`。官方 tag 可定位源码，也不是对此处 JAR 的重建证明。

## 3. 支持政策适用范围与需修正的读法

| 对象 | 可核的版本、日期、适用范围 | QA 不接受的推论 |
|---|---|---|
| JDK 25 | 2025-09-16 GA；OpenJDK 归档列 `25+36` / `jdk-25-ga`，并警告归档不含最新安全修复（H07/43/44）。Oracle 路线 2026-10-20 更新：仅适用有相应权益的商业 Oracle JDK；Java 25 Premier 2030-09、Extended 2033-09，脚注均为“或更晚”（H08）。Temurin 25 可用性至少至 2033-09，专属 SLA 需商业支持（H09）。 | 本地 JVM 的 `Oracle Corporation` 不等于 Oracle 商业发行/订阅，Temurin 不是本机已选发行版。未校验 `-3489` 安装包；不把初始 GA 归档与后续补丁或生产镜像视为同一物料。 |
| Boot 4.1.2 / Maven | Boot 4.1.2 于 2026-10-23 发布；tag 文档 Java 17–27、Maven ≥3.6.3，第三方要求另计（H10/11）。4.1.x API：OSS 至 2027-07-31、商业至 2028-07-31；观察时 OSS patch 4.1.3、enterprise 4.1.2.1（H12）。政策将订阅与官方发行包的修复交付区分于社区 fork（H15）。Maven 3.6.3 于 2019-11-25 发布；Apache 页面仅维护最近两条 GA 线末版，3.6.3 已不在维护范围（H16）。 | 满足最低构建要求不等于构建工具在保；版本线日历不是本企业对精确 patch 的 SLA。不改前叶重放基准；生产构建另选并验证受维护工具或提供可审核维护安排。 |
| Boot AOP 2.7.14 | 2023-07-20 发布（H42）。H17/18 与前叶两树显示 `captcha-spring-boot-starter:2.0.0 → spring-boot-starter-aop:2.7.14:compile`；验证码 POM parent 为 2.7.14，SCM 是通用 master。2.7.x API 的 OSS 截止 2023-06-30，2023-11-23 的 2.7.18 公告则以该发布标志 2.x OSS 结束；商业线表至 2029-06-30（H13/14）。 | 不抹平两个历史口径；均不构成今天的 OSS 修复承诺。旧 starter 不是第二套旧 Boot 核心，不继承 4.1.x 支持；未见对 2.7.14、第三方验证码或混用组合有效的企业权益。 |

**升级卡修正（Developer 第 62 行）。** 2026-12-02 社区 README 的精确配对是 AI `2.1.1-jdk25-preview-20261202` + Alibaba BOM `2.1.0.2-jdk25-preview-20261202`，表列主线宿主为 **Boot 4.2.0**（H40 原始第 18、37、45 行），不是原 4.1.2 同 minor 的补丁。且该 Alibaba BOM 实际管理的 DashScope starter 是 **`1.1.2.2-jdk25-20261202`**（H47:90–94），其发布 POM 还声明 Boot starter **4.1.2**（H48:45–49）。直接把 BOM 版号套到 starter 的探测是 404（H45）；沿 BOM 真实坐标则 200。宿主矩阵、组件 POM 声明、消费者最终选版三者不同；这里没有新候选依赖树，不能宣称新组合已坏或已可用。另一条官方 Boot `4.1.3` / Spring AI `2.0.3` / Alibaba `2.0.3.0` 有发行者对齐说明（H41），同样不是已验替代或回退包。两路线均需隔离重验，不自行选择。

## 4. 哪些缺件必须阻断

下列为**角色应交材料**，不是已任命的个人或虚构的 SLA。在本次固定输入及公开证据内未取得，不断言企业别处一定没有。只需非秘密元数据和受控材料引用，不交合同全文、许可证密钥、账号、真实数据或凭据。

| 项目 / 补件责任 | 复审所需的最少非秘密元数据 | 未满足时 |
|---|---|---|
| 生产发行和权益：平台负责人、支持权益持有人 | JDK/Boot/构建工具的发行方、包类型、OS/架构、精确 build 与包/镜像摘要；适用组织、环境、组件/版本、有效期、除外项、受理渠道、权益或内部接管编号；旧 AOP/验证码单列书面处置。 | 不把公开 LTS 日历或下载成功当成已支持。 |
| 两个 fork 的维护：依赖/安全负责人，逐 fork 签认 | 主责/替补及升级联系人、工单别名；严重度、起算点和响应/缓解/修复/验证发布时限，轮值、终止通知。无商业承诺可提内部承接，但须有发布权、维护资源和负责人签认。每条线交制品摘要→不可变构建 SHA/参数→上游（含 extensions）、差异及补丁表；可验证签名关联或独立重建，SBOM、LICENSE/NOTICE、公告映射及扫描凭据索引。 | 无人承接、来源不能证实或补丁超签定时限，冻结候选，转退出评审。 |
| 升级：发布经理、环境所有人、应用维护者、独立 QA | 变更单号，常规/紧急窗口起止、时区、冻结点、审批/中止人；隔离环境别名/授权和与目标差异、候选及基线全套摘要、逐项变更及实际依赖树/最终 classpath；脱敏样本、预期结果、签认记录。 | “按季度”只是建议；生命周期截止也不是已批准的变更窗口。无签认不排期、不换版。 |
| 回退：发布经理、平台/数据所有人、独立 QA | 同环境上已验旧 JDK、应用、依赖、配置的不可变版本/摘要；schema/迁移版本、可读一致的快照/恢复点 ID/时间与摘要、旧版本读写兼容及不可逆变更处置；恢复步骤版本、切流/停流授权、RTO/RPO 数值与单位、实测耗时/数据损失、样本校验及重新开放批准。 | Git 提交、依赖树、备份计划或拟升级版本都不是恢复点。无旧目标、无授权或超阈值，不切换、不恢复流量；首发无可恢复旧部署时保持不发布。 |
| 所有者决定：产品所有者 | Q19 的书面选择或延期、边界、决策单号；隔离验证授权与最终生产批准分别记录。 | QA 不代选，不启用 AI1，不签 TECH-001/V01。 |

**退出卡执行性。** 当前可执行的只有“不发布，保持原环境，记录缺件”。若获单独授权，先用已验旧包/配置和匹配恢复点在隔离环境验证基线，再逐项改动 JDK、Boot、两个 BOM 和适配层；保留旧样本并对比。验证失败、支持终止、补丁超期、来源不明即停止推进。4.1.x 若无适用续保/已验迁移，须在 2027-07-31 社区窗口结束前做处置；旧 2.7.x 例外现在就需处理。回退演练只在已批准的恢复点/环境进行：摘除候选、恢复匹配的旧制品/配置，必要且获授权时恢复数据；核对摘要、schema、权限、数据一致及实测 RTO/RPO，经独立签认才可恢复流量。上述均非本轮已执行事项。

**隔离验收须保留的历史反例**（前叶 `qa.md:45–61`，并非本轮运行故障）：① 验证码/旧 AOP：验签发、校验及拒绝路径，确认切面恰一次；② AI1 `swagger-annotations:2.2.31` 与 `swagger-annotations-jakarta:2.2.55`：60 个同路径 class、6 个字节不同，核最终 `Schema.class` 来源，比较 OpenAPI、结构化输出及序列化；③ `jsr305` server/AI1 为 3.0.1/3.0.2、`objenesis` 为 3.6/3.3，AI1 后者经过测试依赖，须区分编译/测试/打包，不强求独立模块同版；④ 对同一组脱敏历史会话/消息、权限与拒绝、模型模拟端契约、SSE 取消/终态做新旧对照。类来源不明、未解释的行为或数据变化、恢复超阈值均中止。**兼容、升级实操及恢复演练：NOT_TESTED。**

## 5. 读回定位与复核方法

H01–41 对应冻结 `evidence.json.http[].id`（含 URL）；下表是 **QA 新 GET**，不是转抄 Developer 的散列。41 个定位均返回 200；其中 35 个整个响应体与冻结值一致，6 个动态 HTML 字节不同（H08/09/10/14/15/41），政策/公告结论按正文而不是页面哈希判断。H42 起为 QA 补充路线；失败探测与成功物料分列。只取匿名公开 POM/JAR/源码及政策；未联系厂商、未查企业私有权益、未签约采购、未用凭据、未取受限资料。未执行项目构建、装配、服务、数据库、真实模型、切流或恢复，未写仓库、总账、冻结输入。

复核：对 Git 文件用 `git show <提交>:<路径>` 重算原字节；对 Central 精确 URL 计算 HTTP 200 原字节 SHA-256；将模型 `sources.jar` 在内存中按 `ZipFile.read` 读取指定条目，与固定 SHA 路径的 raw Java 作 `bytes == bytes` 比较；两个 starter 自身不能代替模型包。远端执行匿名 `git ls-remote <URL> 'refs/heads/*' 'refs/tags/*'`（Boot 只查两个精确 tag 和解引用），非 clone 或构建。每个 HTTP 响应的观察 UTC、大小、摘要如下，公开链接用定位符表示。

| H | 独立观察 UTC | HTTP / bytes | SHA-256 / 说明 |
|---|---|---|---|
| H01 | 2026-12-02T10:08:24+00:00 | 200 / 141,480 | `3ebfa36de39b9231236456542b09daa0d071b6f4780209323dbe6795a4522124` |
| H02 | 2026-12-02T10:08:24+00:00 | 200 / 54,101 | `a112cbbebada93f163660b58eea2d276e101d0e0cd4ba913186a2b2bf22e80d3` |
| H03 | 2026-12-02T10:08:24+00:00 | 200 / 5,703 | `71bd3641d0718f0b2982cb7b200d8b7ca2814bfa2512c8e6bde770a7be78af2f` |
| H04 | 2026-12-02T10:08:24+00:00 | 200 / 1,392,971 | `1fbf6443a301eb9a098bd024149c0edc6578b073f75da8c98bc1af84c43a8f59` |
| H05 | 2026-12-02T10:08:24+00:00 | 200 / 2,322 | `69dadc607c1a012e3da1fc87d507f7c67ff7cf4f591fb1f315020dbd4e64b4d8` |
| H06 | 2026-12-02T10:08:24+00:00 | 200 / 2,510 | `816037d47a9814dfd3e58010213e0ff4b8205c60a967248791fd02795fe5b780` |
| H07 | 2026-12-02T10:08:24+00:00 | 200 / 106,575 | `71df33994328fd2daaa951c196270821f02862f77f73775f53bbbc0eedd861a4` |
| H08 | 2026-12-02T10:08:24+00:00 | 200 / 49,320 | `e557d7f8347830ec46eddc1c9fa537383fc2db3157f0910ea8948c2cdcc59b81` |
| H09 | 2026-12-02T10:08:25+00:00 | 200 / 169,807 | `c3560afecb5b946729c4c44a1f17c64cde875bfe06113e6d4b68a092ceab610d` |
| H10 | 2026-12-02T10:08:28+00:00 | 200 / 395,316 | `bb07f320de233701c24d270640e0ad17bd56fe2abc0924bc8a5d3335099434ef` |
| H11 | 2026-12-02T10:08:28+00:00 | 200 / 1,647 | `c7aee506692290e6e3c136fc89e23689732e2b88412b7636622c02f956f9e515` |
| H12 | 2026-12-02T10:08:28+00:00 | 200 / 511 | `8a24c4140fc1d22387716da251af060594740968f68e546311cdee161bfe50f6` |
| H13 | 2026-12-02T10:08:29+00:00 | 200 / 490 | `f599ee4b1beb5fb54be3a9c034de33a022eb5b1413b024c24921f698fae96104` |
| H14 | 2026-12-02T10:08:29+00:00 | 200 / 398,067 | `b8413150ae6883c64c51c080d08f002dbe1a3f8e8e2ddeb4dcf79fa0e384a6e5` |
| H15 | 2026-12-02T10:08:30+00:00 | 200 / 392,063 | `9ba6153f4ee52e41aa680a6eba08ac922468fac0aac42ff3498e38a85a044f30` |
| H16 | 2026-12-02T10:08:30+00:00 | 200 / 45,531 | `322fd00ef255fa40ab0e9750cc9a01c4cd10ca2bdc339ad52b26a6979a0e4be8` |
| H17 | 2026-12-02T10:08:30+00:00 | 200 / 6,033 | `f18fa0b7aef0756b8947ce4af53eb95b614e45bfeaa964121942d4884120d147` |
| H18 | 2026-12-02T10:08:30+00:00 | 200 / 2,468 | `b3bca77f8deab2158249d2ce84cdd487e80face70a416c4eb053ba86cbaec1d8` |
| H19 | 2026-12-02T10:08:30+00:00 | 200 / 4,225 | `fa07a35ff29413c02eabf3e1dfac8168c34a647f035a649755e01bf85a253b94` |
| H20 | 2026-12-02T10:08:31+00:00 | 200 / 2,574 | `2994c1ff31798e72f08ed69a530d131ef5d315bc19e156729daa1925fb0fb7ca` |
| H21 | 2026-12-02T10:08:31+00:00 | 200 / 13,851 | `62657a59805a17067e0c73d3ba22f15401d6e719180d39e97db739295dbe47e7` |
| H22 | 2026-12-02T10:08:31+00:00 | 200 / 21,584 | `e370aae89bb4a4d7f7c5f1faffd06aa2705f67ed2a1f379ceb6d1cd513e729de` |
| H23 | 2026-12-02T10:08:31+00:00 | 200 / 5,856 | `24b430cf39c80d85cd2c0ef5bcccb6c29c606c7a510070a8efc7b4a3f1da1abb` |
| H24 | 2026-12-02T10:08:32+00:00 | 200 / 14,165 | `34d7a5a3015b0058e9668c3780ebcc498f2cbfda98a3ed5570be68cc37706c63` |
| H25 | 2026-12-02T10:08:33+00:00 | 200 / 44,934 | `8241245cd5a4735aa263fcc1b19a863f6c1776b5e5160e4878237915906ec29b` |
| H26 | 2026-12-02T10:08:33+00:00 | 200 / 29,466 | `81f2e4477875b684c2f25df31b285fc234e8485aca25e56477a9479627f02a8d` |
| H27 | 2026-12-02T10:08:33+00:00 | 200 / 44,907 | `bf5222be353a1f3ce0ec60574600e54cd4e7423052583b754d270733c55c7cc8` |
| H28 | 2026-12-02T10:08:33+00:00 | 200 / 26,963 | `d6bf3c3f422a21494b56be4282173daf4ad82adcee18c8f51528ed5175f268bc` |
| H29 | 2026-12-02T10:08:34+00:00 | 200 / 35,306 | `d69ca877de8948f0e55f4135e79f66dc121f8dfec4b2ea2fc85ec9b8dc1b3b64` |
| H30 | 2026-12-02T10:08:34+00:00 | 200 / 146,133 | `ae9d62d121c3a2f6077d69d1bfd64ed2ed14245b4eca93d3afdbe5d3b865734c` |
| H31 | 2026-12-02T10:08:34+00:00 | 200 / 90,513 | `740fb474838498f19ce2a4f53ea63f64dafee6b6fc6e7de9c695496da8cf5f99` |
| H32 | 2026-12-02T10:08:35+00:00 | 200 / 314,980 | `5e0a8fa552219a3b2e2366589c88fd10f008960b92026819001ec13721d59506` |
| H33 | 2026-12-02T10:08:35+00:00 | 200 / 34,325 | `4747c53ca55ee50dcbf1aa66697e0451b3a2e5ad31c0aa232a9f3f6ed07ea9b8` |
| H34 | 2026-12-02T10:08:36+00:00 | 200 / 4,730 | `09c189aa21fd4b007b7edafaee75508002b98f6cd29a5577950fa9766a7dc51b` |
| H35 | 2026-12-02T10:08:36+00:00 | 200 / 5,877 | `3457f95e5d99727a6f726b33337c571b7edf09cf203d21e40cdffc4183e87968` |
| H36 | 2026-12-02T10:08:36+00:00 | 200 / 2,584 | `cb08d291826cf7171386e2d8b1113ca1d6e979e9c6d1ed508054659b7fcdb7ce` |
| H37 | 2026-12-02T10:08:36+00:00 | 200 / 2,644 | `af0f3e977c40d19cc9f64b63724e86b507ec2d91a1fc9b126265ea9a6d9dafea` |
| H38 | 2026-12-02T10:08:37+00:00 | 200 / 10,664 | `f0375590d8cd95b50cb92c9d7f5e6c699e76f86368287f3e505cfe9cca39d78f` |
| H39 | 2026-12-02T10:08:37+00:00 | 200 / 10,598 | `38b6af31dd36a670a162a276da49b5b9ebe4e358491077492a80e5bd3e8af271` |
| H40 | 2026-12-02T10:08:37+00:00 | 200 / 22,303 | `51e6344738f71987a98c2b03b06d7dff3e0ebd6022defc832892d0844d3fa17a` |
| H41 | 2026-12-02T10:08:38+00:00 | 200 / 155,420 | `d5ce1fe691867700c7e3ea88d2c593b9e1907a05330eeaf69476373c405f7f55` |
| H42 | 2026-12-02T10:10:42+00:00 | 200 / 395,512 | `bf11a5642a70e5d007c394645d043c11d60a6edb15f6a089c7e87ab5919cb6c5` |
| H43 | 2026-12-02T10:10:42+00:00 | 200 / 12,367 | `752acb9c51ba3b317ec1c6ef89d180b83aca329d7d489dd0d9480dfe528dd997` |
| H44 | 2026-12-02T10:10:42+00:00 | 200 / 3,707 | `6895855117491d13ccd814dbac445be46a6a7284df48eca941416c2ddfbc1981` |
| H45 | 2026-12-02T10:12:53+00:00 | 404 / — | HTTP Error 404: Not Found；失败探测，不作成功来源 |
| H46 | 2026-12-02T10:12:53+00:00 | 200 / 20,797 | `2ae3f504ae1f708f47f3ed6e1e601d4d0ca3746ef359e4abf9bd8086fff52922` |
| H47 | 2026-12-02T10:13:18+00:00 | 200 / 5,913 | `617c36e3841f3290826d6be0ff4ad0254519014582378ccf2cbfba5429083aa1` |
| H48 | 2026-12-02T10:14:03+00:00 | 200 / 2,686 | `ad5841c01642b5f855179c95556d448cd067e3a8a04f30e17f5607fdc50ffe54` |

额外定位（H01–41 链接见本目录 `evidence.json` 同 ID，不含秘密）：
- H42 `https://spring.io/blog/2023/07/20/spring-boot-2-7-14-available-now/`
- H43 `https://openjdk.org/projects/jdk/25/`
- H44 `https://jdk.java.net/25/`
- H45 `https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-starter-dashscope/2.1.0.2-jdk25-preview-20261202/spring-ai-alibaba-starter-dashscope-2.1.0.2-jdk25-preview-20261202.pom`
- H46 `https://raw.githubusercontent.com/yudaocode/yudao-spring-ai/dc9a970f02c64252d08d9a1ca56021e7789cf003/README.md`
- H47 `https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-bom/2.1.0.2-jdk25-preview-20261202/spring-ai-alibaba-bom-2.1.0.2-jdk25-preview-20261202.pom`
- H48 `https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-starter-dashscope/1.1.2.2-jdk25-20261202/spring-ai-alibaba-starter-dashscope-1.1.2.2-jdk25-20261202.pom`

| Git refs（见 `evidence.json.git` 同名 URL） | UTC | 退出码 / 行数 | QA 原始 stdout SHA-256 |
|---|---|---|---|
| `ai_gitee.com` | 2026-12-02T10:09:35+00:00 | 0 / 15 | `c8c9254f5e46b3884f829fb73a959e4acbaf287c78f78968c94472c4c0fd6327` |
| `ali_gitee.com` | 2026-12-02T10:09:35+00:00 | 0 / 21 | `17301ebd8d53359ed80508ac7d9fbc568ede84b40b6361f16d4180bf3f4a30ed` |
| `ai_github.com` | 2026-12-02T10:09:35+00:00 | 0 / 15 | `c8c9254f5e46b3884f829fb73a959e4acbaf287c78f78968c94472c4c0fd6327` |
| `ali_github.com` | 2026-12-02T10:09:35+00:00 | 0 / 21 | `17301ebd8d53359ed80508ac7d9fbc568ede84b40b6361f16d4180bf3f4a30ed` |
| `bootref` | 2026-12-02T10:09:35+00:00 | 0 / 4 | `ff4db753a24c6f39212ced4561fd9dc75eb872fe8da07f0997e9f8fd3c300ed4` |


归档说明：原件 SHA-256 `4b6df84c0bacef437101df3c0b33af4b4906203d9edda01fdd280aa45b884eda`。文中的 `evidence.json` 原始哈希针对仓外原件；同目录为仅公开元数据的 [索引](evidence.json)，H01–H41 的来源未更改。
