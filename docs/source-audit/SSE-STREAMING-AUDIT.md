# SSE 与 AI 流式输出专项源码审查

**项目：** StarCore Enterprise AI（wangbin-enterprise-ai）

**阶段：** T00-SOURCE-AUDIT / 第六节（第四专项）

**日期：** 2026-12-02

**审查结论：** STATIC_AUDITED；本专项单独未运行，汇总构建/选择性测试见 `SOURCE-AUDIT-TEST-REPORT.md`，真实业务联调 NOT_TESTED。

**边界：** 仅检查实际工作区的 Java、Vue/TS、POM、YAML、SQL、部署文件及现有测试；不修改原业务源码、不启动服务、不调用模型或数据库、不执行测试、不冻结架构。

## 1. 基线与总判断

| 项目 | 本次检查基线 |
|---|---|
| 后端 | `F:/ideaWorkSpace/wangbin-enterprise-ai`；`docs/t00-source-audit`；`d957cce0acec0d61e370a554de6ff415ca7bdf5c` |
| 前端 | `F:/ideaWorkSpace/wangbin-enterprise-ai-web`；`main`；`ffe3dfc35e63a9396f77233b0751ff84b5f04810`（本地领先 origin/main 1 个提交） |
| 版本 | 后端 `pom.xml:43-47`：`2026.11-jdk25-SNAPSHOT`、JDK 25；**并非 JDK17/21 基线**。`yudao-dependencies/pom.xml:20,35,98`：Spring Boot 4.1.2、Redisson 4.8.0、Spring AI `2.1.0-jdk25-preview-20261119`；前端 `package.json:3,38,69,92`：2026.11-snapshot、fetch-event-source ^2.0.1、markdown-it ^14.1.1、vue-dompurify-html ^5.3.0 |
| 激活条件 | `pom.xml:35`、`yudao-server/pom.xml:104-109`：AI1 reactor module 和 server 依赖均注释；`yudao-server/src/main/resources/application.yaml:352-370`：通用 SSE 默认关闭、发送器 local。故以下实现存在不代表默认部署已经启用。 |
| 工作区 | 审查开始时后端已有未跟踪 `docs/source-audit/SOURCE-BASELINE-REPORT.md`，前端无文件修改；本专项只新增本文。远端、运行环境和实际数据库版本不在本次验证范围。 |

**核心结论：当前源码不是只有 SSE 工具类，也不是只有直接绑定 HTTP 请求的模型流。** 至少有三条不同的实现路径：

1. 通用 SSE：starter-websocket 下的独立 SSE 自动配置、SseEmitter 连接管理、用户路由、心跳、MQ 广播；已接入公告业务，同时提供演示页。重连不补发。
2. AI 会话：`AiSessionStreamRuntime` 自有 SseEmitter + Redis Streams（任务队列、结果流、消费组、执行锁）+ worker + 停止广播及回查。生成和连接解耦，存在真实的续传、部分结果回收和终态落库。**它不调用通用 `SseEmitterSessionManager` 或 `SseMessageSender`，也不受 `yudao.sse.enable` 开关控制。**
3. 创作：写作/思维导图采用 Reactor `Flux<CommonResult<...>>` 随请求返回；短剧另有进程内缓存流。不能将这些路径等同于 AI 会话的可恢复执行设施。

对于 StarCore：优先评估复用第二条链路，保留第一条作为业务通知通道，而不是再造模型流式客户端、SSE 协议、任务队列、结果流续传、连接池、工具分块显示。企业级 run/step 状态机、长期执行事件审计、权限约束与安全恢复是上层业务缺口；不能将现有 message status 和 Redis TTL 误作完整执行引擎。

## 2. 证据路径索引（后文缩写均可还原为实际路径）

以工作区为根，`S`、`A`、`I`、`W`、`ST`、`AT` 是目录前缀，不是虚构模块名。`文件:起-止` 对应上述 SHA 的工作树源码行号。

| 缩写 | 实际相对目录 |
|---|---|
| S | 后端 `yudao-framework/yudao-spring-boot-starter-websocket/src/main/java/cn/iocoder/yudao/framework/sse/` |
| A | 后端 `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/` |
| I | 后端 `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/` |
| ST | 后端 `yudao-framework/yudao-spring-boot-starter-websocket/src/test/java/cn/iocoder/yudao/framework/sse/` |
| AT | 后端 `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/` |
| W | 前端 `src/` |
| R | A 下 `service/session/runtime/AiSessionStreamRuntime.java` |
| M | A 下 `service/session/AiSessionMessageServiceImpl.java` |
| P | A 下 `service/session/runtime/AiSessionMessagePartBuffer.java` |
| C | A 下 `controller/admin/session/AiSessionMessageController.java` |
| V | W 下 `views/ai1/session/my/index.vue` |
| API | W 下 `api/ai1/session/message/index.ts` |

`WebProperties.java:24`（`yudao-framework/yudao-spring-boot-starter-web/src/main/java/cn/iocoder/yudao/framework/web/config/`）定义管理端 Controller 的 `/admin-api` 前缀。下文接口按实际映射组合此默认前缀；部署 base URL/context path 未验证。

## 3. 逐项能力矩阵

判定口径：**完整实现**＝给定窄能力具备实际静态调用链；**部分实现**＝已有实作但未覆盖任务书目标/企业生产要求；**未实现**＝在已审查主链及相关代码范围内未找到对应业务实作（不是断言第三方依赖无此功能）；**未验证**＝依赖实际环境、性能、供应商或未取得的证据。每行单一状态，不等同测试 PASS。事件采用语义对应：事件名称不一致时标为部分实现。

### 3.1 SSE 基础设施（任务书 6.1）

