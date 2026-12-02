# REQUIREMENTS-BACKLOG — 分期需求待办清单

状态为计划，所有业务实现均 NOT_STARTED / NOT_VERIFIED；T00 现成基础的源码/局部测试不等于 StarCore 需求完成。需求定义、优先级、来源与验收以 PRODUCT-REQUIREMENTS.md 为唯一权威。T01 已允许文档，不允许开始 T02。本表为分期候选，Q21 等未确定。

每阶段通过前置阶段批准和必要证据门禁后才能进入；同阶段的关键显式依赖先完成设计/验证。不把外部合同缺失当作所有不相关功能的阻塞。技术债与新功能分开；各行引用 AC-需求ID（T01-ACCEPTANCE-PLAN.md）。

## T02 — 技术准入及独立数据库/接口设计评审（尚未授权）；取得匹配DDL授权、固定版本和概念模型，技术异常不以业务设计代替

拟纳入 7 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| KB-014 | P0 | PROPOSED | 推荐 PMS 作为唯一业务知识权威域，复用成员/内容协作、目录标签/回收；不并行双业务库 | TECH-002 | NOT_STARTED | AC-KB-014 |
| TECH-001 | P0 | REQUIRED | 固定实际基线 JDK25/Boot4.1.2/定制 Spring AI；复用评估与生产技术候选审批，不擅自降级 | 阶段进入门禁 | NOT_STARTED | AC-TECH-001 |
| TECH-002 | P0 | REQUIRED | 取得与当前 AI1/PMS 基线匹配且有使用权的生产 DDL 与迁移来源，fixture 不替代生产 | 阶段进入门禁 | NOT_STARTED | AC-TECH-002 |
| TECH-003 | P0 | REQUIRED | 明确 AI1/PMS 模块装配、数据库依赖和六处菜单路径差异的处理边界；本轮不启用 | TECH-002 | NOT_STARTED | AC-TECH-003 |
| TECH-004 | P0 | REQUIRED | 前端 16,892 条 TS 诊断的证据、根因分类、修复计划及强制 ts:check 门禁 | 阶段进入门禁 | NOT_STARTED | AC-TECH-004 |
| TECH-005 | P0 | REQUIRED | RAGFlow 可选版本研究、候选固定 tag/commit、版本化 API/依赖证据及技术验证计划，部署/ACL未证实时不放行 | 阶段进入门禁 | NOT_STARTED | AC-TECH-005 |
| TECH-006 | P0 | REQUIRED | 明确隔离验证环境、数据库与 Redis/文件/模型服务条件、许可及备份恢复；真实运行证据独立 | 阶段进入门禁 | NOT_STARTED | AC-TECH-006 |

## T03 — 组织成员与资源授权基础

拟纳入 12 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| ENT-001 | P0 | REQUIRED | 集团主数据及多个独立企业主体管理，集团本身不授予知识读权 | 阶段进入门禁 | NOT_STARTED | AC-ENT-001 |
| ENT-002 | P0 | REQUIRED | 明确企业主体与底层 tenant 隔离域的关系及有效状态 | ENT-001 | NOT_STARTED | AC-ENT-002 |
| ENT-003 | P0 | REQUIRED | 单一人员身份可拥有多个独立企业成员关系，账号与成员职责分离 | ENT-002 | NOT_STARTED | AC-ENT-003 |
| ENT-004 | P1 | REQUIRED | 企业内多级部门树管理，归属受企业边界限制 | 阶段进入门禁 | NOT_STARTED | AC-ENT-004 |
| ENT-005 | P0 | REQUIRED | 成员可同时加入多个本企业部门；主部门与多归属分开 | ENT-003, ENT-004 | NOT_STARTED | AC-ENT-005 |
| ENT-006 | P0 | REQUIRED | 企业成员关联企业角色，支持入职、退出、停用、角色变更与有效期 | ENT-003 | NOT_STARTED | AC-ENT-006 |
| ENT-007 | P0 | REQUIRED | 安全企业切换由服务端验证有效成员，清理/隔离原上下文中的业务缓存和会话入口 | ENT-003, SEC-001 | NOT_STARTED | AC-ENT-007 |
| ENT-008 | P1 | REQUIRED | 多部门上下文选择与有效授权范围清晰展示 | ENT-005 | NOT_STARTED | AC-ENT-008 |
| ENT-009 | P0 | REQUIRED | 七类角色可分派管理与使用权限，平台管理员职责与企业数据访问独立 | 阶段进入门禁 | NOT_STARTED | AC-ENT-009 |
| ENT-010 | P0 | PROPOSED | 推荐一企业一主隔离域、集团多企业、统一人员标识和独立成员关系；保留法律合规约束 | 阶段进入门禁 | NOT_STARTED | AC-ENT-010 |
| SEC-001 | P0 | REQUIRED | 服务端认证并解析有效身份、租户、企业成员、部门与角色；请求来源不得代替授权 | 阶段进入门禁 | NOT_STARTED | AC-SEC-001 |
| SEC-002 | P0 | REQUIRED | 功能 RBAC 与资源 ACL 分层，企业/部门/角色/个人作为授权主体，动作分别治理 | SEC-001, ENT-006 | NOT_STARTED | AC-SEC-002 |

