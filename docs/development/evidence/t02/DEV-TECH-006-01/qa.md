# DEV-TECH-006-01｜独立 QA：核定环境权限和用途

**裁决：BLOCKED（缺少所有人授权）。** 资源类别、待指派角色、默认拒绝范围、纸面示例和补件清单已盘点，可供所有人逐项确认；没有证据把它们落实为获准使用的实例、样本、模型或受托身份。因此不将本叶项判 PASS，也不将未运行的服务判 FAIL。**DEV-TECH-006-02 不释放；恢复演练 NOT_TESTED。**

判据：管理基线 `eef3456193a9700001f93df520e94bd6102b6d82` 的 `docs/development/MASTER-TASK-BACKLOG.md:234–243`、`DEVELOPMENT-STATUS.md:5–14` 和 `ROLLING-EXECUTION-V1.md:34–45,651–663`；`docs/product-plan/PRODUCT-REQUIREMENTS.md:128`、`T01-ACCEPTANCE-PLAN.md:119`。V1.0 准许开展 T02 盘点，不授予资源访问。被测工程 `119a5006c9eb5eaaf9060562c7b09c0779e587e0` 中 -01/-02 均为 `NOT_STARTED`；管理版为 `IN_PROGRESS` / `NOT_STARTED`。本文是 QA 裁决，不回写任一台账。

## 证据及其证明范围

| 证据 | QA 独立检查（2026-12-02，UTC） | 不能推出 |
|---|---|---|
| 开发输入 | `../env/DEV-TECH-006-01-environment-permissions.md`，8613 字节，SHA-256 `d8867880b8e6d188a366996b7ed2aa64e6b89a35ca48283026b73ce9a8fd66f9`。指定 `env/` 内只有此报告；第 25–36 行列建议角色，第 38–45 行明确批件、范围及托管待确认。交叉检查管理版 `OPEN-QUESTIONS.md:33,39–40` 与 `BLOCKED-ITEMS.md:3,26,32–33,63–66`，未见对应决定或逐资源审批。 | “在交付范围内未提供”不等于现实中资源、所有人或托管设施不存在；不以探测代替批件。 |
| 固定源码 | `pom.xml:43,45,53` 声明 `2026.11-jdk25-SNAPSHOT`、Java 25、Boot 4.1.2；`yudao-server/Dockerfile:3` 为 `eclipse-temurin:25-jre`；`script/docker-compose/docker-compose.yml:9,47,96` 为 `mysql:8.4`、`redis:7.4-alpine`、`nginx:1.28-alpine`。只选取版本和镜像行；三个文件在两个基线间无 diff。 | 声明或示例标签不是目标实例、不可变镜像、可用性或部署授权。这是 StarCore 的候选，不是引擎内部数据库或队列。 |
| 本机非敏感只读观测 | 09:08–09:16：PATH 有 Java/Maven/Node/Docker；未检出 pnpm、mysql、redis-cli。Git `2.53.0.windows.3`、默认 Java `21.0.7`、Node `22.22.0`、Docker **客户端** `26.0.0`。Windows build 19045，16 个逻辑 CPU，物理内存条合计 32 GiB（系统报告内存 31.7 GiB），工作树卷 464.2 GiB、当时可用 329.4 GiB。 | 不证明服务已启动、目标容量、预留额度或生产支持。开发记录的另装 JDK 25 文件版本不是默认 Java；QA 对常规安装目录的有限检查未独立确认该副本，亦不认定未安装。 |

### 授权逐项裁决

以下“责任方”均为**应提交证明的角色，不是已获任命的个人或账号**。法律/组织授权看批件，而不是看代码、管理员称谓或开发机上是否有 CLI。