| ID | 实现状态 | 审查项、证据及边界 | 复用判断 |
|---|---|---|---|
| SSE-01 | 完整实现 | 模块位置：S `config/YudaoSseAutoConfiguration.java:37-58`；starter `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports:2` 注册。 | 直接复用 |
| SSE-02 | 完整实现 | SseEmitter：S `core/controller/SseController.java:62-114`；AI C:51-65、R:451-473；另见创作 Flux（第 5 节）。 | 直接复用 |
| SSE-03 | 完整实现 | 统一通用推送：S `core/sender/SseMessageSender.java:58-114,132-193`；I `api/sse/SseSenderApiImpl.java:16-40`；公告调用见第 4 节。AI 另有结果流。 | 直接复用通用推送 |
| SSE-04 | 完整实现 | 创建：S `core/controller/SseController.java:62-114`；登录身份、校验 clientId、首帧 connected、注册。 | 直接复用 |
| SSE-05 | 完整实现 | 关闭：同 Controller:124-147；S `core/session/SseEmitterSessionManager.java:175-222` 主动关闭、异常、停机；客户端断开回调移除。 | 直接复用 |
| SSE-06 | 完整实现 | 用户连接关联：S `core/session/SseConnection.java:51-62,91-118` 和 `SseEmitterSessionManager.java:38-95,242-269` 本地双索引。 | 直接复用 |
| SSE-07 | 完整实现 | 心跳：S `core/scheduler/SseHeartbeatScheduler.java:53-70,88-125`，token 到期、僵尸清理、注释 ping。AI 为独立命名 ping。 | 直接复用 |
| SSE-08 | 完整实现 | 超时：S `config/SseProperties.java:52-80`、`core/session/SseConnection.java:127-149`；等待发送锁超时不等同 socket 写超时。 | 连接级复用；容量待测 |
| SSE-09 | 完整实现 | 异常：S `core/controller/SseController.java:79-102`、`core/sender/SseMessageSender.java:149-166`；异常或连续失败回收，单条可跳过。 | 直接复用清理机制 |
| SSE-10 | 部分实现 | 断线重连：S `core/codec/SseEventEncoder.java:60-69`；Controller:112-114 仅记录 Last-Event-ID；W `views/infra/sse/index.vue:367-399` 原生 EventSource 自动重连，不补发。 | 连接重连可复用，可靠事件另层 |
| SSE-11 | 部分实现 | 多设备：S `core/session/SseEmitterSessionManager.java:66-121` 同用户不同 clientId 多连接，重复 ID 仅本节点替换；前端 sessionStorage 见 W `views/infra/sse/index.vue:178-192`。集群一致替换、设备策略未见。 | 扩展 |
| SSE-12 | 完整实现 | Redis 广播：S `core/sender/redis/RedisSseMessageSender.java:23-26` → `RedisSseMessageConsumer.java:16-19`；Pub/Sub 不持久。 | 直接复用在线广播 |
| SSE-13 | 部分实现 | 多实例：S `config/YudaoSseAutoConfiguration.java:75-162` 支持 redis、rocketmq、rabbitmq、kafka；连接本地、跨节点 close 返回 false；默认 local；实际集群 NOT_TESTED。 | 扩展部署与容量治理 |

### 3.2 AI 流式生成（任务书 6.2）

| ID | 实现状态 | 审查项、证据及边界 | 复用判断 |
|---|---|---|---|
| SSE-14 | 完整实现 | 模型 Streaming API：R:927-936,980-1035，`ChatClient.create(chatModel).prompt(prompt).advisors(...).stream().chatResponse().toIterable()`。 | 直接复用 |
| SSE-15 | 完整实现 | Flux<String>：A `service/creation/drama/AiDramaScriptServiceImpl.java:605-639,1335-1343`；会话主链消费 ChatResponse 分块，不是对外 Flux<String>。 | 直接复用模型能力，不强制更换 HTTP 返回类型 |
| SSE-16 | 完整实现 | 文本/Token 片段：R:1005-1012,767-773 → P:155-181 → R:1249-1268,1334-1341。是文本 chunk 非逐 Token 编码保证；usage 单独。 | 直接复用 |
| SSE-17 | 完整实现 | 前端接收：API:88-146,183-223；V:757-811,844-933。POST、登录 header、JSON parse、事件分发。 | 直接复用 |
| SSE-18 | 完整实现 | Markdown：W `views/ai1/session/components/SessionMessageParts.vue:3-20` → `components/MarkdownView/index.vue:2,13-30,39-65`，语法高亮及净化。实际浏览器渲染 NOT_TESTED。 | 直接复用 |
| SSE-19 | 部分实现 | 打字机：V:868-879 响应式追加文本并滚动；Markdown 自动重算全文，没有独立字符节奏、渲染合并或平滑动画调度。 | 复用增量显示，按需求扩展 |
| SSE-20 | 完整实现 | 结束事件：R:845-855,1239-1242，先回填再 done(status)；V:906-917,812-839。 | 直接复用会话终态 |
| SSE-21 | 完整实现 | 模型异常：R:791-824,845-855,1014-1031；失败回填及 error/done，前端处理 V:919-951。传输异常与业务失败需细化（第 8 节）。 | 复用并加强契约 |
| SSE-22 | 完整实现 | 用户停止：C:67-73 → M:203-209 → R:496-533,613-623,1499-1532；V:968-1029 等待数据库确认。远端供应商真实停止效果 NOT_TESTED。 | 直接复用停止意图链路 |
| SSE-23 | 完整实现 | 浏览器断开：R:1279-1284,1384-1396，仅取消转发；V:955-966,1180-1186 AbortController。 | 直接复用 |
| SSE-24 | 完整实现 | 后端继续：M:90-102 先 submit 再 open；R:304-336,418-473,630-660 独立 worker，不绑定前端连接。 | 直接复用 |

### 3.3 AI 执行步骤与事件（任务书 6.3）

| ID | 实现状态 | 审查项、证据及边界 | 复用判断 |
|---|---|---|---|
| SSE-25 | 部分实现 | run_started：R:1294-1295 `stream` 只告知 messageId；R:786-790 首个持久 ping 表示 worker 开始，无 run_started/独立 run。 | 扩展真实 run 事件 |
| SSE-26 | 部分实现 | step_started：P:191-213 工具分块 `part` RUNNING；R:944-968 装配工具，非所有步骤（路由、检索、分析等）的通用状态。 | 扩展 step 模型 |
| SSE-27 | 部分实现 | step_completed：P:224-251 工具成功更新 part；非通用步骤结束。 | 扩展 |
| SSE-28 | 部分实现 | step_failed：P:245-251 工具失败 part，冻结时 UNKNOWN（303-313）；缺通用步骤失败、重试及归因。 | 扩展 |
| SSE-29 | 部分实现 | token：A `enums/session/AiSessionStreamEventEnum.java:19` 名为 delta，P:179-180 `{partId,partType,text}`；可表达文本增量，不等同 token id 或计数。 | 复用 delta 并映射协议 |
| SSE-30 | 部分实现 | citation：同枚举:21，`refs` 为完整去重集合；P:260-294；DB 存 chunkIds/网页。缺企业文档版本与权限快照。 | 扩展引用契约 |
| SSE-31 | 部分实现 | completed：`done` 表带 status 的终态，成功/失败/停止共用；R:1239-1242。没有单独 run 完成事件。 | 映射或扩展 |
| SSE-32 | 完整实现 | error：同枚举:25,36-38；R:1232-1234,1399-1407，V:919-924。已有命名事件，错误分层需完善。 | 复用 |
| SSE-33 | 部分实现 | heartbeat：AI `ping`（R:1318-1332），通用为注释 ping（S `core/codec/SseEventEncoder.java:91-93`）；非名为 heartbeat 的业务事件。 | 复用传输心跳，不要求记入业务执行事件 |
| SSE-34 | 部分实现 | 任务 ID：R:428-441,1412-1418；助手消息 ID 同时为锁/结果流标识；sessionId 为会话，Redis task record 为队列条目；没有独立 runId/stepId 领域模型。 | 扩展 |
| SSE-35 | 完整实现 | 事件 ID：R:1335-1341,1384-1393 结果流 ID；通用 S `core/sender/SseMessageSender.java:106-114` UUID；临时 stream/ping/error 无结果条目 ID 是预期区别。 | 复用 Redis 游标 |
| SSE-36 | 部分实现 | 顺序：R:1307-1308,1334-1341 按条目顺序；V:854-855,868-895 游标、追加/替换；缺独立业务 sequence 与重复/缺口识别；通用 UUID/MQ 不保证业务全序。 | 扩展顺序/去重契约 |
| SSE-37 | 完整实现 | 断线恢复（TTL 内）：C:58-65、M:184-200、R:1279-1344、V:757-811；刷新 V:522-550,741-753 从头重放生成中消息。 | 复用有限窗口续传 |
| SSE-38 | 部分实现 | 事件重放：R:1249-1268,1307-1341,1429-1439；默认 TTL 3600 秒，缺长期事件日志、游标过期明确响应及审计级重放。 | 扩展长期事件存储 |

