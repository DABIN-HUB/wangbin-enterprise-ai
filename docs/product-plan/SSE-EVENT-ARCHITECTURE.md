# SSE-EVENT-ARCHITECTURE — 企业 AI 执行事件与实时展示架构

- 产品：StarCore Enterprise AI / 星核企业 AI 知识平台；阶段：T01 架构审核稿。
- 主责需求：`EVT-001` 至 `EVT-005`、`FE-004`；关联 `RUN-001~008`、`FE-003/006`、`AI-011/012`、`SEC-001/006/007/010/011`、`RAG-013`、`ENT-007`、`TECH-003/004/008`。
- 权威需求：[PRODUCT-REQUIREMENTS.md](PRODUCT-REQUIREMENTS.md)，Run、Step、Attempt 与状态详见 [AI-RUN-STEP-DESIGN.md](AI-RUN-STEP-DESIGN.md)，路由与证据详见 [AI-AGENT-AND-ROUTING-DESIGN.md](AI-AGENT-AND-ROUTING-DESIGN.md)。ADR-004 要求复用 AI1 worker/Redis/SSE；ADR-001/002 的授权底线已确认。本文是 `PROPOSED` 业务事件与传输概念契约，不冻结正式 HTTP API、JSON Schema、物理表、Redis key 或实现，不宣称已运行。

## 1. 定位、消费者与职责

目标是使用户看到实际发生的运行、步骤、文本、业务证据及终态，并能够在获准情况下断线恢复，而不是显示一个由前端定时器或模型自述虚构的执行过程。SSE 是单向下行传输，提交任务、停止、确认/审批、恢复执行、权威查询分别是受权限控制的业务操作；网络状态不等于 Run/Step 状态。

| 消费者 | 所需事件/操作 | 内容与权限边界 |
|---|---|---|
| 员工对话/独立任务工作台 | 状态、真实步骤、部分/完整答案、引用、停止/澄清/恢复提示 | 当前企业有效成员、Run/会话范围与来源许可；看不到不授权资源详情 |
| AI 助手管理员、企业/部门管理员 | 合法范围内的执行查询、错误分类、恢复和治理 | 所属业务/资源动作 ACL；管理助手不自动有问答内容、工具结果读权 |
| 审批人 | 待审批步骤、必要的参数摘要/版本、审批结果 | 独立审批动作与准确对象授权；以权威审批为准，SSE 只提示等待或结果 |
| 知识管理员 | 合法文档索引任务、引用状态、业务有效性提示 | 不因管理文档而获得全部员工会话；知识状态由知识域权威查询 |
| 平台/集团运维、审计角色 | 技术负载、连接、积压、异常与经授权的耐久审计 | 技术指标默认脱敏，不自动读取集团/企业内容；审计许可与普通订阅分开 |

## 2. T00 真实源码、现有事件和复用决策

证据取自 [SSE-STREAMING-AUDIT.md](../source-audit/SSE-STREAMING-AUDIT.md)、[AI-AGENT-AUDIT.md](../source-audit/AI-AGENT-AUDIT.md)、[FRONTEND-REUSE-AUDIT.md](../source-audit/FRONTEND-REUSE-AUDIT.md)、[REUSE-CATALOG.md](../source-audit/REUSE-CATALOG.md)，对应 T00 源码快照。路径缩写：`A/` = `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/`；`R` = `A/service/session/runtime/AiSessionStreamRuntime.java`；`M` = `A/service/session/AiSessionMessageServiceImpl.java`；`P` = `A/service/session/runtime/AiSessionMessagePartBuffer.java`；`C` = `A/controller/admin/session/AiSessionMessageController.java`；`S/` = `yudao-framework/yudao-spring-boot-starter-websocket/src/main/java/cn/iocoder/yudao/framework/sse/`；`W/` = 前端仓 `wangbin-enterprise-ai-web/src/`；`V` = `W/views/ai1/session/my/index.vue`；`FAPI` = `W/api/ai1/session/message/index.ts`。

### 2.1 有不同职责的既有通道

| 通道 / 真实调用链 | 当前实现边界 | 目标采用方式 |
|---|---|---|
| 通用 SSE `S/config/YudaoSseAutoConfiguration.java:37-162`；`S/core/controller/SseController.java:62-147` → `S/core/session/SseEmitterSessionManager.java:66-121,175-222` → `S/core/sender/SseMessageSender.java:58-193`；`S/core/scheduler/SseHeartbeatScheduler.java:53-125` | 连接/心跳/关闭、用户/客户端路由、Redis/MQ 在线广播；默认 `yudao.sse.enable` 关闭，默认 local；Last-Event-ID 只记录不补发，连接索引在节点内（SSE-01~13） | A-10/D-05 继续作为普通公告、待办/状态变化通知候选；不承载高频 AI 内容或可靠 Run 回放，不将 Redis Pub/Sub 当耐久事件存储 |
| AI1 会话流 `C:51-73` → `M:73-109,184-209` → `R:418-533`（submit/open/cancel）→ `R:630-855,924-1035`（consumeLoop/handleTask/generate/finishMessage）→ `P:155-313` → `R:1211-1269,1279-1397`（saveAssistantMessage/appendResult/streamResult） | 实际独立于通用 SSE；Redis 任务消费组、worker、执行锁、结果流、有限续传与部分内容；按助手 messageId，连接断开后工作可继续。现有消息状态/ToolCall part 并非企业 Run/Step；结果 TTL 非耐久业务日志（SSE-14~47） | A-11/D-06/07：保留模型流/已有 worker/SseEmitter/Redis Stream/停止和续传原语，B-12/C-08/09 补业务状态、有序耐久事件、安全投影与可靠恢复，不再建设同类聊天室队列/传输服务 |
| 创作 Flux / 短剧流：`A/service/creation/write/AiWriteServiceImpl.java:68-124`，`A/service/creation/mindmap/AiMindMapServiceImpl.java:83-139`，`A/service/creation/drama/AiDramaScriptServiceImpl.java:605-694` | 随请求 Reactor Flux 或进程内缓存流，各自不具备上述 Redis 业务执行语义 | 保持原有窄语义，不混入 Run 可靠性承诺；不为 SSE 改整个 SpringMVC 后端为 WebFlux，也不将 MCP SSE 协议与 AI 会话事件混为一体（审计 §5.5） |

