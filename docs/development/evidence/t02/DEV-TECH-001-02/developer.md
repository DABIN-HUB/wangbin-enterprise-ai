# DEV-TECH-001-02｜精确依赖的支持、源码关联与退出条件

**Developer 判定（2026-12-02）：本叶 BLOCKED。** 已核实发布制品、社区维护方、两条 fork 的发布说明与源码样本；没有取得对这两个精确版本负责的企业维护承诺、已批准升级窗口或已验证的回退环境。本回执不能代签独立 QA，不能关闭 TECH-001 / V01，不能替所有者回答 Q19。若这些条件在发布前仍不成立，动作是**不发布**，不是先上再补。

## 1. 输入和验证范围

只读 Git 对象 `c0680552027d61940ae0faa65ee0c7bf934c9288` 中 `docs/development/evidence/t02/DEV-TECH-001-01/{comparison.json,qa.md}`（下称前叶 QA）；Maven 实际解析的业务源码为 `119a5006c9eb5eaaf9060562c7b09c0779e587e0`。验收依据：`docs/development/MASTER-TASK-BACKLOG.md:232`、`docs/product-plan/T01-ACCEPTANCE-PLAN.md:114`、`docs/product-plan/TECHNICAL-BASELINE-OPTIONS.md` §4。未复跑依赖树。

| 输入 | 前叶实际选中 / 本轮复核 |
|---|---|
| 构建环境 | Windows amd64，Oracle Corporation OpenJDK `25+36-3489`，Maven `3.6.3`，有效 source/target `25/25`。不是生产 JVM/镜像。 |
| Boot | `org.springframework.boot:spring-boot-dependencies:pom:4.1.2`；server 与 AI1 均选中 `org.springframework.boot:spring-boot:jar:4.1.2:compile`。BOM 与核心 JAR 分别按字节散列核对。[1][4] |
| 芋道 Spring AI | `cn.iocoder.spring-ai:spring-ai-bom:pom:2.1.0-jdk25-preview-20261119`；AI1 直接选中同组同版 `spring-ai-starter-model-openai:jar`。前叶共 52 个该组节点；默认 server 为 0。[2][5] |
| 芋道 Spring AI Alibaba | `cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-bom:pom:1.1.2.2-jdk25-20261119`；AI1 直接选中同组同版 `spring-ai-alibaba-starter-dashscope:jar`。前叶共 3 个该组节点；默认 server 为 0。[3][6] |

本轮从 Central 匿名读原始字节；**3/3 个 BOM POM 与 3/3 个代表二进制 JAR 的 SHA-256** 均等于前叶对应字段。详见同目录 `evidence.json` 的 `http` 记录 1–6（完整坐标、URL、UTC、大小和散列）；不是对 55 个 fork 节点逐个校验，更不是从源码重建。前叶 Git 中 `comparison.json` 原始 LF 字节 SHA-256 为 `69704595bf2a266d756092b2a8edd9a33baafd1c1aaad27f7d3720a1a1365b6c`；转 CRLF 得 `45bc113412d3bbd15633499b9a7cd830752df845b8742a082426d86cf6fe5c52`，即前叶 QA 记载的 ZIP 文件口径。本轮未重新核验 ZIP 本体。

## 2. 供应商、支持周期与精确源码

**JDK / Maven。** OpenJDK 归档将 Java 25 GA 的 build `25+36` 关联到 `jdk-25-ga`；未对本机 `-3489` 安装包做二进制同一性验证。Oracle 的 Java 25 客户路线为 Premier 至 2030-09、Extended 至 2033-09；Temurin 25 社区可用性路线至少至 2033-09，专属 SLA 要由商业支持方提供。两者均未被选为本项目有权益的生产发行商，也不能推导 GA 初始 build 将原地回补。需固定生产 OS/架构、完整 build、镜像或包摘要及权益范围。[7][8][9]

**Spring Boot。** Spring 的 4.1.2 发布公告可查。官方 `v4.1.2` tag 对象 `11ad5188414fac995b419fac35ac2de4d1096c28`，解引用提交 `634e6fd6bc2e475d745c0bdceb8e775864f7f2ec`（`evidence.json:git.bootref`）。该版文档列 Java 17–27、Maven ≥3.6.3，第三方要求独立。**满足最低工具版本不等于工具仍受维护**：Apache Maven 只维护最近两条 GA 线的最后版本，3.6.3 不在范围内。构建负责人需另验受支持工具或提交可核验的维护安排；不得改变前叶重放工具口径。[10][11][16]