### 3.4 数据持久化（任务书 6.4）

| ID | 实现状态 | 审查项、证据及边界 | 复用判断 |
|---|---|---|---|
| SSE-39 | 完整实现 | 用户消息：M:155-181，事务写 user SUCCESS 及 assistant GENERATING 占位，含附件。 | 复用 Mapper/消息模型 |
| SSE-40 | 完整实现 | AI 消息：R:1211-1225 回填 parts、引用、模型、requestId、tokens、status；M:299-301 `updateById`。 | 复用 |
| SSE-41 | 部分实现 | 执行状态：A `enums/session/AiSessionMessageStatusEnum.java:19-22` 四种消息状态，R:800-824；无独立排队、运行步骤、取消中、任务 attempt。 | 扩展 run 状态机 |
| SSE-42 | 部分实现 | 步骤保存：A `dal/dataobject/session/AiSessionMessageDO.java:119-193` 工具 part 包含状态和开始/结束时间，非步骤独立表和生命周期。 | 扩展/自研业务步骤 |
| SSE-43 | 部分实现 | 引用保存：同 DO:78-88；M:243-270 历史按当前 chunkId 重新组装（缺失跳过），不是原回答不可变引用快照。 | 扩展企业级引用溯源 |
| SSE-44 | 部分实现 | 生成检查点：R:767-773,895-901,1249-1268 事件增量可还原；数据库只在收尾更新，未见模型/工具可恢复执行快照。 | 复用事件检查点，自研业务恢复语义 |
| SSE-45 | 部分实现 | 失败恢复：R:630-683,695-754,830-879 接管后收尾保留部分、不再次执行模型/工具；恢复是终态修复而非续跑。 | 扩展恢复策略，不重复执行副作用 |
| SSE-46 | 完整实现 | 部分回答：R:800-855,895-901,1211-1225；P:303-313,373-397；用户停止、模型失败、接管均保留已知内容。Redis 丢失等极端条件不保证。 | 复用 |

### 3.5 补充生产就绪度（不与任务书 46 个语义项混淆）

| ID | 实现状态 | 审查项、证据及边界 | 复用判断 |
|---|---|---|---|
| SSE-47 | 未实现 | 独立企业 run/step 统一业务编排与持久事件表：在 A 的 `controller/service/session`、`dal/dataobject/session`、全 AI 模块及 SQL 的 run/step/event 相关检索中，主链只有消息、工具 part、Redis result；未找到相应通用 run/step 领域实现。不否定其他模块工作流能力。 | 自研业务层 |
| SSE-48 | 未验证 | 真实供应商流式协议兼容、实际模型停止与费用停止、浏览器/代理端到端、节点故障及吞吐：本轮无构建/运行。 | 验证后确定生产复用 |
| SSE-49 | 部分实现 | 数据库部署：AI 测试 SQL 有 DDL；主仓各数据库 `sql/` 初始化脚本未找到 AI1 会话消息表生产建表语句（第 6 节）。 | 补齐部署证据与迁移决策 |
| SSE-50 | 部分实现 | 代理与后端响应头：通用框架有 `SseResponseHeaderSupport`，AI 未调用；compose nginx 有 `/admin-api` buffering off，但裸 `/infra/sse` 未见代理 location。 | 配置扩展与运行验证 |

## 4. 通用 SSE 完整调用链（与 AI 会话严格区别）

### 4.1 容器、入口与真实业务

