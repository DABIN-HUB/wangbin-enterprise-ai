# T01 — 技术基线候选与风险门禁

**产品：** StarCore Enterprise AI（`wangbin-enterprise-ai`）
**研究日期：** 2026-12-02（北京时间）
**状态：** `OWNER_REVIEW_REQUIRED`；候选建议，不是技术冻结或生产验收。

## 1. 推荐结论

1. **保留 JDK 25 + Spring Boot 4.1.2 + 当前两套芋道定制 BOM 作为 T01 复用研究基线**。这是实际工程，不是 JDK 21 + Boot 3.5。JDK 25 有长期维护路线；Boot 4.1.2 是已发布的正式版本，但定制 Spring AI 发布物是独立风险。生产基线不应只凭一次编译冻结；优先比较同线安全补丁与配套上游更新，再评估回归官方稳定组合。
2. **P0-02 独立阻塞**：AI1/PMS 缺当前版本正式生产 SQL及授权；默认 Server 都没有装配。官方文档给出受限脚本渠道，但不能证明与 AI1 当前源码版本相符，不能下载即用、根据 DO 反推生产 DDL，亦不能把仓库 MIT 声明扩展到未交付的数据库附件。
3. **P1-02 是明确失败项**：T00 两次类型检查均 16,892 条诊断。日志复算显示其中 16,840 条 TS2304（99.69%），主要表现为自动导入符号缺失；其余 52 条诊断必须分析，修好声明生成后还需重新全量计数。保留 Vue3 及现有锁定依赖，不以生产打包成功代替类型校验。
4. 建议 MySQL 8.4、Redis 7.4、Temurin 25 与 Vue3 现有组合为初始部署兼容性候选，固定补丁、镜像和物料身份后验收。数据库、模型、文件服务、RAGFlow、SSE 多实例及运行时权限闭环均没有生产验收证据。RAGFlow 版本、引擎接口及部署依赖由 `RAGFLOW-INTEGRATION-DESIGN.md` 独立研究，本报告不另选第二套 RAG 引擎或替代架构。

## 2. 证据基线与边界

本轮只读复查双仓和历史 scratch 证据，读取公开官方资料及公开 Maven POM/metadata；未运行构建、测试、真实 DB、任何 AI/MCP/RAGFlow 服务；未下载受限 SQL、未修改配置或装配模块。

