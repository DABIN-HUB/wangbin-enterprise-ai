# 多租户与权限防御性静态源码审查

> StarCore Enterprise AI · T00-SOURCE-AUDIT · 第六阶段（任务书第八节）

## 1. 审查基线与边界

- 后端：`F:/ideaWorkSpace/wangbin-enterprise-ai`，分支 `docs/t00-source-audit`，HEAD `d957cce0acec0d61e370a554de6ff415ca7bdf5c`。
- 前端：`F:/ideaWorkSpace/wangbin-enterprise-ai-web`，分支 `main`，HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`。
- 审查日期：2026-12-02（本地日期）。以实际工作树为证据，版本基线见同目录 `SOURCE-BASELINE-REPORT.md`。
- 范围：System、Tenant/Security/DataPermission/MyBatis/Redis starter、AI1 知识检索与会话、PMS 知识协作权限、关联前端及 SQL、已有测试源码。未逐行审计所有可选业务模块、所有 SQL 方言或第三方实现。
- 本次只进行防御性静态控制覆盖审查。没有启动服务、连接数据库或 Redis、访问外部系统、执行测试或构造越权请求；未实施攻击验证、未修改源码、配置和数据库。运行时安全结论一律为 **NOT_TESTED**。
- `完整实现`：在列出的既有需求范围内找到源代码实现及必要调用链；不代表运行通过。`部分实现`：具备基础机制，但未覆盖目标企业场景或全链路未闭合。`未实现`：在本次相关源码范围内未找到目标能力的独立实现。`未验证`：静态材料不足以作出判断。缺口的表述是防御性设计与验收要求，并非已经验证的可利用漏洞。

**装配边界尤其重要：** 根 `pom.xml:16,31,35` 与 `yudao-server/pom.xml:26,107,149` 表明 System 已纳入默认装配，而 `yudao-module-ai1-springai`、`yudao-module-pms` 有源码但对应模块和 Server 依赖目前处于注释状态。`yudao-server/src/main/resources/application.yaml:387-395` 的基线配置启用租户能力；不能由此断定实际启动 profile 或环境覆盖后的设置。AI1/PMS 的下述结论是可选模块源码能力，而非默认运行现状。

### 1.1 证据路径约定

为降低重复长路径，正文以以下路径前缀 + 后续文件相对路径 + 源码行号定位。所有前缀均以相应 Git 工作区根目录为基准。

| 前缀 | 实际路径 |
|---|---|
| T | `yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/` |
| S | `yudao-framework/yudao-spring-boot-starter-security/src/main/java/cn/iocoder/yudao/framework/security/` |
| D | `yudao-framework/yudao-spring-boot-starter-biz-data-permission/src/main/java/cn/iocoder/yudao/framework/datapermission/` |
| C | `yudao-framework/yudao-common/src/main/java/cn/iocoder/yudao/framework/common/` |
| Y | `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/` |
| AI | `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/` |
| PMS | `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/` |
| FE | 前端仓库根目录 |
| SQL | `sql/mysql/ruoyi-vue-pro.sql` |
| AI-SQL | `yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql` |
| PMS-SQL | `yudao-module-pms/src/test/resources/sql/create_tables.sql` |

## 2. 多租户能力明细（TEN）

| ID | 实现状态 | 审查项 | 实际控制与证据 | 适配判断 |
|---|---|---|---|---|
| TEN-01 | 完整实现 | 租户主数据及管理 | Y `dal/dataobject/tenant/TenantDO.java:29-87`；`controller/admin/tenant/TenantController.java:80-132`；`service/tenant/TenantServiceImpl.java:100-160`；SQL:10026-10043 | 保留租户管理作为隔离域基础设施 |
| TEN-02 | 完整实现 | 租户套餐 | Y `dal/dataobject/tenant/TenantPackageDO.java:27-28`；`controller/admin/tenant/TenantPackageController.java:37-87`；`service/tenant/TenantPackageServiceImpl.java:54,117`；SQL:10060-10072 | 套餐是一组功能菜单及管理配置，不是知识 ACL |
| TEN-03 | 完整实现 | 租户状态及有效期 | Y `service/tenant/TenantServiceImpl.java:84-95`；T `core/security/TenantSecurityWebFilter.java:86-110`；`core/service/TenantFrameworkServiceImpl.java:43-70` | 已有状态门禁；变更传播时效另行验证 |
| TEN-04 | 完整实现 | 请求租户上下文 | T `core/context/TenantContextHolder.java:16-65`；`core/web/TenantContextWebFilter.java:21-35`；C `enums/WebFilterOrderEnum.java:22-32` | 支持请求上下文设置、必需值获取和清理 |
| TEN-05 | 完整实现 | 租户登录/令牌绑定 | Y `service/auth/AdminAuthServiceImpl.java:83-115,228-238`；`service/oauth2/OAuth2TokenServiceImpl.java:145-153,254-274`；S `core/filter/TokenAuthenticationFilter.java:71-93`；T `core/security/TenantSecurityWebFilter.java:65-101` | 复用现有认证与租户一致性校验 |
| TEN-06 | 部分实现 | 租户/企业切换 | T `core/web/TenantVisitContextInterceptor.java:30-63`；FE `src/layout/components/TenantVisit/index.vue:26-44` | 已有专用管理访问机制，不等同于普通用户在多个企业成员身份间切换 |
| TEN-07 | 完整实现 | ORM SQL 租户拦截基础 | T `config/YudaoTenantAutoConfiguration.java:74-82`；`core/db/TenantDatabaseInterceptor.java:31-81`；`core/db/TenantBaseDO.java:14-19` | 已见 MyBatis Plus 真实装配；每张业务表、自定义 SQL、其他存储须另行纳入治理 |
| TEN-08 | 完整实现 | 例外机制及上下文恢复 | T `core/aop/TenantIgnoreAspect.java:29-55`；`core/util/TenantUtils.java:49-105`；`config/YudaoTenantAutoConfiguration.java:127-130` | 有全局数据及内部管理例外需求；严格审批最小范围，维护例外清单 |
| TEN-09 | 部分实现 | 跨租户管理访问 | T `core/web/TenantVisitContextInterceptor.java:30-63`；Y `service/tenant/TenantServiceImpl.java:194-215` | 已有内部租户管理能力；集团成员间受资源授权约束的查询不是同一业务能力 |
| TEN-10 | 完整实现 | 租户管理员 | Y `service/tenant/TenantServiceImpl.java:100-139,194-215`；`enums/permission/RoleCodeEnum.java:12-16` | 自动建立角色/用户、分配套餐菜单，套餐变化可同步权限 |
| TEN-11 | 完整实现 | 平台超级管理员 | Y `enums/permission/RoleCodeEnum.java:12-30`；`service/permission/PermissionServiceImpl.java:62-83`；`service/permission/RoleServiceImpl.java:234` | 平台管理职责与企业知识访问职责必须分开定义 |
| TEN-12 | 部分实现 | 企业与租户、集团结构 | Y `dal/dataobject/tenant/TenantDO.java:29-87`；SQL:10026-10043 | 租户有名称、联系方式及套餐；未见该模型表达集团—企业法人层级、法律主体和独立隔离域之间的关系 |
| TEN-13 | 完整实现 | 部门树及当前用户部门 | Y `dal/dataobject/dept/DeptDO.java:22-64`；`service/dept/DeptServiceImpl.java:50-101,283-289`；`dal/dataobject/user/AdminUserDO.java:29-62`；SQL:483-499,10174-10200 | 单租户内部树可复用 |
| TEN-14 | 未实现 | 一个人员关联多个企业的独立成员模型 | Y `dal/dataobject/user/AdminUserDO.java:29-62`；S `core/LoginUser.java:24-62`；SQL:10174-10200 | 现有用户是租户下账号；未见统一人员身份—企业成员—成员状态的独立关联。不应把管理访问当成员关系 |
| TEN-15 | 未实现 | 一名成员同时属于多个部门 | Y `dal/dataobject/user/AdminUserDO.java:55-62`；`service/permission/PermissionServiceImpl.java:287-328`；SQL:10174-10200 | 单 `deptId`，多 `postIds` 不是多部门；新增关系与数据范围语义需另行决策 |
| TEN-16 | 部分实现 | 缓存、异步、定时任务隔离 | T `core/redis/TenantRedisCacheManager.java:37-47`；`config/YudaoTenantAutoConfiguration.java:162-221`；`core/util/TenantUtils.java:49-89`；AI `service/session/runtime/AiSessionStreamRuntime.java:710,932-945` | 基础设施存在，缓存授权版本、外部索引、异步任务全链路隔离及撤销传播仍需验证/扩展 |

## 3. 实际租户控制链与数据模型

### 3.1 租户管理、认证与请求边界

正常认证与租户约束的静态链路：

```text
前端租户识别与登录 → AdminAuthServiceImpl.login / authenticate
  → 用户查询、密码与状态校验 → OAuth2TokenServiceImpl.createAccessToken
  → Token 中的租户归属
