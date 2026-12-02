# PRODUCT-REQUIREMENTS — T01 产品需求基线（审核稿）

产品：星核企业 AI 知识平台 / StarCore Enterprise AI / `wangbin-enterprise-ai`。本文件是本轮唯一需求定义源；派生 backlog、traceability、验收计划按下表 ID 引用，不另定义需求。T01 已获准编制文档；未获准 T02、部署、生产库或代码实施。

## 1. 产品范围、目标与判定语言

产品为企业内部授权知识与业务能力的自然语言工作台。知识性问题使用业务授权范围内的 RAGFlow 检索；实时经营数字、库存、订单、预算实际值使用授权 Java Adapter/Tools，必要时联合两者，不能用索引中的旧数据冒充实时系统事实。目标覆盖集团、企业、租户、人员及组织、知识治理、Agent/路由、业务执行与实时体验、外部系统集成、审计和费用。首期交付边界及外部系统连接顺序待所有者选定；后续路线图不删除总体目标。

状态：`CONFIRMED` = 所有者明确追加确认的 ADR 强制规则；`REQUIRED` = 任务书明确要求的产品能力或工程门禁，细节仍可待确认；`PROPOSED` = 为满足目标提出的可评审规则，未获所有者批准。状态均非实现或运行 PASS。P0=不可缺失的权限、完整性、可用性或前置门禁；P1=目标业务功能；P2=可分期扩展/质量优化（最终目标保留）。`T02` 及以后是拟议实施阶段，不授权开始。每行“验收”是将来获授权后应取得的可观察事实，不是已执行测试。来源 `T01 §4.x/5.x/8` 指用户任务书；`ADR-001/002` 指本轮产品追加指令；证据 `AG/KB/SSE/MCP/TEN/PER/FE/A/B/C/D/TV` 对应 `../source-audit/` 专项明细和 `REUSE-CATALOG`/测试报告，范围符号仅引用，不表示所有功能已实现。所有文档中关于实现、实际数据、部署的事实受 `T00-FINAL-REVIEW.md` 和技术验证门禁约束。

## 2. 角色与业务工作场景

角色矩阵见 [TENANT-AND-ORGANIZATION-DESIGN.md](TENANT-AND-ORGANIZATION-DESIGN.md)、[SECURITY-AND-ACL-DESIGN.md](SECURITY-AND-ACL-DESIGN.md)。角色是能力分配模板而非永久权限；可组合但每个动作由有效成员身份、授权资源及权限判断。集团超级管理员、企业管理员、部门管理员、知识库管理员、普通员工、AI 助手管理员、系统运维管理员七类均需覆盖知识、企业、部门、助手、工具、执行记录、审批、费用与模型访问。平台运维与企业业务权限不混同。

| 场景 | 推荐业务路由 | 数据和回答边界 |
|---|---|---|
| 公司今年财务预算、部门预算、超预算项目 | 结构化财务/ERP Tools | 指定会计期间、企业、部门、币种、预算口径与更新时间；无授权/无业务接口不可猜测 |
| 最低库存、客户近期订单、本月销售 | ERP/WMS/CRM 只读 Tools | 必要澄清产品/客户/时间、单位、范围；真实源、时间和筛选结果，可解释空结果 |
| 项目成本与利润 | 项目/财务/ERP 联合 Tools，必要时检索制度 | 分辨成本时点、收入确认、币种、权限、计算依据；未取得的输入显式缺失 |
| 企业制度报告 | PMS 业务域授权 + RAGFlow | 仅当前有效发布文档版本，引用原文来源与适用范围；多库联合时保留各来源 |
| 混合问题或语义含糊 | 意图分类+实体识别+澄清，再按授权路由 | 不让模型决定权限，不向模型注入不授权候选；识别失败或数据不足明确说明 |

## 3. 原子需求清单

表列：ID / 优先级 / 需求状态 / 拟阶段 / 需求及边界 / 来源与 T00 证据 / 可观察验收标准 / 主责设计文档。设计文档均位于本目录。全部 ID 唯一，不因跨模块引用重复计数。