| 对象 | 已交付、尚缺什么 | 当前准用边界／责任方 |
|---|---|---|
| 目标平台与隔离环境 | 只有本机快照和 Linux 容器候选；无目标别名、安全域、运维责任、容量配额和期限。Q25 未决定；关联的 Q19 技术基线也未决定。 | 产品所有者定平台，平台所有人确认隔离边界；现在只读本机元数据，不建环境。 |
| DB／Redis | 有候选配置；无实例所有人确认、库/命名空间、允许操作及隔离源和独立恢复目标许可。 | DBA／平台运维须分别提交授权。不得连接、查数据或键、导入、备份、清理或恢复。 |
| 原件存储／引擎处理区 | 有 Infra 原件与引擎元数据、处理对象/索引的设计分工；无逐资源及租户的读写、保留、清理审批。 | 文件和引擎资源所有人分别确认。不得列对象、传原件、建 Dataset、索引或检索；运维身份无默认正文读权。 |
| 样本与租户范围 | 仅从零构造的 `SYN-A / SYN-DOC-01` 及 A 可读、B 默认拒绝的预期；未提交数据所有人批准的脱敏样本、字段或结果。 | 测试角色可设计离线夹具；这不是对真实记录的脱敏，也不是 ACL 已测。需要真实来源时由数据所有人说明字段、去标识复核、用途、保留与销毁。 |
| Embedding／Reranker／LLM | 三类均无资源、模型、出站或费用批件。Q26 未决定；私网和“不计费”不是数据许可。 | 产品所有者定出站政策；数据/模型所有人逐项确认型号、部署区、接收方、企业与密级、可传原文或派生物、保留/训练、预算及期限。当前不调用、不传提示/片段/向量，不发生费用。 |
| 凭证托管、生产、ERP、第三方 | 仅说明应服务端受控托管；未见可核审批编号、指定保管角色、独立服务身份、最小操作范围、有效期、轮换/撤销/审计回执。 | 安全及各系统所有人给非秘密回执即可；不要交密码、令牌、连接串、可登录账号或样本正文。当前均不登录、不取密、不验证连通。 |

## 解除阻断的最小交付

1. **补权限证据。** 产品所有者记录 Q25 的适用平台和 Q26 的模型/出站决定；各资源所有人给出可核验的非秘密批准号、资源别名、所有/保管主体及授权角色、隔离域、准许与拒绝的操作、企业/数据/样本范围、生效/到期、撤权和审计责任。某类资源不需使用时明确排除，不能留空即视为准许。由安全负责人按服务身份确认托管、领用和轮换机制，不交付秘密值。Q19 仍单列，不由本 QA 代选。
2. **复审原编号。** 独立 QA 将批件与每条请求用途对照，只释放覆盖的环境和动作；纸面拒绝策略仍需在获准环境验证，不因补齐表格声称实际隔离通过。现在允许离线准备合成用例和审批表，不允许访问真实资源。
3. **另审 -02。** 即使 -01 复审通过，也须有 DBA/资源所有人分别批准可备份的隔离源、独立可写恢复目标、操作者、时间窗、数据留存/清理和失败回退方案。取得许可后才做备份恢复，取记录数、访问范围（含拒绝反例）和失败回退回执。未执行演练，不能推断能够恢复；`AC-TECH-006` 保持 `NOT_TESTED`，T02 与生产不放行。

## 实际只读检查命令（节选）

```sh
sha256sum DEV-TECH-006-01-environment-permissions.md
git ls-tree -r 119a5006c9eb5eaaf9060562c7b09c0779e587e0 -- pom.xml yudao-server/Dockerfile script/docker-compose/docker-compose.yml
git grep -nE '4\.1\.2' 119a5006c9eb5eaaf9060562c7b09c0779e587e0 -- pom.xml
git -c core.quotepath=false diff --exit-code 119a5006c9eb5eaaf9060562c7b09c0779e587e0 eef3456193a9700001f93df520e94bd6102b6d82 -- pom.xml yudao-server/Dockerfile script/docker-compose/docker-compose.yml
git grep -nE '^\| (Q19|Q25|Q26) \|' eef3456193a9700001f93df520e94bd6102b6d82 -- docs/product-plan/OPEN-QUESTIONS.md
git --version; java -version; node --version; docker --version
```
另用 `command -v` 核 CLI 可见性，PowerShell 只读 `Win32_OperatingSystem`、`Win32_ComputerSystem`、`Win32_PhysicalMemory` 及工作树卷汇总容量。版本与三个未决行匹配；指定源码文件 diff 的退出码为 0。未读取本地 `.env`、真实连接配置、保管库或业务正文；未访问引擎、DB、Redis、模型或 ERP，未启动 Docker、未执行恢复。来源补充：管理基线 `docs/product-plan/TECHNICAL-BASELINE-OPTIONS.md:166–173,189`（工程候选）与 `RAGFLOW-INTEGRATION-DESIGN.md:34–44,92`（角色及托管设计）。
