# DEV-TECH-001-01｜固定候选坐标核查（Developer，2026-12-02）

**结果：指定输入的坐标与解析可重复性通过；不是生产准入。** 源提交 `119a5006c9eb5eaaf9060562c7b09c0779e587e0`。项目 revision `2026.11-jdk25-SNAPSHOT` 不是 Maven 版本。本次没有编译、测试、装配、启动或提交。

| 项目 | 声明 / 实际输入 | Maven 选中结果 |
|---|---|---|
| JDK | 根 POM `java.version=25`；两份有效 POM 的 compiler source/target 均为 `25/25` | 执行 Maven 的是 Oracle Corporation OpenJDK `25+36-3489`，Apache Maven `3.6.3`，Windows amd64。JDK 不是依赖树节点；不是生产运行时证明。 |
| Boot | `org.springframework.boot:spring-boot-dependencies:pom:4.1.2`，import | 两模块均选中 `org.springframework.boot:spring-boot:jar:4.1.2:compile`。不是所有 Boot 构件都在 4.1.2。 |
| 定制 Spring AI | `cn.iocoder.spring-ai:spring-ai-bom:pom:2.1.0-jdk25-preview-20261119`，import | AI1 直接选中同版本 `cn.iocoder.spring-ai:spring-ai-starter-model-openai`；该 group 共 52 个树节点，均为此版本。默认 server 树无该 group。 |
| 定制 Alibaba | `cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-bom:pom:1.1.2.2-jdk25-20261119`，import | AI1 直接选中同版本 `cn.iocoder.spring-ai-alibaba:spring-ai-alibaba-starter-dashscope`；该 group 共 3 个树节点，均为此版本。默认 server 树无该 group。 |

**实际版本例外：** 两棵树均出现 `yudao-module-system → com.anji-plus:captcha-spring-boot-starter:2.0.0 → org.springframework.boot:spring-boot-starter-aop:jar:2.7.14:compile`。它是选中节点，不是被淘汰的冲突版本。这不否定 Boot BOM 的导入，也不证明兼容或不兼容。Q19 的维护、回退与生产批准仍待决定。

## A/B 证据

两次分别 `git archive` 同一 SHA，归档 SHA-256 相同；运行前各复制一份经预热的 T00 种子（7,952 个文件，路径及内容摘要一致）。Maven 每次用独立源码目录、独立 `maven.repo.local`、同一无凭据专用 settings，正式 A/B 均强制离线。预热过程不计入 A/B。没有在来源仓运行 Maven。两次分别直接以 server 和 AI1 的原始 POM 为入口，`-N`，未把 AI1 加入默认 reactor；内部 SNAPSHOT 依赖从固定种子读取，不重新构建。已比对源 `yudao-dependencies` 与所用已安装 POM：属性与全部 116 条管理依赖一致（忽略 XML 字段布局，保留依赖条目顺序）。结论不适用于空缓存在线下载或浮动 SNAPSHOT，也不是二进制可重复构建证明。

| 原始依赖 JSON 树（所有 scope，不含项目根计数） | 节点 | 运行 A、B 原始文件逐字节相等，SHA-256 |
|---|---:|---|
| `yudao-server` | 301 | `bd365ef3066d5cb685a3d4dda8c2534c64d6b11e6b8a7af6bf9c7195c9e30fe6` |
| `yudao-module-ai1-springai` | 624 | `dc994c9a05946a523bcec43391fbc43a477aaaf0d554c74a4d5067af4166aee1` |

`A/`、`B/` 各含两棵 Maven 原始 JSON 树、执行退出码、工具链、归档与 POM 摘要、起始依赖库摘要。每轮两模块 × 两个 Maven goal 均为 `BUILD SUCCESS`、退出码 0。`comparison.json` 列出三份 BOM 字节摘要、有效模型的版本来源及行号、代表 JAR 的完整选中路径与字节摘要，以及 Boot 例外。有效模型中这三个 BOM 为管理来源，不作为运行时 JAR 出现在树上。为免暴露本机路径，公开材料未包含完整 effective POM、机器设置或调试日志。

## 独立 QA 重跑

1. 准备全新 scratch 目录，把 `replay/` 下文件复制到该目录。准备能读取指定 Git SHA 的仓库 `SOURCE`、本次冻结的 `warm/m2` 只读快照 `SEED`（种子不随公开材料分发），JDK 和 Maven 版本与上文一致；Windows、Git、Python 3.11+。需要时用 `AUDIT_JDK`、`AUDIT_MAVEN` 指定安装根目录。不要用 `python -O`。不要指向默认用户 Maven 缓存，不要在仓库内运行。
2. 对 `X=A`、`X=B` 分别运行下列三条命令，逐次把 X 替换为 A 或 B，SOURCE、SEED 替换为实际路径（路径含空格须加引号）：

   ```text
   python qa.py prepare X SOURCE SEED
   python fingerprint.py X
   python qa.py run X offline
   ```

   核对 `X/result/seed-before.json` 内的 `sha256` 字段为 `f04da7eb1e23d058fa4bb41b8ec40c9d8a2ae4def164a311b2798d75b3accdb5`；这是 7,952 个缓存文件的有序路径/内容指纹，不是 JSON 文件本身的字节哈希。每个原始模块执行 `org.apache.maven.plugins:maven-help-plugin:3.5.1:effective-pom`（`-Dverbose=true`）与 `org.apache.maven.plugins:maven-dependency-plugin:3.8.1:tree`（`-DoutputType=json -Dverbose=false`），公共参数 `-o -N -f <模块POM> -s <专用settings> -gs <专用settings> -Dmaven.repo.local=<X/m2>`。
3. 运行 `python compare.py`，应输出 `VERIFIED`；将新生成的 `evidence/comparison.json` 与原始证据包中的原件比较，并核对两份树摘要。没有精确种子可独立检查已发布树与坐标，但不能声称重现本次完整输入。原始有效模型保留在原 scratch 的 `A/`、`B/`，不作为发布附件。


**归档定位：** 上文 A/B、`comparison.json` 和 `replay/` 均相对本批次原始 `maven/DEV-TECH-001-01-evidence.zip`，并非生产仓目录。原包 SHA-256 `d5b461f8b4a6095f2f6c9588b52abb1e49cc07181d164840281825a7a08a62c9`；仓内附管理坐标的 `comparison.json` 供静态复核。此报告为 Developer 回执，不是独立 QA。
