# T00-SOURCE-AUDIT — 源码基线报告

## 1. 审查范围及所有者确认

- 产品：StarCore Enterprise AI / `wangbin-enterprise-ai`。
- Q1：所有者确认本轮采用当前 JDK25 后端源码作为审查对象（不等于最终技术选型）。
- Q2：正式前端审查对象为独立产品仓库 `F:\ideaWorkSpace\wangbin-enterprise-ai-web`，而非原 `yudao-ui-admin-vue3`。
- Q3：后端独立文档分支、仅提交审查文档、本轮不执行 push；前端仅只读，不提交。
- 证据优先级：实际工作树 > Maven/前端清单、SQL、实现调用链 > 上游文档。静态存在不等于运行合格。区分本地 Maven 声明与单独核验的上游 Release/tag。

## 2. 实际位置及 Git 基线

| 项目 | 后端 | 前端 |
|---|---|---|
| 本地位置 | `F:\ideaWorkSpace\wangbin-enterprise-ai` | `F:\ideaWorkSpace\wangbin-enterprise-ai-web` |
| 产品 origin | `DABIN-HUB/wangbin-enterprise-ai` | `DABIN-HUB/wangbin-enterprise-ai-web` |
| 初始分支 | `main` | `main` |
| 审查分支 | `docs/t00-source-audit` | 不变 |
| 输入 HEAD | `d957cce0acec0d61e370a554de6ff415ca7bdf5c` | `ffe3dfc35e63a9396f77233b0751ff84b5f04810` |
| 入口状态 | 干净，9789 个 Git 索引文件 | 干净，3558 个 Git 索引文件 |
| origin/HEAD | `ls-remote` 成功但无返回引用 | `c4c2fea6be1e656fb60b5ca88bd3d4552abe281f` (`main`)，落后于本地输入 |

收尾复查 `git ls-remote --symref origin HEAD refs/heads/main`：后端 origin/main 已为 `d957cce0acec0d61e370a554de6ff415ca7bdf5c`，前端 origin/main 已为 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`；两个远端均与输入基线 SHA 一致。该外部状态变化非本轮 push 所致；Q3 本轮仍不推送审查分支。

前一轮发现的大量待提交文件在所有者授权后复核已不存在；没有将旧暂存区纳入文档提交。`git switch -c docs/t00-source-audit` 从上述干净后端 HEAD 创建。所有审查路径默认以各自 Git 根为相对基准。后端输入提交时间来自 `git log`：`2026-12-02T11:25:40+08:00`；前端：`2026-12-02T12:13:25+08:00`（本地 Git 元数据）。这些是产品导入提交，并非上游 commit。

候选排除：`F:\ideaWorkSpace\ruoyi-vue-pro` 为 `master-jdk17` / `2026.06-SNAPSHOT` / JDK17 / Boot 3.5.15，HEAD `ec3f7cbf73e88514a70a6b59d365092ee470603d`；`ruoyi-vue-pro-master-jdk17` 为相同版本声明的非 Git 工程。现工作区根 `pom.xml` 与 `ruoyi-vue-pro-2026.11-jdk25-.zip` 内根 POM 字节一致（SHA-256 `32556a043795c0f73e4c4bab2e760d3357cd8fea3e62d994c028d796ff9bb7e9`）。进一步逐文件比对 ZIP 及后端 Git 输入：ZIP SHA-256 `6d9a291bc57345276793f5bf4b5ecd06535aed43feacb88611df7b1ecde415ba`；ZIP 非目录条目 9881，后端索引文件 9789，交集 9789（9788 字节完全一致、1 个 `.gitignore` 不同），仅 ZIP 有 92 个条目（61 jpg、1 png、29 md、1 yml，包括 `.github/workflows/maven.yml`），未发现遗漏 Java、POM、SQL 或前述配置类型文件；仅后端有 0 个索引文件。ZIP 注释为 `3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8`，已从官方仓库提交页面核实该 commit 存在（`fix(build): 调整 Milo BOM 作用域并修复一键改包`）：<https://github.com/YunaiV/ruoyi-vue-pro/commit/3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8>。这是下载包声明关联的上游 commit，与产品 HEAD 区分；并非官方站点全部文件二次校验。官方仓库地址见 `pom.xml:40`：`https://github.com/YunaiV/ruoyi-vue-pro`。上游 tag/Release 的后续核验见下一段；移动分支的精确远端 HEAD/祖先关系未核验。

正式上游核验：对官方 Git 仓库执行只读 `git ls-remote`（exit 0），`refs/heads/master-jdk25` = `3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8`；annotated tag `refs/tags/v2026.11(jdk25)` = `f9de8670a1d3e02fded6e4f4ed8200eaebe94717`，其 peeled `^{}` = `3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8`。另外通过普通公开 HTML GET（HTTP 200）读取官方 Release <https://github.com/YunaiV/ruoyi-vue-pro/releases/tag/v2026.11%28jdk25%29>，页标题含该 tag，页面含完整 commit SHA；官方 commit 页面 HTTP 200 且 title 对应上述 commit。GitHub REST API 的备用直接读取返回 403 rate limit，未把失败视为成功证据。tag、此次上游分支 HEAD、ZIP 注释及本地逐文件比对交叉确认；以固定 SHA 为准，不跟随远端移动分支。前端上游提交/tag 未独立确认。