现实 AI1 路由前缀依据 T00 `WebProperties.java:24` 默认 `/admin-api`。已存在的 `POST /admin-api/ai1/session/message/send-stream`、`resume-stream`、`stop-my`、`GET .../my-list` 由 `C:42-73` 声明，`M` 完成发送、本人会话验证、续传（不是重生成）、请求停止、历史回读。重连已有模型任务生成与返回 SseEmitter 解耦（R:451-473,1279-1344）。这些是实际源码接口；本文不定义新正式接口路径，不把它们解释为已经支持 Run 全生命周期。

### 2.2 实际旧协议到概念域事件的映射

`A/enums/session/AiSessionStreamEventEnum.java:18-38`、`R:1232-1242,1294-1397`、`P:179-180,191-294`、`FAPI:88-146`、`V:844-951` 是旧协议及实际消费证据；下表右列为新语义的扩展/兼容建议，不能只重命名旧字段就宣称实现。

| 旧事件名/载荷及 ID（现状） | 现有实际含义 | 新业务语义与约束 |
|---|---|---|
| `stream`：助手 messageId 字符串，无 Redis 条目 ID | 建立订阅、回填真实助手消息 ID | 复用连接建立与身份关联；`stream_ready`（概念传输控制）可含获准 runId/messageId，不等于 `run_started` |
| 首个持久 `ping` | worker 开始标记，不含完整 Run/Step 业务信息 | `run_started` 只能由权威 RUNNING 迁移产生，不能仅靠 ping 推断 |
| `delta`：`{partId,partType,text}`，有 Redis 条目 ID | 文本/推理分块，按 partId append；不是逐 token 计数 | 映射允许显示的正文增量 `token`，携带 answerRevision/partId 和定位；原始内部推理/提示词等不转入企业公开事件 |
| `part`：完整 Part/ToolCall，含状态及开始/结束时间 | 工具展示卡按 ID 替换，可能成功/失败/冻结为 UNKNOWN | 沿 Recorder 接真实 Step/Attempt，产生 `step_started` / `step_completed` / `step_failed` / `step_state_changed`；不把任意 part（或一条工具回调）当所有业务步骤 |
| `refs`：`{chunks,webSearchPages}`，去重全集 | 整体替换引用；旧引用历史从当前 chunk 查回（M:243-270） | `citation` 为当前授权的引用快照，保留业务版本及业务数据来源时点；引用撤销不能被旧 chunk 内容替代 |
| `usage`：modelId/model 与 input/output/totalTokens | 模型用量投影 | 复用真实请求回执，新增 Run/Step/Attempt/请求关联及已知/估算/未知区分，不把文本 chunk 数作 Token |
| `done`：`{status}` | 助手消息终态，成功/失败/停止共用；DB 先回填 | `completed` 为独立 Run 的终态事实，含真实 Run 状态及投影同步关系，不把 message SUCCESS 等同整个分析成功 |
| `error`：字符串，生成错误有 ID，连接/转发错误可能无 ID | 旧协议混合业务失败和传输异常；旧 `isTerminal` 遇 error 即停，可能收不到之后 done | 扩展区分耐久业务 `error`（安全摘要、非终态判据）与无序列 `stream_error`；新协议在 `completed` 或传输关闭时结束对应流，权威查询兜底 |
| 空闲 `ping`（AI 命名事件）/通用 SSE `: ping` 注释 | 传输心跳，空闲 ping 无结果条目 ID | 复用 `heartbeat`/注释心跳语义，不消耗 Run 业务 seq，不制造步骤或费用，不代表任务仍成功运行 |

T00 SSE-35~38、G03~G09 的结论：现有 Redis 条目顺序与 TTL 有限续传，不保证业务全序、重复抑制、长期回放、首帧丢失身份恢复、持续 ACL 或外部动作一次执行。T00 中 `YudaoAiProperties.java:234-297` 为会话配置默认：stream timeout 180000ms、TTL 3600s、worker count 4、最大 SSE 连接 64；`R:1279-1344` 转发有界并阻塞读条目；现有参数是源码事实，不是建议的服务级别/上限或验证结果。通用 SSE `S/config/SseProperties.java:47-80` 默认心跳 25s、超时 30min、retry 5s；含 token 到期检查不等价即时业务撤权。后续沿用基础、验证参数和响应头，不假定两个通道共享连接管理。

## 3. 分层架构与事件流