## T04 — 唯一知识业务域、版本与显式分享

拟纳入 14 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| SEC-003 | P0 | REQUIRED | 知识空间、库及文档级授权，层次继承、显式限制和冲突规则明确且默认拒绝不明确范围 | SEC-002, KB-001, KB-002 | NOT_STARTED | AC-SEC-003 |
| SEC-004 | P0 | CONFIRMED | ADR-001：集团下属企业默认隔离；集团关系不自动赋权。跨企业知识共享必须有资源所有方、接收企业、授权范围、有效期、授权状态的明确记录；支持撤销、审计和失效传播；未授权或状态不明默认拒绝 | SEC-002, SEC-003, ENT-001 | NOT_STARTED | AC-SEC-004 |
| SEC-007 | P0 | REQUIRED | 原件/预览/下载、文档元数据、索引处理结果和历史引用遵循业务授权 | SEC-003, KB-004, KB-006 | NOT_STARTED | AC-SEC-007 |
| KB-001 | P1 | REQUIRED | 企业知识空间承载业务组织范围与成员，支持多个空间及多个库 | ENT-002, SEC-002, KB-014 | NOT_STARTED | AC-KB-001 |
| KB-002 | P1 | REQUIRED | 知识库创建/编辑/删除、分类、列表、独立业务状态 | KB-001 | NOT_STARTED | AC-KB-002 |
| KB-003 | P1 | REQUIRED | 文件夹层级、文档目录、移动归档与标签；支持复用 PMS 管理交互 | KB-002 | NOT_STARTED | AC-KB-003 |
| KB-004 | P1 | REQUIRED | 文档单/批量导入：PDF、Word、Excel、PPT、TXT、Markdown、图片及必要元数据，复用原件服务 | KB-002 | NOT_STARTED | AC-KB-004 |
| KB-005 | P1 | REQUIRED | 文档预览、搜索、元数据和可授权下载；搜索与 RAG 检索区分 | 阶段进入门禁 | NOT_STARTED | AC-KB-005 |
| KB-006 | P0 | REQUIRED | 文档版本与来源历史，保留业务文档身份、版本、原件、当前有效版本及引擎投影关系 | KB-004 | NOT_STARTED | AC-KB-006 |
| KB-007 | P0 | REQUIRED | 文档密级、适用企业/部门/授权范围与业务可见性 | 阶段进入门禁 | NOT_STARTED | AC-KB-007 |
| KB-008 | P0 | REQUIRED | 文档审核，明确申请、审核决策、拒绝/重审和记录；候选复用 BPM 而非复制审批基础 | KB-006, KB-007 | NOT_STARTED | AC-KB-008 |
| KB-009 | P0 | REQUIRED | 发布、撤回、过期、归档业务生命周期与 RAGFlow 处理状态正交 | KB-008 | NOT_STARTED | AC-KB-009 |
| KB-010 | P1 | REQUIRED | 回收站、恢复和经授权清理；与业务版本、原件保留和索引删除协调 | KB-009 | NOT_STARTED | AC-KB-010 |
| KB-011 | P0 | REQUIRED | 库成员、文档授权和企业/部门共享管理入口；集团共享遵循 SEC-004 | SEC-003, SEC-004 | NOT_STARTED | AC-KB-011 |

## T05 — 统一RAGFlow Adapter 与受权检索