Spring 的 4.1.x API 列 OSS 截止 **2027-07-31**、商业截止 **2028-07-31**，本次读取同线 OSS patch 为 `4.1.3`。这是版本线的日历，不是对 `4.1.2`、芋道 fork 或项目的修复倒计时；Spring 商业政策明确区分订阅和官方发布包。未见该组织的订阅、受理编号或承诺的响应/修复时限。[12][15]

**旧 AOP 例外不继承 4.1.x 支持。** 前叶两棵树均实际选中 `com.anji-plus:captcha-spring-boot-starter:2.0.0 → org.springframework.boot:spring-boot-starter-aop:2.7.14`（compile），不是第二份旧 Boot 核心。验证码制品 POM 继承 2.7.14 parent，SCM 指向通用 `OSSRH-56732/tree/master`，未声明发布 tag；这不能指定企业补丁责任人。旧 Spring tag `v2.7.14` 解引用为 `e538ddb3655fa742400324bfb4f4fb91db420315`。[17][18]

2.7.x generation API 的 `ossSupportEndDate` 为 2023-06-30，而 2023-11-23 的 2.7.18 公告以该发布标志 2.x OSS 结束；不强行统一历史日期。两者都不能提供**当前**社区维护；API 的商业线截止 2029-06-30 也不证明覆盖 `2.7.14`、验证码 starter 或它与 Boot 4 的混用。[13][14]

### 两个 fork：可核验到哪一级

| 精确线 | 文档提交与生产者声明的上游 | 发布源码抽样（未规范化原始字节） |
|---|---|---|
| Spring AI `2.1.0-jdk25-preview-20261119` | `yudaocode/yudao-spring-ai` **发布说明提交** `10e2f42da488e6f09974a883871d50f4f8ff1ab0` 把该坐标列在 Boot 4.1.2 主线；兼容文档声明 Spring AI upstream `4cce4caa9653092624b20ae1113633b3ad97d256`，该上游 SHA 的 POM 可读。[21][23][27] | 实际 starter 的 POM 依赖同版 `spring-ai-openai`。该模型 `sources.jar` 的 40 个 Java 文件中，只比了 `OpenAiChatModel.java`：90,513 字节，与发布说明提交中的文件相同；SHA-256 `740fb474838498f19ce2a4f53ea63f64dafee6b6fc6e7de9c695496da8cf5f99`。[19][30][31] |
| Alibaba `1.1.2.2-jdk25-20261119` | `yudaocode/yudao-spring-ai-alibaba` **发布说明提交** `59ab3e10679dc48862a211b7bb47d8f71d49b188` 明确配对上行 AI BOM。上游不止一仓：Alibaba main `17e26ff6fe951d605771c1845229ca3edb043634`，DashScope 等 extensions `72fcf8ae1b89fdc22d771f8d6a5c30a8271550fb`；两个上游 SHA 的 POM 均可读。[22][24][28][29] | DashScope starter 的 POM 依赖同版 `spring-ai-alibaba-dashscope`。其 `sources.jar` 的 137 个 Java 文件中，只比了 `DashScopeChatModel.java`：34,325 字节，与发布说明提交中的文件相同；SHA-256 `4747c53ca55ee50dcbf1aa66697e0451b3a2e5ad31c0aa232a9f3f6ed07ea9b8`。[20][32][33] |

- 两份 BOM 的 `scm/url` 均在芋道 Gitee，未给 `scm/tag`；BOM 分别保留 Broadcom / Alibaba Cloud 的组织元数据及 Apache 2.0 声明。[2][3]
  两份 README 明说是芋道社区兼容版。**社区维护项目可识别；上游厂商、POM 中列名的开发者、文档提交人和企业值班人不是同一责任。** 元数据不证明订阅、再分发闭合或补丁 SLA。[21][22]