```mermaid
flowchart LR
    U[企业工作台 / fetch-event-source] -->|合法任务提交、停止、确认、查询| B[AI1 业务入口与 Run/Step]
    B --> P[权威身份与当前 ACL]
    P --> B
    B -->|提交执行意图| D[(权威 Run/Step/Attempt、证据与事件)]
    D -->|经确认工作投递| W[现有 Redis worker/恢复基础]
    W --> A[现有 AI1 Model/Tools 与受控 Adapter]
    A --> W
    W -->|真实结果/状态/增量检查点| D
    D -->|耐久事件投影与补偿| R[(Redis 有限结果流)]
    R --> S[复用 AI1 SseEmitter 转发]
    D -->|合法快照、保留内事件回放| S
    P -->|持续订阅/内容授权| S
    S -->|有序业务事件与心跳| U
    B --> N[通用 SSE 通知候选]
    N -->|仅必要通知，不承载执行全文/可靠回放| U
```

- **权威域**：Run/Step 状态机、执行权与实际证据为业务权威；已提交业务事件与状态的变更记录按同一 Run 序列持久化。Message 管回答投影，配置由 AgentRelease/PromptVersion 权威，审批/实际外部业务回执由负责域权威；事件不另行生成业务成功状态。
- **执行域**：沿现有 AI1 `AiSessionStreamRuntime` / `AiSessionMessagePartBuffer`、模型工厂、动态 ToolProvider/Recorder 工作，新增 Run/Step 生命周期和实际事件适配。普通回复保留 messageId 的任务与传输兼容关系，独立任务（Q13 待定）在同一基础扩展实际工作身份映射。执行不依赖浏览器在线。
- **投影/转发域**：耐久业务事件在提交后由可靠投影写入既有结果 Stream 基础（允许重复通知、按 RunEvent/seq 去重），Redis 负责有限窗口热读及快速重连，权威存储提供合法查询与保留内补发、快照。SseEmitter 负责连接和帧，不拥有业务状态。不通过通用 Redis Pub/Sub 发送明细正文或替代耐久事件。
- **通知域**：通用 SSE 可提醒新的待办、任务状态变化或需要查看，不以其广播当审批授权/完成事实。通知即便丢失，也应能通过获准的权威待办和 Run 状态查询恢复，只包含必要且经许可的标识/提示。通用连接不混发未经授权的私有问答。
- **前端域**：Vue3 原会话客户端、消息组件、Markdown、工具卡片及引用栏复用；增加按 Run/Step/Attempt 的事件投影、状态与传输状态分离、缺口恢复和权限变更处理，不用模型增量或旧 part 推断全部步骤。

## 4. 概念事件模型、输入输出和顺序不变量

### 4.1 消息信封与身份

以下字段与示例是内部/展示契约建议，不是新增正式 API。期望订阅输入为可信认证上下文（由服务端取得）、目标 Run/关联消息身份、最近已完整应用的耐久事件游标（可选）、客户端协议能力；请求参数不继承旧订阅权限。输出为当前授权下可见快照/事件、独立传输控制、必要的恢复指示。

| 信息 | 语义 |
|---|---|
| runId | 独立业务身份，与实际企业/发起成员绑定；普通回复可关联 sessionId/assistantMessageId，独立任务可无消息（Q13） |
| eventId | 已提交 RunEvent 的全局唯一不透明标识，重投影/重连保持相同标识；新 SSE 帧的 `id` 使用这个标识，而不是暴露为 Redis 物理条目 ID |
| seq | 同 Run 内提交序，从首个业务事件开始单调递增，无保留内提交缺口；不是 step 计划序、模型 token 序或时间戳。标识及序列建议在跨 JS 边界按无损字符串表达，逻辑按整数比较 |
| eventType / schemaVersion | 事件类型及契约版本用于兼容和校验；新增未知业务类型不能被旧客户端静默误当成功 |
| stepId / attemptNo | 仅与该 Step/实际尝试有关时出现，属于同一 Run；并行步骤事件按提交序可交错。计划顺序/依赖在步骤快照中 |
| committedAt / stateVersion | 事件实际提交时点及相关业务状态版本（若适用）；以序列决定先后，不以时钟推出业务顺序 |
| payload / protectedEvidenceRef | 当前展示允许的最小数据；耐久层可保存受保护证据引用/必要快照、来源授权依赖，投影按当前权限生成。不是公开传输内部日志/原始模型输入/全部工具返回 |
| sessionId / assistantMessageId / answerRevision | 适用时用于同会话消息投影及正文生成代际；避免将新尝试文本追加到旧回答。正式类型由后续契约验证 |

`eventId`/`seq` 是业务层身份与有序游标；Redis Stream ID 只定位有限物理记录（旧协议继续使用既有 `lastEventId` 语义），两种游标不可互换或凭字符串猜测。服务端验证游标属于当前获准 Run、协议及有效回放范围。客户端只推进**已完整应用**的事件序列，不以收到字节或任意 ID 直接推进；传输心跳和错误控制不更新业务游标。事件标识不作为访问凭据。

### 4.2 业务事件语义（候选名称）

