# DEV-TECH-001-01 独立 QA 回执｜2026-12-02

| 裁决对象 | 结果 | 签认范围 / 阻断补件 |
|---|---|---|
| DEV-TECH-001-01：锁定生产候选依赖 | **PASS** | 同一提交、相同工具链、相同起始缓存及 settings 下，声明、有效管理模型和实际选中坐标可核对，两轮逐模块依赖树一致。下述遗漏已由本回执补明，不阻断这个叶任务；签认的是固定候选，不是版本已统一，更不是已投产。 |
| TECH-001 生产准入 / Q19 | **BLOCKED，不放行** | 缺所选发行商及定制 fork 的支持/补丁责任、升级窗口与可执行回退路线、选定组合兼容回归和所有者批准。装配、启动及运行时兼容在本次均为 **NOT_TESTED**；未观察到运行失败，也无依据判运行通过。不代选 Q19，不签父任务、不改总账。 |

## 输入与执行

- 角色：独立 QA，非本轮 Developer。管理依据：`eef3456193a9700001f93df520e94bd6102b6d82` 的 `docs/development/MASTER-TASK-BACKLOG.md:231–232`；完整生产门槛见同提交 `docs/product-plan/T01-ACCEPTANCE-PLAN.md` 的 `AC-TECH-001`。
- 被测 Git 对象：`119a5006c9eb5eaaf9060562c7b09c0779e587e0`。A、B 各从对象新建 `git archive`，两份 archive SHA-256 均为 `18e72658d4be7146738daa9d0db541279ce3c49d7647977030e829d5852df871`，ZIP 内提交注记一致。48 个归档 POM 均核对原始 Git blob（比较文本时仅统一 CRLF/LF）；实际归档字节另以 `A/result/input.json`、`B/result/input.json` 内 SHA-256 固定。未以当前分支/工作树代替指定对象。
- Developer 证据 ZIP：`d5b461f8b4a6095f2f6c9588b52abb1e49cc07181d164840281825a7a08a62c9`。仅复用已审阅的重放配方、专用无凭据 settings 与冻结种子，不使用开发者 A/B 的输出作执行输入。A、B 分别复制种子至独立 `m2`，运行前各 7,952 个文件，路径及内容指纹均为 `f04da7eb1e23d058fa4bb41b8ec40c9d8a2ae4def164a311b2798d75b3accdb5`。这是 `seed-before.json` **内的指纹值**，非该 JSON 文件字节摘要。settings SHA-256 `6e680d8617b725769ce5230de14f694e55f223c2f71361a44dff5260655ba9cc`。
- 工具实测：Apache Maven **3.6.3**（原生 `mvn.cmd`），Oracle Corporation OpenJDK **25+36-3489**，Windows amd64。项目 revision `2026.11-jdk25-SNAPSHOT` 不是 Maven 版本。JDK 25 是运行 Maven 的 JVM，`source/target=25/25` 是有效配置，两者都不是生产 JVM 或编译结果。

**命令**：在新 QA 根执行 `python -B -u run_independent.py`；随后执行 `python -B -u check_qa.py` 作独立验证。下列为两轮实际 Maven 命令的路径占位写法；`X` 分别是 A、B 的绝对目录，`M` 分别是 `yudao-server`、`yudao-module-ai1-springai`，`T` 对应 `server`、`ai1`。逐次完整 argv、工作目录、退出码及 stdout 仅保留在本地 `X/logs/`。

```text
git -C <后端仓> archive --format=zip -o <X>/source.zip 119a5006c9eb5eaaf9060562c7b09c0779e587e0
mvn.cmd -version
java.exe -version
通用参数 = -B -ntp -s <QA>/settings.xml -gs <QA>/settings.xml -Dmaven.repo.local=<X>/m2 -Dstyle.color=never -o -N -f <X>/source/<M>/pom.xml
mvn.cmd <通用参数> org.apache.maven.plugins:maven-help-plugin:3.5.1:effective-pom -Dverbose=true -Doutput=<X>/<T>-effective.xml
mvn.cmd <通用参数> org.apache.maven.plugins:maven-dependency-plugin:3.8.1:tree -DoutputType=json -Dverbose=false -DoutputFile=<X>/result/<T>-tree.json
```