拟纳入 17 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| SEC-005 | P0 | CONFIRMED | ADR-002：统一 RAGFlow 服务，普通企业不默认独立实例；StarCore 掌握企业身份、文档所有权和 ACL；Adapter 按服务端授权构造范围并对结果再次复核；未授权内容不进入模型上下文；引擎非最终授权权威 | SEC-004, RAG-001, RAG-011, RAG-012 | NOT_STARTED | AC-SEC-005 |
| SEC-006 | P0 | REQUIRED | 授权变更传播到检索范围、索引任务、引用、文件访问、活动 Run 与缓存；新动作按当前有效授权复核 | SEC-004, SEC-005, RAG-014 | NOT_STARTED | AC-SEC-006 |
| KB-012 | P1 | REQUIRED | 知识版本处理失败、重复导入、状态异常的质量复核和管理面板 | RAG-006 | NOT_STARTED | AC-KB-012 |
| RAG-001 | P0 | REQUIRED | 统一服务下业务知识库到 Dataset 的确定映射及隔离边界；具体粒度按固定版本验证 | TECH-005, KB-002, SEC-004 | NOT_STARTED | AC-RAG-001 |
| RAG-002 | P0 | REQUIRED | 已登记业务文档版本与外部 Document 映射、受权上传及接收处理任务 | RAG-001, KB-006 | NOT_STARTED | AC-RAG-002 |
| RAG-003 | P1 | REQUIRED | RAGFlow 为唯一生产解析引擎，任务投递与状态采集与业务权威分离 | RAG-002 | NOT_STARTED | AC-RAG-003 |
| RAG-004 | P1 | REQUIRED | 支持 OCR、复杂文档分块与格式能力，质量以真实选定版本样本文档验证 | RAG-003 | NOT_STARTED | AC-RAG-004 |
| RAG-005 | P1 | REQUIRED | RAGFlow Embedding、向量/关键词索引及模型组合配置，避免业务中台重复引擎 | RAG-003 | NOT_STARTED | AC-RAG-005 |
| RAG-006 | P1 | REQUIRED | 采集解析/索引任务进度、成功、失败、未知，区分外部与业务状态 | RAG-003 | NOT_STARTED | AC-RAG-006 |
| RAG-007 | P1 | REQUIRED | 授权文档重新解析、配置变更后的重处理与版本绑定 | RAG-006 | NOT_STARTED | AC-RAG-007 |
| RAG-008 | P0 | REQUIRED | 删除或失效后的外部投影清理/对账，业务层即时阻断无效文档，物理删除状态单独确认 | KB-009, RAG-002 | NOT_STARTED | AC-RAG-008 |
| RAG-009 | P1 | REQUIRED | 统一业务检索接口经 Adapter 使用引擎召回、返回结果与来源；无结果和失败区别 | RAG-011, RAG-012, RAG-005 | NOT_STARTED | AC-RAG-009 |
| RAG-010 | P1 | REQUIRED | 多库联合、混合检索与 Reranker；分数语义及多模型一致性按版本实证 | RAG-009 | NOT_STARTED | AC-RAG-010 |
| RAG-011 | P0 | REQUIRED | Adapter 只使用服务端已决授权范围；目标版本实际 Dataset/Document 限定行为须核验 | RAG-001, SEC-003, SEC-004 | NOT_STARTED | AC-RAG-011 |
| RAG-012 | P0 | REQUIRED | 结果业务权限复核，未授权、来源不明或失效结果不进入任何模型上下文 | RAG-011, RAG-002 | NOT_STARTED | AC-RAG-012 |
| RAG-013 | P0 | REQUIRED | 引用源 ID、业务版本、定位信息与历史证据映射，显示按当前访问规则 | RAG-012, KB-006 | NOT_STARTED | AC-RAG-013 |
| RAG-014 | P0 | REQUIRED | 索引任务失败重试/幂等、目标与实际状态对账、外部漂移与授权失效治理 | RAG-002, RAG-006, RAG-008 | NOT_STARTED | AC-RAG-014 |

## T06 — AI1 复用、路由与 Run/Step、流式和用量