- 对 BOM 指向的 Gitee 仓及发行方 README 列出的 GitHub 仓匿名枚举 `refs/heads/*`、`refs/tags/*`。两平台各自同仓广告一致；两仓均**未见 `20261119` 的发布 tag**，有较晚日期的 tag。`evidence.json:git` 保存实际 ref 与解引用值。不能拿今天的 main、较晚 tag 或 11 月 19 日的说明提交当作构建提交。
- 在这两个说明提交上，根 POM 仍是各自开发 SNAPSHOT。[25][26]
  两份 `COMPATIBILITY.md` 仍含“未发布”的开发阶段描述。[23][24]
  README 已列出 Central 坐标。是否发布以精确制品与 README 为证，开发说明只证明其所述基点；未获 release 构建参数或精确 fork diff。[21][22]
- 两个 starter 的 `sources.jar` 均只有 `META-INF/LICENSE`、`pom.xml`，没有 Java 实现；上表抽样取自其真实模型依赖。[34][35]
  两个 BOM 的 Central 目录均列有 `.asc`，未见具名构建溯源文件。[36][37]
  两个 starter 目录也是如此。本次未验证签名者；目录中未见证明，不等于供应商不可能另行提供。[38][39]

**源码结论：** 两套配对及样本对应已核实；两套发行物从哪一份不可变构建输入产生、全量是否可复建、特定补丁是否已回补，均未闭合。不把 publisher 自测计作本项目独立 QA。

## 3. 谁补什么：最小可验材料（各项尚未签认）

| 补件责任（角色，非已任命人员） | 最小交付物 | 不满足时的动作 |
|---|---|---|
| 平台负责人 + 支持权益持有人 | 生产 JDK/Boot/构建工具的发行商、平台、精确 build/摘要；非秘密合同或内部承接编号、适用包/版本、有效期与除外项。区分受理、缓解、交付修复的计时起点和时限。 | 通用 LTS/支持页不足，不准入。无需提交合同全文或凭据。 |
| 依赖负责人 + 安全维护负责人 | 两个 fork **分别**书面承接：实名主责/替补及升级联系人、工单入口、分级响应/回补/验证/发布截止、轮值、终止通知；若内部接管，须有构建发布权、维护资源和签认，不能只写“开源社区负责”。每条线交发布二进制摘要→构建 SHA→上游 SHA/差异/补丁清单、签名或独立可验证重建、SBOM/NOTICE（含 extensions）。 | 任一条精确线无人负责、逾期无可接受补丁或无法证明来源：冻结该候选，转退出评审。 |
| 应用负责人 + 独立 QA | 对下表静态风险逐项处置或接受并签核；提交最终包清单、类来源/范围、隔离回归和与旧基线的对照结果。 | 解析成功、社区自测或一个文件相同都不可放行。 |
| 发布负责人 + 环境/数据所有人 | 常规变更日历、紧急通道、开始/截止/冻结时间和时区、审批/中止人；授权隔离环境别名、与目标平台的差异、不可变旧包/镜像/配置/数据快照摘要、验收样本、RTO/RPO 数值、批准的恢复步骤与演练记录。 | 日期、环境、旧目标、数据兼容或演练任一未定：不可执行变更。 |
| 产品所有者 | 书面回答 Q19（候选或另行评估），并区分“准许隔离验证”与最终生产批准。 | Q19 未答，不代选，不开放 AI1，不以工程回执代替生产批准。 |

## 4. 可执行退出条件（待授权的操作卡；本次未执行）

1. **何时停止沿用。** 在每个拟定发布窗口开始前检查上述材料；任一缺失直接记录 `NO-GO`。若运行维护期内发生支持终止、受影响问题超过已签修复时限、签名/来源/依赖摘要无法核实，或新组合在下表任一项失败，由发布负责人冻结变更、保留证据并升级给所有者。支持尚有效不豁免未修复事项。常规可按季度复核、公告触发紧急评审；这是建议节奏，不是约定时限。4.1.x 若无续保或已验迁移，必须在 2027-07-31 社区窗口结束**前**完成决策；2.7.x 例外现在就需处置，不等到该日。[12][13][14]
2. **退出到哪里。** 如仍评估社区路线，后续 README 有明确配对 `2.1.1-jdk25-preview-20261202` + Alibaba `2.1.0.2-jdk25-preview-20261202`，这只是另一个评估对象，不是对旧版的回补承诺。[40] 如退出 fork，可按既有方案独立验证官方 Boot `4.1.3` + Spring AI `2.0.3` + Alibaba `2.0.3.0`；该官方组合有发行说明，不代表可直接替换。[41] 分开评估 JDK、Boot、两条 BOM 和适配代码；不将官方/fork 同名实现混入一个包。不自动切换、不降级 JDK，也不拿候选替代已验回退包。
3. **升级前的复核。** 取得授权后，在指定非生产隔离别名，用批准的旧制品和配置先复现基线；保存依赖清单、最终 JAR/classpath、配置及 schema 版本和恢复点。对新候选重复下表同组样本，并验证脱敏历史会话/消息读写、正常权限/拒绝路径、模型契约（模拟端，不连真实模型）、SSE 终态/取消。任何未解释的新重复类、行为或数据差异，停止推进。