两轮 × 两个模块 × 两个目标，**8/8 `BUILD SUCCESS`、退出码 0**；另有两轮各一次 Maven/JDK 版本查询，均 0。无缺失依赖信息错误。JDK 日志有 Maven 工具链触发的 native access 与 `Unsafe` 弃用告警，并非零告警。未触发生命周期编译、测试、打包或启动。内部 SNAPSHOT 来自精确种子，未重新构建；未验证空仓在线解析、二进制可重复构建、生产装配或实际类加载。

## 从声明到有效模型、再到实际选中节点

根 `pom.xml:43–64` 指定 revision、Java 25 和项目 BOM；`yudao-dependencies/pom.xml:20,98–99,145,862,869` 提供如下三个 `pom:import`。本地安装项目 BOM 的属性及 **116 条**管理项（保留条目顺序）与原始 POM 一致。两模块两轮有效模型各有 **2,375** 条管理项，规范化管理内容相同；不能把包含工作目录的完整 effective POM 宣称为字节相同。以下 BOM 的版本来源也在两份模块有效 POM 的详细注释中逐条核实：

| 管理来源（G:A:V） | 代表选中 JAR | 结果 |
|---|---|---|
| `org.springframework.boot:spring-boot-dependencies:4.1.2` | `org.springframework.boot:spring-boot:4.1.2` | 两模块均 `compile`，版本来源为 Boot BOM 第 1464 行。 |
| `cn.iocoder.spring-ai:spring-ai-bom:2.1.0-jdk25-preview-20261119` | 同 group、同版本 `spring-ai-starter-model-openai` | AI1 原始 POM:76，直接 `compile`，来源 BOM:831；AI1 该 group 52 个节点全部同版；默认 server 为 0。 |
| `cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-bom:1.1.2.2-jdk25-20261119` | 同 group、同版本 `spring-ai-alibaba-starter-dashscope` | AI1 原始 POM:103，直接 `compile`，来源 BOM:91；AI1 该 group 3 个节点全部同版；默认 server 为 0。 |

三份 BOM 均非树中的运行时 JAR。根 POM 的 AI1 模块与 server POM 的 AI1 依赖均为注释；本次直接以 AI1 的 POM 为解析入口，没有改变默认装配。三份 BOM POM、代表 JAR、有效管理项序列的完整摘要见独立重放生成的 `evidence/comparison.json`，该文件本身 SHA-256 `45bc113412d3bbd15633499b9a7cd830752df845b8742a082426d86cf6fe5c52`，与 Developer ZIP 中同名文件逐字节相同。

| 原始选中树（不计项目根，全 scope） | 节点与 scope 分布 | A = B = Developer，原始树 SHA-256 |
|---|---|---|
| server | 301：compile 285、runtime 16 | `bd365ef3066d5cb685a3d4dda8c2534c64d6b11e6b8a7af6bf9c7195c9e30fe6` |
| AI1 | 624：compile 564、runtime 31、test 29 | `dc994c9a05946a523bcec43391fbc43a477aaaf0d554c74a4d5067af4166aee1` |

## 混用判读：已披露、漏列、尚未证明

**已披露的 Boot 例外，不是新的漏报。** 两棵树分别从本模块根走 `yudao-module-system → com.anji-plus:captcha-spring-boot-starter:2.0.0 → org.springframework.boot:spring-boot-starter-aop:jar:2.7.14:compile`。server 的 Boot group 为 41 个 4.1.2 + 1 个 2.7.14；AI1 为 47 + 1。验证码 starter POM:7–10 继承 Boot 2.7.14 parent，:50 引用旧 starter；候选有效模型管理 `spring-boot-starter-aspectj:4.1.2`，未管理这个旧 artifactId。2.7.14 是**实际胜出节点**，不是 omitted 冲突项；也没有第二个 `spring-boot` 核心 2.7.14 的证据。

**Developer 摘要漏列的选版差异如下。** 其比较脚本聚焦三个指定 group，完整原始树仍保留了这些证据；不是 A/B 漂移。