拟纳入 27 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| SEC-008 | P0 | REQUIRED | 业务工具及模型调用由服务端检查主体、动作、对象、数据使用范围；模型分类不得授予权限 | 阶段进入门禁 | NOT_STARTED | AC-SEC-008 |
| SEC-009 | P0 | REQUIRED | 密钥、外部连接凭据及模型配置按最小访问权限治理；界面/日志脱敏、服务端持有凭证 | 阶段进入门禁 | NOT_STARTED | AC-SEC-009 |
| SEC-010 | P0 | REQUIRED | 身份、授权、知识状态、检索、工具、审批、运行、费用等业务审计与敏感字段控制 | 阶段进入门禁 | NOT_STARTED | AC-SEC-010 |
| AI-001 | P1 | REQUIRED | 自然语言意图分类：制度知识、实时业务、混合分析、未知等 | 阶段进入门禁 | NOT_STARTED | AC-AI-001 |
| AI-002 | P1 | REQUIRED | 领域及业务实体识别，财务、人事、采购、销售、项目、技术等可配置 | 阶段进入门禁 | NOT_STARTED | AC-AI-002 |
| AI-003 | P0 | REQUIRED | 规则+Spring AI 结构化分类建议与服务端授权的确定性约束结合 | SEC-001, SEC-002, AI-001, AI-002 | NOT_STARTED | AC-AI-003 |
| AI-004 | P1 | REQUIRED | 领域、路由置信度、多库路由、数据源路由和可解释候选 | AI-003, RAG-009 | NOT_STARTED | AC-AI-004 |
| AI-005 | P1 | REQUIRED | 模糊问题多轮澄清、未知意图/无结果/无权限/失败的区别 | AI-001, AI-002 | NOT_STARTED | AC-AI-005 |
| AI-007 | P1 | REQUIRED | 保留 AI1 Agent CRUD、Model/ChatClient/ChatModel、Session/Message/Memory、ToolCallback、MCP Client 与已有基础对话 | TECH-003 | NOT_STARTED | AC-AI-007 |
| AI-008 | P0 | REQUIRED | 企业、部门、知识库、业务领域与综合分析助手配置/发布/使用授权，区分模板和有效配置 | AI-007, SEC-002 | NOT_STARTED | AC-AI-008 |
| AI-009 | P1 | REQUIRED | 供应商、多模型、Embedding/Reranker/模型参数配置及模型切换 | AI-007, SEC-009 | NOT_STARTED | AC-AI-009 |
| AI-010 | P1 | REQUIRED | Prompt 管理、版本、审批发布、回滚及运行版本绑定 | AI-008 | NOT_STARTED | AC-AI-010 |
| AI-011 | P1 | REQUIRED | 多轮上下文、历史/记忆管理和模型上下文预算；按有效成员、企业与授权隔离 | AI-008, ENT-007 | NOT_STARTED | AC-AI-011 |
| AI-012 | P0 | REQUIRED | 回答依据、引用展示与实时数据来源元信息，区分事实、计算、推断、未知 | RAG-013, AI-004 | NOT_STARTED | AC-AI-012 |
| RUN-001 | P0 | REQUIRED | 独立业务 Run 生命周期、Run ID、授权上下文、发起者与 Session/Message 关联 | AI-007, SEC-001 | NOT_STARTED | AC-RUN-001 |
| RUN-002 | P0 | REQUIRED | Step ID、顺序/依赖、类型、输入输出、开始/结束、异常及状态；支持知识、工具、解析和汇总等任务类型 | RUN-001 | NOT_STARTED | AC-RUN-002 |
| RUN-003 | P0 | REQUIRED | 复用 AI1 Redis worker、会话结果流、ChatClient 和停止/续传基础；业务层不重写底层 | RUN-001, AI-007 | NOT_STARTED | AC-RUN-003 |
| RUN-004 | P0 | REQUIRED | 业务事件、执行及输入/输出证据的耐久记录，顺序与引用相连；Redis TTL 不是永久审计 | RUN-002 | NOT_STARTED | AC-RUN-004 |
| RUN-005 | P0 | REQUIRED | 检查点、失败恢复和异常重试，保留已经完成的记录，未知副作用状态不得盲目重复 | RUN-004 | NOT_STARTED | AC-RUN-005 |
| RUN-006 | P0 | REQUIRED | 停止生成、取消待执行步骤、运行恢复与外部提交/补偿区分 | RUN-002, RUN-003 | NOT_STARTED | AC-RUN-006 |
| RUN-008 | P1 | REQUIRED | 独立执行查询、执行日志/历史、失败原因、引用和部分结果 | RUN-004 | NOT_STARTED | AC-RUN-008 |
| RUN-009 | P1 | PROPOSED | 推荐一轮普通回复对应一个 Run，支持明确授权的独立/多步骤业务任务，避免预设复杂多 Agent 协作 | RUN-001 | NOT_STARTED | AC-RUN-009 |
| EVT-001 | P1 | REQUIRED | 实时 SSE 域事件展示 Run/Step 开始、结束、失败、文本增量、引用、完成、异常和心跳 | RUN-002, RUN-004 | NOT_STARTED | AC-EVT-001 |
| EVT-002 | P0 | REQUIRED | 事件 ID、序列、重复/缺口处理；耐久记录与传输游标职责明确 | RUN-004 | NOT_STARTED | AC-EVT-002 |
| EVT-003 | P0 | REQUIRED | 连接/订阅、重连和回放受当前企业/资源/Run 有效权限约束；撤权停止有关推送 | SEC-006, RUN-001, EVT-002 | NOT_STARTED | AC-EVT-003 |
| EVT-004 | P1 | REQUIRED | 复用 AI1 流式客户端、SseEmitter、Redis 结果流与通用通知基础；分离通用通知与业务事件 | RUN-003 | NOT_STARTED | AC-EVT-004 |
| COST-001 | P1 | REQUIRED | 复用模型 Token 用量与请求日志，区分实报、未知和估计 | AI-007 | NOT_STARTED | AC-COST-001 |