| 前叶已见事实，不是运行故障 | 后续隔离通过/停止判据 |
|---|---|
| 两模块均通过验证码 starter 选中旧 AOP `2.7.14` | 标明最终包实际类来源；验证码签发/校验、错误路径、预期切面恰好生效一次。若代理失效/重复、配置丢失、链接失败或仍无支持处置，停止。 |
| AI1 编译 scope 的 `swagger-annotations:2.2.31` 与 `swagger-annotations-jakarta:2.2.55` 有 60 个同路径类、6 个字节不同（含 `Schema.class`） | 记录最终类来源，给出处置或明确接受说明；比较固定 API 的 OpenAPI/schema、模型结构化输出与序列化样本。类来源不可解释、字段/约束漂移或链接失败即停止。 |
| server / AI1 的 `jsr305` 分别 3.0.1 / 3.0.2，`objenesis` 分别 3.6 / 3.3；AI1 后者路径经过测试依赖 | 按模块及 scope 对照实际打包和测试 classpath；若测试专用依赖意外入包、运行类来源与签认清单不符，或回归失败，停止。不要求两个独立模块无条件同版。 |

4. **如何回退、何时算恢复。** 回退目标只能是该环境上**已经独立验收**的上一套不可变组合（JDK/应用/配置/依赖与数据恢复点成套、各有摘要）；**当前没有这样的获批目标或环境，`119a500…` 及其依赖树本身不是恢复点**。授权后由发布负责人在隔离演练中停止新流量/摘除候选，按批准步骤恢复旧包和配置；仅在确有数据变更且已获授权时按匹配恢复点恢复样本。核对摘要、schema 兼容、数据完整、权限和上表样本，记录实测 RTO/RPO 对照批准阈值，独立 QA 签认后才可宣称可回退。无旧目标、不可逆数据变更、恢复点不可读或超阈值：禁止切换/恢复流量，保持原环境，升级给环境所有人；首次上线没有旧生产版时以**不切换**为安全结果。**运行兼容及恢复演练：NOT_TESTED。**

复核方法：用 `git show <证据提交>:<路径>` 读取前叶；按 `evidence.json.http` 的精确 URL 重取字节计算 SHA-256，JSON/API 与活动页面按观察时间解释；源样本从指定 classifier 解包后比原始字节，不比渲染 HTML。Git ref 可按回执中的公开 URL 和 patterns 执行 `git ls-remote`。无仓库写入、无 POM/装配/数据库变更，无联系/采购/凭据、服务启动、真实模型调用或恢复操作。

## Sources

