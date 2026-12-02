# T00-SOURCE-AUDIT — 构建与已有测试验证报告

## 1. 验证边界及输入

- 后端 `d957cce0acec0d61e370a554de6ff415ca7bdf5c`、前端 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`，均从 `git archive` 直接解包到独立 scratch：`C:/Users/wangbin/AppData/Local/hermes/cache/scratch/starcore-t00-wtg7hsyi/{backend,frontend}`。未修改原工程、未写业务数据库、未创建/修改测试、未向外部模型发送调用、未启动生产服务。
- scratch Maven local repo 为同目录 `m2`；pnpm store、Corepack 缓存亦在 scratch。安装产物、编译产物仅供本次验证，不是正式产品候选包或产品发布。scratch 日志可能按本地缓存策略过期，本报告保留实际退出码、命令、统计与关键输出。
- 后端显式 `JAVA_HOME=D:/Program Files/Java/jdk-25`，使用 `D:/Program Files/Java/apache-maven-3.6.3/bin/mvn.cmd`。`java.exe -version` OpenJDK 25；Maven 3.6.3 确认 runtime JDK25。原 PATH 的 Java21 及 Git Bash `mvn` Launcher 失败不用于判定源码失败。
- 前端使用已安装 Node 24.22.0 的原生 `node.exe` 和其 `node_modules/corepack/dist/corepack.js pnpm`，`pnpm --version` 10.28.0。没有切换全局 nvm 默认版本。`package.json` 声明 Node `^22.22.1 || >=24.11.0`、pnpm `>=10.28.0`。

## 2. 实际执行记录

下表的 `PASS` 仅指所列命令/断言成功；`FAIL` 为已运行但返回非零；`BLOCKED` 为缺必要条件尚不能做完整验证；`NOT_TESTED` 为未运行的业务行为。后端命令统一使用上述 Maven/JDK 与 scratch 路径。

| 编号 | 执行内容 | 观测 | 结论 |
|---|---|---|---|
| TV-01 | `mvn -o -B -ntp -pl <websocket,biz-tenant,biz-data-permission> -am -Dtest=... -Dsurefire.failIfNoSpecifiedTests=false test` | exit 1，7 个 BOM import 本地缓存缺失：netty、opentelemetry、okhttp、okio、Spring Boot、定制 Spring AI、定制 Spring AI Alibaba；未到编译/测试阶段 | BLOCKED（离线首次尝试，后续在线解除） |
| TV-02 | `mvn -B -ntp -Dmaven.repo.local=<scratch>/m2 -Dmaven.test.skip=true compile` | exit 124，120 秒到期；22 模块 reactor 已解析，common/web/security 已编译，开始 mybatis | BLOCKED（首次限时，后续成功） |
| TV-03 | `mvn -B -ntp -Dmaven.repo.local=<scratch>/m2 -Dtest=SseEventEncoderTest#testEncodeMessage_success+testEncodeHeartbeat,TenantUtilsTest,DataPermissionContextHolderTest -Dsurefire.failIfNoSpecifiedTests=false test` | exit 0，22/22 reactor SUCCESS，`BUILD SUCCESS`，3 类 10 个用例、0 failures/errors/skipped | PASS（默认后端编译及所选已有单测） |
| TV-04 | `mvn -B -ntp -Dmaven.repo.local=<scratch>/m2 -Dmaven.test.skip=true install` | exit 0，22/22 reactor SUCCESS，`BUILD SUCCESS`，本地 scratch 默认模块装入隔离 m2 | PASS（默认原 POM 构建，不是产品发布） |
| TV-05 | `mvn -B -ntp -Dmaven.repo.local=<scratch>/m2 -f yudao-module-ai1-springai/pom.xml -Dtest=AiUsageUtilsTest -Dsurefire.failIfNoSpecifiedTests=true test` | exit 0，590 个生产 Java 文件、142 个测试 Java 文件编译，30 个用例、0 failures/errors/skipped，`BUILD SUCCESS` | PASS（AI 模块独立编译、选定用量单测；含 MCP 实现源码编译） |
| TV-06 | `mvn -o -B -ntp -Dmaven.repo.local=<scratch>/m2 -f yudao-module-ai1-springai/pom.xml -Dtest=AiKnowledgeRankFusionTest,AiSessionMessagePartBufferTest,AiMcpUtilsTest#testResolvePlaceholders_success+testMaskUrl -Dsurefire.failIfNoSpecifiedTests=true test` | exit 0，15 个用例、0 failures/errors/skipped，`BUILD SUCCESS` | PASS（检索融合、消息 buffer、MCP 配置解析/遮蔽，非实网） |
| TV-07 | `pnpm install --frozen-lockfile --ignore-scripts --store-dir <scratch>/pnpm-store` | exit 0，约 3m2s，pnpm 10.28.0 | PASS（锁文件依赖安装；禁用生命周期脚本） |
| TV-08 | `pnpm run ts:check` | exit 2，16,892 条 TypeScript 诊断行 | FAIL（源码快照类型检查） |
| TV-09 | `pnpm run build:prod` | exit 0，`✓ built in 56.71s`，实际 `dist-prod/index.html` 存在；大 chunk 警告 | PASS（前端打包，不等于页面/API 验收） |
| TV-10 | `pnpm run ts:check`（构建后再执行） | 外层命令 exit 1，仍为 16,892 条 TS 诊断行，未通过 | FAIL（复核，问题持续） |
| TV-11 | 真实 DB 初始化和后端启动/登录 | 未连接数据库/Redis 等真实服务，未执行初始化 SQL | NOT_TESTED |
| TV-12 | AI 模型调用、真实 MCP 传输、知识解析/索引、RAGFlow、租户/RBAC 端到端、跨实例推送、前端交互 | 无经验证的隔离配套运行环境及必要服务/凭据；仅静态审查和安全的已有局部测试 | NOT_TESTED / BLOCKED（外部依赖行为） |
| TV-13 | `mvn -o -B -ntp -Dmaven.repo.local=<scratch>/m2 -f yudao-module-pms/pom.xml -Dmaven.test.skip=true compile` | exit 0，281 个生产 Java 文件编译，`BUILD SUCCESS` | PASS（PMS 独立生产编译，含候选知识库；未执行其业务测试） |