| 事件 | 产生时机 | payload 的主要业务信息 | 前端行为 |
|---|---|---|---|
| `run_queued` | Run 发起、身份/提交意图已持久化 | QUEUED、合法关联、阶段摘要 | 等待执行，不显示已经运行 |
| `run_started` | 首次实际取得业务执行权，已提交 RUNNING | 状态、开始时间、允许展示的版本/任务简述 | 时间线开始；后续恢复的 RUNNING 用状态变化事件，保留首次开始记录 |
| `run_state_changed` | 非终态状态迁移，如审批等待、恢复、取消请求、重新入队 | prior/当前状态、安全原因类别、必要关联/等待标记 | 更新真实业务状态而非结束；对批准/停止请求提示待确认 |
| `step_planned` | 合法计划新增/显式调整步骤 | stepId、计划顺序、可见依赖、类型、名称、必需/可选标记 | 新增真实 PENDING 步骤，未开始不伪造进度 |
| `step_started` | Step 实际开始一个 Attempt，已提交执行证据 | Step=RUNNING、attemptNo、开始时间、安全摘要 | 按 Step ID 更新，重试增加 Attempt 层而非复制 Step |
| `step_completed` | Step 已提交 SUCCEEDED 契约结果 | 状态、结束、允许的结果/来源摘要、覆盖度 | 成功步骤落事实，空结果可成功；不自行判定整 Run 成功 |
| `step_failed` | 一次实际尝试明确失败已记录 | attemptNo、失败分类、当前 Step 状态（FAILED/RETRY_WAIT 等）、可否按策略恢复提示 | 展示本次尝试及当前步骤状态，不把可重试失败视为整 Run 终态 |
| `step_state_changed` | 其他步骤迁移（例如 WAITING_APPROVAL、RETRY_WAIT、WAITING_RECONCILIATION、SKIPPED、CANCELLED、UNKNOWN） | prior/当前状态、当前 Attempt（有则含）、实际原因和时间 | 展示待办/对账/跳过/取消等；后续真实回执关联，未知不显示成功 |
| `token` | 正文文本批次及必要增量证据已提交、当前可展示 | assistantMessageId（有则含）、answerRevision、partId、文本偏移/长度及 chunk，必要来源授权依赖由服务端保存 | 只向匹配代际和位置追加安全正文，重复去重；不是逐 token/计费事件 |
| `answer_reset` | 经允许的新生成尝试开始新正文代际或权威投影版本变化 | answerRevision、当前可显示快照引用/同步提示 | 重置对应当前回答展示，从新代际开始；原 Attempt 仍在获准历史中，不把旧部分拼新内容 |
| `citation` | 引用集合及授权证据变动已提交 | citationRevision、当前授权引用全集；知识来源实际业务版本/定位，业务来源数据源/口径/时点、可访问引用 ID | 整体替换，不重复追加；打开文件或来源二次授权，不展示无权引用 |
| `usage` | 真实模型调用用量/状态事实已提交 | requestId/modelId、适用 stepId/attemptNo、实报/估算/未知、用量字段 | 更新用量投影，缺用量或费用不填 0；同请求/计量版本不重复统计 |
| `error` | 已获准 Run 内真实业务异常的耐久安全摘要 | errorCode、发生阶段/关联 ID、已确认异常、是否待恢复/当前状态 | 展示安全提示并继续按 Run 权威状态处理，单步错误可能允许部分完成，不由 `error` 直接判定终态 |
| `completed` | 权威 Run 唯一终态迁移已提交 | 状态（NEEDS_CLARIFICATION/SUCCEEDED/PARTIAL_SUCCESS/FAILED/CANCELLED/UNRESOLVED）、原因/覆盖/缺项、允许的结果或快照关联、结束时间、消息投影同步状态 | 确认终态类别并对账最终快照，显示等待同步/失败/部分/未知；关闭该次业务流，保留合法历史 |

每一个业务迁移通过其对应事件表达；`completed` 即终态迁移事件，不再额外制造一次 Run 成功状态事件；StepAttempt 回执等事实必要时追加受控证据与事件，不覆盖历史。`error` 可补充错误解释但不引发第二次状态迁移。权威终态不因 SSE 是否收到而改变，终态后独立外部对账的进展以关联对账域事实/查询或获准通知展示，不将原 Run 重新执行。

### 4.3 仅传输控制（非耐久业务事件）

| 类型 | 含义 |
|---|---|
| `stream_ready` | 认证、当前 Run 订阅与协议/游标关联就绪。可传已许可关联身份，不等于任务启动 |
| `heartbeat`（或注释心跳） | 保持连接与感知活性，不含任务进度或隐私数据，不推进 seq/TTL 的审计保证 |
| `stream_error` | 网络/转发/暂不可订阅等控制错误；不把 Run 标为失败，提示当前连接及受权查询/重连方式 |
| `snapshot_required` | 游标超出热流/耐久保留、过滤范围变化、无法一致补齐或不兼容等，需要重新获准读取快照；不伪造丢失历史事件 |
| `stream_closed`（若连接仍可发送） | 权限失效、登录过期、服务关闭、连接限额等安全原因；传输终止不保证业务终止；不附带新受限内容 |

以上控制帧无业务 seq/稳定 eventId，不携带可越权订阅/重试的凭据。对于网络直接关闭可能无控制帧，客户端必须能回查权威状态，不依赖最后一帧。

### 4.4 帧示意（纯概念样例，不是实际响应）