- `yudao-framework/yudao-spring-boot-starter-websocket/pom.xml:32-75` 引入 security、Spring Boot WebSocket、mq、tenant 等。自动配置 `S/config/YudaoSseAutoConfiguration.java:37-58` 仅在 `yudao.sse.enable=true` 开启；按 sender-type 创建实例（62-162）。
- `GET /infra/sse/connect?clientId=...` → `S/core/controller/SseController.java#connect:62-115`：`SecurityFrameworkUtils.getLoginUser()`，校验用户类型和 ID、clientId 格式，创建 emitter、注册回调、发 connected、注册连接，返回 SSE 响应头。
- `POST /infra/sse/close`（connectionId 参数）→ 同 Controller `close:124-147`：校验连接归属（tenantId/userType/userId），关闭自身连接。本节点不存在返回 false；前端仍需 close 本地连接。
- `GET /admin-api/infra/sse/get-config` → `I/controller/admin/sse/SseController.java:59-71` 查看开关/路径/心跳/重连；`POST /admin-api/infra/sse/send-demo`（body text/toUserId，`infra:sse:send`）→ 同 Controller:73-85 → `S/core/sender/SseMessageSender.java#send`；W `api/infra/sse/index.ts:16-32` 与 `views/infra/sse/index.vue:367-442` 真实对接。
- 非演示实际业务：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notice/NoticeController.java:99-116` 公告 push，根据 transport 选择 SSE 或 WebSocket → `I/api/sse/SseSenderApiImpl.java:20-40` → `SseMessageSender`。W `views/infra/sse/index.vue:346-352` 处理 `notice-push`。这是在线通知，而非 AI token 通道。

### 4.2 生命周期与报文

`SseEmitterSessionManager.register`（S `core/session/SseEmitterSessionManager.java:66-121`）在索引锁内更新连接与用户集合，锁外关闭替换者；关闭/异常/停机（129-222）幂等移除。`SseConnection`（S `core/session/SseConnection.java:91-118,127-186`）持有独立发送锁、关闭标志、失败计数。默认参数与配置一致：心跳 25s、连接 30min、retry 5s、等待发送锁 3s、连续失败阈值 3（S `config/SseProperties.java:47-80`）。独立单线程 `SseHeartbeatScheduler`（53-70,88-125）扫描，检查记录的 token 过期时间，连续超过三个周期未成功发送则回收；不证明即时权限撤销。

S `core/codec/SseEventEncoder.java:37-114` 实现业务 `event=messageType`、UUID `id`、data JSON `{type,content,eventId,timestamp}`；`content` 为字符串 JSON 时前端二次解析。`connected` 有 connectionId、heartbeatInterval、retryInterval、serverTime、SSE retry；`close` 包含 reason/reconnect/message；心跳 `: ping` 不触发普通消息回调。`S/core/codec/SseResponseHeaderSupport.java:22-45` 设置 UTF-8、no-cache/no-transform、X-Accel-Buffering、HTTP/1.x keep-alive。`Last-Event-ID` 仅记录，**不是补发游标**。

### 4.3 Redis / 集群路由

`SseMessageSender.send`（106-114）生成 UUID、捕获 tenant context、发布；local `S/core/sender/local/LocalSseMessageSender.java#doPublish` 直接 deliver；Redis → `S/core/sender/redis/RedisSseMessageSender.java:23-26` → `yudao-framework/yudao-spring-boot-starter-mq/src/main/java/cn/iocoder/yudao/framework/mq/redis/core/RedisMQTemplate.java:42` (`convertAndSend`) → `.../config/YudaoRedisMQConsumerAutoConfiguration.java:57` 订阅 ChannelTopic → RedisSseMessageConsumer:16-19 → deliver（132-166）→ 本节点连接。RocketMQ、Kafka、RabbitMQ 均有独立 sender/consumer 实作和条件 Bean（S/config/YudaoSseAutoConfiguration.java:93-162），不是只列配置。连接索引仍是本地内存，Redis Pub/Sub 不设业务顺序、离线保存或 replay；跨节点的关闭与重复 clientId 需额外治理。业务消息必须有明确租户和接收范围，不能把系统级通知语义直接用于企业 AI 内容；访问校验、会话权限和持续授权仍由业务层承担。

## 5. AI 会话完整流式调用链与其他流式入口

### 5.1 对话 API 与接口契约

| HTTP 路径（默认前缀） | 请求/返回 | 源码与调用 |
|---|---|---|
| POST `/admin-api/ai1/session/message/send-stream` | JSON `sessionId`、`content`（非空，≤20000 字符）、可选 `webSearch`、`attachmentUrls`（≤10）、`reasoningLevel`；SseEmitter | C:51-56 → M:73-109；A `controller/admin/session/vo/message/AiSessionMessageSendReqVO.java:15-32` |
| POST `/admin-api/ai1/session/message/resume-stream` | 参数 messageId、可选 lastEventId；SseEmitter，不重新生成 | C:58-65 → M:184-200 → R:451-473 |
| POST `/admin-api/ai1/session/message/stop-my` | sessionId；CommonResult<Boolean>，表示停止请求处理，不是最终生成状态 | C:67-73 → M:204-208 → R:496-533 |
| GET `/admin-api/ai1/session/message/my-list` | sessionId；CommonResult<List<AiSessionMessageRespVO>> | C:42-49 → sessionService.validateSessionMy → M:243-270；消息字段见 A `controller/admin/session/vo/message/AiSessionMessageRespVO.java:17-60` |
| GET `/admin-api/ai1/session/message/page`、`/list` | 管理端消息分页/列表；权限 `ai1:session:query-message`、访问日志注解 | C:77-95 → M:219-231,243-270 → A `dal/mysql/session/AiSessionMessageMapper.java:23-33` |

我的入口取登录用户 ID，所有者由 `A/service/session/AiSessionServiceImpl.java#validateSessionMy:106-112` 校验，发送额外校验 Agent 可用性（M:75-85），resume 校验助手角色和会话归属（M:186-194）。`AiSessionMessageDO extends TenantBaseDO`（A `dal/dataobject/session/AiSessionMessageDO.java:31-39`）；`YudaoTenantAutoConfiguration.java:75-77,116-121`（`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/config/`）提供 SQL 租户拦截器与过滤器。worker 捕获并恢复租户（R:421-426,709-710）。这些是静态授权入口证据，不是企业级 ACL 或实际隔离验收。管理端列表属于权限管理用途，不能作为普通用户重连 API。

### 5.2 发送 → 排队 → 生成 → 事件 → 终态

```text
V / SessionMessageApi.sendSessionMessageStream
  → C.sendSessionMessageStream
  → M.sendSessionMessageStream
      → validateSessionMy / validateAgentUsable
      → createRoundMessages（代理事务，更新会话行，复核生成中）
      → ai1_session_message：user SUCCESS + assistant GENERATING
      → R.submit：任务 Redis Stream（messageId、sessionId、agentId、tenantId、输入）
      → R.open：SseEmitter + 有界转发线程池

R.consumeLoop → handleTask（执行锁、TenantUtils.execute）→ executeTask
  → generate：重新校验 Agent、选择会话/Agent 模型
  → modelService.getChatModel → Spring AI ChatClient.stream().chatResponse().toIterable()
  → P.appendDelta / startTool / finishTool / addChunks / addWebPages
  → R.appendResult：每个结果事件 XADD
  → saveAssistantMessage → error（可选）/ done → XACK

R.streamResult：XREAD > lastEventId → SseEmitter.send（event, data, id）
  → fetchEventSource → V.createStreamHandlers
  → SessionMessageList / SessionMessageParts / MarkdownView / SessionMessageSources
  → reconcileMessage（GET my-list 确认持久状态）
```

具体依据：M:73-109,155-181；R:304-336,418-473,630-660,695-825,924-1035,1211-1269,1279-1397。`A/service/model/AiModelServiceImpl.java#getChatModel:391-401` 为模型工厂入口；R:933-936 选会话模型优先。R:944-968 将 `AiToolContext` 与 `AiToolProvider`、`AiToolCallbackRecorder` 接入 `P`；工具 part 不是独立步骤表。R:994-1031 通过 AiRequestLogAdvisor 采集原生模型调用用量，生成 requestId，异步记录业务、Agent、会话、模型维度日志；不能推断供应商级精确计费已经验收。

### 5.3 AI 事件协议（源码实际名称，不是拟定产品协议）

