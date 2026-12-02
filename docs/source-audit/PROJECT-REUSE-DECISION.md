# StarCore Enterprise AI — 项目架构复用建议（T00，待审核，未冻结）

## 1. 总体建议

**结论：有条件推荐 RuoYi-Vue-Pro 作为企业业务中台和 AI 会话基础。** 不建议把当前快照直接宣布为可上线的完整企业知识平台，也不建议重新设计已经具备实作的系统账号、RBAC、文件服务、Agent、模型、会话、Redis worker、SSE 或 MCP 协议。

审查输入：后端 `d957cce0acec0d61e370a554de6ff415ca7bdf5c`、前端 `ffe3dfc35e63a9396f77233b0751ff84b5f04810`。上游 Release/tag `v2026.11(jdk25)` 对应提交 `3b63a50e37dc0b4f400fe9e5f72e1e442f7615d8`，ZIP 注释及输入文件比对见 `SOURCE-BASELINE-REPORT.md`。这一建议基于上述实际源码、22 模块默认 reactor 构建成功、AI1/PMS 独立编译成功和 55 个已选局部用例通过。前端锁文件安装和生产构建通过但两次类型检查失败。未证明业务运行、生产表完整、安全隔离、外部引擎效果；**T00 的复用建议不能代替 T01 技术/架构审核和运行验收**。

## 2. 推荐的逻辑架构（责任边界，非实施设计）

```text
企业用户/管理人员
       │
       ▼
现有 Vue3 管理端 ── 共用登录/RBAC/文件/聊天/Markdown/流组件
       │                ├─ 企业知识管理、审批、ACL（扩展）
       │                └─ Run/Step 工作台（扩展）
       ▼
RuoYi System + Infra + Framework（隔离域、身份、组织、权限、文件、日志、Redis、通用 SSE）
       │
       ├─ 企业人员/成员/集团与多部门关系、统一授权决策（增量业务）
       ├─ 唯一业务知识管理域（优先评估 PMS）
       │      原件、版本、密级、授权、审核发布、归档为业务权威
       │        │ 处理投影与状态对账
       │        ▼
       │    RAGFlow Adapter ── RAGFlow Dataset / Document / parsing / retrieval
       │
       └─ AI1 Agent + Session + Model + Memory + Tool Provider（保留）
              │
              ├─ 企业问题理解、授权范围、知识/业务路由（新增业务）
              ├─ Run/Step 业务状态、耐久事件、引用证据、恢复/确认（增量）
              │   └─ 复用现有 Redis 任务/结果流、SseEmitter、前端消费
              ├─ 业务知识检索 → 同一 RAGFlow Adapter
              └─ Spring AI Tools → Java Adapter → 授权企业 API
                                        ▲
                            受控 MCP Server（确需外部接入时）
```

关键取舍：不是三套知识库（PMS、AI1、RAGFlow）分别管理业务原件，也不是把 RAGFlow 聊天/Agent 与 AI1 聊天/Agent 当两套产品。业务中台拥有文档、身份、授权和生命周期的唯一权威；RAGFlow 仅处理搜索投影；AI1 管理助手、会话、模型工具和消息；新增业务任务层只承载缺少的业务步骤/审计，复用原有执行设施。对只读查询、外部写操作和审批分别对待。

## 3. 按任务书的 20 个问题逐项回答