[1] https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.2/spring-boot-dependencies-4.1.2.pom
[2] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-bom/2.1.0-jdk25-preview-20261119/spring-ai-bom-2.1.0-jdk25-preview-20261119.pom
[3] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-bom/1.1.2.2-jdk25-20261119/spring-ai-alibaba-bom-1.1.2.2-jdk25-20261119.pom
[4] https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot/4.1.2/spring-boot-4.1.2.jar
[5] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-starter-model-openai/2.1.0-jdk25-preview-20261119/spring-ai-starter-model-openai-2.1.0-jdk25-preview-20261119.jar
[6] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-starter-dashscope/1.1.2.2-jdk25-20261119/spring-ai-alibaba-starter-dashscope-1.1.2.2-jdk25-20261119.jar
[7] https://jdk.java.net/archive
[8] https://www.oracle.com/java/technologies/java-se-support-roadmap.html
[9] https://adoptium.net/support
[10] https://spring.io/blog/2026/10/23/spring-boot-4-1-2-available-now
[11] https://raw.githubusercontent.com/spring-projects/spring-boot/v4.1.2/documentation/spring-boot-docs/src/docs/antora/modules/ROOT/pages/system-requirements.adoc
[12] https://api.spring.io/projects/spring-boot/generations/4.1.x
[13] https://api.spring.io/projects/spring-boot/generations/2.7.x
[14] https://spring.io/blog/2023/11/23/spring-boot-2-7-18-available-now
[15] https://spring.io/support-policy
[16] https://maven.apache.org/docs/history.html
[17] https://repo.maven.apache.org/maven2/com/anji-plus/captcha-spring-boot-starter/2.0.0/captcha-spring-boot-starter-2.0.0.pom
[18] https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-aop/2.7.14/spring-boot-starter-aop-2.7.14.pom
[19] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-starter-model-openai/2.1.0-jdk25-preview-20261119/spring-ai-starter-model-openai-2.1.0-jdk25-preview-20261119.pom
[20] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-starter-dashscope/1.1.2.2-jdk25-20261119/spring-ai-alibaba-starter-dashscope-1.1.2.2-jdk25-20261119.pom
[21] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai/10e2f42da488e6f09974a883871d50f4f8ff1ab0/README.md
[22] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai-alibaba/59ab3e10679dc48862a211b7bb47d8f71d49b188/README.md
[23] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai/10e2f42da488e6f09974a883871d50f4f8ff1ab0/COMPATIBILITY.md
[24] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai-alibaba/59ab3e10679dc48862a211b7bb47d8f71d49b188/COMPATIBILITY.md
[25] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai/10e2f42da488e6f09974a883871d50f4f8ff1ab0/pom.xml
[26] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai-alibaba/59ab3e10679dc48862a211b7bb47d8f71d49b188/pom.xml
[27] https://raw.githubusercontent.com/spring-projects/spring-ai/4cce4caa9653092624b20ae1113633b3ad97d256/pom.xml
[28] https://raw.githubusercontent.com/alibaba/spring-ai-alibaba/17e26ff6fe951d605771c1845229ca3edb043634/pom.xml
[29] https://raw.githubusercontent.com/spring-ai-alibaba/spring-ai-extensions/72fcf8ae1b89fdc22d771f8d6a5c30a8271550fb/pom.xml
[30] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-openai/2.1.0-jdk25-preview-20261119/spring-ai-openai-2.1.0-jdk25-preview-20261119-sources.jar
[31] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai/10e2f42da488e6f09974a883871d50f4f8ff1ab0/models/spring-ai-openai/src/main/java/org/springframework/ai/openai/OpenAiChatModel.java
[32] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-dashscope/1.1.2.2-jdk25-20261119/spring-ai-alibaba-dashscope-1.1.2.2-jdk25-20261119-sources.jar
[33] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai-alibaba/59ab3e10679dc48862a211b7bb47d8f71d49b188/extensions/models/dashscope/src/main/java/com/alibaba/cloud/ai/dashscope/chat/DashScopeChatModel.java
[34] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-starter-model-openai/2.1.0-jdk25-preview-20261119/spring-ai-starter-model-openai-2.1.0-jdk25-preview-20261119-sources.jar
[35] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-starter-dashscope/1.1.2.2-jdk25-20261119/spring-ai-alibaba-starter-dashscope-1.1.2.2-jdk25-20261119-sources.jar
[36] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-bom/2.1.0-jdk25-preview-20261119
[37] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-bom/1.1.2.2-jdk25-20261119
[38] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai/spring-ai-starter-model-openai/2.1.0-jdk25-preview-20261119
[39] https://repo.maven.apache.org/maven2/cn/iocoder/spring-ai-alibaba/spring-ai-alibaba-starter-dashscope/1.1.2.2-jdk25-20261119
[40] https://raw.githubusercontent.com/yudaocode/yudao-spring-ai-alibaba/163235bc1eced8694c6682bf7503f43c306efa36/README.md
[41] https://github.com/alibaba/spring-ai-alibaba/releases/tag/v2.0.3.0


集成注：本文件为历史 Developer 裁决。第 62 行所述新候选并非原线补丁；见 [独立 QA §3](qa.md)。公开版 `evidence.json` 是原始回执的 URL/时间/哈希索引，不是原文件的字节副本。