## T07 — 业务 Adapter/Tools 和按需 MCP

拟纳入 11 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| AI-006 | P1 | REQUIRED | 实时结构化业务查询、多个业务系统汇总及综合分析 | AI-004, TOOL-001 | NOT_STARTED | AC-AI-006 |
| RUN-007 | P0 | REQUIRED | 人工确认、审批等待、批准/拒绝/失效及恢复时授权复查 | RUN-002, SEC-008 | NOT_STARTED | AC-RUN-007 |
| TOOL-001 | P1 | REQUIRED | ERP 只读查询 Adapter 与 Tools：按实际企业 API 合同提供预算、销售、采购、订单、成本等授权查询 | TOOL-003, TOOL-004, TOOL-009 | NOT_STARTED | AC-TOOL-001 |
| TOOL-002 | P1 | REQUIRED | CRM、MES、WMS、OA、财务/项目等按实际合同新增 Java Adapter，复用同一管理/调用契约 | TOOL-003, TOOL-004, TOOL-009 | NOT_STARTED | AC-TOOL-002 |
| TOOL-003 | P0 | REQUIRED | 统一业务 Tool 注册、版本、能力、权限、输入/输出、数据源及助手绑定 | SEC-008, AI-008 | NOT_STARTED | AC-TOOL-003 |
| TOOL-004 | P0 | REQUIRED | 参数 Schema 与业务规则、单位和数据范围在服务端核验；连接配置及凭证最小化 | SEC-008, SEC-009, TOOL-003 | NOT_STARTED | AC-TOOL-004 |
| TOOL-005 | P0 | REQUIRED | 对有副作用业务工具明确操作分级、确认与审批、幂等、外部回执、补偿/未知状态 | TOOL-004, RUN-007 | NOT_STARTED | AC-TOOL-005 |
| TOOL-006 | P1 | REQUIRED | 复用 MCP Client、Streamable HTTP、ToolCallback、工具发现和日志，治理受控连接 | AI-007, SEC-009 | NOT_STARTED | AC-TOOL-006 |
| TOOL-007 | P1 | REQUIRED | 仅确有外部 Agent 需求时建立受控 MCP Server，调用同一 Java Adapter，协议与业务授权分离 | TOOL-003, TOOL-004, TOOL-006 | NOT_STARTED | AC-TOOL-007 |
| TOOL-008 | P0 | REQUIRED | 外部调用超时、异常、限流、连接失效和数据不完整明确，调用审计与业务回执 | TOOL-003, RUN-004 | NOT_STARTED | AC-TOOL-008 |
| TOOL-009 | P1 | PROPOSED | 首期以无副作用的真实只读接口为优先，写操作按逐项所有者批准与业务合同进入后续范围 | 阶段进入门禁 | NOT_STARTED | AC-TOOL-009 |