| 序号 | 决策点 | 推荐与证据 |
|---:|---|---|
| 1 | 是否适合作为基础框架 | **有条件适合**。System/Infra/Framework、AI1 实际调用链及 PMS 协作域已存在；构建与局部测试有真证据。生产 DDL、类型检查、运行授权均未闭合。详见全部专项及 `SOURCE-AUDIT-TEST-REPORT.md`。 |
| 2 | 精确版本 | 推荐当前审查基线 `v2026.11(jdk25)` / Maven `2026.11-jdk25-SNAPSHOT`，以固定上游 SHA 与产品输入 SHA 固定而不是自动更新。正式采用须过 §7 门禁；若评估其他版本必须重新核对调用链与测试，不能从旧版 README 继承结论。 |
| 3 | Git 分支 | 上游 `master-jdk25` 在本轮只读 `ls-remote` 中与 tag peeled SHA 一致（见基线报告）；产品当前基线 `main` 固定 `d957cce…`，审查分支 `docs/t00-source-audit` 仅文档。正式开发分支策略在 T01 确定。不选择未审查的 JDK17/21 分支。 |
| 4 | JDK | 推荐 JDK25，与源码 source/target 和 Dockerfile 一致，已实际使用 JDK25 编译。JDK17/21 不是这套源码的目标；如生产环境约束只能使用 JDK17/21，则需独立版本审查与构建，不直接降级 POM。 |
| 5 | Spring Boot | 固定 `4.1.2`（当前 BOM）；默认构建成功。实际启动、Jackson/Servlet/Redis 兼容仍需正常环境验收。 |
| 6 | Spring AI | 固定实际定制 BOM `cn.iocoder.spring-ai:spring-ai-bom:2.1.0-jdk25-preview-20261119` / Alibaba `1.1.2.2-jdk25-20261119`。不是通用官方稳定版；独立编译已证实构件可解析，废弃 API/模型行为、维护及供应风险须评估。不可直接替换成其他库版本。 |
| 7 | 直接保留 Maven 模块 | `yudao-dependencies`、`yudao-framework` 及现有 starters、`yudao-server`、`yudao-module-system`、`yudao-module-infra`。保留已提供的 common、web/security/mybatis/redis/mq/job/test/biz-tenant/biz-data-permission/websocket/protection/monitor 等基础。默认 22 reactor 全部编译。 |
| 8 | 需要扩展模块 | `system` 的成员上下文与数据权限衔接；`ai1-springai` 的 Agent 企业作用域、权限、Tool/知识检索及执行事件适配；`pms` 的知识管理候选域及内容 ACL、业务生命周期；Vue3 知识/会话/管理 UI。优先以窄扩展在原服务/接口之上完成，具体模块边界 T01 决策，AI1/PMS 仍未启用。 |
| 9 | 不必引入模块 | 当前不启用未证实需求的 `member,mp,pay,mall,crm,erp,iot,mes,wms,hrm,fms,oa,im,report`；ERP 等现有模块不自动是外部系统适配器；BPM 可作审批候选（未全面验收）按需评估。PMS 内非知识项目管理、AI1 内视频/音乐等与首期目标无关的子能力不开放菜单或启用不必要依赖，禁止本轮删源码。 |
| 10 | 原 AI 复用功能 | `AiAgentServiceImpl`、`AiModelServiceImpl`/`AiModelFactoryImpl`、`AiSessionServiceImpl`/`AiSessionMessageServiceImpl`/`AiSessionStreamRuntime`、`AiAgentMemoryServiceImpl`、`AiToolProvider`、`AiToolCallbackRecorder`、`AiUsageServiceImpl`、`AiMcpServiceImpl`；实际 DO/Mapper/API/UI 见 AG、MCP、SSE 明细。保留模型、会话、历史、记忆、Token、回调和流式。 |
| 11 | 如何接入 RAGFlow | 用服务端 Adapter 连接唯一业务文档权威与外部 Dataset/Document/版本、处理与状态对账；在现有检索 Tool/Service 层切换生产检索，先做企业授权再检索、结果授权复核；API 参考见 §4。版本待定，不运行旧向量/全文索引作为同一文档的第二生产权威。 |
| 12 | 是否需独立 AI 执行引擎 | **需要独立企业业务执行层，不需要第二套底层聊天执行引擎。** `AiSessionStreamRuntime` 已有 worker、Redis 结果流、取消、续传、异常收尾，缺任意业务步骤、耐久事件、状态机、审批和副作用恢复；Run/Step 领域模型接入其现有能力，T01 决定一轮消息与独立 Run 的关系。TinyFlow 实现不完整，LLM 节点限制见 AG-30。 |
| 13 | SSE 如何复用 | 通用 SSE（starter-websocket）保留在线通知；AI1 会话是独立 SseEmitter + Redis Streams，不强制混用连接池。复用 AI 事件消费、停止、回放和前端增量；新增业务事件语义与长期回放/审计，保留旧协议兼容。真实跨节点/代理部署另验。 |
| 14 | MCP 如何复用 | 保留现有 MCP Client、标准 transport/SDK、发现/管理、动态回调；企业 Java Adapter + Spring AI Tools 优先。仅确需开放外部 Agent 时新建受控业务 MCP Server，复用 SDK，需身份认证、授权、审计及审批；不开发协议栈或复制业务逻辑。MCP Server Starter/示例不能当完整生产 Server。 |
| 15 | 租户模型如何扩展 | 继续使用 tenant_id 作为基础隔离域的一部分，新增集团、企业主体与成员的业务概念，定义成员授权、企业上下文、失效/缓存/队列传播。租户与企业一对一作首选评估而非强制设计；集团可包含多隔离域。超管不自动具有企业知识读权。 |
| 16 | 企业、部门、用户和集团的关联 | 推荐概念关系：集团→企业；人/身份↔多个有效企业成员身份；企业→部门树；企业成员↔多个本企业部门；角色/授权绑定有效成员主体。现有 AdminUserDO 单 tenant 和单 deptId，不直接扩大字段即声称实现。需选定统一身份映射、共享集团多主体策略。 |
| 17 | 知识库权限如何设计 | PMS 已有库成员及内容 ACL 可作为候选，AI1 已有 owner/public；二者不自动贯通。只有业务中台是权限权威，统一授权主体/资源/动作/继承冲突/有效期/撤权规则；文件、检索、重排、引用、缓存、任务恢复均应用有效授权。未经验证的引擎范围不得进入模型上下文，空授权范围不发检索。明确历史已生成内容政策，不能承诺收回用户已经获知的信息。 |
| 18 | 重复知识库与 Agent 风险 | **明确存在。** PMS `pms_knowledge_*` 与 AI1 `ai1_knowledge*` 各有 CRUD/权限/存储及 UI，RAGFlow 会形成第三个处理域。推荐 PMS 候选权威、AI1 检索入口适配、RAGFlow 唯一处理引擎；同一 AI1 Agent/Session 作对话权威，不把 RAGFlow 内置对话当第二套企业产品。 |
| 19 | 路线主要风险 | 缺正式 AI1/PMS DDL及取得授权、默认未装配、定制 preview BOM 与废弃 API、前端 TS FAIL、六个菜单路径不匹配（FE 报告）、企业权限未闭环、外部引擎 ACL/一致性未核实、长执行及副作用恢复、真实模型/供应商运行未验。详 §6/7。 |
| 20 | 开发前需做的决策 | 所有者确认四类清单、候选版本/维护策略、PMS 复用边界、真实 schema 来源/使用授权、RAGFlow 固定版本及部署、隔离/跨企业共享与对象 ACL 语义、文档生命周期、Run/Step/事件/审批/恢复、业务系统首期范围、类型检查与测试验收门禁。T00 不作最终冻结。 |