## 3. 版本/技术栈（声明值）

| 项目 | 版本/声明 | 证据 |
|---|---|---|
| Maven group/artifact | `cn.iocoder.boot:yudao` | `pom.xml:6-9` |
| revision | `2026.11-jdk25-SNAPSHOT` | `pom.xml:43` |
| Java source/target | 25 | `pom.xml:45-47` |
| Spring Boot | 4.1.2 | `pom.xml:53`；`yudao-dependencies/pom.xml:20` |
| Spring AI | 2.1.0-jdk25-preview-20261119 | `yudao-dependencies/pom.xml:98` |
| Spring AI Alibaba | 1.1.2.2-jdk25-20261119 | 同上:99 |
| MyBatis/MyBatis Plus/JS SQL Parser | 3.5.19 / 3.5.18.1 / 5.4 | 同上:26-28 |
| Druid / dynamic-datasource / Redisson | 1.2.28 / 4.6.0 / 4.8.0 | 同上:25,33,35 |
| Lombok/MapStruct | 1.18.48 / 1.7.0.Beta2 | `pom.xml:52-54` |
| Maven Compiler/Surefire/Flatten | 3.14.0 / 3.5.3 / 1.7.2 | `pom.xml:48-50` |
| Flowable / TinyFlow | 8.0.0 / 1.2.6 | BOM:55,100 |
| Tika / PDFBox | 4.0.0 / 3.0.8 | BOM:74-75 |
| 前端 package version | `2026.11-snapshot` | 前端 `package.json` |
| Vue / Element Plus / TypeScript | 3.5.41 / 2.14.4 / 6.0.3 | 前端 `pnpm-workspace.yaml:5-8` |
| 前端 Node/pnpm 要求 | `^22.22.1 || >=24.11.0` / `>=10.28.0`，packageManager `pnpm@10.28.0` | 前端 `package.json` engines/packageManager |

## 4. Maven 模块完整性与启动入口

根 `pom.xml:10-36` 默认 reactor：`yudao-dependencies`、`yudao-framework`、`yudao-server`、`yudao-module-system`、`yudao-module-infra`。本地另有未默认启用的 `yudao-module-{ai1-springai,bpm,crm,erp,fms,hrm,im,iot,mall,member,mes,mp,oa,pay,pms,report,wms}`。**AI 模块声明在根 POM:35 被注释，server 对应依赖在 `yudao-server/pom.xml:107` 也被注释。** 本轮不取消注释，独立 AI 构建如有可行方式仅在隔离快照验证。

入口 `yudao-server/src/main/java/cn/iocoder/yudao/server/YudaoServerApplication.java:19`；打包插件 `yudao-server/pom.xml:189`。Docker `yudao-server/Dockerfile:3,20` 使用 `eclipse-temurin:25-jre`，端口 48080。`script/docker-compose/docker-compose.yml:9,47,67,96` 包含 MySQL 8.4、Redis 7.4 Alpine、server、Nginx 1.28；不是本地运行证明。`script/ai-knowledge/docker-compose.yml:9,30` 有 Docling 与 Elasticsearch 默认 8.5.3；不是 RAGFlow 部署证明。未连接外部数据库/服务。

默认后端内 `yudao-ui/` 不是完整前端（四目录仅 README，vue3 有少数 MES 文件）。在独立前端仓库查真实页面，`package.json`/`pnpm-lock.yaml` 存在。Node 现为 22.22.0（低于声明下限），pnpm 未在 PATH，`node_modules` 不存在。`package.json` 有 `dev`、`ts:check`、`build:prod`、检查类 lint 等脚本；其存在不等于通过。

## 5. 数据库及测试库存

`sql/` 中 19 个 SQL：MySQL、PostgreSQL、Oracle、SQL Server、DM、Highgo、Kingbase、OceanBase、OpenGauss 的初始化及 Quartz 脚本各 2 个，另 `sql/tools/oracle/1_create_user.sql`。详见 `DATABASE-API-AUDIT.md`（审查实际 DDL/Mapper，不初始化）。

按 `src/test/java/**/*.java` 文件而非测试方法计数：framework 57、AI 142、BPM 51、CRM 6、ERP 5、FMS 26、HRM 52、IM 22、infra 36、IoT 126、mall 37、member 10、MES 31、MP 1、OA 45、pay 24、PMS 31、report 35、system 42、WMS 11、server 1。含辅助类/示例，不是已通过测试数。实际结果见 `SOURCE-AUDIT-TEST-REPORT.md`。

本机 PATH `java -version` 为 JDK21；JAVA_HOME 原值 JDK17；实际安装 `D:/Program Files/Java/jdk-25`，显式指定后 `java.exe -version` 为 OpenJDK 25，`mvn.cmd -version` 为 Maven 3.6.3 / Java 25。普通 MSYS Maven 启动报 Launcher 找不到；原生 `mvn.cmd` 成功显示版本。没有修改全局环境配置。

## 6. 基线判定

明确当前实际采用的后端与前端输入；官方完整性/上游 Release、依赖解析、实际构建、数据库/模型运行均需各自独立证据。来源明确不代表功能验收。后续仅允许文档写入，禁止改业务源码、数据库、依赖配置及前端文件。