```text
event: step_started
id: evt-example-04
data: {"schemaVersion":"candidate-1","eventId":"evt-example-04","seq":"4","runId":"run-example","stepId":"step-example","attemptNo":"1","eventType":"step_started","payload":{"status":"RUNNING","stepType":"RETRIEVE_KNOWLEDGE"}}


event: token
id: evt-example-05
data: {"schemaVersion":"candidate-1","eventId":"evt-example-05","seq":"5","runId":"run-example","eventType":"token","payload":{"answerRevision":"1","partId":"part-example","offset":"0","text":"已获得当前允许检索的制度依据。"}}


event: heartbeat
data: {}

```

样例省略非必要说明字段，仅说明命名事件、业务 ID、序列与传输心跳的区别；无真实业务数据。连续文本批次按统一定位单位（后续协议选定 UTF-8/Unicode 计量约定，前后端一致）及 answerRevision 应用，不能依赖前端 chunk 数统计模型用量。序号中间的事件在完整业务流中仍须按顺序取得；不把样例当连续执行全过程。

## 5. 持久化、传输与回放一致性

### 5.1 权威存储、热流和提交边界

| 层 | 内容与保留 | 一致性约束 |
|---|---|---|
| 权威 Run/Step/Attempt 及业务事件 | 已提交业务状态、事件 ID/seq、实际证据引用、授权依赖；答复快照/允许的正文增量批次及引用版本 | 状态/检查点与对应事件在必要一致性边界提交；独立事件投影不是权威第二份业务状态。保留期限/清理遵 Q18，审计与对用户可回放不同 |
| 已有消息和模型日志 | AI1 用户/助手 Message、parts、实际模型请求日志及用量；补 Run/Step 关联、业务引用与投影版本 | 普通消息语义保持，Run 为执行权威；若消息投影与 Run 非同事务，耐久记录待更新意图、补齐并标识同步状态（见 Run §4.3） |
| Redis task/result Streams | 复用 AI1 的工作消费、锁、结果事件短期缓存；新域事件包含可验证的 RunEvent/seq 映射 | 提交后投影，重复可去重，允许丢失/过期后从权威状态恢复；未授权原文不写公共通道/日志；Redis TTL 不等于业务/审计留存 |
| SSE 连接 | 身份、订阅、转发、心跳、当前重放点、关闭 | 不持有执行权或唯一历史；连接生命周期与 worker 解耦，非业务审批/取消传输通道 |

- 事件产生依据真实业务迁移。更新 Run/Step、Checkpoint、耐久 RunEvent 以及投影意图在约定事务边界提交；数据库未提交的状态不发布为业务完成。对文本采用有界批次/检查点提交（避免把每个网络字节持久化为独立业务事务），企业新协议只发布已提交可见批次及实际引用；未提交的模型 chunk 不宣称耐久恢复。批量规模与延迟/存储开销依 V07/V08 验证及 Q18 留存政策选定。此设计与原 AI1 每 delta 写 Redis 的现状不同，需要扩展而非声称已做到。
- 提交与 Redis XADD 不在同一事务，采用耐久待投影意图与有界对账/补发；投影或转发可以重复，事件的 eventId/seq 不变。数据库为最终依据；旧结果流存在不代表某业务状态已提交，不能由投影倒推写工具成功。相同 Run 的发布按 seq 有序，乱序投影先查权威补齐或让客户端走恢复；不同 Run 无全局全序承诺。
- 建议外部可见域流采用至少一次交付语义和去重后的相同投影，不承诺端到端恰好一次网络交付；业务动作是否重复由 Run/Step 的实际幂等合同与审批/回执规则保障，不由 eventId 去重保证。若 DB 状态已归结、消息投影尚未完成，`completed` 携带明确同步状态；查询权威快照可显示结果待同步，而不是冒充最终消息已确认。
- 事件可见内容按当前成员/资源/文档版本等 ACL 重新投影；耐久记录可保留受控原证据引用，不能将历史保留理解为重新展示许可。保留到期、敏感内容删除/合法审计例外按 Q15/Q18 确认的分类规则实施；可回放窗口以实际政策/证据为准，不承诺永久在线。

### 5.2 连接、重连、顺序和重复处理

```mermaid
flowchart TD
    A[已认证的提交后订阅或重连] --> B[解析当前业务上下文、Run及来源许可]
    B -->|拒绝或不明| Z[拒绝连接 / 安全关闭]
    B -->|允许| C{游标和投影范围有效?}
    C -->|无游标或范围变化| H[读取当前获准的一致快照及其水位]
    C -->|有效且连续热流| R[读取 Redis 中游标之后的已提交事件]
    C -->|热流丢失或过期| D{耐久事件可完整获准回放?}
    D -->|是| E[权威事件按 seq 补齐并衔接热流]
    D -->|否| H
    H --> F[以快照水位继续读取后续事件]
    R --> G[发送前再次检查权限与有序投影]
    E --> G
    F --> G
    G -->|权限仍有效| I[客户端按 runId、seq、eventId 应用去重]
    G -->|受权范围失效| Z
    I -->|连续且未终态| G
    I -->|发现缺口或代际不符| C
    I -->|收到权威 completed| J[回查最终快照并确认消息/Run状态]
    I -->|传输关闭或超时| K[显示连接中断并在获准后重连或查询]
    K --> A
```