- 后端 `F:/ideaWorkSpace/wangbin-enterprise-ai`，实际入口分支 `docs/t01-product-plan`，HEAD `3689b3f04367d2271f5117cb419ef61b07da17fc`；与 T00 源输入 `d957cce0acec0d61e370a554de6ff415ca7bdf5c` 比较，`docs/` 之外无提交差异；入口工作区干净。本轮为并行文档编写，不处置其他作者的文档。
- 前端 `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，`main`，HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，入口干净。
- 上游芋道 `v2026.11(jdk25)` / `3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8` 与下载包的对应关系为 T00 历史核验，不冒充本轮重新确认上游分支 HEAD。见 [SOURCE-BASELINE-REPORT](../source-audit/SOURCE-BASELINE-REPORT.md) §2–4。
- 历史执行：T00 TV-03/04 默认 22/22 reactor 成功；TV-05/06 AI1 独立构建、TV-13 PMS 独立生产编译成功；7 个选定测试类共 55 tests、0 failures/errors/skipped；不是全项目测试，更不是已装配运行验收。TV-07/09 锁文件安装及生产构建成功；TV-08/10 类型检查失败。详见 [SOURCE-AUDIT-TEST-REPORT](../source-audit/SOURCE-AUDIT-TEST-REPORT.md) §2–4、[T00-FINAL-REVIEW](../source-audit/T00-FINAL-REVIEW.md) §4。

证据状态：`DECLARED` = 源码/配置声明，`HISTORICAL_TEST` = T00 已实际执行且范围有限，`PUBLIC_DOC` = 本轮读到官方正文/发布记录，`PUBLIC_METADATA` = 本轮公共制品元数据，`NOT_VERIFIED` = 待验证（含动态行为/未知版本/许可），`PROPOSED` = 推荐、未批准，`BLOCKED` = 当前关键条件不齐备。所有来源按第 10 节实际观察范围使用；不能外推为生产保证。

| 层级 | 当前声明/历史证据 | 候选控制 |
|---|---|---|
| 后端 | `pom.xml:42-55`：`2026.11-jdk25-SNAPSHOT` 是项目 revision（不是 Maven 发行版）；Java source/target 25、Boot 4.1.2、Lombok 1.18.48、MapStruct 1.7.0.Beta2；Maven compiler 3.14.0、Surefire 3.5.3、Flatten 1.7.2 | 固定源 SHA、JDK vendor+完整 build、Maven 发行版、插件、依赖及有效 POM；不随 revision 或分支移动 |
| AI | `yudao-dependencies/pom.xml:98-100,861-874`：`cn.iocoder.spring-ai:spring-ai-bom:2.1.0-jdk25-preview-20261119`、`cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-bom:1.1.2.2-jdk25-20261119`，TinyFlow 1.2.6 | 见 §4；不将 preview 等同 Spring 官方 GA |
| 数据与缓存 | `yudao-dependencies/pom.xml:25-35` MyBatis 3.5.19、MyBatis-Plus 3.5.18.1、JSqlParser 5.4、Druid 1.2.28、dynamic-datasource 4.6.0、Redisson 4.8.0 | SQL 方言、分页、租户与事务一致性逐项验收 |
| 部署 | `yudao-server/Dockerfile:3,14` `eclipse-temurin:25-jre`，示例堆 512 MiB；`script/docker-compose/docker-compose.yml:9,47,96` MySQL 8.4、Redis 7.4 Alpine、Nginx 1.28 Alpine | 浮动标签/开发示例不算部署冻结、容量指标或镜像合规证明 |
| 前端（独立仓） | `package.json` `2026.11-snapshot`、Vite 8.2.1、vue-tsc 3.3.9、Node `^22.22.1 \|\| >=24.11.0`、pnpm 10.28.0；`pnpm-workspace.yaml:5-8` Vue 3.5.41、Element Plus 2.14.4、TS 6.0.3；有 `pnpm-lock.yaml` | 保留现有锁；历史 Node 24.22.0、pnpm 10.28.0 实测安装/打包；尚非精确生产版本批准 |

## 3. P0-01 / TECH-001：JDK 与 Spring Boot

### 3.1 JDK 25 的长期维护与生产条件

| 方案 | 本轮公开证据 | 风险与推荐 |
|---|---|---|
| A：Eclipse Temurin 25（推荐） | Adoptium 路线表 Java 25 为 LTS，首次可用 2025-09，表列 `jdk-25.0.5.1+2`（2026-11）及最少至 2033-09 的 availability。该表的版本和日期来自上游，实际各平台二进制上架可能滞后；表下注明 LTS 二进制构建持续以对应上游源码仍在维护为条件；社区支持与商业合同支持有别。[1] | 与 Dockerfile 同发行商方向；精确 OS/CPU/JRE digest 及补丁可用性待确认。Adoptium JRE 查询尝试返回 HTTP 403，未验证实际镜像、二进制或支持合同。生产与 CI 统一 25 系列，选择满足运维要求的完整 JDK/JRE build，另评估商业 SLA。 |
| B：Oracle JDK 25 | Oracle 客户支持路线表将 25 列为 LTS（GA 2025-09，Premier 至 2030-09，Extended 至 2033-09）；日期为 Oracle 客户服务路线，不是所有 OpenJDK 发行商承诺。[2] Oracle FAQ：25 更新计划在 2028-09 之前适用 NFTC，随后计划转 OTN；收费再分发有限制。[3] | 可选有合同支持的供应商，但需独立核对组织资格、实际目标分发方式和具体二进制许可证，不能把 LTS 时长等同永久免费更新或可自由打包；成本由所有者确认。 |
| C：JDK 21/17 旧线 | T00 排除的另一工程为 `master-jdk17`（Boot 3.5.15）；并非本产品现有代码基线。 | 不是默认候选；降级需重新评估源码语言/API/字节码、编译插件、定制 AI/PMS 实现差异、数据迁移、全量回归，且要 Owner 明确批准。 |

建议：开发、持续集成与运行保持 Java 25 主版本一致，不使用机器 PATH 偶然选中的 JDK。T00 曾见 PATH Java21 和 JAVA_HOME Java17，显式选择 `D:/Program Files/Java/jdk-25` 才完成选定验证；历史实际 Maven 3.6.3。后续固定工具链，记录 vendor/build/OS/arch、JDK/JRE/runtime image digest。使用同一套经过审核的补丁更新节奏，按季度及紧急安全更新窗口审查；备份旧构建、校验回滚与监控，不能长期停留在不更新的 LTS 初始版本。若有原生库/Agent，增加 JDK25 兼容性、内存与 GC、线程、动态 attach、反射/native access 验证；不得为消除历史警告无差别开启危险权限或忽略警告。是否需要商用支持及目标 OS/CPU 尚待确认。

### 3.2 Spring Boot 4.1.2 的真实正式状态与生命周期

- 官方 2026-10-23 发布公告确认 4.1.2 已发布至 Maven Central。[4] `v4.1.2` tag 的 `system-requirements.adoc` 明示 Java 17–27、Maven 3.6.3+；JDK25 在该范围内，**第三方组件要求仍独立**。[5] Boot 的最低 Java 版本不表示本项目可以改为 Java17。
- 2026-12-02 只读官方 versions API：`4.1.3` 为同线 GA，`4.2.0` 为 API 标示 `current=true` 的 GA。[7] 生命周期按 minor generation（不是单个 patch）：4.1.x OSS 截止 2027-07-31、商业支持截止 2028-07-31；4.2.x 分别为 2027-12-31 和 2028-12-31；3.5.x OSS 截止 2026-06-30、商业支持到 2032-06-30，后者需要适用权益。[6] 该 API 是研究时点的计划，不是已购买支持的证明。
- 本轮公开 Central 4.1.2 BOM 与 T00 scratch 对应 POM 字节一致（§10）。该 BOM 的属性声明 Spring Framework 7.0.10、Spring Security 7.1.2、Tomcat 11.0.27、Jackson BOM 3.1.7、Jackson 2 BOM 2.21.7、Lettuce 7.5.2.RELEASE、MySQL Connector 9.7.0、Netty 4.2.19.Final。[8] 项目另显式覆写 Netty 等，不将属性值误称最终 resolved dependency tree。

判断：4.1.2 属正式版本且已有 T00 静态及局部编译证据，**适合作为研究起点，不直接批准生产**。4.1.3 是首选补丁评估点；Boot 4.2 是联动 Spring AI 官方 2.1 的候选，不是无条件升级。须跟踪 OSS 支持窗口、可用商业支持及许可，至少在 OSS EOL 前完成续保或验证迁移；不以降级 3.5 代替风险控制。

## 4. P0-01 / TECH-001：定制 Spring AI 依赖与升级路线

### 4.1 它不是官方同名 GA

`yudao-dependencies/pom.xml` 导入两套不同 group 的 BOM；AI1 `pom.xml:73-104,186-258` 引入定制的 OpenAI、Anthropic、DeepSeek、Ollama、Stability AI、DashScope starters，Qdrant/Redis/Milvus VectorStore、Tika reader、MCP Server WebMVC 与 Client。现有调用链以 [AI-AGENT-AUDIT](../source-audit/AI-AGENT-AUDIT.md) 和 [MCP-TOOLS-INTEGRATION-AUDIT](../source-audit/MCP-TOOLS-INTEGRATION-AUDIT.md) 为准。

- 本轮读取 Maven Central 两套精确版本 POM，均 HTTP 200，均与 T00 隔离 Maven 仓中的 POM 字节完全一致。BOM 分别有 268、19 个直接 managed dependency 条目；`scm/url` 指向芋道各自 Gitee 仓库，POM license 为 Apache 2.0，未明示对应 SCM tag。[9][10] 这证明制品元数据和发布渠道，**不是源码对应 commit、全部传递依赖许可证、补丁合入或可复建证明**。
- 只读 T00 scratch 的 starter POM：OpenAI starter 直接声明 Boot webclient/restclient 4.1.2、定制模型/ChatClient/autoconfigure；MCP Client starter 依赖 Boot 4.1.2 及定制 httpclient、MCP、annotations；DashScope starter 依赖同版本定制 DashScope 与 autoconfigure、Boot 4.1.2。scratch 有 `io.modelcontextprotocol.sdk` 的 `mcp`、`mcp-core`、`mcp-json-jackson3` 2.2.0 POM；缓存存在不等于最终 classpath/协议互操作结论。定制 Spring AI、Alibaba 目录分别有 52、3 个 JAR（缓存库存，不是打包清单）。
- 公共 Central metadata 的 `latest` 与 `release` 在两条定制线分别报告 `2.1.1-jdk25-preview-20261202`、`2.1.0.2-jdk25-preview-20261202`。[11][12] `release` 字段是仓库发布元数据，不是 GA 质量或厂商支持声明，后缀仍明确 preview；不得据此自动更新。
- 芋道 `v2026-11` 更新记录写明统一 AI 平台枚举/配置及初始化 SQL，并切换自维护 Spring AI 2.x 兼容依赖；其 AI 开启页解释多 JDK 分支与 DashScope 兼容维护目的。[19][16]
- 该 AI 开启页关于官方版本的叙述存在滞后：当前上游 Spring AI 的 `2.1.0` 已在 2026-11-20 GA、基于 Boot 4.2；官方升级指南也区分 Spring AI 2.0/Boot 4.1 与 Spring AI 2.1/Boot 4.2，且当前渲染为 `2.1.1-SNAPSHOT` 的迁移说明，不能当当前 fork 的行为规范。[22][14] Central 上游 BOM metadata 确认 `2.1.0`。[13]
- Alibaba 官方 Release 列表已列 `v2.1.0.1`（Latest；正文组合 Spring AI 2.1.0 + Boot 4.2.0）、`v2.0.3.0`（正文组合 AI 2.0.3 + Boot 4.1.3）。这与芋道的 `1.1.2.2-jdk25-20261119` 不是同一个制品，跨线兼容性未知。[15]

### 4.2 候选组合及决策顺序

| 候选 | 组合与理由 | 代价/风险、退出条件 | 推荐 |
|---|---|---|---|
| A 原快照固定 | JDK25 + Boot4.1.2 + 当前两套定制 BOM；T00 已有局部编译证据，复用成本最低 | preview 维护与安全回补未知；精确源码、可重建、修复承诺和完整运行验收缺失；不满足安全维护门禁不能生产 | **T01 当前研究基线**，不是最终生产冻结 |
| B 上游兼容线补丁 | JDK25 + 芋道验证的新组合；先评估 Boot 4.1.3 及维护者说明的新定制版本；上述两个新 preview 仅作为候选定位 | 必须获得两套 BOM 配套关系、fork diff、支持和修复清单及 DDL 对应版本，不能直接用最新两个 BOM 拼装；逐个依赖/集成回归、快照及恢复 | **优先评估**；短期维持复用时须可维护；未知即 `BLOCKED` |
| C 官方保守稳定线 | JDK25 + Boot4.1.3 + 官方 Spring AI2.0.3 / Alibaba 官方2.0.3.0（官方对齐公开依据 [15]） | 2.0 与 preview 2.1 的消息/Session/模型等差异；可能要调整已有适配层。需检查所有模型提供方、MCP、序列化和工具协议及旧数据，不能删除现有核心对话功能求编译 | 条件备选；非即插即用 |
| D 官方新稳定线 | JDK25 + Boot4.2.0 + 官方 Spring AI2.1.0 / Alibaba2.1.0.1（上游已发布组合 [22][15]） | 新 minor 兼容与配套适配工作更大；现有 AI1 使用定制版本且已有自身 Session/worker，避免引入重复 Agent 运行框架。需要专门迁移与数据回滚验证 | **中期退出 fork 候选**；优先考虑长期维护价值 |
| E 回退至 JDK21/17 + Boot3.5 | 旧分支组合，并非当前代码 | 更换主要源码基线、重新进行 T00 复用审查和所有兼容验证；3.5 OSS 生命周期已结束 [6] | 不推荐；必须另立 ADR、Owner 批准，不执行 |

C/D 的官方组合仅证明上游组合关系，不证明 `cn.iocoder` 适配可直接替换；不能同时把官方/定制同名类混入 classpath。升级建议只在用户授权的后续隔离环境执行：

1. 取得定制源码精确 commit、原始上游基点、变更集、发行物校验、许可证与 NOTICE、发布/安全响应责任人及补丁来源；获取 CycloneDX/SPDX SBOM、有效 POM、分模块 resolved tree，检查许可证、重复类、依赖收敛及已发布安全公告，不获取利用代码。Spring AI 2.1 GA 公告明确含安全修复。[22] 不能推定 20261119 fork 已含同样修复，门禁是核对修复 commit/维护者证明及实际制品扫描。
2. 当前 T00 首次离线解析失败（TV-01）、在线解析/部分编译通过，说明缓存与外部仓库可用性需要治理。按固定版本和散列审核制品，以受控企业仓库归档合法可用物料，在 CI 清洁环境离线重建；内部 SNAPSHOT 以源 SHA 和不可变构建产物标识，不允许动态升级。
3. 分离 JDK、Boot patch、定制 BOM 或官方迁移变更，保留同一组样本及已验证版本，逐步做对比。特别关注 `ChatClient/ChatModel`、结构化输出、`ToolCallback`/工具授权、MCP Transport、会话消息/Memory 与 Token 计量、SSE 取消及终态、Jackson 序列化、模型供应商 HTTP 契约；复用当前 AI1 业务框架，不再造第二套。上游 2.1 有消息有序 parts、Session API 和工具确认等变化，[22][14] 但库的模型能力不能替代企业 ACL、审批、Run/Step 业务持久化。
4. 当前 AI1 模块未默认装配；未来装配时其已有知识索引功能必须按已定 RAGFlow 唯一生产引擎边界隔离。不可令两套索引处理同一生产文档版本。经特性覆盖、依赖安全扫描、启动回归、正常权限验收、历史数据读取、运维回退与性能对比后，提交新 ADR（含两套 BOM 的版本联动）。

### 4.3 第三方依赖兼容性重点（非完成审计）

| 关注面 | 本地证据 | 未来验收 |
|---|---|---|
| MVC / Reactive / MCP | AI1 POM:238-258 注释明确 MVC 与 SSE 的选择，使用 WebMVC Server 和非 WebFlux Client | 启动上下文/自动配置、序列化、SSE 心跳断开重连、受控工具上下文和 MCP 握手正常；不能将增加 WebFlux 当默认修复 |
| Jackson / HTTP / schema | BOM:78-82,101-109 统一 Netty、OkHttp、Okio、云 SDK；AI1 POM:73-83,110-119,133-178 有 swagger、jsonschema-generator、logging、protobuf 等排除以避免冲突 | 检查传递依赖与 Boot BOM 覆写、JSON schema、错误映射、超时/取消和 provider 响应，避免编译通过仍有运行时 linkage 问题 |
| DB / Redis / 安全 | MyBatis-Plus、JSqlParser、Druid、Redisson 见 §2，Spring Framework 7 系列基础框架依赖见 §3 | 真实目标方言、事务、数据权限、缓存与队列恢复、身份上下文传递；数据库/Redis 客户端兼容及 TLS 证据 |
| Annotation / testing / observability | MapStruct beta、Lombok；T00 历史编译有未映射字段、Mockito dynamic agent、Unsafe/native access、`toolCallingManager` 和 `McpServerSseProperties` 废弃警告 | 分级解决警告，核实 bytecode/instrumentation、JDK 与 CI 运行、监控和日志脱敏；全量安全测试按依赖范围执行 |
| 解析/媒体/工作流 | BOM:55,74-75,100 Flowable 8.0.0、Tika 4.0.0、PDFBox 3.0.8、TinyFlow；AI1 POM:260-301 有 TinyFlow 冲突排除 | 首期仅装配目标模块；保留非目标源码而不开放不必要功能，评审转码/解析及外部模型依赖物料；不为 RAGFlow 重复索引或自建第二流程引擎 |

## 5. P0-02 / TECH-002：AI1/PMS 正式 SQL 取得及授权

### 5.1 本地库存及真实公开入口

| 范围 | 当前源码事实 | 差距 |
|---|---|---|
| AI1 | 37 张实体映射、17 张 H2 测试建表；九方言主初始化脚本均无 `ai1_`/`ai_` 表。`yudao-module-ai1-springai/src/test/resources/{application-unit-test.yaml,sql/create_tables.sql}` | 20 张连测试 fixture 都无；37 张均无主生产 DDL。测试脚本与正式 schema 不可互换。 |
| PMS kb | 16 个 `pms_knowledge_*` DO 与同名测试 DDL、Mapper、Service 均已对应；PMS 整个模块测试脚本 33 张 | 主脚本缺 PMS 知识 DDL，非 kb 业务未全量审计；完整模块装配可能需要其他业务表；不能只凭知识 16 表推断整体运行。 |
| system/infra/demo | MySQL 主脚本 48 张：32 system、11 infra、5 demo；另 Quartz 11 表 | 九方言只做静态库存，不能据表名数量保证字段、约束、索引、种子/菜单的生产一致性 |

证据见 [DATABASE-API-AUDIT](../source-audit/DATABASE-API-AUDIT.md) §1–3、§8 和 [T00-FINAL-REVIEW](../source-audit/T00-FINAL-REVIEW.md) §3。

- **AI 官方公开入口**：芋道 `AI / 功能开启` §1–2 仍写 `yudao-module-ai`、附件名 `ai-2025-08-29.sql.zip`，表前缀 `ai_`；正文明确声明 SQL 使用和商用限芋道星球成员、下载即视为同意。[16] 因此仅证明真实官方的获取指引与限制，旧文档与实际 `yudao-module-ai1-springai` 和 `ai1_` 不匹配。`v2026-11` 记录初始化 SQL 曾同步变更，[19] 进一步表明不能沿用旧脚本；当前 37 表适用的具体附件/版本 `NOT_VERIFIED`。
- **PMS 官方公开入口**：`PMS / 功能开启` §2 给出 `pms.sql.zip` 的受限附件说明，同样限制使用及商用主体；正文将 33 张表拆为项目中心 17、知识中心 16（`pms_knowledge_*`）。[17] 数量与本地测试库存相符并非字段、索引、种子或与当前 commit 对应的证明。§4 的回收站 Job 提示也不证明当前默认配置或合规保留期；应独立验证并按发布策略配置。
- **迁移入口**：官方 `表结构变更（版本升级）` §1–3 说明结构和数据对比同步、审核 SQL 后实施；并说明从 MySQL 转其他方言的工具。[18] 未提供本工程 AI1/PMS 完整生产迁移链。其操作指南不授予受限脚本使用权，不是生产上无审核同步的授权。

本轮仅阅读上述官方公开说明，没有点击/访问星球附件、登录或接受条款，没有获取 SQL；不能认定 Owner 已具有会员资格或组织商业授权。后端根 `LICENSE:1-13` 是 MIT（原版权标记须保留）；前端 `package.json:154` 声明 MIT；定制 BOM 的 Apache 2.0 元数据见 §4。开源源码、第三方 JAR、官方受限 SQL、模型/容器物料是不同对象，分发范围分别审查。官方文字中的权利声明只用于识别需查证的许可风险，具体适用性由权利人书面授权及法律审查确认。

### 5.2 获取与迁移验收门禁（当前 BLOCKED）

| 路线 | 可行性与代价 | 选择 |
|---|---|---|
| A 从官方权利人取得与 `v2026.11(jdk25)` / `3b63a50e…` 对应的 AI1/PMS 正式基线及各版本迁移包 | 保留最大复用；须确认适用发行版本、AI1 由旧 AI 迁移或新建、PMS 33 表完整性、目标 DB 方言、初始化数据、授权组织/席位/环境/商业与再分发范围 | **推荐**；由 Owner 合法取得并书面确认权益后在限定存储中交给实施者 |
| B 已有合法企业授权的正式脚本及升级历史 | 先独立证明授权覆盖本项目、来源真实、基线版本与现有数据库状态；缺失版本补齐需要官方协助 | 条件备选，供 Owner 确认 |
| C 无授权或无法取得匹配生产版本 | 不使用受限材料、不复制网上镜像或旧附件、不把 DO/测试 DDL 当正式 SQL；重新评估授权范围、复用可行性及产品计划 | 回到 Owner 决策，保持 BLOCKED，不进入正式数据库设计/实施 |

后续须交付：权利人及授权证据、制品文件名/版本/commit/来源/方言/取得日期/散列、版本迁移顺序和回滚策略；授权材料和受限原件不得未经明确批准进入公开 Git。获得授权后由实施团队审查迁移前后的字段、类型、NULL/default、唯一键、索引、逻辑删除、租户字段、外键、JSON type handler、视图/序列、种子字典/权限/菜单/定时任务等，与对应源码 DO、Mapper 和 Service 一致；核验升级与干净库初始化两条路径、企业成员与 ACL、业务 API、账务与回滚恢复，提交证据。任何未对应项必须解释并审核，而非通过猜测创建正式 SQL。T01 仅列研究门禁。

## 6. TECH-003 与 P1-02 / TECH-004：装配、菜单和 TypeScript 债务

### 6.1 模块装配/菜单

实际 `pom.xml:31,35`、`yudao-server/pom.xml:107,149` 仍注释 AI1/PMS；PMS 依赖 System/Infra/Web/Security/MyBatis/Job（模块 POM:21-60），AI1 还依赖租户、Redis、AI 定制 starters 和模型 SDK。独立编译不是默认 Server 启动。应在取得授权匹配 schema 后，按产品选定范围评审装配：保留 System/Infra、AI1 核心对话、PMS 业务知识候选；其他 PMS 项目域、AI1 非目标创作、原生生产 RAG 管线不因模块装配就自动开放。不要为菜单完整而启用无关业务模块。

[FRONTEND-REUSE-AUDIT](../source-audit/FRONTEND-REUSE-AUDIT.md) FRONT-02 核对 6 个旧菜单 component：`ai1/model/provider/index`、`ai1/model/tool/index.vue`、`ai1/agent/plaza/index`、`ai1/skill/plaza/index`、`ai1/mcp/plaza/index`、`ai1/knowledge/plaza/index`；当前跟踪树无对应组件，实际是否下发仍 `NOT_VERIFIED`。后续仅依据合法生产菜单种子和现有路由/API 进行映射验证，明确对应页面、替代交互、是否隐藏或不纳入首期；服务端独立验证权限。门禁：目标装配全量启动、健康检查、路由解析无缺失、经授权角色正常使用；不提供无权菜单和 API 能力；禁止沿用演示密钥等不适合生产的配置。

### 6.2 TypeScript 失败的主因证据

T00 scratch `frontend-ts-check.log`、`frontend-ts-recheck.log` 本轮以 `error TS数字:` 逐行统计，两次分布完全一致：

| 诊断 | 条数 | 讨论 |
|---|---:|---|
| TS2304 | 16,840 | 缺少符号；约 99.69% |
| TS18046 | 24 | unknown 类型，应明确数据契约 |
| TS2339 | 14 | 属性/方法不存在，包括库类型与代码不匹配 |
| TS2345 | 9 | 实参类型不兼容 |
| TS2322 | 2 | 赋值不兼容 |
| TS18048 / TS2554 / TS2538 | 1 / 1 / 1 | 可能 undefined、参数数目、索引类型问题 |
| **合计** | **16,892** | 诊断行数，不是独立缺陷数；其余 52 行不等于修完主因后只剩 52 个错误 |

TS2304 高频缺失名称：`ref` 9,448、`computed` 1,564、`reactive` 1,158、`useMessage` 1,082、`onMounted` 842、`useI18n` 673、`watch` 579；七项合计 15,346 条。具体日志 `src/App.vue(13,21)` 缺 `computed`、`src/components/AppLinkInput/AppLinkSelectDialog.vue(78,21)` 缺 `ref`。另如 `src/components/UploadFile/src/UploadFile.vue(216,21)` `string | string[]` 无统一 `join`、`src/components/Icon/src/IconSelect.vue(185,82)` `selected` 可能 undefined，不能一律归因于同一问题。

源证据（前端根相对路径）：

- `build/vite/index.ts:51-70` AutoImport 识别 vue、vue-router、项目 hooks，并使用 `dts: !isBuild && 'src/types/auto-imports.d.ts'`；:78-83 Components 同样 `!isBuild` 才生成 `src/types/auto-components.d.ts`。
- `.gitignore:30-31` 忽略 `auto-*.d.ts`；T00 scratch 生产 build 前后未生成两份声明，本轮只读检查 scratch `frontend/src` 也未见 `auto-*.d.ts`。`tsconfig.json:30` include `src`、`types/**/*.d.ts`，而 `package.json:11` 的 `ts:check` 直接 `vue-tsc --noEmit --incremental ...`，未见先运行声明生成的脚本。
- 历史 pnpm 实际安装的 package metadata：unplugin-auto-import 21.0.0、unplugin-vue-components 32.0.0、Vite 8.2.1、vue-tsc 3.3.9；后者声明 TypeScript peer `>=5.0.0`，并不证明 TS6 所有 Vue 类型均兼容。两插件官方 README TypeScript 段说明启用 dts 生成并纳入 tsconfig 才具备自动导入类型信息（为当前项目级文档观察，不保证两个固定版本的生成时机）。[20][21]

**结论：** 可重复的声明缺失/生成顺序，与 TS2304 主体分布强相关，是首要排查根因；没有生成后 A/B 对照，不能说已证实全部 16,840 条可一次消除。T00 两次 build/typecheck 结果必须分别记载。

### 6.3 后续修复计划（本轮不修复）

| 工作包 | 方案与取舍 | 验收 |
|---|---|---|
| FE-TYPE-A | 固定 Node/pnpm/锁文件， clean checkout 安装；在隔离分支基于确切插件版本明确可复现、确定性生成 auto-import/auto-components 声明的步骤，然后运行类型校验 | 两份真实声明覆盖实际导入/组件，`tsconfig` 确实纳入；新环境不依赖 IDE/老缓存，记录前后诊断数量及生成命令。优先此方案。 |
| FE-TYPE-B | 若声明生成有不确定性，评估提交由锁定工具生成的声明并做 CI drift 校验；或者关键模块显式 import，降低跨环境隐式依赖 | 权衡生成文件变更噪声与 clean build 可复现性；不能手写虚假全局 `any` 声明或掩盖真实类型错误。 |
| FE-TYPE-C | 重新统计实际诊断；按公用组件（上传、表单、Icon）、API VO 与请求类型、AI 会话/知识管理、非目标业务逐项分类；对确切第三方类型接口不兼容单独评估配套 patch | 解决 unknown、nullable、union narrowing、参数/索引/类型不匹配；完整跟踪数量，不靠降低 strict、扩大 skip、排除源码目录、`@ts-nocheck` 或禁用任务达到 0。 |
| FE-TYPE-D | clean CI 固定锁文件安装、独立声明生成、完整 `pnpm run ts:check`、`pnpm run build:prod`、只读 lint 检查；再做核心页面正常操作与数据权限/切换回归 | `ts:check` exit 0 且 0 error，build exit 0，路由/类型/运行都验收；有 chunk 警告需容量预算与性能评估，不能忽略类型失败。 |

## 7. TECH-006/007/008：实际部署、运维兼容与容量

| 方面 | 初步选择/限制 | 未来证据与决策 |
|---|---|---|
| 数据库 | 优先候选 MySQL 8.4（Compose、静态 DDL 及 T00 审查主方言）；其他方言是候选非承诺 | 固定版本、字符集排序、时区、事务、数据类型、连接池、备份恢复与迁移。目标 DB 若不同，需权利来源及完整 SQL/Driver/事务/分页/租户过滤验证；不得直接运行转换脚本或主初始化。 |
| Redis | 现有 7.4 Alpine + Redisson 配置候选；复用 AI1 运行队列和 stream，不新增重复队列基建 | 精确补丁、持久化、容量/驱逐、备份、HA/故障恢复、客户端命令与 Lua/锁语义和许可证。不得把 Redis TTL 短时事件视作永久 Run/Step 审计；业务恢复由持久层完成。是否采用托管服务/自建/替代实现需独立证明兼容，暂不选择替代。 |
| 文件 | 复用 Infra 的文件接口候选；文件元数据全局表不能代替私有业务授权 | 选择实际原件存储与版本保留方案、容量、权限、生命周期、备份及对象读取审计；详细由知识与 ACL 文档决定。RAGFlow 处理存储另行核验独立依赖，不与业务 MySQL/Redis 无条件共享。 |
| Nginx / SSE | 保留现有 Vue3 + Nginx/后端 MVC/SSE 管线 | 固定 Nginx 版本和实际代理配置，正常连接心跳、超时、缓冲策略、断线重连、访问授权、多节点恢复与并发验证；只允许受控服务端调用引擎和企业工具。 |
| 安全与运行容器 | Linux x86_64 容器可作首期候选，目标 OS/CPU 待 Owner；Compose 为开发示例，不是生产部署模板 | 固定镜像 tag+digest、独立服务网络、密钥管理、TLS、最小权限、非 root 可行性、资源限制、健康检查、运行监控、补丁及回滚；全服务端到端证据。若 ARM64/信创另立兼容矩阵，检查所有服务及原生依赖的准确架构。 |
| 依赖权利 | 目前仅仓库和 BOM metadata，未做制品许可证全量审计 | 建立 SBOM 和第三方许可证/NOTICE 对应表，核对数据库、Redis 及 Nginx 镜像、JDK、前端打包、模型、Python/模型镜像及 CPU/GPU 驱动；自用与交付镜像/二进制分发不同，未经许可审核不打包交付。 |
| 模型成本与数据边界 | 复用 AI1 模型工厂与 usage 统计基础；不固化单一 LLM 厂商或虚构当前价格 | Owner 明确可用模型/地区/私有化/数据传输策略；模型 ID、费用快照、生效时间、币种、缓存/输入/输出费率、请求账单与企业归属，按实际授权样本核对。Token 不等于真实费用。 |
| 性能与可靠性 | 示例 512MiB JVM、前端构建的大 chunk 提示只是观察；无容量测量 | Owner 提供企业规模/活跃用户、并发会话及 SSE、文件大小/页数/日新增、索引/检索目标、任务并发、成本预算、RPO/RTO、延迟 SLO；根据样本规模和硬件记录 P50/P95/P99、首字时延、吞吐、内存、队列堆积及故障恢复。目标未设则 `NOT_VERIFIED`，不能任意承诺数值。 |

推荐初期采用现有模块化单体、独立统一 RAGFlow 服务和受控 Java Adapter（继承已确认跨企业默认隔离、显式共享及统一引擎边界，不另开问题）；未来负载决定是否拆分，不以微服务数量作为企业级指标。外部依赖和模型实际费用/性能由相应专题研究。不要为解决前端/SQL 风险重构无关源码。不得将已知部分构建成功视为端到端环境验收。

## 8. 需求 → 证据 → 验收及风险清单

需求定义以 PRODUCT-REQUIREMENTS.md 为唯一权威。本文件主责 TECH-001、TECH-002、TECH-003、TECH-004、TECH-006、TECH-007、TECH-008；TECH-005 由 RAGFlow 专题负责。下表是后续验收门禁的设计细化，不另立需求定义，也不是本轮执行结果。

| 需求 ID | 功能定位/角色及输入输出 | 源码/历史证据与复用 | 优先级、验收标准与当前状态 |
|---|---|---|---|
| TECH-001 | 架构与运维选择 JDK/Boot/Maven 基线；输入真实版本、支持期及目标平台，输出唯一可维护组合和审批记录 | 根 POM、Dockerfile、T00 TV-03/04；§3 | P0-01：验证确切版本/发行商/支持权益、clean CI 编译和部署环境兼容；`PROPOSED`，Owner 未冻结 |
| TECH-002 | DBA/Owner/权利审核取得 AI1/PMS 正式 DDL；输入匹配版本授权与迁移物料，输出正式基线清单/可审计迁移来源 | DB 审查 §1/8；§5 | P0-02：书面授权、确切制品散列、字段索引/种子/租户含义和升级链核对、隔离环境初始化/升级及回滚验收；目前 `BLOCKED` |
| TECH-003 | 后端/前端开发与管理员明确目标模块装配及菜单；输入授权 schema、业务范围、已批准基线，输出正确启动的模块清单及正常路由 | 根与 server POM、FRONT-02；§6.1 | P0（依赖 P0-02）：目标 server 可启动、健康检查通过、角色应见路由/正常 API 与数据权限；`NOT_VERIFIED` |
| TECH-004 | 前端开发、CI 修复类型声明链；输入现有锁文件及诊断，输出干净可复现的完整类型校验与构建 | TV-07/08/09/10、两日志；§6.2–3 | P1-02（发布硬门禁）：clean install、真实声明生成，完整 `ts:check` 0 error、生产构建通过且关键页面正常；历史 `FAIL`，本轮未修复 |
| TECH-001（依赖维护细化） | 架构/安全维护人控制第三方依赖与升级；输入 fork/upstream/BOM/制品及安全公告，输出可追溯版本组合与迁移/回滚策略 | 定制 POM、TV-01/05/06/13；§4 | P0-01：取得源码映射和维护路径、SBOM/依赖图、许可证和风险修复证据，选定组合全回归；`BLOCKED`（生产冻结），当前只核验元数据 |
| TECH-005（跨域引用） | RAGFlow 固定候选及版本化接口、部署前置与运行授权门禁 | RAGFLOW-INTEGRATION-DESIGN.md；V03/V04 | 已有固定候选文献证据；运行 `NOT_TESTED`，安全准入 `BLOCKED` |
| TECH-006 | 运维/DBA 验证真实环境；输入获批组合及部署清单，输出隔离环境启动与健康记录 | Dockerfile/Compose，TV-11/12 未测；§7 | P0（运行门禁）：实际 OS/CPU、精确 image/runtime、DB、Redis、文件、模型和引擎正常运行，关键业务及授权闭环；`NOT_VERIFIED` |
| TECH-007 | 运维/架构/安全维护者治理生命周期、配置、备份恢复与兼容性；输入设备/依赖版本、环境政策，输出操作手册及兼容矩阵 | System/Infra、SSE/AI1 局部测试；§4.3/7 | P1-01 及生产门禁：备份/恢复、多节点/节点停机的正常恢复、密钥轮换、监控与审计、升级及回滚；`NOT_VERIFIED` |
| TECH-008 | Owner/运维/测试评估性能和资源；输入规模、硬件、模型预算/SLO，输出容量报告及费用预算 | TV-09 chunk 警告、AI1 usage 历史单元测试；§7 | P1-03 相关、上线前验收：明确规模和目标，在代表性授权样本测吞吐/并发/延迟/费用/恢复，对比获批目标并记录瓶颈；`NOT_VERIFIED` |

| 任务书风险 | 影响及严重性 | 相关门禁/处置 | 当前状态 |
|---|---|---|---|
| P0-01 | 技术基线错位、fork 安全维护和兼容性不可证明 | TECH-001；先核验配套，再选择 A/B 或 C/D | 候选未批准 |
| P0-02 | 模块无法可靠装配、脚本侵权风险、 schema 无权威 | TECH-002/003；合法取得精确正式脚本，阻止实施 | BLOCKED |
| P0-03 | RAGFlow 版本及 API/实际权限语义未知 | 专题研究；统一服务必须通过范围约束及结果复核，不能因能力不足放宽隔离 | NOT_VERIFIED |
| P0-04 | 企业权限边界、上下文不连续 | 由组织与 ACL 专题定义；正常业务端到端权限验收（未授权内容不得入模型） | NOT_VERIFIED |
| P0-05 | PMS 与 AI1/RAGFlow 多重文档/索引权威 | PMS 唯一业务权威候选、RAGFlow 唯一生产 RAG；禁用重复生产索引 | PROPOSED（细节未冻结） |
| P1-01 | Redis 临时消息与耐久业务 Run/Step 混淆；外部副作用不明 | Run/Step 专题；TECH-007；幂等、审批、外部状态核对及持久事件 | NOT_VERIFIED |
| P1-02 | TypeScript 16892 诊断；生产包成功掩盖类型失败，菜单另有差异 | TECH-004；§6.3，不跳过校验 | FAIL（T00） |
| P1-03 | Token 与真实费用口径不一致 | 费用专题；TECH-008，模型费率/账单快照、企业归属、预算与对账 | NOT_VERIFIED |

## 9. 推荐提交给总体 ADR / 开放问题的所有者决策

以下直接引用全局 `OPEN-QUESTIONS.md` 的既有产品问题与技术门禁，决定状态以该文件为准。已确认 ADR-001、ADR-002 不重问；本节不建立平行问题编号，不擅自切换基线或执行 T02。

| 问题 ID | 背景 / 可选方案 | 推荐及原因 | 影响范围 | 最终决定 / 决定时间 |
|---|---|---|---|---|
| Q19 / V01 | 保留当前 JDK25/Boot4.1.2 研究起点；配套 patch / 官方稳定组合 / 旧线回退 | §4 A 为起点、B 优先评估、D 中期候选（C 条件备选）；不回退旧线、不直接批准 preview 生产 | TECH-001：复用成本、修复时间、长期支持 | 未决定 / 未验证 |
| V02 | 是否有与产品组织相符的芋道 SQL 获取和使用权益，能取得哪一确切生产版；无授权时暂缓 | §5 A；取得权利人确认，不使用旧 AI 2025 脚本，不下载受限附件 | TECH-002/003、数据库与产品进度 | BLOCKED（证据缺失） |
| Q25 / V01 | 首期目标部署平台与运维支持约束；具体 CPU、DB/Redis 版本和组成需验证 | 优先 Linux 容器，生产版本/分发授权及资源按目标环境验证 | TECH-001/006/007、成本与运维 | 未决定 / 未验证 |
| Q26 / Q18 / Q16 / V08 | 首期模型数据许可、备份留存、企业规模/并发/SLO/RPO/RTO/费用预算 | 先确定数据与成本政策、真实样本，实际规模和指标由后续验收取证；无法合法使用的模型不纳入 | TECH-008、权限/知识/AI/外部 Tools | 未决定 / 未验证 |

依赖顺序：T01 先定候选与责任、明确许可与支持风险；经 Owner 同意后才进入相应取证与 T02 设计/实施授权。生产前必须同时闭合 TECH-001/002/003/005/006 及类型检查、权限与引擎、安全和恢复/容量验收；任何 P0 缺失均保持阻塞。T01 文档完整不意味着上述生产门禁通过，也不自动进入 T02。

## 10. 外部取证记录（2026-12-02）

以下为可公开审阅的官方正文/公共 Maven 元数据观察范围。编号对应末尾 Sources；未下载 JAR、运行镜像或受限 DDL，未访问限制附件。动态网页仅支持观察当时所见，不把 URL 自身当成行为验证。

| 来源 | 实际观察定位及支持范围 | 不能证明的事项 |
|---|---|---|
| [1] | Adoptium `Release Roadmap` 表 Java25 LTS 行、社区/商业支持段及表下注解（页面抽取 L23–48,75） | 确切 Temurin 25 Linux x64 JRE/digest；资产 API HTTP403 |
| [2] | Oracle roadmap（更新 2026-10-20），Java 25 LTS 行与 Oracle Customers 定义 | 本组织合同/许可资格 |
| [3] | Oracle license FAQs，NFTC 周期与限制段（L67–78） | 具体商业组合再分发许可 |
| [4] | 2026-10-23 Boot4.1.2 发布正文开头（L5–11） | StarCore 完整生产可用 |
| [5] | `v4.1.2` tag `system-requirements.adoc` Java 与构建工具段（L183–193） | 第三方依赖全兼容 |
| [6] | 官方 JSON API `_embedded.generations` 中 `3.5.x`、`4.1.x`、`4.2.x` 的 `ossSupportEndDate`/`commercialSupportEndDate`/`latestPatch`，HTTP 200，05:53:10 UTC | 实际商业权益、后续更新承诺 |
| [7] | 官方 JSON API `_embedded.releases` 的 `version/status/current`，HTTP 200，05:53:09 UTC | 调用兼容、未来版本计划确定性 |
| [8] | 实际 Boot4.1.2 POM `groupId/version/properties/licenses`，HTTP 200，05:48:54 UTC | 有效依赖树/运行；归属源码再构建 |
| [9] | 精确 `spring-ai-bom` POM `groupId/version/scm/licenses/dependencyManagement`，HTTP 200，05:48:53 UTC | fork commit 与补丁状态、打包闭合 |
| [10] | 精确 `spring-ai-alibaba-bom` POM 同字段，HTTP 200，05:48:54 UTC | 同上 |
| [11] | `cn.iocoder.spring-ai` 的 BOM metadata `versioning/latest`/`release`/`lastUpdated`（`20261201180739`），HTTP 200，05:51:24 UTC | preview 质量或与 Boot 配套 |
| [12] | `cn.iocoder.spring-ai-alibaba` BOM metadata 同字段（`20261201183006`），HTTP 200，05:51:25 UTC | preview 质量或 with AI 配对 |
| [13] | `org.springframework.ai` BOM metadata 同字段（`20261119185621`），HTTP 200，05:51:26 UTC | fork 已有 GA 全部变更 |
| [14] | Spring AI 升级指南 `Upgrading to 2.1.0`，渲染为 2.1.1-SNAPSHOT，Boot 4.2（L0–12）、消息部分示例（L116–123）；Session API 发布说明见 [22] | 当前 fork API 真实行为 |
| [15] | Alibaba Release 正文 v2.1.0.1（L142–174）/v2.0.3.0 Dependency alignment（L343–345） | 精确项目依赖树、兼容性 |
| [16] | 官方 AI 开启页 §1–2（L575–610），旧模块/附件 `ai-2025-08-29.sql.zip`、`ai_`，星球成员使用限制；兼容 fork 背景 | 当前 AI1 SQL、字段/索引/迁移及使用权；未访问附件 |
| [17] | 官方 PMS 开启页 §2（L595–610），`pms.sql.zip`、使用限制、33 张分组；§4（L620–622）Job | 当前 SQL 真实内容及授权；未访问附件 |
| [18] | 官方更新文档 §1–3（L570–630），结构/数据同步和数据库转换说明 | 完整匹配 schema、迁移包、跨方言等价 |
| [19] | 官方 `v2026-11` 日志（L642–643），AI 平台/SQL 同步及芋道维护版本切换 | 脚本精确位置与授权；没有访问相关星球链接 |
| [20] | unplugin-auto-import README TypeScript 段（L507–517），启用 dts 并纳入 tsconfig | 锁定插件在此工程生成时机 |
| [21] | unplugin-vue-components README TypeScript 段（L354–363），组件声明 | 同上 |
| [22] | Spring AI 2.1.0 GA 公告 2026-11-20（L5–22），Boot4.2、Session/消息、维护修复 | 定制 fork 修复情况、企业权限/任务已实现 |

公开 POM 原始字节读取后与历史 scratch 中精确同名 POM 比较均一致（仅这三个元数据文件，不是 JAR 校验或可重建证明）：

| 来源 | 字节数 | SHA-256 |
|---|---:|---|
| [8] | 141480 | `3ebfa36de39b9231236456542b09daa0d071b6f4780209323dbe6795a4522124` |
| [9] | 54101 | `a112cbbebada93f163660b58eea2d276e101d0e0cd4ba913186a2b2bf22e80d3` |
| [10] | 5703 | `71bd3641d0718f0b2982cb7b200d8b7ca2814bfa2512c8e6bde770a7be78af2f` |

历史 TS 日志再统计身份（scratch 临时缓存 `starcore-t00-wtg7hsyi`，不将日志复制进仓库）：`frontend-ts-check.log` SHA-256 `132290c4001469b540e8eda7f5def22edad697d3f1e2a66f169bf4c5b30b51e3`、`frontend-ts-recheck.log` SHA-256 `edb79cb3e6cfd65a8fb29bf55302d86fecea0a6a97e830ec2e3c322c15fd2eba`。统计以实际存在的日志行来源为准，不将重新计数称为重新运行。

## Sources

[1] https://adoptium.net/support — Temurin Support — roadmap and support types
[2] https://www.oracle.com/java/technologies/java-se-support-roadmap.html — Oracle Java SE Support Roadmap
[3] https://www.oracle.com/java/technologies/javase/jdk-faqs.html — Oracle JDK License General FAQs
[4] https://spring.io/blog/2026/10/23/spring-boot-4-1-2-available-now — Spring Boot 4.1.2 available now
[5] https://github.com/spring-projects/spring-boot/blob/v4.1.2/documentation/spring-boot-docs/src/docs/antora/modules/ROOT/pages/system-requirements.adoc — Spring Boot v4.1.2 System Requirements (tagged)
[6] https://api.spring.io/projects/spring-boot/generations — Spring Boot generations API
[7] https://api.spring.io/projects/spring-boot/releases — Spring Boot releases API
[8] https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.2/spring-boot-dependencies-4.1.2.pom — Maven Central Spring Boot dependencies 4.1.2 POM
[9] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-bom/2.1.0-jdk25-preview-20261119/spring-ai-bom-2.1.0-jdk25-preview-20261119.pom — Maven Central yudao Spring AI BOM 2.1.0-jdk25-preview-20261119 POM
[10] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-bom/1.1.2.2-jdk25-20261119/spring-ai-alibaba-bom-1.1.2.2-jdk25-20261119.pom — Maven Central yudao Spring AI Alibaba BOM 1.1.2.2-jdk25-20261119 POM
[11] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-bom/maven-metadata.xml — Maven Central cn.iocoder.spring-ai BOM metadata
[12] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-bom/maven-metadata.xml — Maven Central cn.iocoder.spring-ai-alibaba BOM metadata
[13] https://repo.maven.apache.org/maven2/org/springframework/ai/spring-ai-bom/maven-metadata.xml — Maven Central org.springframework.ai BOM metadata
[14] https://docs.spring.io/spring-ai/reference/2.1-SNAPSHOT/upgrading/spring-ai-2-1.html — Spring AI 2.1.1-SNAPSHOT — Upgrading to 2.1.0
[15] https://github.com/alibaba/spring-ai-alibaba/releases — Spring AI Alibaba official releases
[16] https://doc.iocoder.cn/ai/build — 芋道 AI 功能开启
[17] https://doc.iocoder.cn/pms/build — 芋道 PMS 功能开启
[18] https://doc.iocoder.cn/sql-update — 芋道 表结构变更（版本升级）
[19] https://doc.iocoder.cn/changelog/2026-11 — 芋道 v2026-11 更新日志
[20] https://github.com/unplugin/unplugin-auto-import — unplugin-auto-import README
[21] https://github.com/unplugin/unplugin-vue-components — unplugin-vue-components README
[22] https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now — Spring AI 2.1.0 GA and 2.0.3 GA Available Now (2026-11-20)