## 4. RAGFlow 文档与本地源证据的结合

外部参考（已读取官方页面，仅辅助适配可行性，不替代对实际源码及固定版本运行的审查）：RAGFlow 官方 HTTP API 参考 <https://ragflow.io/docs/http_api_reference> 明示为 DEV 文档；相关段落 `Parse documents`、`Ingest documents`、`Retrieve chunks` 证实文档处理与 Dataset/Document 范围、检索及重排参数存在于该参考版本。官方数据集介绍 <https://ragflow.io/docs/v1.0.0/dataset_overview> 明示为 1.0.0 版本。同一项目尚未确定所用引擎版本；接口名称、状态、引用字段和过滤行为必须绑定实际部署版本，不能假定固定边界和企业 ACL 自动成立。没有调用 RAGFlow 实例。

对本地真实实现的改造候选：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/tool/knowledge/AiKnowledgeSearchToolProvider.java:90-194` → `service/knowledge/search/AiKnowledgeSearchServiceImpl.java`，原索引 `service/knowledge/index/AiKnowledgeIndexServiceImpl.java:352-477`；现有 SimpleVectorStore 及可选 Docling/ES 仅为旧生产候选，采用 RAGFlow 后停止同版本文档的并行全量处理。只保留业务需要的抽象、模型选择、引用展示和受控检索诊断。业务库及文档权威以 `yudao-module-pms/.../service/kb` 的实际协作/授权链作首选评估。业务索引同步、有效发布状态、历史源、权限范围及结果复核独立持久化语义，不依赖引擎元数据承担企业身份权威。若目标版本无法满足授权范围和隔离要求，则调整隔离部署或不准入，不能仅过滤最终答案。

知识图谱、Wiki、知识质量：没有在当前本地 AI1/PMS 发现完整独立业务链。上述 RAGFlow 1.0.0 Dataset Overview 的 `Dataset Page Overview` 确实列出 Wiki、Navigation、Graph 的 Artifacts 入口，但该段不证明具体生成、更新、企业权限或质量验收效果。由后来选定的固定 RAGFlow 版本提供并验证处理能力为先，业务只补企业可见性、来源证据、审核和发布。不能据文档提前承诺全部目标，亦不自行重写算法。

## 5. 数据库设计原则（不冻结表）

- 首选以当前 compose MySQL 8.4 + Redis 7.4 声明作为正常隔离验证候选；不声称九种 SQL 方言业务表/查询等价。数据库最终选型 T01 确认。
- 复用原 schema 的身份、租户、角色、部门、文件表、Mapper 基础、审计/软删除约定；业务实体隔离遵循统一上下文，独立明确外部缓存/索引/事件作用域。
- 获取原厂对应 AI1/PMS 的正式建表及升级基线，核对授权和实际目标数据库。不能将 H2 fixture、菜单 INSERT、DO 或临时建表推测当生产部署。已读取官方 AI 功能开启指南 <https://doc.iocoder.cn/ai/build/> §1–2，说明模块启用和 SQL 导入要求，但其所列仍为旧 `ai_` 前缀，并附有使用条件，不是本地 `ai1_` 生产 schema 的有效证据。官方 PMS 功能开启指南 <https://doc.iocoder.cn/pms/build/> §2 亦说明 SQL 需单独取得且附使用条件，文档明确列 16 张知识中心表，与本地 PMS `kb` DO 数量相符，但未获取其生产字段和索引脚本。两份限制附件均未下载，未推定使用权。产品所有者须取得与当前版本相符且有使用授权的脚本。
- 业务主数据和原件由业务域单一管理；引擎按有效文档版本存处理投影；保持逻辑关联、索引对账、状态语义和引用来源。业务事务不能假装与远端索引/工具事务原子一致。
- 持久 Run/Step/事件与消息要明确不同职责、事件序列、终态、恢复及外部副作用；历史证据和审计不可任意覆盖。具体表、字段、物理索引、URL、消息协议、保留期及迁移方案留到产品审核之后。

## 6. 风险与优先验证门槛

| 门槛 | 等级 | 源证据/实测 | 关闭标准（待批准后实施） |
|---|---|---|---|
| G01 生产 DDL/权利来源 | P0 | AI1 主初始化缺 37 张映射表，PMS 主初始化亦无知识 DDL；测试 fixture 不是生产证据；官方旧指引版本不匹配 | 获取经授权匹配基线的生产 DDL/迁移，核对表/字段/约束/菜单与当前实现；在隔离环境验证正常初始化。 |
| G02 运行装配、类型、菜单 | P0 | 根与 server AI1/PMS 依赖注释；AI、PMS 独立编译通过，前端 build PASS，但 ts:check FAIL，六个菜单路径差异 | 按目标装配确定模块、profile、生产依赖脚本，补类型生成/校验契约和菜单映射，正常启动与页面联调。未在 T00 修复。 |
| G03 身份与 ACL | P0 | TEN/PER、KB-41~47；当前 tenant+owner+PMS 协作授权不同，目标企业授权未贯通 | 明确成员、企业/部门上下文、资源授权决策、撤销及历史政策；所有数据/文件/检索/模型上下文按有效授权控制；在隔离环境正常业务验收。 |
| G04 目标引擎 | P0 | KB-51 Adapter 不存在；不存在本地 RAGFlow 固定版本/运行证据 | 确认版本/部署拓扑、接口契约、授权范围和模型组合、复杂文档准确性、处理与删除/撤权对账、引用定位。 |
| G05 AI 运行及依赖风险 | P1 | 定制 preview BOM 已编译，deprecated APIs 警告；模型/MCP 实际环境未测 | 确认维护与版本锁定、正常模型能力、工具调用、计量、失败/停止语义；禁用无业务需求的高风险功能。 |
| G06 可靠业务执行 | P1 | SSE-25~45、AG-31/32/36；存在 Redis TTL 续传及终态修复，不是耐久业务执行 | 业务 Run/Step/事件/恢复语义与队列容量、跨节点与正常授权检查闭合；操作状态未知必须显式，不盲重试。 |
| G07 企业集成治理 | P1 | MCP-18/22/23/29/32/33；统一工具、审批及 Java Adapter 缺失 | 明确目标系统 API、只读/写边界、身份/权限、参数校验、审计及确认、业务幂等、外部回执语义。 |
| G08 性能与成本 | P2（上线前根据目标调整） | 生产包有大 chunk 警告；模型用量但无费用账务；真实容量未测 | 目标并发/延迟/索引质量/成本预算及观测口径，真实环境验证，不先自造重复基础能力。 |

## 7. 进入 T01 的前提与待审核事项

T00 的关闭条件是源码审查、证据文档、已授权的构建/测试记录和诚实缺口，不要求所有生产门槛在 T00 被修复。产品所有者需先审核 `REUSE-CATALOG.md` 的四类，确认是否接受 JDK25 候选、PMS 业务知识域候选及 AI1 复用、RAGFlow 单引擎责任、独立业务任务层的建议。后续 T01 按目标需求及真实源证据开展需求与架构设计，并对 §6 每项决策和验证门禁分阶段管理；在确认前不开始业务开发，不启用/替换模块，不生成正式业务 API/数据库结构，不发布产品。