| ID | 优先级 | 状态 | 拟阶段 | 需求与边界 | 来源与证据 | 验收标准（未来） | 主责文档 |
|---|---|---|---|---|---|---|---|
| ENT-001 | P0 | REQUIRED | T03 | 集团主数据及多个独立企业主体管理，集团本身不授予知识读权 | T01 §4.2；TEN-12；C-01；ADR-001 | 两集团及各多个企业能独立管理，不因集团关系获得内容权限 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-002 | P0 | REQUIRED | T03 | 明确企业主体与底层 tenant 隔离域的关系及有效状态 | T01 §4.2；TEN-01/03/07/12；A-01 | 企业/隔离域映射可确定；失效或不明确上下文拒绝业务访问 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-003 | P0 | REQUIRED | T03 | 单一人员身份可拥有多个独立企业成员关系，账号与成员职责分离 | T01 §4.2；TEN-14；C-01 | 同一人员可合法进入两个成员身份，退出一方不影响另一方的有效授权 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-004 | P1 | REQUIRED | T03 | 企业内多级部门树管理，归属受企业边界限制 | T01 §4.2；TEN-13；A-02 | 部门新增/变更/停用受本企业权限，组织树不混入其他企业 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-005 | P0 | REQUIRED | T03 | 成员可同时加入多个本企业部门；主部门与多归属分开 | T01 §4.2；TEN-15；C-02 | 一成员两部门且有效范围依已批准规则计算，移除一部门即时影响范围 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-006 | P0 | REQUIRED | T03 | 企业成员关联企业角色，支持入职、退出、停用、角色变更与有效期 | T01 §4.1/4.2；PER-01/02/06；B-01/02 | 成员或角色失效后新业务操作不再获授权，事件留审计 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-007 | P0 | REQUIRED | T03 | 安全企业切换由服务端验证有效成员，清理/隔离原上下文中的业务缓存和会话入口 | T01 §4.2/4.8；TEN-06/16；FE-18 | 切换前后上下文独立；原企业未授权数据、历史和活动任务不可在新上下文显示 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-008 | P1 | REQUIRED | T03 | 多部门上下文选择与有效授权范围清晰展示 | T01 §4.8；FE-19；C-02 | 选择合法部门或授权集合时列表和操作范围一致；无资格上下文拒绝 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-009 | P0 | REQUIRED | T03 | 七类角色可分派管理与使用权限，平台管理员职责与企业数据访问独立 | T01 §4.1；PER-01~06；TEN-11 | 有角色矩阵、已授权读/管/审批/成本动作符合矩阵；无自动隐式读权 | TENANT-AND-ORGANIZATION-DESIGN.md |
| ENT-010 | P0 | PROPOSED | T03 | 推荐一企业一主隔离域、集团多企业、统一人员标识和独立成员关系；保留法律合规约束 | T01 §4.2；TEN-12/14；Q04/Q05 | 领域模型、生命周期及合法例外经所有者确认；依据模型校验关系唯一性 | TENANT-AND-ORGANIZATION-DESIGN.md |
| SEC-001 | P0 | REQUIRED | T03 | 服务端认证并解析有效身份、租户、企业成员、部门与角色；请求来源不得代替授权 | T01 §4.1/4.2/5.4；TEN-04/05/07；PER-04 | 缺失或无效身份/上下文时拒绝，正常授权访问可通过且留决策证据 | SECURITY-AND-ACL-DESIGN.md |
| SEC-002 | P0 | REQUIRED | T03 | 功能 RBAC 与资源 ACL 分层，企业/部门/角色/个人作为授权主体，动作分别治理 | T01 §1/4.3；PER-03~09 | 同一角色对不同资源的授权结果可不同，符合已审批动作矩阵 | SECURITY-AND-ACL-DESIGN.md |
| SEC-003 | P0 | REQUIRED | T04 | 知识空间、库及文档级授权，层次继承、显式限制和冲突规则明确且默认拒绝不明确范围 | T01 §4.3/5.4；PER-09/10/12；B-05 | 多层权限决策确定且可解释；无有效资源授权不返回原件、处理内容或引用 | SECURITY-AND-ACL-DESIGN.md |
| SEC-004 | P0 | CONFIRMED | T04 | ADR-001：集团下属企业默认隔离；集团关系不自动赋权。跨企业知识共享必须有资源所有方、接收企业、授权范围、有效期、授权状态的明确记录；支持撤销、审计和失效传播；未授权或状态不明默认拒绝 | ADR-001；TEN-09/12；PER-11/13；C-03 | 对同集团、未授权/不明确/过期/撤销的正常业务请求拒绝访问；有效记录仅开放其明确范围且授予/撤销均可审计 | SECURITY-AND-ACL-DESIGN.md |
| SEC-005 | P0 | CONFIRMED | T05 | ADR-002：统一 RAGFlow 服务，普通企业不默认独立实例；StarCore 掌握企业身份、文档所有权和 ACL；Adapter 按服务端授权构造范围并对结果再次复核；未授权内容不进入模型上下文；引擎非最终授权权威 | ADR-002；PER-14/16；KB-44/51；C-05 | 已固定版本能证明请求限于授权范围、结果复核和失效约束；未证实则阻断生产，不能用最终答案过滤取代 | SECURITY-AND-ACL-DESIGN.md |
| SEC-006 | P0 | REQUIRED | T05 | 授权变更传播到检索范围、索引任务、引用、文件访问、活动 Run 与缓存；新动作按当前有效授权复核 | T01 §4.4/5.4；PER-13/14/15；ADR-001/002 | 撤销之后受影响的请求和后续执行不再返回对象；传播证据与失败阻断可查，不承诺回收用户已经获知的信息 | SECURITY-AND-ACL-DESIGN.md |
| SEC-007 | P0 | REQUIRED | T04 | 原件/预览/下载、文档元数据、索引处理结果和历史引用遵循业务授权 | T01 §4.3/4.4；KB-12/14/37/46；B-10 | 访问源、文件和引用时检查一致业务授权；过期/撤销后符合确认策略 | SECURITY-AND-ACL-DESIGN.md |
| SEC-008 | P0 | REQUIRED | T06 | 业务工具及模型调用由服务端检查主体、动作、对象、数据使用范围；模型分类不得授予权限 | T01 §4.5/4.6/5.5；AG-26；MCP-09/21 | 即使助手配置或建议范围较宽，实际调用仅按当前业务授权；未知范围拒绝 | SECURITY-AND-ACL-DESIGN.md |
| SEC-009 | P0 | REQUIRED | T06 | 密钥、外部连接凭据及模型配置按最小访问权限治理；界面/日志脱敏、服务端持有凭证 | T01 §1/5.5；MCP-10/26；B-14 | 普通员工看不到凭据；配置和轮换操作授权且有审计，必要凭据缺失时功能不可用但不泄漏 | SECURITY-AND-ACL-DESIGN.md |
| SEC-010 | P0 | REQUIRED | T06 | 身份、授权、知识状态、检索、工具、审批、运行、费用等业务审计与敏感字段控制 | T01 §1/4.7；AG-27；MCP-23；C-12 | 能按相关主体/资源/Run 追溯决策和操作；授权审计人可见所需记录，不暴露原始敏感值 | SECURITY-AND-ACL-DESIGN.md |
| SEC-011 | P0 | REQUIRED | T09 | 所有关键读写/外部边界、缓存/异步、工作台、留存和恢复的隔离需在授权环境验证，缺失 evidence 不准真实企业接入 | T01 §8 P0-04；PER-17；TV-11/12 | 预先确认的正常授权/拒绝契约、失效传播与引用范围证据完整，任何安全门禁未闭合不批准相关上线 | SECURITY-AND-ACL-DESIGN.md |
| KB-001 | P1 | REQUIRED | T04 | 企业知识空间承载业务组织范围与成员，支持多个空间及多个库 | T01 §4.3；KB-01/06/07；B-03 | 企业可管理多空间及库，列表/管理范围与成员授权一致 | KNOWLEDGE-ARCHITECTURE.md |
| KB-002 | P1 | REQUIRED | T04 | 知识库创建/编辑/删除、分类、列表、独立业务状态 | T01 §4.3；KB-01~04/09~11；A-09 | 权限内 CRUD、分类与搜索可用；不把处理状态写成业务发布状态 | KNOWLEDGE-ARCHITECTURE.md |
| KB-003 | P1 | REQUIRED | T04 | 文件夹层级、文档目录、移动归档与标签；支持复用 PMS 管理交互 | T01 §4.3；KB-15/48/49；A-09 | 目录/标签操作保持企业/库约束，历史版本引用仍能追溯 | KNOWLEDGE-ARCHITECTURE.md |
| KB-004 | P1 | REQUIRED | T04 | 文档单/批量导入：PDF、Word、Excel、PPT、TXT、Markdown、图片及必要元数据，复用原件服务 | T01 §4.3/4.4 与 T00 产品目标；KB-12~19；D-04 | 常见文件可登记且返回每项处理结果；不支持格式/失败显式报告，不重复登记业务原件 | KNOWLEDGE-ARCHITECTURE.md |
| KB-005 | P1 | REQUIRED | T04 | 文档预览、搜索、元数据和可授权下载；搜索与 RAG 检索区分 | T01 §4.3；KB-15/28；A-09 | 用户看见其有权文档，可按目录/分类/标签搜索；原件下载受当前授权 | KNOWLEDGE-ARCHITECTURE.md |
| KB-006 | P0 | REQUIRED | T04 | 文档版本与来源历史，保留业务文档身份、版本、原件、当前有效版本及引擎投影关系 | T01 §4.3/4.4；KB-26；C-04 | 更新生成可区分版本；历史来源可定位；未发布新版本不覆盖当前有效知识 | KNOWLEDGE-ARCHITECTURE.md |
| KB-007 | P0 | REQUIRED | T04 | 文档密级、适用企业/部门/授权范围与业务可见性 | T01 §4.3；KB-41~44；B-05 | 不同密级在授权范围内处理/检索/展示，未知密级按确认政策拒绝或待审 | KNOWLEDGE-ARCHITECTURE.md |
| KB-008 | P0 | REQUIRED | T04 | 文档审核，明确申请、审核决策、拒绝/重审和记录；候选复用 BPM 而非复制审批基础 | T01 §4.3；KB-27；B-13/C-04 | 一次版本审核留下人员、决定与时间；拒绝不进入正式知识，不能以解析成功作审核 | KNOWLEDGE-ARCHITECTURE.md |
| KB-009 | P0 | REQUIRED | T04 | 发布、撤回、过期、归档业务生命周期与 RAGFlow 处理状态正交 | T01 §4.3；KB-25/45/46；C-04 | 只允许有效已发布可检索版本；未成功处理不能冒充在线，撤回/过期立即按业务策略失效 | KNOWLEDGE-ARCHITECTURE.md |
| KB-010 | P1 | REQUIRED | T04 | 回收站、恢复和经授权清理；与业务版本、原件保留和索引删除协调 | T01 §4.3；KB-03/23/45；A-09 | 回收后不参与当前检索，恢复重新受审核与处理规则约束，删除/引用保留可查 | KNOWLEDGE-ARCHITECTURE.md |
| KB-011 | P0 | REQUIRED | T04 | 库成员、文档授权和企业/部门共享管理入口；集团共享遵循 SEC-004 | T01 §4.3；KB-05/08/43/46；PER-08/10 | 明确授权主体、范围、状态和操作级权限；有效结果反映统一 ACL | KNOWLEDGE-ARCHITECTURE.md |
| KB-012 | P1 | REQUIRED | T05 | 知识版本处理失败、重复导入、状态异常的质量复核和管理面板 | T01 §4.3/4.4；KB-13/24/25；B-04 | 每文档显示质量/索引状态与错误类别，管理员可按权限处理重试、复核和发布 | KNOWLEDGE-ARCHITECTURE.md |
| KB-013 | P2 | REQUIRED | T09 | 知识质量检查、Wiki、知识图谱/导航等治理成果；权限和来源/发布约束一致 | T01 §4.3 与 T00 产品目标；C-14 | 目标引擎版本验证支持的能力有来源、有效范围、人工审核与发布规则；不支持的能力不得冒充已实现 | KNOWLEDGE-ARCHITECTURE.md |
| KB-014 | P0 | PROPOSED | T02 | 推荐 PMS 作为唯一业务知识权威域，复用成员/内容协作、目录标签/回收；不并行双业务库 | T01 §4.3/8 P0-05；KB-48~52；A-09/B-03；Q06 | 所有者批准权威域和复用范围，生产 DDL/许可通过前不启用；每份文档仅有一个业务所有权记录 | KNOWLEDGE-ARCHITECTURE.md |
| RAG-001 | P0 | REQUIRED | T05 | 统一服务下业务知识库到 Dataset 的确定映射及隔离边界；具体粒度按固定版本验证 | T01 §4.4；ADR-002；KB-51 | 映射可唯一追溯业务所有方及候选 Dataset，证实范围符合 ACL 才准生产 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-002 | P0 | REQUIRED | T05 | 已登记业务文档版本与外部 Document 映射、受权上传及接收处理任务 | T01 §4.4；KB-13/26/51 | 一次业务版本登记对应可追踪外部投影，重复操作不制造第二业务权威，失败保留待对账 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-003 | P1 | REQUIRED | T05 | RAGFlow 为唯一生产解析引擎，任务投递与状态采集与业务权威分离 | T01 §4.4/8 P0-05；KB-16~19/50；D-10 | 解析状态由引擎证据反映，旧 AI1 对同生产版本不重复索引 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-004 | P1 | REQUIRED | T05 | 支持 OCR、复杂文档分块与格式能力，质量以真实选定版本样本文档验证 | T01 §4.4；KB-16~20 | 各承诺格式的解析/分块能输出可追踪内容；低质量和异常明确报告 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-005 | P1 | REQUIRED | T05 | RAGFlow Embedding、向量/关键词索引及模型组合配置，避免业务中台重复引擎 | T01 §4.4；KB-21/22/29~32；D-10 | 固定模型配置与索引状态可对账；变更有重新处理策略，旧生产投影受控 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-006 | P1 | REQUIRED | T05 | 采集解析/索引任务进度、成功、失败、未知，区分外部与业务状态 | T01 §4.4；KB-24/25；B-04 | 状态和最后观察时间可见；外部超时/未知不报告为处理完成 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-007 | P1 | REQUIRED | T05 | 授权文档重新解析、配置变更后的重处理与版本绑定 | T01 §4.4；KB-24/35；B-04 | 重新处理动作可追溯次数/范围及结果；当前版本可见性不因任务失败误改变 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-008 | P0 | REQUIRED | T05 | 删除或失效后的外部投影清理/对账，业务层即时阻断无效文档，物理删除状态单独确认 | T01 §4.4；KB-23/45/46；SEC-004/005 | 删除/撤回后不可将文档用于新回答；外部清理尚未确认时记录待处理并受控重试 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-009 | P1 | REQUIRED | T05 | 统一业务检索接口经 Adapter 使用引擎召回、返回结果与来源；无结果和失败区别 | T01 §4.4；KB-28/34/35；B-06 | 有权正常查询返回相关授权结果；无结果不编造知识，错误有明确状态 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-010 | P1 | REQUIRED | T05 | 多库联合、混合检索与 Reranker；分数语义及多模型一致性按版本实证 | T01 §4.4/4.5；KB-31~39 | 在授权范围内多库召回保留来源，排序/阈值依据验证；异构分数不作无依据比较 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-011 | P0 | REQUIRED | T05 | Adapter 只使用服务端已决授权范围；目标版本实际 Dataset/Document 限定行为须核验 | T01 §4.4；ADR-002；PER-14/16；SEC-005 | 空/不明范围不检索，选定版本在正常授权契约中的范围有证据；不足时阻断或采用经验证安全范围 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-012 | P0 | REQUIRED | T05 | 结果业务权限复核，未授权、来源不明或失效结果不进入任何模型上下文 | T01 §4.4；ADR-002；KB-44/46；SEC-005/006 | 每个可用于回答的结果能关联有效授权文档版本；缺映射或权限不明确拒绝使用 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-013 | P0 | REQUIRED | T05 | 引用源 ID、业务版本、定位信息与历史证据映射，显示按当前访问规则 | T01 §4.4；KB-37；SSE-43；C-10 | 回答能定位实际使用的版本/来源；无法定位或失效显式标注或不显示，不替换成其他版本 | RAGFLOW-INTEGRATION-DESIGN.md |
| RAG-014 | P0 | REQUIRED | T05 | 索引任务失败重试/幂等、目标与实际状态对账、外部漂移与授权失效治理 | T01 §4.4；KB-45/51；C-05 | 状态漂移可发现和修复；未知状态不得冒充成功；旧/撤权数据不得用于新执行 | RAGFLOW-INTEGRATION-DESIGN.md |
| AI-001 | P1 | REQUIRED | T06 | 自然语言意图分类：制度知识、实时业务、混合分析、未知等 | T01 §4.5；C-06 | 代表性问题按语义得到合理类型；错误/不确定进入澄清或拒答，不用关键词唯一决定 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-002 | P1 | REQUIRED | T06 | 领域及业务实体识别，财务、人事、采购、销售、项目、技术等可配置 | T01 §4.5；C-06 | 同义表达、混合领域可产生候选及必要实体；缺条件不臆造 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-003 | P0 | REQUIRED | T06 | 规则+Spring AI 结构化分类建议与服务端授权的确定性约束结合 | T01 §4.5；AG-14/15/24；SEC-008 | 分类输出可校验，模型无授权决策权；非法/未知分类安全降级 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-004 | P1 | REQUIRED | T06 | 领域、路由置信度、多库路由、数据源路由和可解释候选 | T01 §4.5；KB-38/39；C-06 | 支持授权多个库/外部数据源的选择及依据；不认可无证据的置信度为真实准确率 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-005 | P1 | REQUIRED | T06 | 模糊问题多轮澄清、未知意图/无结果/无权限/失败的区别 | T01 §4.5；AG-18；C-06 | 时间、对象、口径缺失时向用户提出必要条件；无权或不可用时不透露未授权信息 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-006 | P1 | REQUIRED | T07 | 实时结构化业务查询、多个业务系统汇总及综合分析 | T01 §1/4.5；MCP-33；C-11 | 销售/库存/预算等返回真实系统数据及时间口径；综合分析标明各输入依据和缺失 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-007 | P1 | REQUIRED | T06 | 保留 AI1 Agent CRUD、Model/ChatClient/ChatModel、Session/Message/Memory、ToolCallback、MCP Client 与已有基础对话 | T01 §4.6；AG-01~04/14~23；D-06/07/08/09 | 不新增同类通用框架，现有基础流程在按批准装配后正常运行 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-008 | P0 | REQUIRED | T06 | 企业、部门、知识库、业务领域与综合分析助手配置/发布/使用授权，区分模板和有效配置 | T01 §4.6；AG-05/09/10/12/13；B-07 | 助手发布及使用受角色和资源权限，用户只见可用助手，运行只消费被授权配置 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-009 | P1 | REQUIRED | T06 | 供应商、多模型、Embedding/Reranker/模型参数配置及模型切换 | T01 §4.6 与 T00 目标；AG-11/15/21；A-05 | 有权管理员管理固定模型及能力/参数；缺模型或不兼容时明确失败，不静默切换越界 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-010 | P1 | REQUIRED | T06 | Prompt 管理、版本、审批发布、回滚及运行版本绑定 | T01 §4.6；AG-40；B-09/C-07 | 同一 Run 可追溯使用的 Prompt 版本；变更不改写历史，发布受权 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-011 | P1 | REQUIRED | T06 | 多轮上下文、历史/记忆管理和模型上下文预算；按有效成员、企业与授权隔离 | T01 §4.6；AG-16~22；B-08 | 同一业务上下文多轮有效；切换或撤权时历史/记忆符合明确策略；预算超限可控 | AI-AGENT-AND-ROUTING-DESIGN.md |
| AI-012 | P0 | REQUIRED | T06 | 回答依据、引用展示与实时数据来源元信息，区分事实、计算、推断、未知 | T01 §1/4.4/4.5；AG-20；KB-37；C-10 | 业务报告/问答可追溯所用许可来源和数据时点；无依据的事实不伪造 | AI-AGENT-AND-ROUTING-DESIGN.md |
| RUN-001 | P0 | REQUIRED | T06 | 独立业务 Run 生命周期、Run ID、授权上下文、发起者与 Session/Message 关联 | T01 §4.7；AG-31；SSE-34/41/47；C-08 | 可区分消息与业务任务状态；任务有唯一身份与终态，语义可查询 | AI-RUN-STEP-DESIGN.md |
| RUN-002 | P0 | REQUIRED | T06 | Step ID、顺序/依赖、类型、输入输出、开始/结束、异常及状态；支持知识、工具、解析和汇总等任务类型 | T01 §4.7；AG-30/31/35；SSE-26~28/42 | 多步骤运行可观测实际执行和结果；失败/跳过/未知分别标识，不假装完成 | AI-RUN-STEP-DESIGN.md |
| RUN-003 | P0 | REQUIRED | T06 | 复用 AI1 Redis worker、会话结果流、ChatClient 和停止/续传基础；业务层不重写底层 | T01 §4.7；AG-04；SSE-22~24/37/45；D-07 | 单回复仍走现有基础运行；Run/Step 增量与现有消息兼容，无第二套通用聊天队列 | AI-RUN-STEP-DESIGN.md |
| RUN-004 | P0 | REQUIRED | T06 | 业务事件、执行及输入/输出证据的耐久记录，顺序与引用相连；Redis TTL 不是永久审计 | T01 §4.7；SSE-36/38/47；C-09 | 数据库/耐久存储可查询已提交业务事件与状态，过期结果流不导致审计丢失 | AI-RUN-STEP-DESIGN.md |
| RUN-005 | P0 | REQUIRED | T06 | 检查点、失败恢复和异常重试，保留已经完成的记录，未知副作用状态不得盲目重复 | T01 §4.7；AG-32/36；SSE-44/45；C-09 | 正常失败恢复按已批准任务类型和检查点进行；未知外部结果进入确认/对账 | AI-RUN-STEP-DESIGN.md |
| RUN-006 | P0 | REQUIRED | T06 | 停止生成、取消待执行步骤、运行恢复与外部提交/补偿区分 | T01 §4.7；SSE-22/46；AG-37；C-08 | 用户停止后状态和部分回答一致，已提交业务操作不误称撤销，后续处理按回执 | AI-RUN-STEP-DESIGN.md |
| RUN-007 | P0 | REQUIRED | T07 | 人工确认、审批等待、批准/拒绝/失效及恢复时授权复查 | T01 §4.7；AG-28/33；MCP-22 | 高风险策略要求的操作没有有效审批不能执行；审批状态与 Run/Step 证据关联 | AI-RUN-STEP-DESIGN.md |
| RUN-008 | P1 | REQUIRED | T06 | 独立执行查询、执行日志/历史、失败原因、引用和部分结果 | T01 §1/4.7/4.8；SSE-39~46 | 有权限用户能查历史步骤、结果和原因；无关成员不可见，敏感内容脱敏 | AI-RUN-STEP-DESIGN.md |
| RUN-009 | P1 | PROPOSED | T06 | 推荐一轮普通回复对应一个 Run，支持明确授权的独立/多步骤业务任务，避免预设复杂多 Agent 协作 | T01 §4.7；AG-34；Q13 | 所有者批准 Run 与消息基数、后台执行和恢复语义后，按选定契约验收 | AI-RUN-STEP-DESIGN.md |
| EVT-001 | P1 | REQUIRED | T06 | 实时 SSE 域事件展示 Run/Step 开始、结束、失败、文本增量、引用、完成、异常和心跳 | T01 §4.7/4.8；SSE-14~35；B-12 | 前端按顺序显示实际步骤和增量，不生成虚假步骤；业务状态与最终查询一致 | SSE-EVENT-ARCHITECTURE.md |
| EVT-002 | P0 | REQUIRED | T06 | 事件 ID、序列、重复/缺口处理；耐久记录与传输游标职责明确 | T01 §4.7；SSE-35/36/38 | 重复交付不制造第二个业务步骤；缺口显示恢复状态并从权威记录补齐 | SSE-EVENT-ARCHITECTURE.md |
| EVT-003 | P0 | REQUIRED | T06 | 连接/订阅、重连和回放受当前企业/资源/Run 有效权限约束；撤权停止有关推送 | T01 §4.7/5.6；SSE-37/38；PER-15；SEC-006 | 合法重连在有效范围恢复记录；权限失效时不显示后续受限信息 | SSE-EVENT-ARCHITECTURE.md |
| EVT-004 | P1 | REQUIRED | T06 | 复用 AI1 流式客户端、SseEmitter、Redis 结果流与通用通知基础；分离通用通知与业务事件 | T01 §5.1/5.6；SSE-01~13/17；D-05/07/11 | 不重复连接/编码框架；普通通知和执行流职责明确且可独立运行 | SSE-EVENT-ARCHITECTURE.md |
| EVT-005 | P1 | REQUIRED | T08 | Markdown/代码/表格/增量展示、打字机、滚动、引用和停止/异常状态体验 | T01 §4.8；SSE-18/19/20/22；FE-03~08 | 长回复/取消/重连后界面与权威消息一致，引用位置可打开授权来源；不依赖前端授权 | SSE-EVENT-ARCHITECTURE.md |
| TOOL-001 | P1 | REQUIRED | T07 | ERP 只读查询 Adapter 与 Tools：按实际企业 API 合同提供预算、销售、采购、订单、成本等授权查询 | T01 §1/4.5/5.5；MCP-24/33；C-11 | 有权用户能查一个已批准真实接口，结果有来源/时间/口径；缺合同明确阻断 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-002 | P1 | REQUIRED | T07 | CRM、MES、WMS、OA、财务/项目等按实际合同新增 Java Adapter，复用同一管理/调用契约 | T01 §1/5.5；MCP-28~33 | 不复制 ERP 代码或直接信任工具输入；各系统按独立合同验证授权与输出 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-003 | P0 | REQUIRED | T07 | 统一业务 Tool 注册、版本、能力、权限、输入/输出、数据源及助手绑定 | T01 §4.6/5.5；MCP-18~21；B-15 | 仅经发布和授权的工具可被运行，版本和实际调用关联，未知工具不进入任务 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-004 | P0 | REQUIRED | T07 | 参数 Schema 与业务规则、单位和数据范围在服务端核验；连接配置及凭证最小化 | T01 §5.5；MCP-09/26/29；SEC-008/009 | 正常授权参数得到类型化结果；缺业务条件提示澄清，未获授权或无合同的调用拒绝 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-005 | P0 | REQUIRED | T07 | 对有副作用业务工具明确操作分级、确认与审批、幂等、外部回执、补偿/未知状态 | T01 §4.7/5.5；MCP-22/23/31/32；C-12 | 只读和写动作区分；未经确认/授权不执行高风险动作；未知回执按对账而非盲重试 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-006 | P1 | REQUIRED | T07 | 复用 MCP Client、Streamable HTTP、ToolCallback、工具发现和日志，治理受控连接 | T01 §4.6/5.5；MCP-01~14/16；A-12/D-09 | 已批准连接与工具列表按授权可管理；外部配置异常明确失败且不暴露凭据 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-007 | P1 | REQUIRED | T07 | 仅确有外部 Agent 需求时建立受控 MCP Server，调用同一 Java Adapter，协议与业务授权分离 | T01 §5.5；MCP-02/10/11；C-12 | 若启用，外部身份认证、授权、审计完整且与内部 Adapter 一致；未批准则保持不开放 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-008 | P0 | REQUIRED | T07 | 外部调用超时、异常、限流、连接失效和数据不完整明确，调用审计与业务回执 | T01 §4.7/5.5；MCP-12/13/23/30~32 | 服务不可用时返回明确不可得，不编造实时数字；调用的授权范围、结果、耗时可查 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| TOOL-009 | P1 | PROPOSED | T07 | 首期以无副作用的真实只读接口为优先，写操作按逐项所有者批准与业务合同进入后续范围 | T01 §1/4.7/5.5；Q14；MCP-22/33 | 首期接口清单和读写白名单经所有者批准；缺授权接口合同不接入 | ENTERPRISE-TOOLS-AND-MCP-DESIGN.md |
| FE-001 | P1 | REQUIRED | T08 | 企业工作台、企业/多部门切换、有效角色与可用功能可见，复用现有 Vue3 系统组件 | T01 §4.8；FE-18~20 | 用户清楚当前企业/部门身份与可用页面，切换后数据视图对应有效上下文 | MODULE-BOUNDARY.md |
| FE-002 | P1 | REQUIRED | T08 | 知识管理中心、空间/库/文档/版本/审核/ACL/处理状态 UI，优先复用 PMS 页面和上传 | T01 §4.8；FE-09~11；KB-48/49 | 管理者可按权限完成完整业务流程，业务与处理状态分别展示 | MODULE-BOUNDARY.md |
| FE-003 | P1 | REQUIRED | T08 | AI 助手配置、发布、使用、工具与 Prompt 管理、对话及历史 UI | T01 §4.8；FE-01~08/13~16 | 符合角色的用户可选择助手、多轮交互并查看有权历史，无需第二套基础聊天组件 | MODULE-BOUNDARY.md |
| FE-004 | P1 | REQUIRED | T08 | AI 执行时间线、实时步骤、引文、工具详情、确认窗口及执行历史 | T01 §4.8；FE-02/03/08/16；SSE-25~46 | 前端由真实业务事件/状态驱动，显示失败/等待/终止/恢复，确认操作可验证关联 | SSE-EVENT-ARCHITECTURE.md |
| FE-005 | P1 | REQUIRED | T08 | 模型与 Token/费用统计管理页及可访问范围 | T01 §4.8；FE-12/17；AG-38/39 | 管理者依授权管理模型或查看成本维度，普通员工不越范围 | MODULE-BOUNDARY.md |
| FE-006 | P1 | REQUIRED | T08 | 响应式页面、错误/空/加载/等待状态、历史和引用的可访问交互；避免敏感信息显示 | T01 §4.8；FE-02/08/20 | 关键页面正常输入、缺失、失败、权限拒绝时都有明确且可理解状态 | MODULE-BOUNDARY.md |
| COST-001 | P1 | REQUIRED | T06 | 复用模型 Token 用量与请求日志，区分实报、未知和估计 | T01 §1/8 P1-03；AG-38；A-08；TV-05 | 每请求记录可追踪模型与实际回执，缺用量为未知而非零或臆造 | MODULE-BOUNDARY.md |
| COST-002 | P1 | REQUIRED | T08 | 厂商价格版本、币种、计量单位、模型费率与费用计算凭据，区分预估与真实计费 | T01 §1/8 P1-03；AG-39；C-13 | 同一用量按明确有效价目可复算；无价格/回执只显示未知或标记估算 | MODULE-BOUNDARY.md |
| COST-003 | P1 | REQUIRED | T08 | 企业、部门、助手、模型和任务成本归属、统计及预算治理 | T01 §1/8 P1-03；FE-17；B-17 | 按授权维度查看统计、来源和预算状态；预算策略及缺失规则经确认 | MODULE-BOUNDARY.md |
| COST-004 | P1 | PROPOSED | T08 | 预算提醒及限制、成本审批和多币种费用口径按所有者批准的实际预算政策 | T01 §8 P1-03；Q16；C-13 | 明确告警/硬限制、权责、结算和未知成本处理；不将 Token 直接当费用 | MODULE-BOUNDARY.md |
| TECH-001 | P0 | REQUIRED | T02 | 固定实际基线 JDK25/Boot4.1.2/定制 Spring AI；复用评估与生产技术候选审批，不擅自降级 | T01 §2/8 P0-01；SOURCE-BASELINE-REPORT；TV-03~05 | 选定支持发行商和依赖版本，确认兼容、维护和回退路线及所有者批准 | TECHNICAL-BASELINE-OPTIONS.md |
| TECH-002 | P0 | REQUIRED | T02 | 取得与当前 AI1/PMS 基线匹配且有使用权的生产 DDL 与迁移来源，fixture 不替代生产 | T01 §8 P0-02；DATABASE-API-AUDIT；TV-11 | 可验证版本、授权与迁移完整性后才准正式数据库设计/实施；未取得则 BLOCKED | TECHNICAL-BASELINE-OPTIONS.md |
| TECH-003 | P0 | REQUIRED | T02 | 明确 AI1/PMS 模块装配、数据库依赖和六处菜单路径差异的处理边界；本轮不启用 | T01 §8；FE 报告；TV-05/13 | 后续经批准装配与实际数据库、菜单、前端接口一致，正常启动/页面验证 | TECHNICAL-BASELINE-OPTIONS.md |
| TECH-004 | P0 | REQUIRED | T02 | 前端 16,892 条 TS 诊断的证据、根因分类、修复计划及强制 ts:check 门禁 | T01 §4.8/8 P1-02；TV-08/10 | 复现基线并按原因逐类处理，原生 `ts:check` 通过；不以生产构建或禁用校验代替 | TECHNICAL-BASELINE-OPTIONS.md |
| TECH-005 | P0 | REQUIRED | T02 | RAGFlow 可选版本研究、候选固定 tag/commit、版本化 API/依赖证据及技术验证计划，部署/ACL未证实时不放行 | T01 §4.4/8 P0-03；KB-51；ADR-002 | 有可追溯候选版本、接口和部署前置证据；实际引擎能力与目标契约通过后才准生产 | RAGFLOW-INTEGRATION-DESIGN.md |
| TECH-006 | P0 | REQUIRED | T02 | 明确隔离验证环境、数据库与 Redis/文件/模型服务条件、许可及备份恢复；真实运行证据独立 | T01 §5/8；TV-11/12 | 环境与版本、权限、数据范围和后续正常验收方式清楚；缺外部服务不伪造结果 | TECHNICAL-BASELINE-OPTIONS.md |
| TECH-007 | P1 | REQUIRED | T09 | 运维、版本升级、日志监控、备份恢复及依赖/供应商兼容治理 | T01 §5/8；TV-03~13；B-18 | 有可复核的升级/回滚、监控与数据恢复证据，非同版本行为单独验证 | TECHNICAL-BASELINE-OPTIONS.md |
| TECH-008 | P1 | REQUIRED | T09 | 性能、并发、容量、失败与知识检索质量验收边界，遵循真实负载和成本目标 | T01 §5/8；SSE-48/50；TV-09 | 经批准指标和实际受控运行观测有记录，缺目标或证据不得保证吞吐、延迟、质量和成本 | TECHNICAL-BASELINE-OPTIONS.md |

## 4. 明确排除与待确认

- T01 不编写 Java/Vue/数据库/API 或测试代码，不改 POM、不启用模块、不部署、不调用真实业务/模型，不生成候选包。文档中的数据对象、过程、内部契约、验收表达均概念级设计；具体物理表、字段类型、正式 API/实现留 T02 及以后逐阶段批准。
- 已确认：SEC-004 / ADR-001、SEC-005 / ADR-002；不得重新列为开放问题或将技术待验证误当作方向不确定。RAGFlow 是唯一生产 RAG 引擎（任务书），原 AI1 索引不双写；StarCore 权威身份文档和 ACL；安全不满足则阻断相关上线，不擅自改成普通企业多实例。
- 未确认的决策见 [OPEN-QUESTIONS.md](OPEN-QUESTIONS.md)，明确问题与事实缺口区别，不能自动批准。各模块实现尚未开始，已存在的基础能力由 T00 证据标注；本文件的验收标准不是实现或运行结果。