1. 发起与订阅有独立业务身份。首次提交允许客户端以受权请求去重标识找回已持久化 runId/messageId（见 Run §5.1），首帧未到或连接失败时不盲目重发原提问。续传仅重放展示，不再次分类、检索、调用模型或业务工具；同一 Run 可存在多个获准订阅，但执行只有 Run 的有效工作身份。
2. 在已有 `fetchEventSource` 客户端和 `SseEmitter` 基础上，传递最近已应用事件 ID/seq 或经验证的等价游标。旧消息的 `lastEventId` 仍是 Redis 结果条目 ID，必须经明确的协议/身份适配，不能解释成新 Run seq。每次服务端解析真实成员、企业、资源、Run/会话与视图权限；游标所属不明、未来序号、失效协议或授权不明不直接回放。连接打开、恢复、每次发送均受当前范围约束。
3. 热流缓存内连续时，从最近应用游标之后按序发；重复 eventId/seq 已应用不再重复更新、追加文本或统计用量。相同 seq 不同 eventId、状态/answerRevision 不一致或 seq 大于期望值时，暂停后续增量应用并显示“恢复中”，从权威事件补齐；不可将缺口吞掉后推进游标。在连接切换、历史查询和增量读取并发时都使用企业/Run/页面代际与一致快照水位保护，杜绝过时响应覆盖新界面。
4. Redis TTL/裁剪/缺失时，尝试权威存储的获准保留内事件；若可连续回放，按同一 eventId/seq 补齐至当前水位，再接热流；如果事件已按政策删除、部分不可获准或无法确认连续性，明确提示 `snapshot_required`，读取当前可见 Run/Step/回答/引用的**一致快照及 latestSeq 水位**，整体替换本地投影。从水位之后继续，读取快照和开启流之间的新提交可再补读，不能丢窗口。不保证恢复被政策清理的全部文本，但权威状态及用户仍有许可且仍保留的结果应正确显示。
5. 权限变化可能使部分历史 payload 不再可展示。若当前许可明确允许该事件的存在及最小元数据，可发送同 ID/seq 的安全遮蔽投影，消费该序号但不泄露原值；若连事件存在/步骤 ID 也无权，不用可推测的占位透露信息，不逐条静默跳序后宣称完整。终止旧投影，重新获准读取可见快照及连续的新视图；若不能安全建立则拒绝该流。授权范围变更时即使客户端仍有以前缓存的内容也须按批准历史策略清除/限制当前显示，不承诺可收回用户已知信息。
6. SSE EOF、浏览器退出或代理超时均只改变连接状态。客户端有限次数退避恢复（具体参数需 V07）；持续无法恢复时允许用户合法回查/再次订阅，不无限重发。收到 `completed` 后查询或校验权威最终快照，消息投影不同步时显示真实同步状态；仅凭 `error`、`ping` 或断线推断成功/失败不合格。旧协议的 `error` 即断流情况仍按旧消息回读逻辑兼容。

### 5.3 典型异常与处理

| 场景 | 业务与连接表现 | 权威恢复 |
|---|---|---|
| 模型/工具正在执行时浏览器关闭、刷新、换页 | 结束当前连接；Run 仍可运行（Q22 企业切换另处理） | 重新获准获取 Run 快照/续传；不创建第二次任务 |
| DB 已提交 Run 或步骤，但 XADD/发送失败 | 任务可能 QUEUED 或已提交新状态；界面可显示连接/投影恢复中 | 由耐久工作/投影意图补齐，合法快照不依赖 Redis 当前存在；不得重跑已提交副作用 |
| 任务重复投递、结果事件重复或晚到 | 相同事件去重；非当前业务版本不覆盖权威状态 | Run/Step 执行权与实际回执判定，事件按提交序投影，旧尝试文本不混入新代际 |
| 结果流过期或合法历史中存在缺口 | 显示恢复中/历史窗口已变，不能伪造缺失事件 | 耐久回放或带水位的一致快照恢复；保留到期按 Q18 真实说明 |
| 工具/部分检索失败、审批等待或外部未知 | 显示真实 Step 及 Run 状态；等待/异常不是终态成功 | 权威 Run 可待批准/恢复/对账，后续实际事件更新；不把外部未知标作取消成功 |
| 用户请求停止 | 首先显示 CANCEL_REQUESTED，继续接收仍获准的真实收尾；终态与实际回执分离 | 复用已有 stop 及 worker 信号，查询权威 Run；终态 CANCELLED/其他真实归结按 Run 规则，不在浏览器 abort 后直接标停止 |
| 认证/资源许可失效、企业切换 | 停止受影响订阅、缓存隔离；没有有效权限再读取不允许 | 不通过旧游标绕回旧权限；按当前企业/成员重新登录或订阅，任务停止/继续依据 Q22 和实际许可 |
| 转发池满、慢客户端、服务重启 | 明确连接限额/暂不可用或断开；不将连接错误变成业务执行失败 | 在允许情况下退避重新订阅或权威轮询查询，执行和投影独立治理 |

## 6. 权限、脱敏与数据传播