A `enums/session/AiSessionStreamEventEnum.java:18-38` 与 W `views/ai1/utils/constants.ts:929` 对齐；R:1294-1295,1335-1341,1384-1407，P:179-180,212,251,449-459 为编码来源。

| event | data（JSON 文本） | id / 前端处理 | 与产品语义关系 |
|---|---|---|---|
| stream | 字符串形式助手 messageId | 连接首帧，无结果条目 ID；V:859-866 更新 ID | 订阅建立，不等于 run_started |
| delta | `{partId,partType,text}` | Redis 条目 ID；V:868-879 按 partId 追加 | token/正文或 reasoning 增量 |
| part | 完整 Part，含 toolCall 状态及时间 | Redis 条目 ID；V:883-895 按 id 替换/新增 | 部分工具步骤 started/completed/failed |
| refs | `{chunks,webSearchPages}` | Redis 条目 ID；V:898-901 整体替换 | citation 集合快照 |
| usage | `{modelId,model,inputTokens,outputTokens,totalTokens}` | Redis 条目 ID；V:903-905 | 模型/用量元数据 |
| ping | JSON 空字符串 | worker 开始标记有条目 ID；转发空闲心跳无 ID | heartbeat（传输活性） |
| done | `{status}` | Redis 条目 ID；V:906-917 标记终态 | completed 或 stopped/failed |
| error | JSON 字符串错误提示 | 生成错误持久条目有 ID；请求/转发错误可能无 ID；V:919-924 | error；仍需区分生成失败/连接失败 |

失败路径 `finishMessage` 先 error 后 done，但 `isTerminal` 对两者均 true，故正常 SSE 转发遇到 error 即结束，通常不会再收到其后的 done；数据库已先回填，页面回读确认。不要承诺每一条连接都同时收到 error 和 done。错误契约应区分无业务失败的连接断开、取消、不可恢复失败、工具单步失败。SSE 是单向，下行状态与 HTTP 上行停止应分离。

### 5.4 Redis 任务与结果流，取消，断线恢复

A `dal/redis/RedisKeyConstants.java:18-53` 及 R:1412-1426。以下均为现有业务 key 结构（无真实连接凭据）。

| Redis 结构 | 职责及生命周期 |
|---|---|
| `ai1:session:tasks` | RStream 任务队列；消费组 `ai1-session-workers`；XADD 近似限制 5000，readGroup 每次 1，XACK 收尾成功后（R:135,386-394,418-441,630-645,904-906） |
| `ai1:session:task-lock:%d` | 按 messageId Redisson 锁、看门狗续期；执行前及结果写入前检查执行权（R:695-723,767-773,845-855,886-890） |
| `ai1:session:result:%d` | 按 messageId 存 type/data 字段的 RStream；按条目 ID 读取和重放，生成中按半 TTL 节流续期，终态重置 TTL（R:1249-1269,1307-1341） |
| `ai1:session:stop:%d` | 停止意图 RBucket，TTL 同结果流；worker 启动前及运行中检查（R:496-507,613-623,781-785） |
| `ai1:session:stop` | RTopic，广播停止；订阅丢失通过每 1s 检查意图兜底（R:318-324,613-623）。 |

`A/framework/ai/config/YudaoAiProperties.java:28,234-297` 的默认配置前缀 `yudao.ai1.session`：`stream.timeout-ms=180000`、`stream.ttl-seconds=3600`、`worker.count=4`、`sse.max-connections=64`。实际连接 3min、每个 XREAD 最多阻塞 5s/读 50 条、连续读取失败 3 次退出；转发池 `SynchronousQueue` 无排队，忙时拒绝（R:132-176,304-313,451-473,1279-1344）。worker 与转发线程池独立；任何共享数据库/Redis 的节点可在授权后读取同一结果流。这里的 3min 真实约束 SSE deadline、认领阈值等，并非已证明独立于连接的模型硬超时。

停止：V:968-1029 在收到真实助手 ID 后发 stop-my，继续接收，超时回读终态；R:496-533 写停止意图、跨节点通知并尝试收尾无人执行的队列任务，R:1499-1532 中断本节点 worker 并冻结上下文；P:303-313 未完成工具标记 UNKNOWN；R:800-824 人工停止为 STOPPED，节点中断为 FAILED。停止不是撤销已经执行的外部工具副作用。多实例是否及时停止实际供应商流，需真实模型/工具验证。

重连：V:757-811 遇非终态 EOF/异常而已知 messageId，最多自动 resume 3 次，等待 500/1000/1500ms；不重发原 POST。V:741-753 刷新时清空增量状态从头重放；V:522-550 根据 DB GENERATING 恢复。API:102-146 设置 `openWhenHidden:true`，V:928-930 抛出错误禁止库自身自动重试。V:955-966,1180-1186 使用流序号及 abort 防止切换/卸载旧流更新当前界面。DB 已终态时 `reconcileMessage`（V:936-951）替换本地快照；仍生成时保留已接收内容。网络断开不会取消 worker（R:1280-1284,1384-1396）。

异常接管：R:630-683 每 60s 尝试认领 pending 且 idle 超时（默认 timeout+60s）；有活跃锁不执行。R:729-754 已终态补齐 result 后 ACK；被认领或已有结果的新任务一律 `interruptTask`，重建部分内容标失败而非重新调用模型。R:845-901 DB 回填、补齐缺失 error/done、从结果流重建。R:545-584 孤儿消息超时收尾；调用者 `A/service/memory/AiAgentMemoryServiceImpl.java:289` 是记忆归档路径，不能把它当全局独立孤儿扫描器。R:1322-1376 另在连接临近超时时检查结果流丢失。没有通用业务任务断点续跑、重试策略、步骤级持久 checkpoint。

### 5.5 其余真实 AI 流式链路对照

| 路径与类型 | 后端链 / 前端 | 语义与复用边界 |
|---|---|---|
| `POST /admin-api/ai1/write/generate-stream` | A `controller/admin/creation/write/AiWriteController.java:33-35` → `service/creation/write/AiWriteServiceImpl.java:68-124,213`；W `api/ai1/creation/write/index.ts:90-93` → `views/ai1/creation/write/my/index.vue:37-52` | Flux<CommonResult<AiWriteGenerateRespVO>>，模型 `Flux<ChatResponse>` map 文本，成功收尾保存，错误与取消记录日志；取消时传 null 内容，非会话 Redis 续传；不作为通用执行引擎。 |
| `POST /admin-api/ai1/mind-map/generate-stream` | A `controller/admin/creation/mindmap/AiMindMapController.java:33-35` → `service/creation/mindmap/AiMindMapServiceImpl.java:83-139,187`；W `api/ai1/creation/mindmap/index.ts:36-50`、`views/ai1/creation/mindmap/my/index.vue:60,111-113` | Flux<CommonResult<AiMindMapGenerateRespVO>>，流式分块、完成存储，错误/取消回调；无 Redis 结果流。 |
| `/ai1/drama/script/stream`、`/create-stream`（POST）、`/stream-resume`（GET，均 admin-api） | A `controller/admin/creation/drama/AiDramaScriptController.java:113-129` → `service/creation/drama/AiDramaScriptServiceImpl.java:605-694,1335-1343`；W `api/ai1/creation/drama/script/index.ts:136-149`、`views/ai1/creation/drama/project/form/useScriptCreate.ts:134-148` | chatModel.stream 返回 Flux<String>，map CommonResult；`.cache()`、后台 `.subscribe()`、本地 chatTasks，进行中同节点重放（644-653），完成移除任务；不提供跨节点/进程重启/游标恢复保证。已确认创建流的前端接入；对每个短剧 chat/resume 消费入口未作端到端验证。 |

