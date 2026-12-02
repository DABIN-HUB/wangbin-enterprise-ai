# SYSTEM-ARCHITECTURE — 总体系统架构（T01 审核稿）

**状态：** 推荐设计，不冻结技术接口或数据结构。强制产品决策见 ADR-001/002（SEC-004/005），T00 源码和测试证据为 `../source-audit/T00-FINAL-REVIEW.md`。以下组件名表示逻辑职责，不是已存在的 Maven 模块、Java 类、物理数据库或 API。设计依赖 PRODUCT-REQUIREMENTS.md 的唯一需求 ID；待决点见 OPEN-QUESTIONS.md。

## 1. 总体逻辑架构图

```mermaid
flowchart TB
  U["集团、企业、部门、知识库、助手管理员／员工／运维"] --> UI["Vue3 企业工作台・知识中心・助手／执行时间线"]
  UI --> B["RuoYi System / Infra / Framework：认证、RBAC、租户、文件、日志"]
  B --> ORG["企业组织与成员业务层"]
  ORG --> ACL["StarCore 统一业务授权决策"]
  B --> KB["唯一知识业务域（PMS 候选，Q06 待确认）"]
  KB --> ACL
  KB --> FS["Infra 原件服务"]
  KB --> RA["StarCore RAGFlow Adapter"]
  ACL --> RA
  FS --> RA
  RA --> RG["统一 RAGFlow 服务：Dataset / Document / OCR / 索引 / 检索"]
  B --> A["AI1 Agent / Session / Model / Memory / Spring AI"]
  A --> ROUTE["意图・领域・实体分类＋授权路由"]
  ROUTE --> ACL
  ROUTE --> RUN["业务 Run / Step / 检查点 / 审批"]
  RUN --> RA
  RA --> RUN
  RUN --> TOOL["Spring AI Tools / 工具治理"]
  TOOL --> ACL
  TOOL --> ADP["同一 Java Adapter 业务能力"]
  ADP --> ERP["授权 ERP / CRM / MES / WMS / OA／财务／项目 API"]
  EXT["外部 Agent（按需）"] --> MCP["受控 MCP Server（待 Q17）"]
  MCP --> TOOL
  RUN --> PERSIST["业务状态、耐久事件、引用、操作审计／费用"]
  A --> WORKER["复用 AI1 Worker + Redis Streams + SseEmitter"]
  RUN --> WORKER
  PERSIST --> WORKER
  WORKER --> UI
  B --> PUSH["通用 SSE 在线通知"]
  PUSH --> UI
```

权限高层关系：集团可以包含多个企业，不因隶属产生知识读权；跨企业必须采用 SEC-004 明确授权记录。企业与租户、身份与成员基数的建议仍 Q04/Q05/Q07 待确认。RAGFlow 不得进行最终企业身份/授权决策；只有 Adapter 接受当前服务器判定的范围，且验证返回结果。知识、实时经营数据、混合分析分别走 RAGFlow、Java Adapter、组合执行并保留依据，模型只参与语义理解与生成，不可扩大授权。

## 2. 模块架构及原则

```mermaid
flowchart LR
  subgraph reusable["现有基础复用候选"]
   S["System + Tenant + RBAC"]
   I["Infra + File + Redis + MQ"]
   A["AI1 Agent/Model/Session/Memory"]
   W["AI Streams / WebSocket starter SSE"]
   P["PMS KB 协作候选"]
  end
  subgraph star["StarCore 增量业务职责（规划）"]
   E["企业成员与多部门"]
   K["唯一业务知识管理"]
   X["授权决策与撤销传播"]
   R["RAGFlow Adapter / 索引对账"]
   O["意图、知识与数据源路由"]
   Q["Run / Step / 耐久事件"]
   T["企业工具治理 / Java Adapter"]
   C["用量、费率、成本／审计"]
  end
  S --> E
  P --> K
  E --> X
  K --> X
  K --> R
  X --> R
  A --> O
  X --> O
  O --> Q
  X --> T
  Q --> T
  Q --> R
  Q --> W
  I --> R
  Q --> C
```

复用依据：`yudao-module-system` 现有租户、角色、菜单、部门、用户管理和 `yudao-framework` 上下文/SQL 拦截；`yudao-module-infra` 文件/消息及通知；`yudao-module-ai1-springai` 的 `AiAgentServiceImpl`、`AiModelServiceImpl`/`AiModelFactoryImpl`、`AiSessionMessageServiceImpl`、`AiSessionStreamRuntime`、`AiToolProvider`、`AiMcpServiceImpl`；PMS `service/kb/...` 成员、内容 ACL、文档、文件夹、回收。正式主责和实际源文件方法位置见 [MODULE-BOUNDARY.md](MODULE-BOUNDARY.md) 及各域。不要把现有名称当完整目标实现。AI1/PMS 当前在根与 server POM 被注释；需生产 DDL、授权和装配实际批准。

## 3. 推荐部署拓扑（非实际部署）

```mermaid
flowchart TD
  Browser["企业用户浏览器"] --> Edge["企业受控入口／TLS／反向代理"]
  Edge --> View["Vue3 静态前端"]
  Edge --> Service["StarCore Java 服务：RuoYi 模块 + 企业业务域"]
  Edge --> Stream["AI SSE 与通用通知入口（同服务或经验证的多实例入口）"]
  Stream --> Service
  Service --> DB["关系数据库：身份、文档、ACL、任务、审计、计量"]
  Service --> Redis["Redis：缓存、既有消息与流、短期游标"]
  Service --> Objects["受控文件／原件存储"]
  Service --> RAdapter["服务端 RAGFlow Adapter"]
  RAdapter --> RService["统一 RAGFlow 服务（普通企业不单独部署）"]
  RService --> RStore["选定版本实际依赖：文档处理、索引与持久存储"]
  Service --> Models["授权模型供应商（聊天、Embedding等按职责）"]
  Service --> Business["受控 Java Adapter → 企业系统"]
  Monitor["审计、监控、备份／恢复治理"] --> Service
  Monitor --> DB
  Monitor --> RService
```