- 统一 REST、SSE、文件/引用访问的身份与企业/成员语义，服务端基于可信认证、成员有效性、资源 ACL 以及 Run 归属与动作许可决策。AI1 原 `resumeSessionMessageStream` 检查本人会话是复用起点，不是企业级授权最终证明。企业事件采用当前认证 header，保留 `fetchEventSource` 的 POST 能力；不在 URL/游标/客户端日志放 access token、刷新凭据或外部连接密钥。不将通用 SSE demo 的 URL token 用作企业私有流模式。
- 订阅开始、重连、回放、查询、发送前、打开来源时重验权限，授权变动通知与有界复查结合，确保失效之后不再为有关内容提供新的投影。已授权快照并不授权无限续订；到期、撤销、成员退出、企业切换、会话删除依据 [SECURITY-AND-ACL-DESIGN.md](SECURITY-AND-ACL-DESIGN.md) 处理；无法确认立即阻断，不只检查建立连接时 token expiry。可容许的失效传播边界及多节点效果需 V04/V07 验证，本文不虚构实际生效时间保证。
- ADR-001：同集团其他企业知识无显式授权或状态不明则拒绝。ADR-002：统一 RAGFlow，只有 StarCore Adapter 当前授权范围及逐条结果复核后允许使用；未授权内容不得进入模型上下文或事件/历史引用。实时业务输出同样使用 Java Adapter 返回的最小许可数据。不能将 SSE 或前端过滤当前版本的引用当作首次权限检查。
- Q22 推荐用户切换企业时后台合法任务保持原可信业务上下文、旧页面关流并隔离数据；实际权限失效则受影响后续工作阻断。替代切换即请求取消尚未批准，均禁止新企业显示原企业 Run/消息/来源并强化前端代际防护。Q15 推荐后续显示按当前授权限制/遮蔽敏感历史但仍待定；现时新订阅、模型复用和新引用不允许用已撤权内容，Q18 区分消息、证据、事件留存和审计保留。
- `payload` 避免完整工具参数/原始响应、内部模型推理、系统 Prompt、隐私字段、堆栈、外部认证配置、受限资源名称等；只下行角色所需安全摘要与授权来源定位。内部证据/审计另经权威访问控制按需读取，引用点击时重新授权生成必要短期访问，不发行永久公开文件链接。错误码和关联 ID 不泄漏未授权对象存在性；技术日志/指标使用最小元数据。事件或工具文本当数据，不能通过其内容执行审批、改权限或触发未登记工具。

## 7. Vue3 工作台交互与复用

| 旧组件/源码方法证据 | 复用扩展策略及可见状态 |
|---|---|
| `FAPI:88-146,184-223` `openSessionStream` / send / resume；`V:757-841,845-951` `runStream/createStreamHandlers` | 保留 POST fetch-event-source、认证 header、命名事件解析、AbortController 与有限重连；统一 REST/SSE 成员上下文与 token 失效处理；新域流按 runId、seq、eventId、schemaVersion 处理，旧消息按旧协议兼容 |
| `V:522-550,741-753,849-856,955-966,1180-1186` 历史回读、streamSeq、刷新恢复/卸载 | 保留代际防串流；扩企业、Run、消息、answerRevision 和历史请求代际，同 Run 一致快照水位与增量方向不混淆。切换后关闭旧订阅及清理/隔离缓存，在途旧响应不能更新新上下文 |
| `W/views/ai1/session/SessionMessageList.vue`、`components/SessionMessageParts.vue:3-20` → `W/components/MarkdownView/index.vue:13-65` | 保留 Vue 增量渲染、Markdown/代码高亮/复制/表格/净化；按显示帧或批次合并重渲染，正文顺序以已应用事件为准。保留未成型 Markdown 的正常过渡与长内容滚动控制，用户上翻时不强制拉到底；代码仅展示不执行 |
| `W/views/ai1/session/components/SessionMessageTool.vue:18-85`、`SessionMessageReasoning.vue`、`V:883-895` | 保留工具卡片交互/步骤结构化展示，但不输出内部推理。新增执行时间线：按计划顺序显示 Step，按 seq/Attempt 更新真实状态、开始/结束耗时、已允许的输入/结果摘要、失败/跳过/未知原因；只显示实际工作，不根据增量伪造阶段 |
| `W/views/ai1/session/components/SessionMessageSources.vue:94-141,169-238`、`SessionMessageList.vue:66-82,237-241`、`V:898-901` | 保留引用侧栏与定位交互；扩业务文档版本、页/段/来源定位（以真实引擎支持为准）、引用版本、数据查询来源/时点、当前可见性；同一引用快照整体更新，无法定位或失效安全标识，打开现时授权资源 |
| `V:968-1029` `submitStop/confirmStop`、`V:906-951` 结束/异常与 reconcileMessage | 保留停止意图后等待权威状态、回读历史；取消中与连接断开区别；展示排队/运行/待审批/恢复/取消/部分/澄清/终止/未知的事实，审批窗口使用独立业务操作并等待真实审批事件。无权限不显示可操作入口且服务端仍拒绝非法动作 |

工作台布局建议：原会话列表、输入区、主回答区继续使用；任务面板实时显示 Run 目的、合法来源、Step 时间线和可查看的工具摘要，支持独立历史及执行详情；确认窗口显示获准的实际动作、关键参数及有效期，批准成功不意味着业务操作已提交。文本增量/引用/用量与 Step/Run 状态有各自展示区域，连接状态（连接中/实时/重连中/恢复中/离线/权限失效）独立于业务状态。长任务 WAITING_APPROVAL 或 RECOVERY_PENDING 可释放连接/worker，通过授权的待办提醒和重新订阅/查询查看最新实际状态，不保留无限 SSE 占用。新协议和旧协议以明确能力/版本区分，避免同一答案同时消费旧 delta 和新 token 导致重复追加。

## 8. 容量、部署与运维约束（待验证选型，不是生产参数）