默认根 POM 和 server POM 未启用 AI，TV-05/06 使用原有 AI 子 POM独立构建，**没有改根或 server POM**，也没有证明 AI 已随默认 server 启动。默认构建和 AI 构建均存在警告（非编译失败）：Maven/JDK native access 与 Unsafe、Mockito dynamic agent、MapStruct 未映射属性、AI `toolCallingManager`/`McpServerSseProperties` 等废弃 API、Lombok builder 初始化项警告；需在选型阶段处理兼容性，不据此声称依赖全无冲突。

## 3. 已执行测试的真实 Surefire 汇总

从 scratch 各 `target/surefire-reports/TEST-*.xml` 解析 `tests/failures/errors/skipped`：

| 测试类（现有） | 测试数 | failures | errors | skipped | 实际验证范围 |
|---|---:|---:|---:|---:|---|
| `TenantUtilsTest` | 1 | 0 | 0 | 0 | 租户配置读取缓存 |
| `DataPermissionContextHolderTest` | 7 | 0 | 0 | 0 | 权限上下文维护/线程传播 |
| `SseEventEncoderTest` | 2 | 0 | 0 | 0 | 正常消息和心跳编码 |
| `AiUsageUtilsTest` | 30 | 0 | 0 | 0 | 用量归一化/未知用量处理 |
| `AiKnowledgeRankFusionTest` | 9 | 0 | 0 | 0 | RRF、加权排序、空输入等（内存） |
| `AiSessionMessagePartBufferTest` | 4 | 0 | 0 | 0 | 分块累积、工具状态、引用去重、事件回放 |
| `AiMcpUtilsTest` | 2 | 0 | 0 | 0 | 正常配置占位符解析与 URL 遮蔽（内存） |
| **合计** | **55** | **0** | **0** | **0** | 仅上述选择子集，不是全项目测试通过 |

测试源定位：`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/test/java/cn/iocoder/yudao/framework/tenant/core/util/TenantUtilsTest.java:13-24`；`...starter-biz-data-permission/src/test/java/cn/iocoder/yudao/framework/datapermission/core/aop/DataPermissionContextHolderTest.java`；`...starter-websocket/src/test/java/cn/iocoder/yudao/framework/sse/core/codec/SseEventEncoderTest.java:20-36,99-105`；AI 模块 `src/test/java/cn/iocoder/yudao/module/ai1/{util/AiUsageUtilsTest.java,service/knowledge/search/fusion/AiKnowledgeRankFusionTest.java,service/session/runtime/AiSessionMessagePartBufferTest.java,util/AiMcpUtilsTest.java}`。已读上述选择方法，不调用真实业务系统或模型。AI 模块另有 `AiSessionTaskRecoveryIntegrationTest`、`AiRedisBlockingReadIntegrationTest`、`AiKnowledgeVectorFlowTest`、`AiMcpServiceImplTest`、各供应商测试等；未因名称存在而记为通过，不全量盲跑可能访问真实服务的测试。未实施权限攻击验证，不把上下文测试当作对象级 ACL 安全证明。

## 4. 前端失败分析（只记录，不修复）

两次 `ts:check` 日志都统计 16,892 条 `error TS...:` 诊断，其中 TS2304 16,840 条、TS18046 24 条、TS2339 14 条、TS2345 9 条、TS2322 2 条、TS18048 1 条，另有其余诊断。具体例 `src/App.vue:13-14` 的 `computed`、`src/components/AppLinkInput/AppLinkSelectDialog.vue:78,81,83` 的 `ref`，涉及自动导入声明。`build/vite/index.ts:51,70,80` 配置 AutoImport，类型声明 `dts: !isBuild && 'src/types/auto-imports.d.ts'`、`auto-components.d.ts`；生产构建前后 scratch 都没有生成 `src/**/auto*import*.d.ts`。说明当前快照的类型声明生成/校验依赖链需专门确认（不能断言所有诊断为同一原因；非 TS2304 亦需核查）。没有创建声明、跳过类型检查或修改 tsconfig 来制造通过。打包成功不能覆盖类型检查失败。

## 5. 结论及证据日志

- 默认框架/系统/infra/SSE/租户/权限相关模块真实构建通过，独立 AI（含 MCP 代码）及 PMS 候选模块真实编译通过，选择执行 55 个既有局部用例通过。PMS 编译日志为 `pms-compile.log`，不证明 PMS 已启用或权限业务通过。
- 前端实际锁定依赖安装和生产构建通过；类型检查失败，尚无可验收的前后端运行闭环。
- 真实数据库/API/模型/知识检索、系统安全与恢复、多实例、外部 MCP、完整测试全部另列 `NOT_TESTED`，不以静态或编译代替。
- 日志路径（scratch 仅临时证据）：`backend-install.log`、`ai-test.log`、`ai-targeted-test.log`、`frontend-install.log`、`frontend-ts-check.log`、`frontend-build-prod.log`、`frontend-ts-recheck.log`；首次成功带测试 reactor 完整日志：`C:/Users/wangbin/AppData/Local/hermes/cache/terminal-output/out-1796185629-10052-4510.log`。源树未变更，原前端 HEAD 与工作区复核不变。没有推送/发布。