AI module POM:241-246 明确项目为 SpringMVC、MCP server 使用 webmvc；Reactor Flux 返回值与 Spring AI 反应式客户端不代表整个后端改用 WebFlux，也不应仅为 SSE 引入另一套运行容器。MCP 配置的 `/sse`（server application.yaml:191-205）是不同协议通道，不计入企业 AI 会话推送。

## 6. 存储审查：消息、过程、引用、日志

| 存储 | DO/Mapper/Service 证据 | 已实现和限制 |
|---|---|---|
| `ai1_session` | A `dal/dataobject/session/AiSessionDO.java`、`dal/mysql/session/AiSessionMapper.java`、`service/session/AiSessionServiceImpl.java:53-112,157` | Agent/user/model 及会话标题；生成串行基础关联；非独立执行单元。 |
| `ai1_session_message` | A `dal/dataobject/session/AiSessionMessageDO.java:31-117,126-193`、`dal/mysql/session/AiSessionMessageMapper.java:23-49,88-97`、M:155-181,243-270,299-307；R:1211-1225 | 主键 id、sessionId、role、status、parts（JSON）、attachmentUrls、chunkIds、webSearchPages、modelId/model、requestId、tokens、tenant/audit/deleted。user 一开始保存；assistant 占位、结束/停止/异常部分回填；工具步骤使用 JSON part。 |
| `ai1_request_log` | R:994-1031；A `service/requestlog/advisor/AiRequestLogAdvisor.java`、`service/requestlog/AiRequestLogService.java`；下述测试 DDL:86-114 | requestId、bizId(messageId)、agentId、sessionId、用户、模型、状态、耗时、token/响应元数据。模型请求日志不是可重演执行事件表；日志异步不代表与消息同一事务。 |
| Redis 结果流 | R:895-901,1249-1269 | 短期、逐条事件记录与恢复素材；受 TTL、Redis 配置/可用性影响；非长期审计依据。 |