- AI1 worker、转发池及普通通用 SSE 管理设施分别有既有实现，避免另造重复 SSE 编码/线程池或中间件；优先复用 `S/core/codec/SseResponseHeaderSupport.java:22-45` 等共同响应头和连接治理原语，注意 T00 AI 会话 open 未调用通用 header helper。`script/docker-compose/nginx/default.conf:30-62` 已有 `/admin-api` proxy_buffering off 和 300s proxy_read_timeout，但裸 `/infra/sse` 及实际网关未验证；不因此声称所有 SSE 代理已就绪。需要正常验证 UTF-8、text/event-stream、禁缓冲/适当禁压缩、心跳与空闲/请求超时协调、多节点/代理/HTTP 兼容，不直接复制历史默认即上线。
- 有界连接/事件批次、每成员/企业/节点配额、慢客户端断开与安全续播、独立 worker 容量、积压与超时治理；长任务等待和停止不应无期限占线程。Redis 流裁剪、TTL 和 durable commit/历史回放窗口必须与授权 retention 分开；单连接不能阻塞所有 worker，不能因前端断开强制取消已合法工作。失败退避和恢复次数、令牌开销与消息大块渲染根据已批准目标、真实样本负载选定，不预造 SLA、吞吐量、回放窗口或性能结论。
- 技术观察：活跃/拒绝/回收连接数、重连/游标过期/缺口及快照恢复数，事件投影积压/延迟/重复率、队列深度与待认领、实际运行/等待审批/未知结果汇总、模型/Adapter 耗时/失败/未知用量、取消延迟和授权失效传播记录。按职责访问；运行 ID、用户/企业及资源细粒度只在有权审计/诊断中使用，避免把高基数或敏感内容作公开监控标签；未实测不保证可观测性闭环。
- T00 实际 JDK25/Boot4.1.2/定制 Spring AI preview，AI1/PMS 默认装配不齐、生产 DDL 与使用权未获得，前端 `ts:check` 16,892 诊断。选择性 SSE 编码/内存消息 buffer 测试曾通过，不等于所有协议、安全、代理、Redis 多节点、真实模型停止或浏览器验收通过；[T00-FINAL-REVIEW.md](../source-audit/T00-FINAL-REVIEW.md)、[SOURCE-AUDIT-TEST-REPORT.md](../source-audit/SOURCE-AUDIT-TEST-REPORT.md) 为实际证据。V01/V02/V05 依然有前置门禁，V04 权限生产 BLOCKED，V07/V08 NOT_TESTED。

## 9. 依赖、开放决定及验收追溯

依赖 T02 技术选型/生产 schema/装配及前端类型检查，T03~T05 组织授权/有效知识版本与 RAGFlow/ACL 证据，T06 Run/Step 及业务事件、T07 实际 Tool/审批/回执、T08 工作台展示、T09 容量可靠性与 SEC-011 最终安全门禁。四类复用 A-06/10/11、B-08/10/11/12/17、C-08/09/10、D-05/06/07/11；保留原有通用通知和 AI1 会话流，不重造模型 SDK、通用 Redis/SSE 框架或 Markdown。与只转发旧 `part/done` 相比，本设计新增耐久状态/seq 投影和可审授权恢复成本，但才可真实提供独立 Run 时间线；与将所有 token 直接放通用 MQ 在线广播相比，保留已具备结果恢复基础且明确业务权威，避免在线广播丢失即历史丢失。事件耐久与增量批次方案须经存储、性能、合规验证。

ADR-001/002 已确认，不重新列作开放问题；Q13（Run 与消息关系）、Q15（历史）、Q18（分类留存）、Q22（企业切换）、Q14（副作用任务范围）、Q19/20/21（基线、复用、分期）均继承未决定；授权失效传播、事件保留/重放 SLA、代理与容量是 V04/V07/V08 的技术/业务治理验证，不从现有 TTL/心跳推出保证。无真实数据/部署证据不得宣称上线。

| 主责需求 | 设计落点 | 未来可观察验收（未执行） |
|---|---|---|
| EVT-001 | §2.2、§3~4、§7 | 合法运行真实状态及步骤开始/完成/失败、增量、引用、终态、业务异常与心跳有对应事件和页面展示；非真实步骤不生成；最终权威查询一致 |
| EVT-002 | §4.1、§5 | 同 Run 事件 ID/seq 连续；重复投递不产生重复步骤/文本/费用，缺口可明确恢复，热流过期从权威记录或合法快照处理 |
| EVT-003 | §5.2~5.3、§6 | 合法成员连接和重连按当前授权；权限变更、有效期/企业切换等正常业务场景中停止受影响推送和历史展示，与运行和引用权限一致 |
| EVT-004 | §2~3、§7~8 | 实际复用 AI1 SseEmitter/worker/Redis、会话流客户端及通用通知入口；通用通知不承担 Run 耐久事件，原普通对话/通知经批准装配后仍可工作 |
| EVT-005 | §5、§7 | Vue3 增量 Markdown/代码/表格、长回复/滚动、引用、停止、异常、刷新与断线恢复和权威消息投影一致；实际浏览器/代理验证并通过原生类型检查门禁 |
| FE-004 | §4.2、§5.3、§7 | 真实执行时间线、等待/确认窗口、工具详情、引用与历史按授权查询和真实 Step/Attempt/Run 状态展示，审批结果和任务关联可查，不伪造成功/重试 |

本轮仅文档，所有未来验收仍 NOT_TESTED；不编写正式接口/SQL/源码/测试、不部署、不调用模型或真实业务服务，不进入 T02。