后续请求 → TenantContextWebFilter → Spring Security / TokenAuthenticationFilter
  → LoginUser → TenantSecurityWebFilter → Controller / Service
  → MyBatis Plus 租户与数据权限策略 → DB
请求结束 → 上下文清理
```

- **前端登录**：FE `src/views/Login/components/LoginForm.vue:215-265` 识别租户后发起登录，`src/utils/auth.ts:102-115` 保存租户选择，`src/config/axios/service.ts:83-89` 按配置附带租户上下文。浏览器保存的选择只能作为请求上下文输入，不能作为权限证据。
- **认证**：Y `service/auth/AdminAuthServiceImpl.java:83-115` 调用用户服务检查账号、密码、状态，`228-238` 创建令牌；Y `service/oauth2/OAuth2TokenServiceImpl.java:118-155,254-274` 有令牌查询、过期检查与租户关联；S `core/filter/TokenAuthenticationFilter.java:71-93` 把实际令牌身份转为 `LoginUser`。
- **顺序**：T `config/YudaoTenantAutoConfiguration.java:86-124` 注册租户上下文过滤器、安全过滤器及 MVC 拦截器；C `enums/WebFilterOrderEnum.java:22-32` 明确租户上下文在先、租户安全校验位于 Spring Security 之后；T `core/security/TenantSecurityWebFilter.java:65-110` 检查已认证用户的租户归属及租户有效性，失败时拒绝继续；T `core/web/TenantContextWebFilter.java:21-35` 请求结束清理上下文。
- **有效性**：Y `service/tenant/TenantServiceImpl.java:84-95` 检查存在、启停和过期。T `core/service/TenantFrameworkServiceImpl.java:29-70` 带有分钟级异步刷新缓存；不能据此承诺状态变化立刻在所有节点生效。
- **管理上下文**：T `core/web/TenantVisitContextInterceptor.java:30-63` 存在受专用权限约束的管理访问模式和恢复正常上下文机制。管理访问应独立于一般成员的企业切换；管理操作应满足目标范围、职责分离、审计及有效性要求。不将这种高权限模式作为普通跨企业授权实现。

### 3.2 SQL、例外、缓存与异步

- T `core/db/TenantBaseDO.java:14-19` 定义 `tenantId`，`config/YudaoTenantAutoConfiguration.java:74-82` 插入真正的 `TenantLineInnerInterceptor`；`core/db/TenantDatabaseInterceptor.java:31-81` 依据实体元数据与例外策略决定表的处理，并调用必需租户上下文构造租户条件。不能简单以是否继承 `TenantBaseDO` 推断所有实体实际过滤结果：普通 BaseDO 也应按表元数据、DDL、策略和装配一起确认。未纳入 ORM 管理的存储需独立的隔离设计。
- 全局租户/套餐/菜单对象明确属于平台目录数据，不是企业私有资源；T `core/aop/TenantIgnoreAspect.java:29-55`、`core/util/TenantUtils.java:49-105` 存在内部上下文切换与恢复机制。生产治理应对全局对象、例外方法、例外表、例外 URL、例外缓存作目的、所有者、最小权限和审计登记；业务知识数据默认受保护。
- T `core/redis/TenantRedisCacheManager.java:37-47` 已为框架缓存按租户区分命名空间；`config/YudaoTenantAutoConfiguration.java:162-221` 另有 MQ、缓存、Job 装配。此机制不自动证明直接 Redis DAO、本地缓存、外部向量/全文索引、对象存储以及异步回调均受等价策略保护。后续应验证各资源的服务端实际租户范围，并在请求、任务、消费与结束清理节点建立一致契约。
- S `config/YudaoWebSecurityConfigurerAdapter.java:48,148` 启用方法安全及一般请求认证。部署应按 profile 审核开发辅助认证配置、租户开关及例外清单，要求真实身份认证，配置值不在本报告披露。

### 3.3 数据关系（MySQL 初始化脚本静态证据）

| 表 | SQL 行号 | 关键业务字段 | 模型结论 |
|---|---:|---|---|
| `system_tenant` | 10026-10043 | `id, name, status, package_id, expire_time, account_count` | 平台租户目录、订阅及状态，不是集团成员图 |
| `system_tenant_package` | 10060-10072 | `id, status, menu_ids` | 租户功能上限 |
| `system_users` | 10174-10200 | `id, tenant_id, dept_id, post_ids, status` | 一账号一租户归属、单一部门；多岗位 |
| `system_dept` | 483-499 | `id, tenant_id, parent_id, leader_user_id, status` | 单租户多级组织树 |
| `system_role` | 7324-7341 | `id, tenant_id, code, status, type, data_scope, data_scope_dept_ids` | 租户角色与数据范围 |
| `system_menu` | 3378-3399 | `id, permission, type, parent_id, status` | 平台菜单/功能权限定义 |
| `system_user_role` | 10121-10133 | `user_id, role_id, tenant_id` | 用户角色关系 |
| `system_role_menu` | 7374-7386 | `role_id, menu_id, tenant_id` | 角色功能授权关系 |
| `system_oauth2_access_token` / `system_oauth2_refresh_token` | 7101-7120 / 7230-7246 | `user_id, user_type, client_id, scopes, expires_time, tenant_id` | 令牌身份和租户维度 |

表定义、DO 属性和 Mapper/拦截器是三类证据，不能互相替代；本报告没有核对已部署数据库的实时 schema、外键及索引状态。业务逻辑删除基础见 `yudao-framework/yudao-spring-boot-starter-mybatis/src/main/java/cn/iocoder/yudao/framework/mybatis/core/dataobject/BaseDO.java:24,53`。后续对租户内业务唯一性、成员关系有效性、跨资源引用一致性及非 ORM 写入建立数据库层验收要求。

## 4. 权限能力明细（PER）

| ID | 实现状态 | 审查项 | 实际控制与证据 | 适配判断 |
|---|---|---|---|---|
| PER-01 | 完整实现 | 用户管理 | Y `controller/admin/user/UserController.java:55-105`；`service/user/AdminUserServiceImpl.java:106,161,261-277`；SQL:10174-10200 | 复用账号维护，扩展人员与成员关系 |
| PER-02 | 完整实现 | 角色管理及启停 | Y `controller/admin/permission/RoleController.java:44-93`；`service/permission/RoleServiceImpl.java:58-112`；SQL:7324-7341 | 复用角色与授权管理 |
| PER-03 | 完整实现 | 菜单和按钮权限 | Y `dal/dataobject/permission/MenuDO.java:22-46`；`enums/permission/MenuTypeEnum.java:15-17`；`service/permission/PermissionServiceImpl.java:62-110` | 平台功能 RBAC |
| PER-04 | 完整实现 | API 方法级鉴权 | S `config/YudaoWebSecurityConfigurerAdapter.java:48,148`；`core/service/SecurityFrameworkServiceImpl.java:24-61`；Y `controller/admin/permission/PermissionController.java:36-72` | 按接口功能审查；不等于资源实例授权 |
| PER-05 | 完整实现 | 部门/本人数据权限基础 | D `core/rule/dept/DeptDataPermissionRule.java:91-145`；Y `framework/datapermission/config/DataPermissionConfiguration.java:18-25`、`service/permission/PermissionServiceImpl.java:275-333` | SQL 数据权限扩展点真实存在，但非所有表自动受部门规则保护 |
| PER-06 | 完整实现 | 角色菜单、角色范围、用户角色分配 | Y `controller/admin/permission/PermissionController.java:36-72`；`service/permission/PermissionServiceImpl.java:134-169,206-242,270-276` | 结合租户套餐、角色状态与业务归属管理 |
| PER-07 | 部分实现 | 企业级知识权限 | AI `dal/dataobject/knowledge/AiKnowledgeDO.java:28,54,70-76`；`service/knowledge/AiKnowledgeServiceImpl.java:275-317` | 有租户边界与所有人/公开标记；非企业各类主体的完整授权体系 |
| PER-08 | 部分实现 | 部门、角色、用户级知识授权 | PMS `dal/dataobject/kb/library/PmsKnowledgeLibraryMemberDO.java:24-54`；`service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:195-233` | PMS 有用户/部门显式授权基础；未见 AI1 与该策略统一、角色授予及多部门主体解析闭环 |
| PER-09 | 部分实现 | 知识库级权限 | AI `service/knowledge/AiKnowledgeServiceImpl.java:68-136,275-355`；PMS `service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java:74-83` | AI1 库所有者/公开访问；PMS 库成员，两种不同业务模型 |
| PER-10 | 部分实现 | 文档级 ACL | AI `controller/admin/knowledge/AiKnowledgeDocumentController.java:42-169`；PMS `dal/dataobject/kb/content/PmsKnowledgeDocumentDO.java:31,58`、`service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:127-163,195-233` | AI1 以所属库控制为主；PMS 有内容级协作授权，但未见贯通 AI/RAGFlow |
| PER-11 | 未实现 | 集团跨企业的显式知识授权 | Y `dal/dataobject/tenant/TenantDO.java:29-87`；AI `dal/dataobject/knowledge/AiKnowledgeDO.java:28,70-76`；PMS 成员 DO（见 PER-08） | 本次相关模型未见资源所有租户、授权接收企业/成员及授权有效期的独立闭环 |
| PER-12 | 部分实现 | 权限继承、特殊授权与动作粒度 | Y `service/permission/PermissionServiceImpl.java:275-333`；PMS `enums/kb/content/PmsKnowledgeContentLevelEnum.java:20-22`、`service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:195-233` | 现有部门范围及协作等级有参考价值；仍缺统一的资源继承、冲突规则、有效授权和撤销语义 |
| PER-13 | 部分实现 | 权限撤销与实时生效 | Y `service/permission/PermissionServiceImpl.java:134-169,206-242`；`service/permission/RoleServiceImpl.java:75-112`；`service/user/AdminUserServiceImpl.java:261-321`；T `core/service/TenantFrameworkServiceImpl.java:43-70` | 有缓存逐出、账号令牌清理等机制；知识授权、所有节点、已排队任务、活动流及历史引用撤销未形成目标要求的闭环 |
| PER-14 | 部分实现 | 检索时访问过滤 | AI `tool/knowledge/AiKnowledgeSearchToolProvider.java:130-131,194`；`service/knowledge/search/AiKnowledgeSearchServiceImpl.java:127-140,202-220,337-397`；`service/knowledge/index/elasticsearch/AiKnowledgeKeywordIndexer.java:323-354` | 当前用户可用库过滤与结果有效性检查存在；尚不是逐文档、多主体 ACL 及外部索引一致授权 |
| PER-15 | 部分实现 | 会话、消息、记忆与流访问 | AI `dal/dataobject/session/AiSessionDO.java:28,49-55`、`AiSessionMessageDO.java:39,51`；`service/session/AiSessionServiceImpl.java:106-116`、`AiSessionMessageServiceImpl.java:73-77,184-208`；`service/memory/AiAgentMemoryServiceImpl.java:138,163,182` | 当前租户和用户归属机制存在；企业成员有效期、历史内容 ACL、角色撤销后继续生成/回放需独立策略 |
| PER-16 | 未实现 | RAGFlow Dataset/Document 权限适配 | 本地跟踪 Java/XML/YAML/SQL 对 `ragflow` 的文本检索无匹配；AI `service/knowledge/search/AiKnowledgeSearchServiceImpl.java:337-397` 显示现有向量检索实现 | 未找到当前项目的 RAGFlow 权限适配；不能判定外部 RAGFlow 本体权限能力 |
| PER-17 | 未验证 | 完整运行时隔离与授权一致性 | 仅读取上述实现及第 8 节所列测试源码 | HTTP、数据库、缓存、索引、流及并发撤销均 NOT_TESTED |

## 5. RBAC 与部门数据权限的实际链路

### 5.1 功能权限层

- Y `controller/admin/permission/PermissionController.java:36-72` 提供角色菜单、角色数据范围和用户角色分配管理；在 `assignRoleMenu` 中结合 `TenantService` 处理套餐菜单限制。Y `service/tenant/TenantServiceImpl.java:194-215` 按套餐变化同步租户角色菜单。
- `@PreAuthorize` → S `core/service/SecurityFrameworkServiceImpl.java:24-61` → `PermissionCommonApi` → Y `service/permission/PermissionServiceImpl.java:62-110,258-264`：基于当前身份的启用角色、菜单权限映射与角色关系进行判断。Y `controller/admin/auth/AuthController.java:98` 的 `getPermissionInfo` 是前端权限信息来源。平台特权语义单独治理，不应替代知识业务授权。
- Y `service/permission/PermissionServiceImpl.java:134-169,206-242` 与 `service/permission/RoleServiceImpl.java:75-112` 中有角色/菜单缓存失效逻辑。作用范围、提交时序、节点传播仍须运行验证。

### 5.2 数据权限层

D `config/YudaoDataPermissionAutoConfiguration.java:25-42` 把数据权限处理器加入 MyBatis Plus；`core/db/DataPermissionRuleHandler.java:31` 和 `core/rule/DataPermissionRuleFactoryImpl.java:34` 按规则处理 SQL。Y `service/permission/PermissionServiceImpl.java:275-333` 计算用户的部门数据范围，枚举 Y `enums/permission/DataScopeEnum.java:20-26` 定义全部、指定部门、所在部门、部门及下级、仅本人五种范围。D `core/rule/dept/DeptDataPermissionRule.java:91-145` 获取范围并组合部门/本人条件。

实际 System 注册见 Y `framework/datapermission/config/DataPermissionConfiguration.java:18-25`：用户表、部门表已注册相应部门或用户字段规则。目标知识模块不能仅凭存在 `dept_id` 字段或使用 `@DataPermission` 就认定受部门数据权限覆盖；需要显式规则注册与业务资源策略。既有多角色数据范围聚合基于单部门模型，不能直接表达多成员企业身份、授权时效或文档 ACL。

### 5.3 前端管理和权限入口

| 能力 | 页面、组件或 API（FE） | 静态判断 |
|---|---|---|
| 租户登录 | `src/views/Login/components/LoginForm.vue:215-265`、`src/utils/auth.ts:102-115`、`src/config/axios/service.ts:83-89` | 有租户识别和请求上下文 |
| 租户/套餐管理 | `src/views/system/tenant/index.vue`、`TenantForm.vue`（同目录）；`src/views/system/tenantPackage/index.vue`；`src/api/system/tenant/index.ts`、`src/api/system/tenantPackage/index.ts` | 存在管理页与对应 API 文件 |
| 管理访问 | `src/layout/components/TenantVisit/index.vue:26-44` | 有管理访问界面；不等同企业成员身份选择 |
| 用户/部门/角色 | `src/views/system/user/index.vue`、`src/views/system/dept/index.vue`、`src/views/system/role/index.vue`；`src/api/system/{user,dept,role}/index.ts` | 存在基础页面及对应 API 文件 |
| 授权表单 | `src/views/system/role/RoleAssignMenuForm.vue:112`、`RoleDataPermissionForm.vue:120-126`；`src/views/system/user/UserAssignRoleForm.vue:73`；`src/api/system/permission/index.ts` | 表单调用角色菜单、数据范围、用户角色分配接口 |
| 权限状态、动态路由、按钮 | `src/store/modules/user.ts:82-83,120-131`；`src/store/modules/permission.ts:40`；`src/permission.ts:62-99`；`src/directives/permission/hasPermi.ts:5-30` | 已有客户端呈现权限机制；真正授权必须由服务端执行 |
| AI1 知识和会话 | `src/views/ai1/knowledge/{my,market,manager}/index.vue`、`src/views/ai1/knowledge/my/document/index.vue`、`src/views/ai1/session/{my,manager}/index.vue`；`src/api/ai1/knowledge/index.ts`、`src/api/ai1/session/message/index.ts` | 有业务页面/API 文件；不能视为服务已默认装配 |
| PMS 协作权限 | `src/views/pms/kb/document/KnowledgeContentPermissionForm.vue`、`src/views/pms/kb/library/index.vue`；`src/api/pms/kb/library/member/index.ts`、`src/api/pms/kb/content/permission/index.ts` | 存在库成员/内容授权相关 UI 与 API 文件 |

前端文件存在的条目只确认文件/页面入口，不是完整页面交互验收。企业切换时应清除或重新载入权限、动态路由、企业搜索结果、页面缓存、当前会话及流订阅；任何前端选择、缓存和按钮可见性都不能作为服务端授权依据。

## 6. AI 知识、文档、检索与会话的实际权限边界

### 6.1 AI1：以租户和库所有者为中心的资源控制

- AI `dal/dataobject/knowledge/AiKnowledgeDO.java:28,54,70-76` 具有租户基类、状态、用户所有者及公开状态；`service/knowledge/AiKnowledgeServiceImpl.java:68-136,275-355` 处理私人库创建/更新/删除、所有者校验、公开可读和可用库过滤；`controller/admin/knowledge/AiKnowledgeController.java:61-156` 是我的库、市场、可用库及管理入口。公开/启用是当前资源可用性语义，不是跨企业授权记录。
- 文档和分段从所属库识别访问范围：AI `controller/admin/knowledge/AiKnowledgeDocumentController.java:42-169`、`AiKnowledgeChunkController.java:49-145` 在相应管理操作中调用库归属校验。`dal/dataobject/knowledge/AiKnowledgeDocumentDO.java:30-44`、`AiKnowledgeDocumentImageDO.java:19-37` 为 `BaseDO`，`AiKnowledgeChunkDO.java:21-44` 为 `TenantBaseDO`；必须同时核对具体表及拦截规则，不能据继承差异直接断言隔离失败。目标产品需为文档建立独立的授权、发布状态、密级及引用规则，并在服务层统一实施。
- 检索调用链：AI `tool/knowledge/AiKnowledgeSearchToolProvider.java:130-131,194` 在任务租户上下文内按调用用户筛选 Agent 配置中可用的库，再调用 `AiKnowledgeSearchServiceImpl.searchKnowledgeChunk`。AI `service/knowledge/search/AiKnowledgeSearchServiceImpl.java:127-140,202-220,337-397` 存在按库的召回约束及候选回查、分段启用和文档处理状态检查。AI `service/knowledge/index/elasticsearch/AiKnowledgeKeywordIndexer.java:323-354` 的全文检索有租户/知识库维度约束。它们是重要基础，但不是完整的文档主体/动作 ACL，检索策略也不能靠 Prompt 或前端过滤代替。
- 关键防御契约：只有经过当前服务端主体、所属企业、资源、动作与有效状态共同授权的内容，才可参与实际召回、重排、模型上下文、引用、全文预览、下载、缓存与后续流事件。对外部索引结果再次做业务授权校验；未能确定权限时应拒绝使用内容，不能回退到更宽范围检索。

### 6.2 PMS：不能忽略已有的内容协作 ACL

本地不仅有 AI1 的简易库权限，还包含独立 PMS 知识协作实现。不能将框架一概描述为“没有知识 ACL”。

| PMS 实体 | 证据 | 已有能力 |
|---|---|---|
| `PmsKnowledgeLibraryDO` | PMS `dal/dataobject/kb/library/PmsKnowledgeLibraryDO.java:25,53` | 知识库对象及状态 |
| `PmsKnowledgeLibraryMemberDO` | PMS `dal/dataobject/kb/library/PmsKnowledgeLibraryMemberDO.java:24-54` | 库成员（用户/部门）及成员等级 |
| `PmsKnowledgeContentPermissionDO` | PMS `dal/dataobject/kb/content/PmsKnowledgeContentPermissionDO.java:23-45` | 内容权限对象，关联知识库，开放范围及等级 |
| `PmsKnowledgeContentPermissionMemberDO` | PMS `dal/dataobject/kb/content/PmsKnowledgeContentPermissionMemberDO.java:24-54` | 内容协作者（用户/部门）及等级 |
| `PmsKnowledgeDocumentDO` | PMS `dal/dataobject/kb/content/PmsKnowledgeDocumentDO.java:31,58` | 文档关联 `permissionId` |

PMS `service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java:74-83` 提供库可读/可写校验；`service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:127-163,195-233,303` 提供内容可读、可写、可删除、可管理、批量权限等级获取与权限更新。在 `getCurrentUserContentPermissionLevelMap` 中检查库归属，并结合库管理员、公开等级、用户与部门协作等级计算有效权限。`service/kb/content/PmsKnowledgeDocumentServiceImpl.java:78-136,184-186` 的文档操作实际调用库及内容权限服务。已有源代码并非只有数据表或界面。

这些实现适合作为应用层 ACL 的候选复用与语义参考；但是它们仍基于现有单部门用户模型，且默认未装配。尚未验证与 AI1 知识实体、检索结果、RAGFlow 的统一授权及权限变更传播。建议立项时评估提取/适配 PMS 内容权限机制，而非直接再造一套等价知识协作授权；也不要同时维护两套相互不一致的权威 ACL。

### 6.3 知识相关 SQL 范围

已检查主 MySQL 脚本中的 `CREATE TABLE` 名称及当前可选模块测试 DDL。主 `SQL` 未见 `ai1_*`/`pms_*` 建表段；以下是**测试 schema** 而非生产数据库存在的证据：

| 测试 DDL | 表 / 行范围 | 租户字段 |
|---|---|---|
| AI-SQL | `ai1_agent`:153-187；`ai1_session`:189-204；`ai1_session_message`:206-228；`ai1_agent_memory`:253-266 | 均有 `tenant_id` |
| AI-SQL | `ai1_knowledge`:311-335；`ai1_knowledge_document`:337-374；`ai1_knowledge_chunk`:376-397；`ai1_knowledge_document_image`:399-419 | 均有 `tenant_id` |
| PMS-SQL | `pms_knowledge_library`:312-328；`pms_knowledge_library_member`:330-343；`pms_knowledge_document`:363-385；`pms_knowledge_content_permission`:387-399；`pms_knowledge_content_permission_member`:401-414 | 均有 `tenant_id` |

部署 schema/迁移脚本来源、其他方言覆盖和实际索引约束为 UNKNOWN。启用可选模块前应先确认合法的生产初始化与迁移来源，并核验数据层策略，不使用测试 DDL 代替生产迁移。本次不创建、不执行任何 DDL。

### 6.4 会话、记忆、缓存和异步运行

- AI `dal/dataobject/session/AiSessionDO.java:28,49-55`、`AiSessionMessageDO.java:39,51`、`dal/dataobject/memory/AiAgentMemoryDO.java:27,39-45` 具有会话/消息/Agent/用户与租户维度。`controller/admin/session/AiSessionController.java:57-104`、`AiSessionMessageController.java:45-92` 使用登录用户身份处理我的会话/消息，并单列管理权限入口。`service/session/AiSessionServiceImpl.java:106-116` 校验归属；`service/session/AiSessionMessageServiceImpl.java:73-77,184-208` 在发送、恢复、停止等操作中实施当前主体的归属校验。
- AI `service/session/runtime/AiSessionStreamRuntime.java:423,454,710,932-945` 有任务租户上下文及 Agent 可用性的处理。AI `service/knowledge/index/parse/AiKnowledgeParseCache.java:76-77` 的解析缓存键包含租户、知识库等维度。这里仅确认选定源码控制，未证明全部流、直接 Redis 键或外部存储的隔离。
- 本项目还应明确成员退出、切换企业、知识撤销或停用后，对历史会话、AI 记忆、引用、摘要、已生成内容、尚在执行的任务及续传事件的访问策略；上下文必须从服务端可信身份与当前授权恢复。是否允许保留并再次展示过去合法获得的内容是独立产品政策，不能由旧会话存在自动推断。

## 7. 防御性差距、优先级与企业模型建议

下列为 **开发/上线前的安全控制建设优先级**，不是实证漏洞等级。P0 为真实企业知识接入前必须满足的架构门禁，P1 为多租户正式部署前的加固/验收项，P2 为治理持续完善项。

| ID | 优先级 | 控制差距/待验证边界 | 防御要求与验收目标 |
|---|---|---|---|
| DEF-01 | P0 | 当前单账号租户与单部门模型不足以表达多企业、多部门成员关系（TEN-12/14/15） | 区分人员身份、企业成员和隔离域；服务端验证成员状态和当前企业；成员与部门范围必须来自可信关系 |
| DEF-02 | P0 | 专用平台管理访问与普通企业授权的目的不同（TEN-06/09/11） | 独立管理职责、最小范围、明确审批、目标企业校验和审计；普通成员切换不继承平台管理能力 |
| DEF-03 | P0 | AI1 库所有者/公开状态和 PMS 内容协作等级尚未形成统一资源授权（PER-07～12） | 确立单一 ACL 权威，库/文档/分段/附件使用相同的主体和动作规则；默认拒绝；对业务服务的读写、导出、下载及检索统一实施 |
| DEF-04 | P0 | RAGFlow Dataset/Document 与服务端 ACL 门禁未实现（PER-14/16） | 仅允许后端适配层基于有效授权映射资源并限制检索；返回内容逐条授权复核后才能供模型和引用消费 |
| DEF-05 | P0 | 权限撤销与长任务、流、历史、缓存的一致语义未闭合（PER-13/15） | 明确撤销时效、授权版本、缓存失效、任务重新授权及停止/回放策略；权限不可确定时拒绝 |
| DEF-06 | P1 | ORM 装配、SQL 例外和直接存储的控制覆盖尚未全面验证（TEN-07/08/16） | 建立表与存储的隔离分类、审计例外、对所有持久化方式实施授权契约；审核每种实际启用的数据库方言和 profile |
| DEF-07 | P1 | 菜单/按钮只代表功能许可，不能表示对象权限（PER-03/04/05） | 在服务层定义资源/动作授权；部门规则明确注册；前端权限仅用于呈现 |
| DEF-08 | P1 | AI1/PMS 源码和测试 DDL 存在，但默认装配与生产 schema 未确认（第 1、6.3 节） | 产品选择启用模块后验证依赖、正式迁移、菜单种子、角色授予及运行配置；禁止把测试 schema 当生产验收 |
| DEF-09 | P1 | 租户状态及 RBAC 缓存的一致时效未验证（TEN-03、PER-13） | 设计提交后失效、节点间传播与时间上限；高敏操作要求当前有效授权 |
| DEF-10 | P2 | 管理和前端权限视图需要企业范围、状态及可观测性治理（第 5.3 节） | 分清企业成员与平台管理界面，统一切换状态清理和权限审计；日志最小化并脱敏 |

### 7.1 集团、企业、部门与成员的建议（非冻结设计）

**可以以现有租户作为强隔离域基础，但不建议直接把它等同于完整企业模型。** 目标产品所需集团、多企业法人、多部门成员、企业切换均有独立业务语义。建议优先讨论“一个企业默认对应一个租户隔离域；集团是多个企业的管理/业务关系，不自动取得下属企业知识访问权”。如果未来允许同一法人拥有多个隔离域，仍需明确法人和租户的关系。以下只是待确认的概念模型，不规定表名、字段类型或迁移：

```text
集团 ── 企业主体 ── 租户隔离域
人员身份 ── 企业成员 ── 所属部门（可多）
企业成员 ── 企业内角色 ── 功能许可 / 数据范围
知识库 / 文档 ── 所有企业 + 资源授权 ── 获授权主体
```

- 企业成员包含企业关联、状态和有效性，而不是依赖当前浏览器租户选择。企业切换应通过服务端成员关系建立新的有效上下文；角色、部门、缓存和会话范围都以该身份重新计算。
- 部门仍利用现有树，但成员与部门应支持多值关系；需要确认主部门、兼职部门、子部门范围、主管职责及数据权限合并规则。
- 支持集团拥有多个企业与集团共享知识库，但共享必须具有明确的资源所有方、授权接收方、动作、审批和撤销规则；集团隶属关系本身不是授权。建议跨企业共享通过受控资源授权而非关闭隔离实现。
- 企业级、部门级、角色级和个人授权应纳入统一策略；确认继承、资源级覆盖、冲突优先级、显式拒绝、例外审批、有效期、撤销以及审计。优先评估 PMS 已有协作权限机制，复用可满足一致语义的部分；目标 ACL 的业务权威只能有一个。

### 7.2 RAGFlow 适配边界（非冻结设计）

本地代码未发现现成 RAGFlow Adapter；外部 RAGFlow 的版本、具体权限接口、过滤能力与部署拓扑未审查，均 UNKNOWN。应用权限体系不能仅靠 RAGFlow 的 Dataset/Document 标识、访问密钥或提示词。建议让 Java 业务中台负责真实身份、企业成员、资源所有权、ACL、发布和撤销等权威状态；RAGFlow 承担解析、索引和检索。受控适配层负责可审计地关联本地资源与外部 Dataset/Document、执行最小授权的检索范围及返回结果复核。若选定版本不能实现必要的资源过滤，应选择有效的隔离方案，或对相应操作关闭访问，而不是扩大召回范围。外部 ACL、请求身份、引用和索引删除一致性均属于下阶段接口与验收决策。

### 7.3 四类复用结论

| 分类 | 建议 |
|---|---|
| DIRECT_REUSE（静态候选） | System 租户及套餐 CRUD、登录认证、用户/角色/菜单、部门树、基础数据权限和租户 SQL/上下文机制、已有前端管理组件。上线前仍须验证实际装配和安全契约 |
| EXTEND | 集团/企业成员/多部门业务关系及切换；权限分配范围约束及租户/角色变更传播；AI1 会话归属、PMS 库成员/内容权限、知识资源策略及缓存/异步治理 |
| SELF_DEVELOP | 本项目统一的企业知识授权编排（尽量复用 PMS 已有规则）、跨企业知识许可、RAGFlow 权限适配与检索/引用的全链路授权、知识撤销的任务与历史策略 |
| DO_NOT_DUPLICATE | 不新建第二套基础账号认证、RBAC 菜单、角色、部门树或通用 ORM 租户框架；不把同一文档、库权限分别维护为两个互不一致的权威系统 |

## 8. 现有测试证据及验证状态

本专项仅检查源码与测试文件；汇总验证另在同 SHA 隔离快照执行租户工具与权限上下文单测（详见 `SOURCE-AUDIT-TEST-REPORT.md` TV-03）。下列其他测试文件中的断言不代表实测通过；全链路安全仍 NOT_TESTED。

| 范围 | 测试文件（后端根目录相对路径） | 已见内容或方法证据 | 执行 |
|---|---|---|---|
| 租户工具 | `yudao-framework/yudao-spring-boot-starter-biz-tenant/src/test/java/cn/iocoder/yudao/framework/tenant/core/util/TenantUtilsTest.java` | 租户配置读取缓存 | 汇总实测 1 个 PASS |
| 数据权限上下文 | `yudao-framework/yudao-spring-boot-starter-biz-data-permission/src/test/java/cn/iocoder/yudao/framework/datapermission/core/aop/DataPermissionContextHolderTest.java` | 权限上下文及线程传递 | 汇总实测 7 个 PASS |
| 租户管理 | `yudao-module-system/src/test/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImplTest.java`、`TenantPackageServiceImplTest.java`（同目录） | 有租户、套餐服务测试文件 | NOT_TESTED |
| RBAC/部门范围 | `yudao-module-system/src/test/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceTest.java:61,83,391-500` | 含超级管理员/普通角色以及全部、指定部门、所在部门、下级部门的测试方法 | NOT_TESTED |
| 数据权限表达式 | `yudao-framework/yudao-spring-boot-starter-biz-data-permission/src/test/java/cn/iocoder/yudao/framework/datapermission/core/rule/dept/DeptDataPermissionRuleTest.java:66,88` | 部门权限表达式相关测试方法 | NOT_TESTED |
| AI1 知识 | `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeServiceImplTest.java:220,383-420` | 所有者、可读状态、公开状态等测试方法 | NOT_TESTED |
| AI1 检索 | `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/service/knowledge/search/AiKnowledgeSearchServiceImplTest.java:238,261,315` | 向量条件、有效候选、融合相关测试方法 | NOT_TESTED |
| AI1 会话 | `yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionServiceImplTest.java:69,144,174`、`AiSessionMessageServiceImplTest.java`（同目录） | Agent 可用、会话归属及消息服务测试文件/方法 | NOT_TESTED |
| PMS 内容 ACL | `yudao-module-pms/src/test/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeContentPermissionServiceImplTest.java:78,123,170,196,232` | 默认权限、成员读取、复制、批量可读权限及未使用权限清理等测试方法 | NOT_TESTED |

### 8.1 任务书 8.5：防御性验收目标（不构造或执行攻击请求）

| 验收目标 | 静态源代码可证明的控制 | 当前结果 |
|---|---|---|
| 租户身份必须由可信认证与有效租户范围约束 | 登录身份与租户一致性检查存在，ORM 过滤有实现 | NOT_TESTED |
| 用户身份与资源归属必须正确匹配 | 当前用户会话、AI1 库所有权及 PMS 内容权限有实现 | NOT_TESTED |
| 知识管理的全部入口均应服务端授权 | 选定 Controller/Service 有功能鉴权和资源校验；不能推断全覆盖 | NOT_TESTED |
| 模型上下文、重排、引用仅包含有权资源 | 当前检索有库筛选及候选有效性检查；目标文档 ACL 尚未闭环 | NOT_TESTED |
| 企业切换后只有新上下文可访问的缓存和订阅有效 | 部分框架租户缓存、上下文及前端选择机制存在 | NOT_TESTED |
| 历史会话及消息访问受当前有效身份与知识策略约束 | 会话归属与发送/恢复/停止校验存在；历史 ACL 语义待决策 | NOT_TESTED |

后续独立验收以隔离的授权测试环境、合成测试数据、正常业务授权契约和不含真实企业知识的测试材料为前提，另行审批测试范围。本报告不提供请求构造、利用链、复现步骤或脚本。

## 9. 总结与待决策事项

1. 现有框架能够作为企业隔离与功能 RBAC 的重要基础：找到真实登录、上下文、安全过滤、SQL 拦截及角色/数据范围的源码调用链。不能以此承诺生产级全链路隔离。
2. 租户、企业、集团和人员成员关系不能混为一谈；需扩展多企业和多部门模型，讨论企业—租户基数及集团共享权限。专用管理访问不是企业普通成员切换方案。
3. AI1 提供库级所有者/公开可用性及会话归属，PMS 已有库成员与内容协作 ACL 实现。应评估适配 PMS，而非忽视其已有能力，也不能把 PMS 业务 ACL 当成 AI1/RAGFlow 已自动执行的策略。
4. RAGFlow 适配、统一授权、跨企业资源共享、文档级检索及引用控制、撤销后的任务/缓存/历史语义是关键缺口，需在产品进入企业真实知识接入前闭环。
5. 待产品所有者确定：集团与企业边界；跨企业共享审批；多部门的范围计算；平台管理员能否及何时查看企业内容；文档与库的 ACL 优先级；撤销时效、历史内容保留政策；启用 PMS 的范围；RAGFlow 版本、隔离能力及生产装配方案。运行时配置、生产 schema、全量安全覆盖及所有专项动态结果为 UNKNOWN/NOT_TESTED。

本专项到此结束，不修改业务源码、不运行攻击性验证、不冻结数据库或架构、不进入功能开发。