SQL 实证：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:189-204` 定义 `ai1_session`，206-228 定义 `ai1_session_message`，86-114 定义 `ai1_request_log`；消息/会话测试 DDL 有主键、tenant_id、逻辑删除字段，未见这些段内独立步骤/事件表；不把测试 DDL 当生产初始化脚本。查询所有跟踪 `*.sql` 中 `ai1_session_message`/`ai1_request_log` 并复核 create table（不区分大小写、同时考虑 IF NOT EXISTS、引号），命中 AI1 测试 DDL/clean 及 `sql/mysql/ruoyi-vue-pro.sql:2662-2669,2703-2711,3220-3235` 的字典数据；生产 `sql/` 未找到对应建表语句，**实际生产 DDL 来源和现存 schema UNKNOWN**。主仓菜单/字典不构成业务表可用证明。后续须提供权威 schema/migration，核验索引、存储上限、FK/逻辑约束、事务及生产兼容。

引用：P:260-294、449-459 对 chunk ID 与网页 URL 去重并发送 refs；R:1213-1215 保存 chunkIds/webSearchPages。M:243-270 历史重新按当前 chunk/文档名/正文查询，不存在的 chunk 跳过，score 传 null；因此内容变化或删除会影响历史重建。RAGFlow 接入时应保留消息关联与前端引用组件，扩展可审计的来源标识、文档版本/范围、授权状态与必要快照，历史展示也须遵循产品权限策略。不复制原生知识向量存储。

## 7. 前端复用与运行状态语义

| 能力 | 实际文件/方法 | 判断 |
|---|---|---|
| 会话、历史、重开 | W `views/ai1/session/SessionList.vue`；V:375-423,522-559；API:155-157 | 历史加载与真实消息恢复有调用链；切会话主动关流不等于停止模型。 |
| 打字机/滚动 | V:868-895；W `views/ai1/session/SessionMessageList.vue:28-37`、`components/SessionMessageParts.vue:3-20`（相对 `views/ai1/session/`） | 逐 chunk 更新 reactive parts、滚动、Markdown 再渲染；独立打字节奏与大流量合并未实现。 |
| Markdown/代码/表格 | W `components/MarkdownView/index.vue:2,13-30,39-85` | markdown-it、highlight.js、复制、DOMPurify 指令，HTML 默认关闭；语法与表格的实际展示、复杂 Markdown 分块边界待浏览器验证。 |
| 思考/工具步骤 | W `views/ai1/session/components/SessionMessageParts.vue:6-15`、`SessionMessageTool.vue:36-57`、`SessionMessageReasoning.vue` | 工具输入/结果/错误/状态与思考呈现可复用；不等价于企业 run/step timeline。 |
| 引用 | W `views/ai1/session/SessionMessageList.vue:66-82,237-241`、`components/SessionMessageSources.vue:169-199`，V:898-901 | 来源侧栏；生成中存在展示限制；后续增加 RAGFlow 引用映射/权限。 |
| 停止与异常 | V:787-839,906-951,968-1041；W `views/ai1/session/SessionMessageList.vue:90-106` | 有失败/停止/连接中断区别，已发停止等待数据库；错误事件仍可能被误当作生成失败（第 8 节）。 |
| 管理端 | W `views/ai1/session/manager/index.vue`、`SessionDetail.vue`；API:160-165 → C:77-95 | 有会话及消息查看页面、对应管理 API；不是运行调度/恢复控制台。 |

## 8. 主要缺口与防御性生产改进建议（只读发现，未实施）

等级：P0 为产品正式上线前必须补齐的基础条件；P1 为企业级执行可靠性/隔离/运营门槛；P2 为体验/维护优化。风险为源码推断，未进行复现或运行验证。

| 编号/等级 | 发现及证据 | 建议/验证目标 |
|---|---|---|
| G01 / P0 | 当前 AI 模块默认未纳入构建/启动，通用 SSE 默认关闭；测试 DDL 与生产初始化未闭合（第 1、6 节）。 | 先明确基线版本、依赖启用及正式 schema，隔离环境验证编译、启动、路由和表结构；不在本轮修改。 |
| G02 / P1 | 通用 SSE 与 AI SSE 两套已有设施：前者仅在线通知，后者带 Redis Streams；`R:451-473,1279-1344` 不接通用连接管理。 | 保留各自语义，提炼共享响应头、认证和连接治理；不要把 token 流简单改成 Pub/Sub 在线广播。 |
| G03 / P1 | DB commit 与 XADD 非同一事务（M:90-102,138-145,155-181）；任务队列近似截断（R:441）；结果流迟到/过期后有孤儿收尾但局部依赖连接或记忆归档（R:545-584,1322-1376）。 | 建立持久提交意图、幂等发送与全局有界补偿；容量匹配，权威任务状态不依赖浏览器是否在线； 验证终态修复与正常排队不冲突。 |
| G04 / P1 | Redis 结果流仅 TTL，生成中仅 append 续期；长时间无模型增量时无额外结果流续期；旧游标无显式过期/缺口语义（R:1249-1268,1307-1341,1431-1439）；前端只跟踪最后 ID（V:854-855），未见业务 sequence 校验。 | 明确恢复窗口、TTL 保留及可消费快照；长任务活性与结果 retention 解耦，游标去重/缺口检测、过期返回权威状态，审计事件长期保存。 |
| G05 / P1 | DB 回填先于终态发送，有补齐路径（R:845-879）；M:299-307 普通回填 updateById、丢失补偿带状态条件；分布式锁检查不是业务版本/CAS 的替代。 | 统一状态迁移与执行所有权版本，幂等确认和写入，明确 DB/Redis 不一致时权威来源；验证失败终态与事件的最终一致性。 |
| G06 / P1 | 终止主要依靠中断 worker（R:1499-1532）；已执行的工具不能由中断撤销。接管标失败不重跑（R:745-753,830-833），没有可续跑的步骤状态。 | 复用停止意图和不重跑原则；为业务步骤规定可重试/不可重试、幂等和人工确认，区分取消请求、执行停止、外部副作用结果。需要验证模型取消与费用终止。 |
| G07 / P1 | 生成失败/流打开错误/传输错误共用 `error`（R:845-855,1399-1407）；服务端先 error 再 done，但转发遇 error 即停；V:919-951 回读失败时本地状态可能不确定；已知 ID 的普通断线才自动 resume。 | 类型化传输异常与业务终态，保证一次权威结束判定；任何非确定终态应回查消息或任务，不将 EOF 当完成。首帧未到时应可通过幂等请求关联原任务。 |
| G08 / P1 | 长连接身份：通用心跳只检查登录时 expiry（S `core/scheduler/SseHeartbeatScheduler.java:108-125`），AI 转发 `R:1279-1344` 没有持续授权检查源码；通用 demo 原生 EventSource 使用 URL token（W `views/infra/sse/index.vue:189-192`）。 | 企业私有流采用短期访问凭据与 header 鉴权，日志脱敏，授权撤销/企业切换后及时停止旧上下文的订阅、输出与工具。复用用户/租户基础校验但不能替代知识 ACL。 |
| G09 / P1 | 通用心跳为单线程串行扫描、发送逐连接；等待锁超时并不限制实际网络 IO（S `core/session/SseConnection.java:127-149`、`core/scheduler/SseHeartbeatScheduler.java:88-125`）；AI 固定 worker/转发有界线程池但结果流每个增量写入，R:895-901 一次读取全部结果。 | 分级限流、慢客户端治理、每用户/租户配额、结果尺寸和内存边界、连接/队列/ACK/续传/模型耗时指标；依据负载测试决定参数，不把线程池有界视作整体有界。 |
| G10 / P1 | `script/docker-compose/nginx/default.conf:30-62` 管理 API proxy_buffering off、proxy_read_timeout 300s，裸路径仅 /infra/ws 显式代理；通用 SSE response header helper 未用于 AI 会话 open。 | 补齐统一实际代理路由、禁缓冲/压缩、连接/空闲超时匹配、HTTP/1.1 与 HTTP/2 验证；真实网关的行为 NOT_VERIFIED。 |
| G11 / P1 | P:260-294 与 M:243-270 支持引用去重和历史重新组装，缺稳定文档版本及跨企业授权随时间变化的记录。 | 设计企业引用溯源与授权撤销策略，RAGFlow 数据源映射纳入执行快照；不改原 SQL 或立即冻结表。 |
| G12 / P2 | V:868-895 每增量更新，MarkdownView:60-65 计算整段；V:522-550 对会话与页激活校验，流回调具有 seq，列表请求未见相同单调代际标识。 | 复用流 seq 防串台，补齐历史读取代际与会话/企业归属，按性能需求合并 UI 渲染；验证切换、刷新、后台恢复与长 Markdown。 |

## 9. 测试源码与本轮验证边界

下列为真实存在的测试及方法范围，**仅确认存在和意图，不代表执行通过**。无真实 Redis、数据库、模型调用、浏览器或集群测试结果。

| 文件（前缀见第 2 节） | 已有场景源码 | 本轮 |
|---|---|---|
| ST `core/controller/SseControllerTest.java:48-152` | connect、未登录、clientId、shutdown、close/归属、日志脱敏 | NOT_TESTED |
| ST `core/session/SseEmitterSessionManagerTest.java:41-265` | 查询、幂等移除、替换、并发、关闭发送竞争、停机 | NOT_TESTED |
| ST `core/codec/SseEventEncoderTest.java:20-99` | 编码、换行、连接/关闭/心跳 | 汇总实测 2 个正常编码/心跳方法 PASS，其余未测 |
| ST `core/scheduler/SseHeartbeatSchedulerTest.java:32-107` | 发送成功/失败、token 过期、僵尸回收、stop | NOT_TESTED |
| ST `core/sender/SseMessageSenderTest.java:37-170`、`MQSseMessageSenderTest.java:61-150` | 租户路由、连接、并发发送/等待锁、四类 MQ sender/consumer | NOT_TESTED |
| `yudao-module-infra/src/test/java/cn/iocoder/yudao/module/infra/controller/admin/sse/SseControllerTest.java:38-105` | 配置开关、演示单发/群发 | NOT_TESTED |
| AT `service/session/AiSessionMessageServiceImplTest.java:86-489` | BaseDbUnitTest：发送、事务并发、投递失败补偿、open 失败不取消、resume/所有权、stop、历史 | NOT_TESTED |
| AT `service/session/runtime/AiSessionMessagePartBufferTest.java:31-123` | delta 合并/拆分、工具冻结、引用去重、重放 | 汇总实测 4 个用例 PASS（内存） |
| AT `service/session/runtime/AiSessionStreamRuntimeTest.java:150-878` | Mockito：断开、lastEventId、丢失、租户、模型、锁、ACK 失败、接管、取消、孤儿收尾 | NOT_TESTED |
| AT `service/session/runtime/AiSessionTaskRecoveryIntegrationTest.java:70-77,110-172,174-311,335-349` | 两个实际 RedissonClient + mock 模型/DB service；跨节点取消、接管/部分内容、停止意图兜底、消费组恢复；`@EnabledIfSystemProperty` 默认禁用；需独立 Redis | NOT_TESTED |
| AT `service/session/AiSessionServiceImplTest.java`、`tool/AiToolCallbackRecorderTest.java`、`service/requestlog/advisor/AiRequestLogAdvisorTest.java` | 相关测试文件存在，未逐用例执行 | NOT_TESTED |
| 前端 | 已在跟踪文件中搜索 `test/spec` 文件名及 AI1/SSE/Markdown/session 相关路径，未找到对应自动化测试文件；不代表全仓无测试 | UNKNOWN / NOT_TESTED |

后续独立验证门槛：① 精确基线构建和实际 schema；② 单连接/多连接/代理头/流式渲染/过期和刷新恢复；③ 模型正常、慢响应、失败、用户停止、页面关闭；④ 多实例队列/结果流/故障恢复与断线重放一致性；⑤ 业务权限撤销、日志脱敏、长期引用授权；⑥ 负载下容量/时延/Redis 保留/异步日志。不在本轮运行测试或编写攻击性验证。全程不使用外部模型 API Key、不打印凭据。

## 10. 四类复用清单与建议边界

| 分类 | 能力 | 源码落点/理由 |
|---|---|---|
| DIRECT_REUSE | 通用连接/心跳/编码/关闭/本地与 MQ Sender | S `config`、`core/controller`、`core/session`、`core/scheduler`、`core/codec`、`core/sender`；在线通知可用的完整静态链 |
| DIRECT_REUSE | Spring AI Streaming、工具分块、消息/用量、基础历史 | R:924-1035,1211-1225，P:155-313，M:155-181,243-270；保留 ChatClient/ChatModel 集成 |
| DIRECT_REUSE | 会话任务队列/结果流/有限续传/停止意图/失败收尾 | R:304-336,418-533,630-906,1249-1439；不是完整业务编排，但不要重做传输原语 |
| DIRECT_REUSE | 前端 SSE 接收、分块更新、Markdown、引用和工具卡片 | API:88-146，V:757-951，W `components/MarkdownView/index.vue`、`views/ai1/session/components/*` |
| EXTEND | 模块启用、schema、跨节点部署和代理头、配额、异步任务观测 | 第 1/4/5/6/8 节；先验证后准入 |
| EXTEND | 会话流协议 → 企业 run 事件映射；业务错误区分、幂等、去重、重播游标、长期保存和快照同步 | R:845-879,1249-1439、V:844-951，G03-G07；统一契约并保持旧消息兼容 |
| EXTEND | 企业身份与 ACL、授权撤销、RAGFlow 来源/version 映射、历史引用审计、停止结果 | M:73-85,184-209,243-270，R:927-968，G08/G11；需要其他专项共同决策 |
| EXTEND | UI 执行状态/步骤展示、chunk 批量渲染、游标与历史代际 | V:522-550,757-1041、SessionMessageParts/MarkdownView，G12 |
| SELF_DEVELOP | 独立企业 AI run/step 领域模型、通用编排状态机、执行步骤审计 | 现有会话 messageId + tool part 只能表达一轮消息及工具过程；统一多知识路由/业务执行阶段需要上层状态机 |
| SELF_DEVELOP | 长期业务执行事件记录、业务检查点/恢复决策、工具副作用幂等/人工审批、企业引用可信溯源 | Redis TTL 重放不等于审计级事件日志；复用现有 Redis stream、DB 基础设施、工具记录，不另造传输层。具体 DDL/API 留待产品审核 |
| DO_NOT_DUPLICATE | 不重复开发第二套用户认证、租户上下文、SSE 连接管理/心跳/MQ、Redis 基础封装、ChatModel 客户端、会话消息、流解析/Markdown | 第 4-7 节已有实作；可以抽取共享策略/扩展，不另起重复堆栈 |
| DO_NOT_DUPLICATE | 不再独立开发一套仅为模型对话服务的 XADD/XREAD、消息级 Redis 续传、取消广播及基础 worker | R 已覆盖此窄能力，企业 run/step 只补业务语义、长期持久性与一致性保证 |

**候选架构（非冻结）：** 现有 AI1 会话 worker/结果流 → 适配业务 run/step 编排和长期事件层 → 复用已存在的 SSE 下行、前端事件接收/分块渲染；通用 SSE 继续处理非高频业务通知。RAGFlow 和 ERP Adapter 等在企业业务执行层接入，不为 SSE 单独更换模型 SDK 或另建第二套消息中台。需产品确认 run 与 message 是否一对一、独立任务是否脱离会话、历史可见策略、允许自动重试的副作用边界、事件保留期/重放 SLA，以及最终基线。此处无新表、无正式 API/协议冻结。

## 11. 审查覆盖与交付

任务书 6.1–6.4 共 46 个语义检查项，对应 SSE-01–46；额外 4 个生产就绪项 SSE-47–50。按矩阵逐行统计：

| 范围 | 总数 | 完整实现 | 部分实现 | 未实现 | 未验证 |
|---|---:|---:|---:|---:|---:|
| 6.1–6.4 需求项 | 46 | 26 | 20 | 0 | 0 |
| 生产就绪补充项 | 4 | 0 | 2 | 1 | 1 |
| 全部 | 50 | 26 | 22 | 1 | 1 |

四类复用清单分别为 DIRECT_REUSE 4 组、EXTEND 4 组、SELF_DEVELOP 2 组、DO_NOT_DUPLICATE 2 组，按第 10 节能力组计数，与逐项矩阵不是同一统计口径。全部运行结果 NOT_TESTED；静态语义项的完整实现不代表生产就绪。

静态审查交付在 `docs/source-audit/SSE-STREAMING-AUDIT.md`，不修改其他审查文档。并行专项在后端工作区新增了其他未跟踪审查文件，不属于本专项写入；收尾时两仓 HEAD 均未变化，未发现跟踪文件差异。完成后等待产品所有者审核，不进入业务开发；本专项不单独 commit/push，由 T00 总报告统一处理。