建议初始 Java 模块化单体以降低运维复杂度，按业务职责清晰划界；RAGFlow 统一服务独立部署所需版本和资源约束，不能直接采用默认 Docker Compose 作为生产配置。当前实际 `script/docker-compose/docker-compose.yml` 声明 MySQL 8.4/Redis 7.4，`yudao-server/Dockerfile` JDK25；这是现存模板，不是运行证明。是否采用上述数据库、缓存/对象存储、网络和实例容量，需 TECH-001/005/006/008；不新增每企业 RAGFlow 实例作为默认路径，若统一服务安全能力不足须先选择经验证的补救并阻断上线。应用内部组件可独立扩展，不提前拆微服务/消息平台，也不预设未验证引擎依赖。生产前定义容量、备份、恢复、密钥管理和变更审计，不填造并发/硬件数值。

## 4. 知识处理到查询的责任链

```mermaid
flowchart LR
  Manager["授权知识管理员上传"] --> Original["Infra 原件＋业务文档版本登记"]
  Original --> Review["业务审核及发布策略（Q12）"]
  Original --> Project["Adapter 投影任务（业务期望状态）"]
  Project --> Engine["统一 RAGFlow 解析／OCR／分块／建索引"]
  Engine --> Recon["状态采集与失败／对账"]
  Recon --> Review
  Review --> Effective["当前有效且受权的业务版本"]
  Effective --> Scope["StarCore 当前授权范围"]
  Scope --> Query["Adapter 受控检索"]
  Query --> Engine
  Engine --> Verify["返回结果业务 ACL 与有效来源复核"]
  Verify --> Context["仅已授权且可溯源结果进入模型"]
```

审批、解析、发布是不同状态：处理可提前进行受控非生产投影（策略待 Q12），没有审核/授权不得进入业务查询。索引状态未知不能冒充成功，过期/撤回/撤权时以当前业务授权安全阻断并对账；原件、历史与引用访问遵守已批准政策。目标版本具体 API 与技术差距见 RAGFlow 专项；所有操作由业务服务持有受权范围，普通业务用户不直接通过引擎访问企业资源。

## 5. AI 问答/执行时序（逻辑，不是正式接口）

```mermaid
sequenceDiagram
  actor User as 企业员工
  participant UI as Vue3工作台
  participant AS as StarCore身份/授权
  participant A as AI1会话与路由
  participant R as Run/Step业务层
  participant K as RAGFlow Adapter
  participant T as Java Adapter/Tools
  participant E as 耐久事件＋AI流
  User->>UI: 提问并确认必要业务条件
  UI->>AS: 当前身份与企业/部门上下文
  AS-->>A: 有效授权范围／明确拒绝
  A->>A: 结构化意图／领域／实体候选
  A->>R: 建立有权业务Run及Step
  R->>E: 记录实际步骤状态
  alt 知识问题
    R->>K: 当前授权检索范围
    K-->>R: 复核后的来源与知识片段
  else 实时业务或混合问题
    R->>T: 经授权的查询与明确口径
    T-->>R: 实时数据、来源、时间／未知状态
  end
  R->>A: 已授权依据与生成请求
  A->>E: 文本增量／引用／状态
  E-->>UI: SSE时间线与可恢复游标
  R->>E: 耐久终态和证据
  E-->>UI: 完成／失败／取消等真实状态
```

含糊/识别失败、没有实时接口、权限不足、引擎/模型不可用、未知副作用分别返回可理解状态，不猜测业务事实，不向用户披露受限内容；普通消息生命周期与 Run 业务状态机不同，外部操作取消与模型停止分开。异步执行、回放、历史读取需复查权限；Redis TTL 结果流不得代替长期事件和审计。具体设计见 AI/Run/EVT 专项。

## 6. 数据权威、边界与验收门禁

| 数据 | 权威 | 投影/消费与失效 |
|---|---|---|
| 人员、企业、成员、组织、身份及授权 | StarCore 业务服务 + System/tenant基础 | 缓存、Agent、Run、SSE、文件、RAGFlow Adapter 消费已确认上下文；撤销失效传播 |
| 知识原件、业务文档版本及审核状态 | 唯一业务知识域（PMS 候选）+ Infra 文件 | RAGFlow 仅处理索引投影，旧 AI1 原生索引不重复生产 |
| 解析、索引、Reranker 输出 | 选定 RAGFlow 版本的实际处理结果 | StarCore 记录外部观察、任务期望和业务授权；结果需复核有效文档/来源 |
| 助手、Prompt、Model 配置与会话 | AI1 复用候选及扩展 | 运行引用固定版本，记忆与历史受当前上下文和保留政策 |
| 业务 Run/Step、耐久事件、审批与业务引用、费用 | StarCore 新增领域责任 | Redis 只传输、调度、缓存；实际回执来自引擎/模型/企业工具 |
| ERP、CRM 等实时数字 | 对应业务系统 | Java Adapter 受权读取/按明确审批执行；不在知识索引伪造实时数据 |

未来验收以 AC-SEC-004/005、AC-RAG-011/012/013、AC-AI-006/012、AC-RUN-001/003/004、AC-EVT-003、AC-TOOL-001/005、AC-TECH-002/004/005/006 等及全部关联 AC 为准。类图/状态/部署是审核设计，未启用模块、未运行服务、未选择生产物理库或固定 API，文档静态检查与实际运行验证分开。当前风险门禁 V01~V08，不能因组件图闭合就允许生产上线。