## T08 — 整合前端工作台与成本治理

拟纳入 10 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| EVT-005 | P1 | REQUIRED | Markdown/代码/表格/增量展示、打字机、滚动、引用和停止/异常状态体验 | EVT-001, EVT-003 | NOT_STARTED | AC-EVT-005 |
| FE-001 | P1 | REQUIRED | 企业工作台、企业/多部门切换、有效角色与可用功能可见，复用现有 Vue3 系统组件 | ENT-007, ENT-008 | NOT_STARTED | AC-FE-001 |
| FE-002 | P1 | REQUIRED | 知识管理中心、空间/库/文档/版本/审核/ACL/处理状态 UI，优先复用 PMS 页面和上传 | KB-009, KB-011, KB-012 | NOT_STARTED | AC-FE-002 |
| FE-003 | P1 | REQUIRED | AI 助手配置、发布、使用、工具与 Prompt 管理、对话及历史 UI | AI-008, AI-010, AI-011 | NOT_STARTED | AC-FE-003 |
| FE-004 | P1 | REQUIRED | AI 执行时间线、实时步骤、引文、工具详情、确认窗口及执行历史 | EVT-001, EVT-003, RUN-007 | NOT_STARTED | AC-FE-004 |
| FE-005 | P1 | REQUIRED | 模型与 Token/费用统计管理页及可访问范围 | AI-009, COST-003 | NOT_STARTED | AC-FE-005 |
| FE-006 | P1 | REQUIRED | 响应式页面、错误/空/加载/等待状态、历史和引用的可访问交互；避免敏感信息显示 | FE-001 | NOT_STARTED | AC-FE-006 |
| COST-002 | P1 | REQUIRED | 厂商价格版本、币种、计量单位、模型费率与费用计算凭据，区分预估与真实计费 | COST-001 | NOT_STARTED | AC-COST-002 |
| COST-003 | P1 | REQUIRED | 企业、部门、助手、模型和任务成本归属、统计及预算治理 | COST-002 | NOT_STARTED | AC-COST-003 |
| COST-004 | P1 | PROPOSED | 预算提醒及限制、成本审批和多币种费用口径按所有者批准的实际预算政策 | COST-003 | NOT_STARTED | AC-COST-004 |

## T09 — 知识治理、运维、性能和生产放行

拟纳入 4 个需求；详见 DEVELOPMENT-ROADMAP.md 的进入/退出和回退门禁。

| 需求 ID | 优先级 | 需求决定状态 | 功能工作项 | 关键前置（另需阶段门禁） | 实施状态 | 验收编号 |
|---|---|---|---|---|---|---|
| SEC-011 | P0 | REQUIRED | 所有关键读写/外部边界、缓存/异步、工作台、留存和恢复的隔离需在授权环境验证，缺失 evidence 不准真实企业接入 | 阶段进入门禁 | NOT_STARTED | AC-SEC-011 |
| KB-013 | P2 | REQUIRED | 知识质量检查、Wiki、知识图谱/导航等治理成果；权限和来源/发布约束一致 | RAG-013, SEC-011 | NOT_STARTED | AC-KB-013 |
| TECH-007 | P1 | REQUIRED | 运维、版本升级、日志监控、备份恢复及依赖/供应商兼容治理 | TECH-006 | NOT_STARTED | AC-TECH-007 |
| TECH-008 | P1 | REQUIRED | 性能、并发、容量、失败与知识检索质量验收边界，遵循真实负载和成本目标 | TECH-006, SEC-011 | NOT_STARTED | AC-TECH-008 |

## 分期统计

| 阶段 | 数量 | 说明 |
|---|---:|---|
| T02 | 7 | 未授权实施 |
| T03 | 12 | 未授权实施 |
| T04 | 14 | 未授权实施 |
| T05 | 17 | 未授权实施 |
| T06 | 27 | 未授权实施 |
| T07 | 11 | 未授权实施 |
| T08 | 10 | 未授权实施 |
| T09 | 4 | 未授权实施 |
| 合计 | 102 | 唯一 ID |

只按经所有者确认的当前阶段开展后续工作；变更需求经 ADR/Open Questions/Traceability 同步，不能在未评审时自动推进。