| 类别 | 两轮均复现的事实 | 审核边界 |
|---|---|---|
| 跨模块，同一依赖键 | 按 `groupId:artifactId:type:classifier` 比较两个模块共有键，仅两项版本不同：`com.google.code.findbugs:jsr305` 为 server **3.0.1** / AI1 **3.0.2**；`org.objenesis:objenesis` 为 server **3.6** / AI1 **3.3**。 | 不同模块有不同依赖入口。不是同一模块同一坐标同时有两版，更不是默认 server 已装入 AI1。 |
| AI1 同一棵树，Swagger 编译依赖 | `spring-ai-starter-model-openai → spring-ai-openai → openai-java-core → io.swagger.core.v3:swagger-annotations:2.2.31`；另一路 `springdoc-openapi-starter-common → swagger-core-jakarta → io.swagger.core.v3:swagger-annotations-jakarta:2.2.55`。两者为 `compile`。 | 直接打开 A、B 各自选中 JAR：两包共有 **60 个同路径 class，其中 6 个字节不同**，含 `io/swagger/v3/oas/annotations/media/Schema.class`。已证实重复类，未证实生产加载顺序或运行故障。 |
| 跨 group 并存 | server、AI1 均选中 `com.fasterxml.jackson.core:jackson-databind:2.21.7` 与 `tools.jackson.core:jackson-databind:3.1.7`；AI1 另选中 `com.squareup.okhttp:okhttp:2.7.5` / `com.squareup.okhttp3:okhttp:5.5.1`，以及 RxJava 2.2.21 / 3.1.12。 | 是不同坐标共存，不是同一 GA 仲裁失败；不能仅凭两代共存宣布不兼容。 |
| 同族构件的版本差 | AI1 的 Bouncy Castle：`bcjmail-jdk18on:1.85` 与 `bcprov/bcpkix/bcutil-jdk18on:1.87`；Kotlin `kotlin-stdlib-common:1.8.22` 与 `kotlin-stdlib:2.3.21`；Mockito `mockito-inline:5.2.0` 与 `mockito-core:5.23.0`。 | 前两组树节点为 `compile`；Mockito 两个节点为 **test**，不可据此认定是生产冲突。 |

跨模块两项的实际胜出路径（省略起始模块名及中间节点版本）：

- `jsr305`：server `yudao-module-system → yudao-spring-boot-starter-security → bizlog-sdk → annotations → jsr305:3.0.1`；AI1 `spring-ai-starter-vector-store-qdrant → grpc-api → jsr305:3.0.2`。
- `objenesis`：server `yudao-module-system → yudao-spring-boot-starter-redis → redisson-spring-boot-starter → redisson → kryo → objenesis:3.6`；AI1 `yudao-spring-boot-starter-test → mockito-inline → mockito-core → objenesis:3.3`。后一路经过测试依赖，不外推为部署产物事实。

`qa-selected-findings.json` 附上述坐标的完整根路径、scope、重复类差异摘要及全部同 group 多版本分组（server 12 组、AI1 26 组）。这些**不是缺陷计数**：一个 group 可以发布独立版本线的多个产品。该补充文件 SHA-256：`7db96b4a3af0db06db51695d55567c5a689710c70f0feb0dfeeb51f3b479d7d6`。原始树、执行状态在 `A/result/`、`B/result/`；本回执不附完整机器路径、有效模型或私有设置。

## 准入前需要谁做什么

- 依赖维护人：就旧 AOP starter、Swagger 重复类及跨模块选版给出处置或接受依据；提交定制 fork 的上游/源码对应、支持方和补丁责任、升级窗口、回退环境与验证回执（DEV-TECH-001-02）。本轮不改 POM、不强制统一版本。
- 发布负责人：在获准装配的实际候选上核对最终 JAR/classpath，验证验证码/AOP、OpenAPI/schema 与相关 AI 场景，留兼容回归及回退证据；所有者据证据另行决定 Q19。在这些补件到位前不放行生产。
- 本次只在独立 QA 目录写入回执、重放及验证材料；没有向任一仓或 Developer 缓存写入，没有启用 AI1、启动服务、访问数据库、提交、发布或部署。
