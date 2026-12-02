# DATABASE-API-AUDIT — 数据库与 API 实际库存审查

**阶段：** T00-SOURCE-AUDIT / 第八阶段（任务书第 10 节）

**审查日期：** 2026-12-02

**后端：** `F:/ideaWorkSpace/wangbin-enterprise-ai`，`docs/t00-source-audit`，HEAD `d957cce0acec0d61e370a554de6ff415ca7bdf5c`

**前端：** `F:/ideaWorkSpace/wangbin-enterprise-ai-web`，`main`，HEAD `ffe3dfc35e63a9396f77233b0751ff84b5f04810`

## 1. 核心结论与证据口径

本报告是本地源码与 SQL 的**静态库存**，不是已安装数据库的 `information_schema` 实测，也不是 Swagger 或在线端点测试。未启动服务、未发送 HTTP、未连接数据库、未执行 SQL、未编译或测试；运行时均为 `NOT_VERIFIED`。所有文件路径相对于后端根目录，明确标注“前端”的路径相对于前端根目录。原基线只读范围为 AI1 全模块、system 全模块、infra 全模块（含示例和 app 入口）；本报告第 8 节追加 PMS 知识库 kb（不含 PMS 非 kb 业务）。其他业务域（ERP、BPM、IM 等）仅纳入 SQL 文件位置盘点，不做业务 API 全量审查。

### 1.1 库存摘要

| 范围 | 数量/状态 | 结论 |
|---|---:|---|
| Git 跟踪 SQL 文件 | 59 | 九种方言、Quartz、演示和单元测试脚本；仅盘点，不执行 |
| 主初始化 SQL（MySQL） | 48 张 | 32 system + 11 infra + 5 demo |
| AI1 主初始化 DDL | 0 张 | 九种方言的仓库主脚本均无 `ai1_`/`ai_` 建表 |
| AI1 测试 DDL | 17 张 | H2 测试夹具，不是正式迁移 |
| AI1 实体映射 | 37 张 | 37 张均有 Mapper 和代码调用证据；20 张连 AI 测试 DDL 都未覆盖 |
| system + infra + demo 实体 | 48 张 | 与 MySQL 主脚本的 48 张一一对应 |
| 原基线实体总库存 | 85 张 | 全部有 Mapper 映射与源码引用；不能据此保证已部署或无闲置数据 |
| 原基线 Controller / 方法 / 路由别名展开 | 84 / 616 / 629 | 路由源声明；别名与 app/admin 前缀分别计数 |
| system 测试独有表 | 1 张 | `system_user_session`：主脚本无对应表、范围内无 DO/Mapper；运行时使用 UNKNOWN |
| PMS kb 补充实体 / 测试 DDL | 16 / 16 张 | TEST fixture，主初始化脚本无对应 DDL；16 DO/Mapper 均有 Service 调用证据（§8） |
| PMS kb 补充 Controller / 方法 / 路径展开 | 14 / 62 / 62 | 全部 admin Controller；源码未默认启用（§8） |
| 合计实体 / Controller / 方法 / 路径展开 | 101 / 98 / 678 / 691 | 原基线 + PMS kb；生产部署均未验证 |

**最重要的发布阻塞：** 当前 AI 模块在根 `pom.xml:35` 和 `yudao-server/pom.xml:107` 均处于注释状态；不能把源码库存称为默认服务已启用的 API。AI 完整生产 DDL 未随本地仓库交付，H2 测试脚本覆盖不全，未验证启动和初始化。正式开发前需获取并核对与该 HEAD 配套的授权初始化脚本、迁移历史及实际运行数据库，不能直接把 DO 转成正式 DDL。

### 1.2 API 数量拆分

| 模块 | Controller | 方法映射 | 路径展开（含别名） |
| --- | --- | --- | --- |
| yudao-module-ai1-springai | 32 | 296 | 296 |
| yudao-module-system | 35 | 202 | 215 |
| yudao-module-infra | 17 | 118 | 118 |
| yudao-module-pms（仅 kb） | 14 | 62 | 62 |
| 合计 | 98 | 678 | 691 |

## 2. 所有 SQL 文件与方言

按 Git 跟踪的 `*.sql` 文件扫描 `CREATE TABLE` 声明；计数含辅助表，不含 INSERT 种子、序列、视图或表外 ALTER。对九种主脚本比较表名集合；字段、索引明细以 MySQL 版本作为本轮主库存，其他方言数据类型、索引/约束、兼容性须在选定目标库后逐项复核，不能视作等价。

| SQL 路径 | CREATE TABLE 数 | AI 表数 | 类别/备注 |
| --- | --- | --- | --- |
| `script/seata/sql/mysql/demo_seata.sql` | 4 | 0 | 工具/演示 |
| `script/sharding/sql/mysql/demo_sharding_order.sql` | 4 | 0 | 工具/演示 |
| `sql/dm/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/dm/ruoyi-vue-pro-dm8.sql` | 48 | 0 | 主初始化；与 MySQL 表名差异：无新增；缺少 无 |
| `sql/highgo/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/highgo/ruoyi-vue-pro.sql` | 49 | 0 | 主初始化；与 MySQL 表名差异：dual；缺少 无 |
| `sql/kingbase/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/kingbase/ruoyi-vue-pro.sql` | 49 | 0 | 主初始化；与 MySQL 表名差异：dual；缺少 无 |
| `sql/mysql/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/mysql/ruoyi-vue-pro.sql` | 48 | 0 | 主初始化；与 MySQL 表名差异：无新增；缺少 无 |
| `sql/oceanbase/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/oceanbase/ruoyi-vue-pro.sql` | 48 | 0 | 主初始化；与 MySQL 表名差异：无新增；缺少 无 |
| `sql/opengauss/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/opengauss/ruoyi-vue-pro.sql` | 49 | 0 | 主初始化；与 MySQL 表名差异：dual；缺少 无 |
| `sql/oracle/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/oracle/ruoyi-vue-pro.sql` | 48 | 0 | 主初始化；与 MySQL 表名差异：无新增；缺少 无 |
| `sql/postgresql/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/postgresql/ruoyi-vue-pro.sql` | 49 | 0 | 主初始化；与 MySQL 表名差异：dual；缺少 无 |
| `sql/sqlserver/quartz.sql` | 11 | 0 | Quartz 调度 |
| `sql/sqlserver/ruoyi-vue-pro.sql` | 49 | 0 | 主初始化；与 MySQL 表名差异：dual；缺少 无 |
| `sql/tools/oracle/1_create_user.sql` | 0 | 0 | 工具/演示 |
| `yudao-module-ai1-springai/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql` | 17 | 17 | 测试夹具；17 张 AI1；不是生产脚本 |
| `yudao-module-bpm/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-bpm/src/test/resources/sql/create_tables.sql` | 6 | 0 | 测试夹具 |
| `yudao-module-bpm/src/test/resources/sql/flowable/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-bpm/src/test/resources/sql/flowable/create_tables.sql` | 1 | 0 | 测试夹具 |
| `yudao-module-fms/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-fms/src/test/resources/sql/create_tables.sql` | 30 | 0 | 测试夹具 |
| `yudao-module-hrm/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-hrm/src/test/resources/sql/create_tables.sql` | 50 | 0 | 测试夹具 |
| `yudao-module-im/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-im/src/test/resources/sql/create_tables.sql` | 18 | 0 | 测试夹具 |
| `yudao-module-infra/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-infra/src/test/resources/sql/create_tables.sql` | 10 | 0 | 测试夹具 |
| `yudao-module-iot/yudao-module-iot-biz/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-iot/yudao-module-iot-biz/src/test/resources/sql/create_tables.sql` | 17 | 0 | 测试夹具 |
| `yudao-module-mall/yudao-module-product/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-mall/yudao-module-product/src/test/resources/sql/create_tables.sql` | 7 | 0 | 测试夹具 |
| `yudao-module-mall/yudao-module-promotion/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-mall/yudao-module-promotion/src/test/resources/sql/create_tables.sql` | 14 | 0 | 测试夹具 |
| `yudao-module-mall/yudao-module-trade/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-mall/yudao-module-trade/src/test/resources/sql/create_tables.sql` | 8 | 0 | 测试夹具 |
| `yudao-module-member/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-member/src/test/resources/sql/create_tables.sql` | 7 | 0 | 测试夹具 |
| `yudao-module-mes/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-mes/src/test/resources/sql/create_tables.sql` | 34 | 0 | 测试夹具 |
| `yudao-module-oa/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-oa/src/test/resources/sql/create_tables.sql` | 48 | 0 | 测试夹具 |
| `yudao-module-pay/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-pay/src/test/resources/sql/create_tables.sql` | 10 | 0 | 测试夹具 |
| `yudao-module-pms/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-pms/src/test/resources/sql/create_tables.sql` | 33 | 0 | 测试夹具 |
| `yudao-module-report/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-report/src/test/resources/sql/create_tables.sql` | 11 | 0 | 测试夹具 |
| `yudao-module-system/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-system/src/test/resources/sql/create_tables.sql` | 33 | 0 | 测试夹具 |
| `yudao-module-wms/src/test/resources/sql/clean.sql` | 0 | 0 | 测试夹具 |
| `yudao-module-wms/src/test/resources/sql/create_tables.sql` | 16 | 0 | 测试夹具 |

补充核对：
- `yudao-module-ai1-springai/src/test/resources/application-unit-test.yaml:12,21` 使用 H2 内存库并加载 `classpath:/sql/create_tables.sql`，同目录 `clean.sql` 清理同一批 17 表。
- system 测试 `create_tables.sql` 共 33 张，含 `system_user_session`；infra 测试共 10 张，缺主 SQL 的 `infra_file_content`。这些差异并非生产迁移。
- Quartz 每方言 11 表为调度器内部结构，不是 AI execution/run/step/event 表。演示 Seata、Sharding SQL 不是企业 AI 业务库设计。

## 3. 表映射、租户与字段库存

### 3.1 解释与约束

- `DDL-M`：MySQL 主脚本；`DDL-T`：AI H2 单元测试脚本；`DO_ONLY`：本地所有跟踪 SQL 中未发现对应建表，列仅为 DO Java 类型，数据库类型、键和索引 UNKNOWN。主键注解/`id` 约定不等于已建数据库约束。
- 所有表字段均逐表列出；字段类型取 DDL（不展示默认值或种子值）。字段级 NULL/default、各方言差异未作完整契约验收；无 DDL 的 DO 字段不是正式数据库设计。
- 主键、唯一约束 U、普通索引 I、外键 FK 分开列出，`—` 指所列基线 DDL 中未见；不等于实际数据库没有。逻辑关联根据字段名、DO 注释及 Mapper/Service 关系给出，非外键承诺。
- `T`：继承 TenantBaseDO；`A`：BaseDO 且未标记 TenantIgnore，已注册 TableInfo 时按当前 SQL 拦截器默认纳入租户过滤；`G`：DO 明确 TenantIgnore（全局表策略）。无 DDL 的 tenant_id 状态仍 UNKNOWN。
- 框架证据：`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/db/TenantBaseDO.java:14`（tenantId）；`yudao-framework/yudao-spring-boot-starter-mybatis/src/main/java/cn/iocoder/yudao/framework/mybatis/core/dataobject/BaseDO.java:24`（creator/createTime/updater/updateTime/deleted，`@TableLogic`）；`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/db/TenantDatabaseInterceptor.java:31`（配置/实体缓存）及 :68-80（表映射判定）；`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/config/YudaoTenantAutoConfiguration.java:75`（注册 TenantLineInnerInterceptor）；`yudao-server/src/main/resources/application.yaml:387-404` 默认租户启用、忽略表配置为空；具体部署覆盖及方法级上下文例外需验证。
- Mapper 引用证据取同模块或本次范围内实际对象调用（方法名与行号）。下文列 Service/组件的代表调用而非全部调用；Service 存在不等于业务验收。

### 3.2 表总体索引

| 表 | 来源 | DDL 列数 / DO 自有字段数 | 租户模式 | 实体 / Mapper |
| --- | --- | --- | --- | --- |
| ai1_agent | DDL-T | 31 | T | AiAgentDO / AiAgentMapper |
| ai1_agent_memory | DDL-T | 11 | T | AiAgentMemoryDO / AiAgentMemoryMapper |
| ai1_asr | DO_ONLY | 12（DO） | A | AiAsrDO / AiAsrMapper |
| ai1_drama_audio | DO_ONLY | 14（DO） | A | AiDramaAudioDO / AiDramaAudioMapper |
| ai1_drama_canvas | DO_ONLY | 4（DO） | A | AiDramaCanvasDO / AiDramaCanvasMapper |
| ai1_drama_character | DO_ONLY | 15（DO） | A | AiDramaCharacterDO / AiDramaCharacterMapper |
| ai1_drama_character_appearance | DO_ONLY | 15（DO） | A | AiDramaCharacterAppearanceDO / AiDramaCharacterAppearanceMapper |
| ai1_drama_director | DO_ONLY | 5（DO） | A | AiDramaDirectorDO / AiDramaDirectorMapper |
| ai1_drama_location | DO_ONLY | 18（DO） | A | AiDramaLocationDO / AiDramaLocationMapper |
| ai1_drama_motion_reference | DO_ONLY | 5（DO） | A | AiDramaMotionReferenceDO / AiDramaMotionReferenceMapper |
| ai1_drama_project | DO_ONLY | 23（DO） | A | AiDramaProjectDO / AiDramaProjectMapper |
| ai1_drama_script | DO_ONLY | 11（DO） | A | AiDramaScriptDO / AiDramaScriptMapper |
| ai1_drama_storyboard | DO_ONLY | 28（DO） | A | AiDramaStoryboardDO / AiDramaStoryboardMapper |
| ai1_drama_video_submission | DO_ONLY | 14（DO） | A | AiDramaVideoSubmissionDO / AiDramaVideoSubmissionMapper |
| ai1_drama_visual_asset | DO_ONLY | 15（DO） | A | AiDramaVisualAssetDO / AiDramaVisualAssetMapper |
| ai1_image | DO_ONLY | 23（DO） | A | AiImageDO / AiImageMapper |
| ai1_knowledge | DDL-T | 22 | T | AiKnowledgeDO / AiKnowledgeMapper |
| ai1_knowledge_chunk | DDL-T | 19 | T | AiKnowledgeChunkDO / AiKnowledgeChunkMapper |
| ai1_knowledge_document | DDL-T | 35 | A | AiKnowledgeDocumentDO / AiKnowledgeDocumentMapper |
| ai1_knowledge_document_image | DDL-T | 18 | A | AiKnowledgeDocumentImageDO / AiKnowledgeDocumentImageMapper |
| ai1_mcp | DDL-T | 19 | T | AiMcpDO / AiMcpMapper |
| ai1_mind_map | DO_ONLY | 12（DO） | A | AiMindMapDO / AiMindMapMapper |
| ai1_model | DDL-T | 20 | A | AiModelDO / AiModelMapper |
| ai1_model_provider | DDL-T | 15 | A | AiModelProviderDO / AiModelProviderMapper |
| ai1_music | DO_ONLY | 26（DO） | A | AiMusicDO / AiMusicMapper |
| ai1_ocr | DO_ONLY | 12（DO） | A | AiOcrDO / AiOcrMapper |
| ai1_ppt | DDL-T | 26 | A | AiPptDO / AiPptMapper |
| ai1_request_log | DDL-T | 26 | A | AiRequestLogDO / AiRequestLogMapper, AiUsageMapper |
| ai1_session | DDL-T | 13 | T | AiSessionDO / AiSessionMapper |
| ai1_session_message | DDL-T | 20 | T | AiSessionMessageDO / AiSessionMessageMapper, AiUsageMessageMapper |
| ai1_skill | DDL-T | 13 | T | AiSkillDO / AiSkillMapper |
| ai1_skill_file | DDL-T | 16 | T | AiSkillFileDO / AiSkillFileMapper |
| ai1_speech | DDL-T | 22 | A | AiSpeechDO / AiSpeechMapper |
| ai1_tool | DO_ONLY | 4（DO） | A | AiToolDO / AiToolMapper |
| ai1_video | DO_ONLY | 22（DO） | A | AiVideoDO / AiVideoMapper |
| ai1_workflow | DO_ONLY | 6（DO） | A | AiWorkflowDO / AiWorkflowMapper |
| ai1_write | DDL-T | 25 | A | AiWriteDO / AiWriteMapper |
| infra_api_access_log | DDL-M | 25 | A | ApiAccessLogDO / ApiAccessLogMapper |
| infra_api_error_log | DDL-M | 28 | A | ApiErrorLogDO / ApiErrorLogMapper |
| infra_codegen_column | DDL-M | 23 | G | CodegenColumnDO / CodegenColumnMapper |
| infra_codegen_table | DDL-M | 24 | G | CodegenTableDO / CodegenTableMapper |
| infra_config | DDL-M | 13 | G | ConfigDO / ConfigMapper |
| infra_data_source_config | DDL-M | 10 | G | DataSourceConfigDO / DataSourceConfigMapper |
| infra_file | DDL-M | 12 | G | FileDO / FileMapper |
| infra_file_config | DDL-M | 11 | G | FileConfigDO / FileConfigMapper |
| infra_file_content | DDL-M | 9 | G | FileContentDO / FileContentMapper |
| infra_job | DDL-M | 14 | G | JobDO / JobMapper |
| infra_job_log | DDL-M | 15 | G | JobLogDO / JobLogMapper |
| system_dept | DDL-M | 14 | T | DeptDO / DeptMapper |
| system_dict_data | DDL-M | 14 | G | DictDataDO / DictDataMapper |
| system_dict_type | DDL-M | 11 | G | DictTypeDO / DictTypeMapper |
| system_login_log | DDL-M | 15 | A | LoginLogDO / LoginLogMapper |
| system_mail_account | DDL-M | 14 | G | MailAccountDO / MailAccountMapper |
| system_mail_log | DDL-M | 23 | G | MailLogDO / MailLogMapper |
| system_mail_template | DDL-M | 15 | G | MailTemplateDO / MailTemplateMapper |
| system_menu | DDL-M | 19 | G | MenuDO / MenuMapper |
| system_notice | DDL-M | 11 | A | NoticeDO / NoticeMapper |
| system_notify_message | DDL-M | 17 | A | NotifyMessageDO / NotifyMessageMapper |
| system_notify_template | DDL-M | 14 | G | NotifyTemplateDO / NotifyTemplateMapper |
| system_oauth2_access_token | DDL-M | 15 | T | OAuth2AccessTokenDO / OAuth2AccessTokenMapper |
| system_oauth2_approve | DDL-M | 13 | A | OAuth2ApproveDO / OAuth2ApproveMapper |
| system_oauth2_client | DDL-M | 21 | G | OAuth2ClientDO / OAuth2ClientMapper |
| system_oauth2_code | DDL-M | 15 | A | OAuth2CodeDO / OAuth2CodeMapper |
| system_oauth2_refresh_token | DDL-M | 13 | T | OAuth2RefreshTokenDO / OAuth2RefreshTokenMapper |
| system_operate_log | DDL-M | 20 | A | OperateLogDO / OperateLogMapper |
| system_post | DDL-M | 12 | A | PostDO / PostMapper |
| system_role | DDL-M | 15 | T | RoleDO / RoleMapper |
| system_role_menu | DDL-M | 9 | T | RoleMenuDO / RoleMenuMapper |
| system_sms_channel | DDL-M | 13 | G | SmsChannelDO / SmsChannelMapper |
| system_sms_code | DDL-M | 15 | G | SmsCodeDO / SmsCodeMapper |
| system_sms_log | DDL-M | 27 | G | SmsLogDO / SmsLogMapper |
| system_sms_template | DDL-M | 16 | G | SmsTemplateDO / SmsTemplateMapper |
| system_social_client | DDL-M | 15 | T | SocialClientDO / SocialClientMapper |
| system_social_user | DDL-M | 16 | A | SocialUserDO / SocialUserMapper |
| system_social_user_bind | DDL-M | 11 | A | SocialUserBindDO / SocialUserBindMapper |
| system_tenant | DDL-M | 15 | G | TenantDO / TenantMapper |
| system_tenant_package | DDL-M | 10 | G | TenantPackageDO / TenantPackageMapper |
| system_user_post | DDL-M | 9 | A | UserPostDO / UserPostMapper |
| system_user_role | DDL-M | 9 | A | UserRoleDO / UserRoleMapper |
| system_users | DDL-M | 20 | T | AdminUserDO / AdminUserMapper |
| yudao_demo01_contact | DDL-M | 12 | A | Demo01ContactDO / Demo01ContactMapper |
| yudao_demo02_category | DDL-M | 9 | A | Demo02CategoryDO / Demo02CategoryMapper |
| yudao_demo03_course | DDL-M | 10 | A | Demo03CourseDO / Demo03CourseErpMapper, Demo03CourseInnerMapper, Demo03CourseNormalMapper |
| yudao_demo03_grade | DDL-M | 10 | A | Demo03GradeDO / Demo03GradeErpMapper, Demo03GradeInnerMapper, Demo03GradeNormalMapper |
| yudao_demo03_student | DDL-M | 11 | A | Demo03StudentDO / Demo03StudentErpMapper, Demo03StudentInnerMapper, Demo03StudentNormalMapper |

### 3.3 逐表字段、约束与访问证据

#### AI1

**`ai1_agent`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:152`；字段：`id` bigint, `code` varchar(64), `name` varchar(64), `description` varchar(512), `avatar` varchar(512), `category` int, `sort` int, `user_id` bigint, `public_status` bit, `status` tinyint, `system_prompt` text, `provider_id` bigint, `model_id` bigint, `temperature` double, `max_tokens` int, `welcome_message` varchar(1024), `preset_questions` varchar(1024), `skill_enabled` bit, `skill_ids` varchar(1024), `mcp_enabled` bit, `mcp_ids` varchar(1024), `knowledge_enabled` bit, `knowledge_base_ids` varchar(1024), `web_search_enabled` bit, `memory_enabled` bit, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U `CONSTRAINT "uk_tenant_code" UNIQUE ("tenant_id", "code")`；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`provider_id` → ai1_model_provider.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）；`skill_ids` → ai1_skill.id；`mcp_ids` → ai1_mcp.id；`knowledge_base_ids` → ai1_knowledge.id（集合字段，非关联表）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/agent/AiAgentDO.java:26`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/agent/AiAgentMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java:86`：`deleteById` (:110), `updateById` (:119), `updateById` (:132) 等。

**`ai1_agent_memory`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:252`；字段：`id` bigint, `agent_id` bigint, `user_id` bigint, `content` text, `last_message_id` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`agent_id` → ai1_agent.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/memory/AiAgentMemoryDO.java:19`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/memory/AiAgentMemoryMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/memory/AiAgentMemoryServiceImpl.java:65`：`updateById` (:96), `deleteByIds` (:113), `selectById` (:117) 等。

**`ai1_asr`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `modelId` Long, `modelName` String, `platform` String, `model` String, `fileName` String, `audioUrl` String, `status` Integer, `originalText` String, `errorMessage` String, `duration` Integer；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/asr/AiAsrDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/asr/AiAsrMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/asr/AiAsrServiceImpl.java:45`：`insert` (:101), `selectPageByUserId` (:107), `deleteById` (:120) 等。

**`ai1_drama_audio`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `characterId` Long, `type` Integer, `name` String, `text` String, `voice` String, `storyboardId` Long, `duration` Double, `fileUrl` String, `storyboardIds` List<Long>, `volume` Double, `startOffset` Double, `musicId` Long；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaAudioDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaAudioMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java:120`：`deleteByCharacterId` (:198), `deleteByProjectId` (:842), `selectListByProjectId` (:1226) 等。

**`ai1_drama_canvas`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `revision` Long, `document` Map<String, Object>；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaCanvasDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaCanvasMapper.java:14`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaCanvasServiceImpl.java:69`：`selectByProjectId` (:81), `selectByProjectId` (:92), `insert` (:100) 等。

**`ai1_drama_character`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `name` String, `aliases` String, `roleLevel` String, `sex` Integer, `ageRange` String, `personalityTags` List<String>, `costumeTier` Integer, `description` String, `prompt` String, `referenceImageUrl` String, `voiceDescription` String, `sampleText` String, `sampleAudioId` Long；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaCharacterDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaCharacterMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java:112`：`selectListByProjectId` (:152), `selectByIds` (:160), `insert` (:176) 等。

**`ai1_drama_character_appearance`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `characterId` Long, `appearanceIndex` Integer, `changeReason` String, `description` String, `referenceImageUrl` String, `imageUrls` List<String>, `imageDescriptions` List<String>, `selectedIndex` Integer, `previousImageUrls` List<String>, `previousDescriptions` List<String>, `modelId` Long, `taskId` String, `status` Integer, `errorMessage` String；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaCharacterAppearanceDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaCharacterAppearanceMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java:114`：`insert` (:177), `deleteByCharacterIds` (:197), `selectListByCharacterIds` (:221) 等。

**`ai1_drama_director`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `nodeId` String, `revision` Long, `document` Map<String, Object>；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaDirectorDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaDirectorMapper.java:14`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaCanvasServiceImpl.java:71`：`selectByProjectIdAndNodeId` (:198), `selectByProjectIdAndNodeId` (:219), `insert` (:227) 等。

**`ai1_drama_location`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `name` String, `description` String, `crowd` Boolean, `crowdDescription` String, `availableSlots` List<String>, `descriptions` List<String>, `referenceImageUrl` String, `imageUrls` List<String>, `imageDescriptions` List<String>, `selectedIndex` Integer, `previousImageUrls` List<String>, `previousDescriptions` List<String>, `modelId` Long, `taskId` String, `status` Integer, `errorMessage` String；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaLocationDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaLocationMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java:116`：`selectListByProjectId` (:395), `selectById` (:400), `insert` (:414) 等。

**`ai1_drama_motion_reference`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `name` String, `fileUrl` String, `duration` Double；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaMotionReferenceDO.java:14`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaMotionReferenceMapper.java:16`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java:122`：`deleteByProjectId` (:843), `selectListByProjectId` (:1405), `insert` (:1426) 等。

**`ai1_drama_project`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `name` String, `description` String, `idea` String, `style` Integer, `aestheticSkillId` Long, `directorSkillId` Long, `storyboardSkillIds` List<Long>, `status` Integer, `publicStatus` Boolean, `composeAspectRatio` String, `composeTransitionType` Integer, `composeTransitionDurationSeconds` Double, `composeStatus` Integer, `composeTaskId` String, `composeProgress` Integer, `composeFileUrl` String, `composeDuration` Double, `composeStoryboardCount` Integer, `composeErrorMessage` String, `composeFinishTime` LocalDateTime, `composeVideos` List<ComposeVideo>；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaProjectDO.java:27`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaProjectMapper.java:32`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaProjectServiceImpl.java:75`：`insert` (:104), `updateForSave` (:114), `updateById` (:121) 等。

**`ai1_drama_script`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `title` String, `tone` String, `outline` String, `content` String, `source` Integer, `creationMode` Integer, `sourceMaterial` String, `worldbuilding` String, `revisionNote` String；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaScriptDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaScriptMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaScriptServiceImpl.java:268`：`selectLatestByProjectId` (:299), `selectListByProjectId` (:305), `selectIdListByProjectIds` (:314) 等。

**`ai1_drama_storyboard`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `scriptId` Long, `sceneNo` Integer, `title` String, `sourceText` String, `sceneText` String, `sceneType` Integer, `shotType` String, `cameraMove` String, `duration` Integer, `photographyRules` Map<String, Object>, `actingNotes` List<ActingNote>, `imagePrompt` String, `videoPrompt` String, `dialogues` List<Dialogue>, `characters` List<CharacterRef>, `locationId` Long, `visualAssetIds` List<Long>, `continuity` Continuity, `taskId` String, `videoStatus` Integer, `videoUrl` String, `lastFrameUrl` String, `videoModelId` Long, `videoModel` String, `videoResolution` String, `errorMessage` String；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaStoryboardDO.java:24`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaStoryboardMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaStoryboardServiceImpl.java:115`：`selectListByProjectId` (:140), `selectListByProjectIds` (:148), `selectById` (:153) 等。

**`ai1_drama_video_submission`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `requestId` String, `projectId` Long, `storyboardId` Long, `parametersHash` String, `modelId` Long, `model` String, `firstFrameUrl` String, `taskId` String, `status` Integer, `videoUrl` String, `lastFrameUrl` String, `errorMessage` String, `previousVideo` VideoSnapshot；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaVideoSubmissionDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaVideoSubmissionMapper.java:19`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaStoryboardServiceImpl.java:117`：`deleteByStoryboardIds` (:241), `deleteByStoryboardIds` (:253), `deleteByProjectId` (:267) 等。

**`ai1_drama_visual_asset`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `projectId` Long, `storyboardId` Long, `parentId` Long, `kind` Integer, `title` String, `prompt` String, `referenceImages` ReferenceImages, `imageUrl` String, `modelId` Long, `model` String, `sourceHash` String, `taskId` String, `status` Integer, `errorMessage` String；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`project_id` → ai1_drama_project.id。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/drama/AiDramaVisualAssetDO.java:21`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/drama/AiDramaVisualAssetMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java:118`：`selectListByProjectId` (:554), `selectById` (:559), `selectByIds` (:567) 等。

**`ai1_image`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `prompt` String, `negativePrompt` String, `inputImages` List<InputImage>, `platform` String, `mode` Integer, `modelId` Long, `model` String, `providerId` Long, `width` Integer, `height` Integer, `status` Integer, `progress` Integer, `finishTime` LocalDateTime, `errorMessage` String, `picUrl` String, `publicStatus` Boolean, `options` Options, `midjourneyOptions` MidjourneyOptions, `seedreamOptions` SeedreamOptions, `taskId` String, `parentId` Long；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`provider_id` → ai1_model_provider.id；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/image/AiImageDO.java:28`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/image/AiImageMapper.java:23`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/image/AiImageServiceImpl.java:97`：`selectPageMy` (:104), `selectPage` (:109), `selectById` (:114) 等。

**`ai1_knowledge`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:310`；字段：`id` bigint, `name` varchar(100), `description` varchar(500), `avatar` varchar(512), `user_id` bigint, `public_status` bit, `status` tinyint, `embedding_model_id` bigint, `rerank_model_id` bigint, `rerank_model` varchar(100), `ocr_model_id` bigint, `retrieval_mode` varchar(16), `search_index_status` tinyint, `search_config` text, `parse_config` text, `dedup_config` text, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`embedding_model_id` → ai1_model.id；`ocr_model_id` → ai1_model.id；`rerank_model_id` → ai1_model.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/knowledge/AiKnowledgeDO.java:24`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/knowledge/AiKnowledgeMapper.java:19`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeServiceImpl.java:49`：`insert` (:71), `updateById` (:82), `updateNullableFields` (:83) 等。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/AiKnowledgeIndexServiceImpl.java:139`：`selectById` (:216)。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/elasticsearch/AiKnowledgeKeywordIndexer.java:82`：`selectById` (:391), `updateById` (:489)。

**`ai1_knowledge_chunk`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:375`；字段：`id` bigint, `knowledge_id` bigint, `document_id` bigint, `content` text, `content_length` int, `vector_id` varchar(100), `tokens` int, `retrieval_count` int, `status` tinyint, `sort` int, `paragraph_index` int, `content_hash` char(64), `source` tinyint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`document_id` → ai1_knowledge_document.id；`knowledge_id` → ai1_knowledge.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/knowledge/AiKnowledgeChunkDO.java:17`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/knowledge/AiKnowledgeChunkMapper.java:20`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeChunkServiceImpl.java:41`：`selectById` (:61), `selectByIds` (:69), `selectListByVectorIds` (:77) 等。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/AiKnowledgeIndexServiceImpl.java:143`：`selectByIds` (:360), `selectById` (:381), `selectById` (:389) 等。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/elasticsearch/AiKnowledgeKeywordIndexer.java:80`：`selectByIds` (:192), `selectList` (:433)。

**`ai1_knowledge_document`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:336`；字段：`id` bigint, `knowledge_id` bigint, `name` varchar(255), `url` varchar(1024), `content` clob, `content_length` int, `tokens` int, `retrieval_count` int, `process_status` tinyint, `process_error_message` text, `process_duration` bigint, `process_metadata` clob, `chunk_count` int, `chunk_strategy` tinyint, `chunk_max_tokens` int, `chunk_overlap_tokens` int, `delimiter` varchar(255), `chunk_regex` varchar(255), `chunk_model_id` bigint, `file_type` varchar(32), `file_size` bigint, `source` tinyint, `content_hash` char(64), `page_count` int, `element_count` int, `table_count` int, `image_count` int, `md_content` clob, `replace_document_id` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`knowledge_id` → ai1_knowledge.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/knowledge/AiKnowledgeDocumentDO.java:26`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/knowledge/AiKnowledgeDocumentMapper.java:25`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeChunkServiceImpl.java:43`：`updateById` (:240), `selectById` (:256)。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentServiceImpl.java:69`：`insertBatch` (:221), `selectListByKnowledgeIdAndName` (:335), `selectListByKnowledgeIdAndContentHash` (:341) 等。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/AiKnowledgeIndexServiceImpl.java:141`：`selectById` (:211), `updateById` (:242), `updateById` (:289) 等。

**`ai1_knowledge_document_image`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:398`；字段：`id` bigint, `knowledge_id` bigint, `document_id` bigint, `sort` int, `page_no` int, `caption` text, `figure_no` varchar(64), `figure_title` varchar(512), `section_title` varchar(512), `chunk_id` bigint, `ocr_text` text, `url` varchar(1024), `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`document_id` → ai1_knowledge_document.id；`knowledge_id` → ai1_knowledge.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/knowledge/AiKnowledgeDocumentImageDO.java:15`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/knowledge/AiKnowledgeDocumentImageMapper.java:18`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentImageServiceImpl.java:60`：`insertBatch` (:101), `updateById` (:220), `updateById` (:255) 等。

**`ai1_mcp`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:229`；字段：`id` bigint, `name` varchar(100), `transport` varchar(32), `url` varchar(200), `headers` varchar(500), `config` text, `status` tinyint, `description` text, `request_timeout_ms` bigint, `user_id` bigint, `public_status` bit, `allowed_tools` text, `tools_snapshot` text, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/mcp/AiMcpDO.java:23`，extends `TenantBaseDO`。
  - `tools_snapshot` ↔ `snapshotTools` 有显式 `@TableField(value = "tools_snapshot")`，不是字段漂移（DO:97-98）。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/mcp/AiMcpMapper.java:19`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java:116`：`selectById` (:153), `selectPage` (:158), `selectByIds` (:166) 等。

**`ai1_mind_map`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `platform` String, `modelId` Long, `model` String, `prompt` String, `generatedContent` String, `errorMessage` String, `requestId` String, `inputTokens` Long, `outputTokens` Long, `totalTokens` Long；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/mindmap/AiMindMapDO.java:17`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/mindmap/AiMindMapMapper.java:16`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/mindmap/AiMindMapServiceImpl.java:80`：`insert` (:100), `updateById` (:187), `deleteById` (:220) 等。

**`ai1_model`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:286`；字段：`id` bigint, `provider_id` bigint, `name` varchar(64), `description` varchar(255), `icon_url` varchar(1024), `model` varchar(100), `platform` varchar(32), `type` tinyint, `sort` int, `status` tinyint, `temperature` double, `max_tokens` int, `input_modalities` varchar(64), `reasoning_config` text, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`provider_id` → ai1_model_provider.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/model/AiModelDO.java:27`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/model/AiModelMapper.java:20`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelProviderServiceImpl.java:90`：`updateByProviderId` (:125), `selectCountByProviderId` (:134), `selectListByProviderId` (:238) 等。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelServiceImpl.java:90`：`insert` (:114), `updateForSave` (:139), `deleteById` (:192) 等。

**`ai1_model_provider`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:267`；字段：`id` bigint, `name` varchar(255), `api_key` varchar(1024), `platform` varchar(32), `url` varchar(1024), `status` tinyint, `headers` varchar(2048), `remark` varchar(512), `avatar` varchar(512), `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/model/AiModelProviderDO.java:22`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/model/AiModelProviderMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelProviderServiceImpl.java:88`：`insert` (:104), `updateForSave` (:121), `deleteById` (:138) 等。

**`ai1_music`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `generateMode` Integer, `platform` String, `modelId` Long, `model` String, `providerId` Long, `title` String, `prompt` String, `lyric` String, `tags` String, `makeInstrumental` Boolean, `refMusicId` Long, `extendSeconds` Integer, `coverUrl` String, `audioUrl` String, `videoUrl` String, `duration` Double, `status` Integer, `progress` Integer, `errorMessage` String, `publicStatus` Boolean, `playCount` Integer, `taskId` String, `clipId` String, `finishTime` LocalDateTime；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`provider_id` → ai1_model_provider.id；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/music/AiMusicDO.java:23`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/music/AiMusicMapper.java:25`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/music/AiMusicServiceImpl.java:102`：`insert` (:130), `insert` (:155), `insert` (:177) 等。

**`ai1_ocr`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `modelId` Long, `modelName` String, `platform` String, `model` String, `fileName` String, `imageUrl` String, `status` Integer, `originalText` String, `errorMessage` String, `duration` Integer；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/ocr/AiOcrDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/ocr/AiOcrMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/ocr/AiOcrServiceImpl.java:45`：`insert` (:84), `selectPageByUserId` (:90), `deleteById` (:103) 等。

**`ai1_ppt`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:1`；字段：`id` bigint, `user_id` bigint, `title` varchar(255), `source` tinyint, `content` varchar(65535), `file_url` varchar(1024), `prompt` varchar(1024), `mode` tinyint, `language` varchar(16), `page_count` int, `chat_model_id` bigint, `image_model_id` bigint, `slides` varchar(65535), `cover_url` varchar(1024), `slide_count` int, `finish_count` int, `status` tinyint, `attempt` int, `error_message` varchar(1024), `finish_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`chat_model_id` → ai1_model.id；`image_model_id` → ai1_model.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/ppt/AiPptDO.java:26`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/ppt/AiPptMapper.java:21`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/ppt/AiPptServiceImpl.java:141`：`insert` (:167), `selectById` (:283), `selectById` (:430) 等。

**`ai1_request_log`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:85`；字段：`id` bigint, `request_id` varchar(64), `user_id` bigint, `biz_type` tinyint, `biz_id` bigint, `agent_id` bigint, `session_id` bigint, `platform` varchar(32), `model_id` bigint, `model` varchar(64), `status` tinyint, `error_message` varchar(4096), `begin_time` timestamp, `end_time` timestamp, `duration` bigint, `input_tokens` bigint, `output_tokens` bigint, `total_tokens` bigint, `cache_read_input_tokens` bigint, `response_metadata` varchar(65535), `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`agent_id` → ai1_agent.id；`model_id` → ai1_model.id；`session_id` → ai1_session.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/requestlog/AiRequestLogDO.java:33`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/requestlog/AiRequestLogMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/requestlog/AiRequestLogServiceImpl.java:52`：`insert` (:181), `selectById` (:188), `selectPage` (:193) 等。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/usage/AiUsageMapper.java:25`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/usage/AiUsageServiceImpl.java:81`：`selectSummaryMap` (:94), `selectTrendMapList` (:160), `selectGroupMapList` (:206)。

**`ai1_session`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:188`；字段：`id` bigint, `agent_id` bigint, `user_id` bigint, `title` varchar(64), `pinned` bit, `pinned_time` timestamp, `model_id` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`agent_id` → ai1_agent.id；`model_id` → ai1_model.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/session/AiSessionDO.java:20`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/session/AiSessionMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionServiceImpl.java:39`：`insert` (:60), `updateTitleAndPinned` (:74), `updateModelId` (:87) 等。

**`ai1_session_message`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:205`；字段：`id` bigint, `session_id` bigint, `role` varchar(16), `parts` text, `status` tinyint, `model_id` bigint, `model` varchar(128), `request_id` varchar(64), `input_tokens` bigint, `output_tokens` bigint, `total_tokens` bigint, `attachment_urls` varchar(4096), `chunk_ids` varchar(2048), `web_search_pages` text, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`session_id` → ai1_session.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/session/AiSessionMessageDO.java:31`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/session/AiSessionMessageMapper.java:21`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java:56`：`selectCountBySessionId` (:166), `insert` (:173), `insert` (:179) 等。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/usage/AiUsageMessageMapper.java:22`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/usage/AiUsageServiceImpl.java:83`：`selectUsageCount` (:93), `selectUsageTrendMapList` (:152), `selectUsageGroupMapList` (:200)。

**`ai1_skill`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:115`；字段：`id` bigint, `name` varchar(100), `description` varchar(1024), `version` varchar(32), `status` tinyint, `user_id` bigint, `public_status` bit, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/skill/AiSkillDO.java:18`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/skill/AiSkillMapper.java:18`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/skill/AiSkillServiceImpl.java:100`：`insert` (:140), `updateById` (:152), `deleteById` (:168) 等。

**`ai1_skill_file`** — DDL-T；租户模式 `T`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:132`；字段：`id` bigint, `skill_id` bigint, `parent_id` bigint, `name` varchar(200), `type` tinyint, `file_type` varchar(20), `content` text, `file_size` int, `locked` bit, `sort` int, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`skill_id` → ai1_skill.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/skill/AiSkillFileDO.java:17`，extends `TenantBaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/skill/AiSkillFileMapper.java:17`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/skill/AiSkillFileServiceImpl.java:56`：`insertBatch` (:78), `insert` (:94), `insert` (:103) 等。

**`ai1_speech`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:30`；字段：`id` bigint, `user_id` bigint, `model_id` bigint, `platform` varchar(32), `model` varchar(64), `provider_id` bigint, `input_text` varchar(65535), `voice` varchar(64), `format` varchar(16), `speed` decimal(4, 2), `status` tinyint, `task_id` varchar(128), `audio_url` varchar(1024), `audio_size` int, `error_message` varchar(1024), `finish_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`provider_id` → ai1_model_provider.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/speech/AiSpeechDO.java:19`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/speech/AiSpeechMapper.java:21`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/speech/AiSpeechServiceImpl.java:74`：`insert` (:115), `updateByIdAndStatus` (:158), `updateByIdAndStatus` (:179) 等。

**`ai1_tool`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `name` String, `description` String, `status` Integer；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/model/AiToolDO.java:16`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/model/AiToolMapper.java:18`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiToolServiceImpl.java:32`：`insert` (:44), `updateById` (:57), `deleteById` (:65) 等。

**`ai1_video`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `userId` Long, `type` Integer, `mode` String, `platform` String, `modelId` Long, `model` String, `providerId` Long, `prompt` String, `resolution` String, `ratio` String, `duration` Integer, `options` Options, `inputUrls` Map<String, List<String>>, `status` Integer, `progress` Integer, `taskId` String, `errorMessage` String, `finishTime` LocalDateTime, `videoUrl` String, `coverUrl` String, `publicStatus` Boolean；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`provider_id` → ai1_model_provider.id；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/video/AiVideoDO.java:29`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/video/AiVideoMapper.java:24`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/video/AiVideoServiceImpl.java:95`：`insert` (:130), `updateByIdAndStatus` (:178), `selectPageByUserId` (:191) 等。

**`ai1_workflow`** — DO_ONLY；租户模式 `A`。

- 未找到建表声明。DO 自有字段：`id` Long, `name` String, `code` String, `graph` String, `remark` String, `status` Integer；继承 BaseDO。PK / U / I / FK / 实际 tenant_id 全部 UNKNOWN。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/workflow/AiWorkflowDO.java:15`，extends `BaseDO`。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/workflow/AiWorkflowMapper.java:16`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/workflow/AiWorkflowServiceImpl.java:36`：`insert` (:45), `updateById` (:57), `deleteById` (:66) 等。

**`ai1_write`** — DDL-T；租户模式 `A`。

- DDL：`yudao-module-ai1-springai/src/test/resources/sql/create_tables.sql:56`；字段：`id` bigint, `user_id` bigint, `type` int, `platform` varchar(255), `model_id` bigint, `model` varchar(255), `prompt` varchar(65535), `generated_content` varchar(65535), `original_content` varchar(65535), `length` tinyint, `format` tinyint, `tone` tinyint, `language` tinyint, `scene_params` varchar(1000), `error_message` varchar(255), `request_id` varchar(64), `input_tokens` bigint, `output_tokens` bigint, `total_tokens` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`model_id` → ai1_model.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/creation/write/AiWriteDO.java:23`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/creation/write/AiWriteMapper.java:16`。
  - `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/write/AiWriteServiceImpl.java:65`：`insert` (:85), `updateById` (:213), `deleteById` (:274) 等。

#### system

**`system_dept`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:483`；字段：`id` bigint, `name` varchar(30), `parent_id` bigint, `sort` int, `leader_user_id` bigint, `phone` varchar(11), `email` varchar(50), `status` tinyint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`leader_user_id` → system_users.id；`parent_id` → system_dept.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/dept/DeptDO.java:18`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/dept/DeptMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dept/DeptServiceImpl.java:43`：`insert` (:63), `updateById` (:83), `selectCountByParentId` (:93) 等。

**`system_dict_data`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:528`；字段：`id` bigint, `sort` int, `label` varchar(100), `value` varchar(100), `dict_type` varchar(100), `status` tinyint, `color_type` varchar(100), `css_class` varchar(100), `remark` varchar(500), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`dict_type` → system_dict_type.type（字典项）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/dict/DictDataDO.java:15`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/dict/DictDataMapper.java:16`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dict/DictDataServiceImpl.java:46`：`selectListByStatusAndDictType` (:50), `selectPage` (:57), `selectById` (:62) 等。

**`system_dict_type`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:2744`；字段：`id` bigint, `name` varchar(100), `type` varchar(100), `status` tinyint, `remark` varchar(500), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `deleted_time` datetime。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/dict/DictTypeDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/dict/DictTypeMapper.java:15`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dict/DictTypeServiceImpl.java:33`：`selectPage` (:37), `selectById` (:42), `selectByType` (:47) 等。

**`system_login_log`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:3246`；字段：`id` bigint, `log_type` bigint, `trace_id` varchar(64), `user_id` bigint, `user_type` tinyint, `username` varchar(50), `result` tinyint, `user_ip` varchar(50), `user_agent` varchar(512), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_username`(`username` ASC) USING BTREE`、`INDEX `idx_create_time`(`create_time` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/logger/LoginLogDO.java:20`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/logger/LoginLogMapper.java:12`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/LoginLogServiceImpl.java:22`：`selectById` (:26), `selectPage` (:31), `insert` (:37)。

**`system_mail_account`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:3277`；字段：`id` bigint, `mail` varchar(255), `username` varchar(255), `password` varchar(255), `host` varchar(255), `port` int, `ssl_enable` bit(1), `starttls_enable` bit(1), `timeout` int, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/mail/MailAccountDO.java:19`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/mail/MailAccountMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailAccountServiceImpl.java:35`：`insert` (:43), `updateById` (:55), `deleteById` (:69) 等。

**`system_mail_log`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:3309`；字段：`id` bigint, `user_id` bigint, `user_type` tinyint, `to_mails` varchar(1024), `cc_mails` varchar(1024), `bcc_mails` varchar(1024), `account_id` bigint, `from_mail` varchar(255), `template_id` bigint, `template_code` varchar(63), `template_nickname` varchar(255), `template_title` varchar(255), `template_content` text, `template_params` varchar(255), `send_status` tinyint, `send_time` datetime, `send_message_id` varchar(255), `send_exception` varchar(4096), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`template_id` → 对应消息/邮件/短信模板（按业务）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/mail/MailLogDO.java:26`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/mail/MailLogMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailLogServiceImpl.java:31`：`selectPage` (:35), `selectById` (:40), `insert` (:62) 等。

**`system_mail_template`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:3346`；字段：`id` bigint, `name` varchar(63), `code` varchar(63), `account_id` bigint, `nickname` varchar(255), `title` varchar(255), `content` varchar(10240), `params` varchar(255), `status` tinyint, `remark` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/mail/MailTemplateDO.java:21`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/mail/MailTemplateMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailTemplateServiceImpl.java:57`：`insert` (:67), `updateById` (:83), `selectByCode` (:88) 等。

**`system_menu`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:3378`；字段：`id` bigint, `name` varchar(50), `permission` varchar(100), `type` tinyint, `sort` int, `parent_id` bigint, `path` varchar(200), `icon` varchar(100), `component` varchar(255), `component_name` varchar(255), `status` tinyint, `visible` bit(1), `keep_alive` bit(1), `always_show` bit(1), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`parent_id` → system_menu.id。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/permission/MenuDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/permission/MenuMapper.java:12`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/MenuServiceImpl.java:47`：`insert` (:67), `selectById` (:77), `updateById` (:89) 等。

**`system_notice`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:6918`；字段：`id` bigint, `title` varchar(50), `content` text, `type` tinyint, `status` tinyint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/notice/NoticeDO.java:16`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/notice/NoticeMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notice/NoticeServiceImpl.java:27`：`insert` (:32), `updateById` (:42), `deleteById` (:50) 等。

**`system_notify_message`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:6946`；字段：`id` bigint, `user_id` bigint, `user_type` tinyint, `template_id` bigint, `template_code` varchar(64), `template_nickname` varchar(63), `template_content` varchar(1024), `template_type` int, `template_params` varchar(255), `read_status` bit(1), `read_time` datetime, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_user_id_user_type_read_status`(`user_id` ASC, `user_type` ASC, `read_status` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`template_id` → 对应消息/邮件/短信模板（按业务）；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/notify/NotifyMessageDO.java:20`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/notify/NotifyMessageMapper.java:16`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notify/NotifyMessageServiceImpl.java:27`：`insert` (:36), `selectPage` (:42), `selectPage` (:47) 等。

**`system_notify_template`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7073`；字段：`id` bigint, `name` varchar(63), `code` varchar(64), `nickname` varchar(255), `content` varchar(1024), `type` tinyint, `params` varchar(255), `status` tinyint, `remark` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/notify/NotifyTemplateDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/notify/NotifyTemplateMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notify/NotifyTemplateServiceImpl.java:44`：`insert` (:54), `updateById` (:70), `deleteById` (:85) 等。

**`system_oauth2_access_token`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7101`；字段：`id` bigint, `user_id` bigint, `user_type` tinyint, `user_info` varchar(512), `access_token` varchar(255), `refresh_token` varchar(32), `client_id` varchar(255), `scopes` varchar(255), `expires_time` datetime, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_access_token`(`access_token` ASC) USING BTREE`、`INDEX `idx_refresh_token`(`refresh_token` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`client_id` → system_oauth2_client.client_id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/oauth2/OAuth2AccessTokenDO.java:25`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/oauth2/OAuth2AccessTokenMapper.java:18`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceImpl.java:63`：`selectByAccessToken` (:126), `selectByAccessToken` (:160), `selectListByUserIdAndUserType` (:175) 等。

**`system_oauth2_approve`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7132`；字段：`id` bigint, `user_id` bigint, `user_type` tinyint, `client_id` varchar(255), `scope` varchar(255), `approved` bit(1), `expires_time` datetime, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_user_id_user_type_client_id`(`user_id` ASC, `user_type` ASC, `client_id` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`client_id` → system_oauth2_client.client_id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/oauth2/OAuth2ApproveDO.java:20`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/oauth2/OAuth2ApproveMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2ApproveServiceImpl.java:38`：`selectListByUserIdAndUserTypeAndClientId` (:84), `update` (:96), `insert` (:100)。

**`system_oauth2_client`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7160`；字段：`id` bigint, `client_id` varchar(255), `secret` varchar(255), `name` varchar(255), `logo` varchar(255), `description` varchar(255), `status` tinyint, `access_token_validity_seconds` int, `refresh_token_validity_seconds` int, `redirect_uris` varchar(255), `authorized_grant_types` varchar(255), `scopes` varchar(255), `auto_approve_scopes` varchar(255), `authorities` varchar(255), `resource_ids` varchar(255), `additional_information` varchar(4096), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_client_id`(`client_id` ASC) USING BTREE`；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`client_id` → system_oauth2_client.client_id。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/oauth2/OAuth2ClientDO.java:22`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/oauth2/OAuth2ClientMapper.java:17`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2ClientServiceImpl.java:40`：`insert` (:47), `updateById` (:62), `deleteById` (:72) 等。

**`system_oauth2_code`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7200`；字段：`id` bigint, `user_id` bigint, `user_type` tinyint, `code` varchar(32), `client_id` varchar(255), `scopes` varchar(255), `expires_time` datetime, `redirect_uri` varchar(255), `state` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_code`(`code` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`client_id` → system_oauth2_client.client_id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/oauth2/OAuth2CodeDO.java:20`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/oauth2/OAuth2CodeMapper.java:12`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2CodeServiceImpl.java:33`：`insert` (:43), `selectByCode` (:49), `deleteById` (:56)。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceImpl.java:67`：`selectListByUserIdsAndUserType` (:200)。

**`system_oauth2_refresh_token`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7230`；字段：`id` bigint, `user_id` bigint, `refresh_token` varchar(32), `user_type` tinyint, `client_id` varchar(255), `scopes` varchar(255), `expires_time` datetime, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_refresh_token`(`refresh_token` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`client_id` → system_oauth2_client.client_id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/oauth2/OAuth2RefreshTokenDO.java:19`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/oauth2/OAuth2RefreshTokenMapper.java:16`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceImpl.java:65`：`selectByRefreshToken` (:92), `deleteById` (:106), `selectByRefreshToken` (:131) 等。

**`system_operate_log`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7258`；字段：`id` bigint, `trace_id` varchar(64), `user_id` bigint, `user_type` tinyint, `type` varchar(50), `sub_type` varchar(50), `biz_id` bigint, `action` varchar(2000), `success` bit(1), `extra` varchar(2000), `request_method` varchar(16), `request_url` varchar(255), `user_ip` varchar(50), `user_agent` varchar(512), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_user_id`(`user_id` ASC) USING BTREE`、`INDEX `idx_create_time`(`create_time` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/logger/OperateLogDO.java:15`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/logger/OperateLogMapper.java:12`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/OperateLogServiceImpl.java:26`：`insert` (:31), `selectById` (:36), `selectPage` (:41) 等。

**`system_post`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7294`；字段：`id` bigint, `code` varchar(64), `name` varchar(50), `sort` int, `status` tinyint, `remark` varchar(500), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/dept/PostDO.java:16`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/dept/PostMapper.java:14`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dept/PostServiceImpl.java:34`：`insert` (:43), `updateById` (:54), `deleteById` (:62) 等。

**`system_role`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7324`；字段：`id` bigint, `name` varchar(30), `code` varchar(100), `sort` int, `data_scope` tinyint, `data_scope_dept_ids` varchar(500), `status` tinyint, `type` tinyint, `remark` varchar(500), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/permission/RoleDO.java:22`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/permission/RoleMapper.java:16`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/RoleServiceImpl.java:52`：`insert` (:67), `updateById` (:86), `updateById` (:104) 等。

**`system_role_menu`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:7374`；字段：`id` bigint, `role_id` bigint, `menu_id` bigint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_role_id`(`role_id` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`menu_id` → system_menu.id；`role_id` → system_role.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/permission/RoleMenuDO.java:15`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/permission/RoleMenuMapper.java:12`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java:48`：`selectListByRoleId` (:142), `insertBatch` (:149), `deleteListByRoleIdAndMenuIds` (:157) 等。

**`system_sms_channel`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:9784`；字段：`id` bigint, `signature` varchar(12), `code` varchar(63), `status` tinyint, `remark` varchar(255), `api_key` varchar(128), `api_secret` varchar(128), `callback_url` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/sms/SmsChannelDO.java:19`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/sms/SmsChannelMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsChannelServiceImpl.java:35`：`insert` (:43), `updateById` (:53), `deleteById` (:65) 等。

**`system_sms_code`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:9814`；字段：`id` bigint, `mobile` varchar(11), `code` varchar(6), `create_ip` varchar(15), `scene` tinyint, `today_index` tinyint, `used` tinyint, `used_time` datetime, `used_ip` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_mobile`(`mobile` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/sms/SmsCodeDO.java:20`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/sms/SmsCodeMapper.java:9`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsCodeServiceImpl.java:39`：`selectLastByMobile` (:59), `selectLastByMobile` (:62), `insert` (:91) 等。

**`system_sms_log`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:9844`；字段：`id` bigint, `channel_id` bigint, `channel_code` varchar(63), `template_id` bigint, `template_code` varchar(63), `template_type` tinyint, `template_content` text, `template_params` text, `api_template_id` varchar(63), `mobile` varchar(11), `user_id` bigint, `user_type` tinyint, `send_status` tinyint, `send_time` datetime, `api_send_code` varchar(63), `api_send_msg` varchar(255), `api_request_id` varchar(255), `api_serial_no` varchar(255), `receive_status` tinyint, `receive_time` datetime, `api_receive_code` varchar(63), `api_receive_msg` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`channel_id` → system_sms_channel.id；`template_id` → 对应消息/邮件/短信模板（按业务）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/sms/SmsLogDO.java:23`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/sms/SmsLogMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsLogServiceImpl.java:29`：`insert` (:51), `updateById` (:60), `selectByApiSerialNo` (:72) 等。

**`system_sms_template`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:9885`；字段：`id` bigint, `type` tinyint, `status` tinyint, `code` varchar(63), `name` varchar(63), `content` varchar(255), `params` varchar(255), `remark` varchar(255), `api_template_id` varchar(63), `channel_id` bigint, `channel_code` varchar(63), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`channel_id` → system_sms_channel.id。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/sms/SmsTemplateDO.java:23`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/sms/SmsTemplateMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsTemplateServiceImpl.java:50`：`insert` (:68), `updateById` (:90), `deleteById` (:100) 等。

**`system_social_client`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:9931`；字段：`id` bigint, `name` varchar(255), `social_type` tinyint, `user_type` tinyint, `client_id` varchar(255), `client_secret` varchar(255), `agent_id` varchar(255), `public_key` varchar(2048), `status` tinyint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`client_id` → system_oauth2_client.client_id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/social/SocialClientDO.java:20`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/social/SocialClientMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/social/SocialClientServiceImpl.java:173`：`selectListByUserType` (:219), `selectBySocialTypeAndUserType` (:316), `selectBySocialTypeAndUserType` (:359) 等。

**`system_social_user`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:9968`；字段：`id` bigint UNSIGNED, `type` tinyint, `openid` varchar(32), `token` varchar(256), `raw_token_info` varchar(1024), `nickname` varchar(32), `avatar` varchar(255), `raw_user_info` varchar(1024), `code` varchar(256), `state` varchar(256), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_type_openid`(`type` ASC, `openid` ASC) USING BTREE`、`INDEX `idx_type_code_state`(`type` ASC, `code` ASC, `state` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/social/SocialUserDO.java:15`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/social/SocialUserMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/social/SocialUserServiceImpl.java:44`：`selectByIds` (:57), `selectByTypeAndOpenid` (:86), `selectById` (:103) 等。

**`system_social_user_bind`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10000`；字段：`id` bigint UNSIGNED, `user_id` bigint, `user_type` tinyint, `social_type` tinyint, `social_user_id` bigint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_user_type_social_user_id`(`user_type` ASC, `social_user_id` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`social_user_id` → system_social_user.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/social/SocialUserBindDO.java:16`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/social/SocialUserBindMapper.java:11`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/social/SocialUserServiceImpl.java:42`：`selectListByUserIdAndUserType` (:52), `deleteByUserTypeAndSocialUserId` (:69), `deleteByUserTypeAndUserIdAndSocialType` (:72) 等。

**`system_tenant`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10026`；字段：`id` bigint, `name` varchar(30), `contact_user_id` bigint, `contact_name` varchar(30), `contact_mobile` varchar(500), `status` tinyint, `websites` varchar(1024), `package_id` bigint, `expire_time` datetime, `account_count` int, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`contact_user_id` → system_users.id；`package_id` → system_tenant_package.id。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/tenant/TenantDO.java:21`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/tenant/TenantMapper.java:14`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java:63`：`selectList` (:79), `insert` (:110), `updateById` (:118) 等。

**`system_tenant_package`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10060`；字段：`id` bigint, `name` varchar(30), `status` tinyint, `remark` varchar(256), `menu_ids` text, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`menu_ids` → system_menu.id（集合字段）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/tenant/TenantPackageDO.java:19`，extends `BaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/tenant/TenantPackageMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantPackageServiceImpl.java:35`：`insert` (:47), `updateById` (:61), `deleteById` (:76) 等。

**`system_user_post`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10087`；字段：`id` bigint, `user_id` bigint, `post_id` bigint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`post_id` → system_post.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/dept/UserPostDO.java:16`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/dept/UserPostMapper.java:13`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java:94`：`insertBatch` (:124), `selectListByUserId` (:182), `insertBatch` (:189) 等。

**`system_user_role`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10121`；字段：`id` bigint, `user_id` bigint, `role_id` bigint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_user_id`(`user_id` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`role_id` → system_role.id；`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/permission/UserRoleDO.java:15`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/permission/UserRoleMapper.java:12`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java:50`：`deleteListByRoleId` (:171), `selectListByUserId` (:209), `insertBatch` (:217) 等。

**`system_users`** — DDL-M；租户模式 `T`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10174`；字段：`id` bigint, `username` varchar(30), `password` varchar(100), `nickname` varchar(30), `remark` varchar(500), `dept_id` bigint, `post_ids` varchar(255), `email` varchar(50), `mobile` varchar(11), `sex` tinyint, `avatar` varchar(512), `status` tinyint, `login_ip` varchar(50), `login_date` datetime, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_username`(`username` ASC) USING BTREE`、`INDEX `idx_mobile`(`mobile` ASC) USING BTREE`、`INDEX `idx_email`(`email` ASC) USING BTREE`、`INDEX `idx_dept_id`(`dept_id` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`dept_id` → system_dept.id；`tenant_id` → system_tenant.id（租户上下文）；`post_ids` → system_post.id（另有 system_user_post）。
- DO：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/dataobject/user/AdminUserDO.java:22`，extends `TenantBaseDO`。
- Mapper：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/mysql/user/AdminUserMapper.java:14`。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/job/DemoJob.java:17`：`selectList` (:23)。
  - `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java:74`：`selectCount` (:109), `insert` (:121), `selectCount` (:141) 等。

#### infra 与 demo

**`infra_api_access_log`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:24`；字段：`id` bigint, `trace_id` varchar(64), `user_id` bigint, `user_type` tinyint, `application_name` varchar(50), `request_method` varchar(16), `request_url` varchar(255), `request_params` text, `response_body` text, `user_ip` varchar(50), `user_agent` varchar(512), `operate_module` varchar(50), `operate_name` varchar(50), `operate_type` tinyint, `begin_time` datetime, `end_time` datetime, `duration` int, `result_code` int, `result_msg` varchar(512), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_create_time`(`create_time` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/logger/ApiAccessLogDO.java:19`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/logger/ApiAccessLogMapper.java:20`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/logger/ApiAccessLogServiceImpl.java:33`：`insert` (:41), `insert` (:44), `selectById` (:50) 等。

**`infra_api_error_log`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:64`；字段：`id` bigint, `trace_id` varchar(64), `user_id` bigint, `user_type` tinyint, `application_name` varchar(50), `request_method` varchar(16), `request_url` varchar(255), `request_params` varchar(8000), `user_ip` varchar(50), `user_agent` varchar(512), `exception_time` datetime, `exception_name` varchar(128), `exception_message` text, `exception_root_cause_message` text, `exception_stack_trace` text, `exception_class_name` varchar(512), `exception_file_name` varchar(512), `exception_method_name` varchar(512), `exception_line_number` int, `process_status` tinyint, `process_time` datetime, `process_user_id` int, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_create_time`(`create_time` ASC) USING BTREE`；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）；`user_id` → system_users.id（用户类型/业务语义需核对）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/logger/ApiErrorLogDO.java:18`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/logger/ApiErrorLogMapper.java:20`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/logger/ApiErrorLogServiceImpl.java:36`：`insert` (:45), `insert` (:48), `selectPage` (:58) 等。

**`infra_codegen_column`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:107`；字段：`id` bigint, `table_id` bigint, `column_name` varchar(200), `data_type` varchar(100), `column_comment` varchar(500), `nullable` bit(1), `primary_key` bit(1), `ordinal_position` int, `java_type` varchar(32), `java_field` varchar(64), `dict_type` varchar(200), `example` varchar(64), `create_operation` bit(1), `update_operation` bit(1), `list_operation` bit(1), `list_operation_condition` varchar(32), `list_operation_result` bit(1), `html_type` varchar(32), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_table_id`(`table_id` ASC) USING BTREE`；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`dict_type` → system_dict_type.type（字典项）；`table_id` → infra_codegen_table.id。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/codegen/CodegenColumnDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/codegen/CodegenColumnMapper.java:12`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/codegen/CodegenServiceImpl.java:58`：`insertBatch` (:107), `updateById` (:152), `selectListByTableId` (:175) 等。

**`infra_codegen_table`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:145`；字段：`id` bigint, `data_source_config_id` bigint, `scene` tinyint, `table_name` varchar(200), `table_comment` varchar(500), `remark` varchar(500), `module_name` varchar(30), `business_name` varchar(30), `class_name` varchar(100), `class_comment` varchar(50), `author` varchar(50), `template_type` tinyint, `front_type` tinyint, `parent_menu_id` bigint, `master_table_id` bigint, `sub_join_column_id` bigint, `sub_join_many` bit(1), `tree_parent_column_id` bigint, `tree_name_column_id` bigint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/codegen/CodegenTableDO.java:20`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/codegen/CodegenTableMapper.java:13`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/codegen/CodegenServiceImpl.java:56`：`selectByTableNameAndDataSourceConfigId` (:88), `insert` (:99), `selectById` (:133) 等。

**`infra_config`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:183`；字段：`id` bigint, `category` varchar(50), `type` tinyint, `name` varchar(100), `config_key` varchar(100), `value` varchar(500), `visible` bit(1), `remark` varchar(500), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_config_key`(`config_key` ASC) USING BTREE`；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/config/ConfigDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/config/ConfigMapper.java:11`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/config/ConfigServiceImpl.java:30`：`insert` (:40), `updateById` (:53), `deleteById` (:65) 等。

**`infra_data_source_config`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:270`；字段：`id` bigint, `name` varchar(100), `url` varchar(1024), `username` varchar(255), `password` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/db/DataSourceConfigDO.java:16`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/db/DataSourceConfigMapper.java:13`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/db/DataSourceConfigServiceImpl.java:31`：`insert` (:42), `updateById` (:55), `deleteById` (:63) 等。

**`infra_file`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:294`；字段：`id` bigint, `config_id` bigint, `name` varchar(256), `path` varchar(512), `url` varchar(1024), `type` varchar(128), `size` int, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`config_id` → infra_file_config.id（文件类）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/file/FileDO.java:15`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/file/FileMapper.java:16`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/FileServiceImpl.java:106`：`selectPage` (:110), `insert` (:139), `insert` (:192) 等。

**`infra_file_config`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:320`；字段：`id` bigint, `name` varchar(63), `storage` tinyint, `remark` varchar(255), `master` bit(1), `config` varchar(4096), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/file/FileConfigDO.java:29`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/file/FileConfigMapper.java:11`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/FileConfigServiceImpl.java:73`：`selectByMaster` (:60), `selectById` (:60), `insert` (:83) 等。

**`infra_file_content`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:357`；字段：`id` bigint, `config_id` bigint, `path` varchar(512), `content` mediumblob, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_config_id_path`(`config_id` ASC, `path` ASC) USING BTREE`；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`config_id` → infra_file_config.id（文件类）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/file/FileContentDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/file/FileContentMapper.java:11`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/framework/file/core/client/db/DBFileClient.java:21`：`insert` (:37), `deleteByConfigIdAndPath` (:50), `selectListByConfigIdAndPath` (:55)。

**`infra_job`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:381`；字段：`id` bigint, `name` varchar(32), `status` tinyint, `handler_name` varchar(64), `handler_param` varchar(255), `cron_expression` varchar(32), `retry_count` int, `retry_interval` int, `monitor_timeout` int, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：未从通用关系字段识别；以 DO/Mapper 为准。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/job/JobDO.java:16`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/job/JobMapper.java:16`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/job/JobServiceImpl.java:40`：`selectByHandlerName` (:50), `insert` (:60), `updateById` (:67) 等。

**`infra_job_log`** — DDL-M；租户模式 `G`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:452`；字段：`id` bigint, `job_id` bigint, `handler_name` varchar(64), `handler_param` varchar(255), `execute_index` tinyint, `begin_time` datetime, `end_time` datetime, `duration` int, `status` tinyint, `result` varchar(4000), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1)。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I `INDEX `idx_job_id`(`job_id` ASC) USING BTREE`、`INDEX `idx_create_time`(`create_time` ASC) USING BTREE`；FK —。`tenant_id`：无。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`job_id` → infra_job.id。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/job/JobLogDO.java:18`，extends `BaseDO`。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/job/JobLogMapper.java:20`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/job/JobLogServiceImpl.java:27`：`insert` (:35), `updateById` (:46), `deleteByCreateTimeLt` (:60) 等。

**`yudao_demo01_contact`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10240`；字段：`id` bigint, `name` varchar(100), `sex` tinyint(1), `birthday` datetime, `description` varchar(255), `avatar` varchar(512), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/demo/demo01/Demo01ContactDO.java:16`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo01/Demo01ContactMapper.java:16`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo01/Demo01ContactServiceImpl.java:29`：`insert` (:35), `updateById` (:46), `deleteById` (:54) 等。

**`yudao_demo02_category`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10267`；字段：`id` bigint, `name` varchar(100), `parent_id` bigint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`parent_id` → yudao_demo02_category.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/demo/demo02/Demo02CategoryDO.java:14`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo02/Demo02CategoryMapper.java:17`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo02/Demo02CategoryServiceImpl.java:28`：`insert` (:39), `updateById` (:55), `selectCountByParentId` (:63) 等。

**`yudao_demo03_course`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10297`；字段：`id` bigint, `student_id` bigint, `name` varchar(100), `score` tinyint, `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`student_id` → yudao_demo03_student.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/demo/demo03/Demo03CourseDO.java:14`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/erp/Demo03CourseErpMapper.java:18`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/erp/Demo03StudentErpServiceImpl.java:37`：`selectPage` (:112), `insert` (:117), `updateById` (:127) 等。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/inner/Demo03CourseInnerMapper.java:15`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/inner/Demo03StudentInnerServiceImpl.java:39`：`selectListByStudentId` (:124), `insertBatch` (:129), `selectListByStudentId` (:134) 等。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/normal/Demo03CourseNormalMapper.java:15`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/normal/Demo03StudentNormalServiceImpl.java:39`：`selectListByStudentId` (:124), `insertBatch` (:129), `selectListByStudentId` (:134) 等。

**`yudao_demo03_grade`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10338`；字段：`id` bigint, `student_id` bigint, `name` varchar(100), `teacher` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`student_id` → yudao_demo03_student.id；`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/demo/demo03/Demo03GradeDO.java:14`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/erp/Demo03GradeErpMapper.java:18`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/erp/Demo03StudentErpServiceImpl.java:39`：`selectPage` (:165), `selectByStudentId` (:171), `insert` (:175) 等。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/inner/Demo03GradeInnerMapper.java:15`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/inner/Demo03StudentInnerServiceImpl.java:41`：`selectByStudentId` (:167), `insert` (:175), `insertOrUpdate` (:183) 等。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/normal/Demo03GradeNormalMapper.java:15`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/normal/Demo03StudentNormalServiceImpl.java:41`：`selectByStudentId` (:167), `insert` (:175), `insertOrUpdate` (:183) 等。

**`yudao_demo03_student`** — DDL-M；租户模式 `A`。

- DDL：`sql/mysql/ruoyi-vue-pro.sql:10365`；字段：`id` bigint, `name` varchar(100), `sex` tinyint, `birthday` datetime, `description` varchar(255), `creator` varchar(64), `create_time` datetime, `updater` varchar(64), `update_time` datetime, `deleted` bit(1), `tenant_id` bigint。
- 约束/索引：PK `PRIMARY KEY (`id`) USING BTREE`；U —；I —；FK —。`tenant_id`：有。
- 逻辑候选关联（命名/业务模型，未验证 FK）：`tenant_id` → system_tenant.id（租户上下文）。
- DO：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/dataobject/demo/demo03/Demo03StudentDO.java:16`，extends `BaseDO`。
  - SQL 有租户列但 DO 未声明/继承该属性；是否过滤由框架判定（见 3.1），非普通 Java 字段映射。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/erp/Demo03StudentErpMapper.java:16`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/erp/Demo03StudentErpServiceImpl.java:35`：`insert` (:45), `updateById` (:56), `deleteById` (:65) 等。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/inner/Demo03StudentInnerMapper.java:16`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/inner/Demo03StudentInnerServiceImpl.java:37`：`insert` (:48), `updateById` (:64), `deleteById` (:77) 等。
- Mapper：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/dal/mysql/demo/demo03/normal/Demo03StudentNormalMapper.java:16`。
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/normal/Demo03StudentNormalServiceImpl.java:37`：`insert` (:48), `updateById` (:64), `deleteById` (:77) 等。

#### 测试独有表与 Quartz 边界

- `system_user_session`：`yudao-module-system/src/test/resources/sql/create_tables.sql:119`；字段 `id` bigint, `token` varchar(32), `user_id` bigint, `user_type` tinyint, `username` varchar(50), `user_ip` varchar(50), `user_agent` varchar(512), `session_timeout` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint；约束 `PRIMARY KEY (`id`)`。无主 SQL、无范围内同名 DO/Mapper/Service 直接表名引用；标记 `TEST_ONLY / UNKNOWN`，不能断言生产无人使用。
- Quartz MySQL DDL 独立：
  - `qrtz_blob_triggers` — `sql/mysql/quartz.sql:24`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_calendars` — `sql/mysql/quartz.sql:44`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_cron_triggers` — `sql/mysql/quartz.sql:61`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_fired_triggers` — `sql/mysql/quartz.sql:82`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_job_details` — `sql/mysql/quartz.sql:115`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_locks` — `sql/mysql/quartz.sql:142`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_paused_trigger_grps` — `sql/mysql/quartz.sql:159`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_scheduler_state` — `sql/mysql/quartz.sql:175`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_simple_triggers` — `sql/mysql/quartz.sql:194`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_simprop_triggers` — `sql/mysql/quartz.sql:215`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。
  - `qrtz_triggers` — `sql/mysql/quartz.sql:244`（Quartz 内部表，非本平台 AI 运行记录，实际调度库未检测）。

### 3.4 数据持久化缺口与复用边界

- `ai1_agent` 具备 userId、公开状态、模型与集合绑定、systemPrompt 等；`system_users` 为单 `deptId`、单租户字段；部门树以 parentId 关联。未见专门集团/企业主体成员、多部门成员、知识库/文档 ACL 表，企业知识模型仍须单独设计。
- `ai1_knowledge`、`ai1_knowledge_document`、`ai1_knowledge_chunk`、`ai1_knowledge_document_image` 在测试 DDL 有定义；文档解析、分块、向量/索引处理有源调用。RAGFlow 接入的 Dataset/Document 映射、版本、生命周期、审批和文档级 ACL 不能从这些表直接确认。
- `ai1_session` / `ai1_session_message`：会话与消息持久化；消息 parts 等可保存结构化内容。`ai1_request_log`：请求维度 Token、耗时、状态、metadata。用量分析基于日志和消息聚合，不是独立用量明细表；费用账本 UNKNOWN。
- `ai1_agent_memory`、`ai1_skill`、`ai1_skill_file`、`ai1_mcp`：测试表存在；`ai1_model`/`ai1_model_provider` 有模型管理实体与测试 DDL。Prompt 为 Agent 等字段/配置，未识别独立 Prompt 版本表。`ai1_tool` 与 `ai1_workflow` 有真实 Mapper/Service，但本地无建表。
- AI 运行/步骤/事件：无独立通用 AI run/step/event SQL/DO 表；已有会话状态、模型请求日志、流式运行组件及部分创作任务表不能等价成企业 AI 持久化执行引擎。
- 测试 DDL 17 表均与 DO 对应，主 SQL 48 表均与 DO 对应；尚未发现范围内生产 SQL 孤立业务表。`system_user_session` 为测试独有候选；未验证实际库中废弃表、未用索引、记录量。
- 九种方言生产 DDL 不含 AI，不能据此确认 AI 表索引、唯一键、迁移兼容性。H2 `ai1_agent` 有 `UNIQUE(tenant_id, code)`，其他 16 张测试表仅主键（就测试 DDL 可见），不代表生产索引策略。

## 4. HTTP API 实际源码库存

### 4.1 路由、响应与权限口径

- 路由前缀：`yudao-framework/yudao-spring-boot-starter-web/src/main/java/cn/iocoder/yudao/framework/web/config/WebProperties.java:21`；`yudao-framework/yudao-spring-boot-starter-web/src/main/java/cn/iocoder/yudao/framework/web/config/YudaoWebAutoConfiguration.java:56` 将 controller.admin、controller.app 分别映射 `/admin-api`、`/app-api`。表中为默认应用路径，不含域名/反向代理重写。
- 通用响应：`yudao-framework/yudao-common/src/main/java/cn/iocoder/yudao/framework/common/pojo/CommonResult.java:27` 的 code/msg/data；`yudao-framework/yudao-common/src/main/java/cn/iocoder/yudao/framework/common/pojo/PageResult.java:15` 的 total/list；`yudao-framework/yudao-common/src/main/java/cn/iocoder/yudao/framework/common/pojo/PageParam.java:23` 的 pageNo/pageSize。`SseEmitter`、`void` 文件流/导出、回调等按方法签名标出，不套用 JSON 包装。
- 访问控制：`yudao-framework/yudao-spring-boot-starter-security/src/main/java/cn/iocoder/yudao/framework/security/config/YudaoWebSecurityConfigurerAdapter.java:132` 至 148；方法权限分为 `RBAC(@PreAuthorize)`、`公开声明(@PermitAll)`、`默认认证（无方法权限注解）`。默认认证不代表自动对象授权，须由 Service 验证；此处只盘点控制类别，不展开安全测试。
- 租户上下文/过滤：`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/web/TenantContextWebFilter.java:1`、`yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/security/TenantSecurityWebFilter.java:67`、第 3.1 节 SQL 拦截器及实体。`G/T/A` 表示已识别的数据访问表策略；直接调用链未定位表时显示 `间接/外部/UNKNOWN`，不等同于无租户控制。
- 下面每一行来自真实 Controller 映射与 Java 方法签名；请求参数列保留 `@RequestBody`、`@RequestParam` 等绑定语义。未注解 VO 由 Spring MVC 参数绑定。VO 字段由第 5 节展开（静态字段类型，不是完整验证/序列化契约）。
- 调用列列出 Controller 实际访问的注入组件及一层 Controller 本地 helper；实现可定位则标 `实现类:方法行`；随后给出在该方法及一层本地 helper 中识别的直接 Mapper 表（也查一层被调用的 Service）。更深异步、事件、外部组件、接口默认方法、通用工具与运行时解析仍需追踪，不能把表列表当作完整 SQL trace。
- 来源路径：每组标题下面写完整 Controller 路径；`@行` 对应该文件的映射注解。实现类路径见附录索引；前端列仅是 `src/api` 下存在同 URL 字面值的证据（不等于页面已调用、HTTP method 一致或已验证）。

### 4.2 代表性端到端调用链（人工复核）

- **组织基础**：UserController → AdminUserServiceImpl.createUser → AdminUserMapper / UserPostMapper → system_users / system_user_post。新增用户先检查人数和参数，写用户后同步岗位。 证据：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/UserController.java:1`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java:106`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java:121`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java:124`。
- **租户**：TenantController → TenantServiceImpl.createTenant → tenantMapper.insert，创建租户角色、管理员用户。 证据：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/TenantController.java:1`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java:100`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java:110`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java:123`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java:131`。
- **RBAC**：PermissionController → PermissionServiceImpl.assignRoleMenu / assignUserRole / assignRoleDataScope，持久化角色菜单和用户角色及角色数据范围。部门/用户数据权限规则注册明确。 证据：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/PermissionController.java:1`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java:140`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java:207`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java:270`；`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/framework/datapermission/config/DataPermissionConfiguration.java:21`。
- **文件**：FileController → FileServiceImpl.createFile → 文件客户端存储并写 fileMapper；文件配置与内容分表。存储基础设施可复用，业务文件与知识文档 ACL 是独立职责。 证据：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/FileController.java:1`；`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/FileServiceImpl.java:115`；`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/FileServiceImpl.java:139`。
- **Agent**：AiAgentController → AiAgentServiceImpl.createAgentMy/updateAgentMy → validateAgentConfig/validateAgentResourceList → agentMapper.insert/updateById；绑定模型、知识、skill/MCP。 证据：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/AiAgentController.java:1`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java:138`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java:150`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java:370`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java:389`。
- **知识文档**：AiKnowledgeDocumentController → AiKnowledgeService.validateKnowledgeOwned / 文档归属验证 → AiKnowledgeDocumentServiceImpl.createKnowledgeDocumentList → documentMapper.insertBatch → knowledgeIndexService.processKnowledgeDocumentAsync；chunk 服务调用索引服务，并有检索 SearchService。 证据：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/AiKnowledgeDocumentController.java:40`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentServiceImpl.java:119`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentServiceImpl.java:151`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentServiceImpl.java:221`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeChunkServiceImpl.java:102`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/search/AiKnowledgeSearchServiceImpl.java:127`。
- **对话流式**：AiSessionMessageController → AiSessionMessageServiceImpl.sendSessionMessageStream/createRoundMessages → 会话消息 Mapper；resume/stop 有实际 Service；AiSessionStreamRuntime 使用 ChatClient。非通用 AI 执行记录表。 证据：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/AiSessionMessageController.java:1`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java:73`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java:156`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java:173`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java:184`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java:204`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/runtime/AiSessionStreamRuntime.java:1005`。
- **MCP**：AiMcpController → AiMcpServiceImpl.createMcpMy/updateMcpMy → mcpMapper；建客户端、加载 transport、校验可用工具的实现存在。 证据：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/AiMcpController.java:1`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java:178`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java:302`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java:648`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java:687`。
- **计量**：AiUsageController → AiUsageServiceImpl → AiUsageMapper（请求日志）和 AiUsageMessageMapper（消息及关联会话），真实聚合统计；不是独立账本。 证据：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/AiUsageController.java:1`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/usage/AiUsageServiceImpl.java:93`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/usage/AiUsageMapper.java:20`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/mysql/usage/AiUsageMessageMapper.java:21`。
- **工作流**：AiWorkflowController → AiWorkflowServiceImpl.createWorkflow / testWorkflow；前者插入配置，后者解析 graph 并执行 Tinyflow chain，当前实现拒绝旧 LLM 节点；没有可据此确认的通用持久化步骤引擎。 证据：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/workflow/AiWorkflowController.java:1`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/workflow/AiWorkflowServiceImpl.java:38`；`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/workflow/AiWorkflowServiceImpl.java:97`。

### 4.3 Controller 全量清单

#### yudao-module-ai1-springai

##### AiAgentController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/AiAgentController.java`；共 12 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/agent/my-page` | `getAgentMyPage` @55 | `@Valid AiAgentPageReqVO pageReqVO` | `CommonResult<PageResult<AiAgentRespVO>>` | 默认认证 / 无方法权限注解 | `AiAgentService.getAgentPage` → AiAgentServiceImpl:294 | ai1_agent(T) | `src/api/ai1/agent/index.ts:49` |
| GET `/admin-api/ai1/agent/get-my` | `getAgentMy` @62 | `@RequestParam("id") Long id` | `CommonResult<AiAgentRespVO>` | 默认认证 / 无方法权限注解 | `AiAgentService.getAgent` → AiAgentServiceImpl:249；`AiAgentService.isAgentVisible` → AiAgentServiceImpl:275；`SecurityFrameworkService.hasPermission` | ai1_agent(T) | `src/api/ai1/agent/index.ts:54` |
| POST `/admin-api/ai1/agent/create-my` | `createAgentMy` @80 | `@Valid @RequestBody AiAgentSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiAgentService.createAgentMy` → AiAgentServiceImpl:138 | ai1_agent(T) | `src/api/ai1/agent/index.ts:59` |
| PUT `/admin-api/ai1/agent/update-my` | `updateAgentMy` @86 | `@Valid @RequestBody AiAgentSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiAgentService.updateAgentMy` → AiAgentServiceImpl:150 | ai1_agent(T) | `src/api/ai1/agent/index.ts:64` |
| DELETE `/admin-api/ai1/agent/delete-my` | `deleteAgentMy` @93 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiAgentService.deleteAgentMy` → AiAgentServiceImpl:161 | ai1_agent(T) | `src/api/ai1/agent/index.ts:69` |
| POST `/admin-api/ai1/agent/generate-draft` | `generateAgentDraft` @101 | `@Valid @RequestBody AiAgentDraftGenerateReqVO reqVO` | `CommonResult<AiAgentDraftRespVO>` | 默认认证 / 无方法权限注解 | `AiAgentService.generateAgentDraft` → AiAgentServiceImpl:178 | ai1_model(A)、ai1_request_log(A) | `src/api/ai1/agent/index.ts:79` |
| GET `/admin-api/ai1/agent/market-page` | `getAgentMarketPage` @107 | `@Valid AiAgentPageReqVO pageReqVO` | `CommonResult<PageResult<AiAgentRespVO>>` | 默认认证 / 无方法权限注解 | `AiAgentService.getAgentPage` → AiAgentServiceImpl:294 | ai1_agent(T) | `src/api/ai1/agent/index.ts:89` |
| GET `/admin-api/ai1/agent/simple-list` | `getAgentSimpleList` @116 | — | `CommonResult<List<AiAgentRespVO>>` | 默认认证 / 无方法权限注解 | `AiAgentService.getUsableAgentList` → AiAgentServiceImpl:304 | ai1_agent(T) | `src/api/ai1/agent/index.ts:94` |
| PUT `/admin-api/ai1/agent/update-status` | `updateAgentStatus` @131 | `@Valid @RequestBody AiAgentUpdateStatusReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiAgentService.updateAgentStatus` → AiAgentServiceImpl:114 | ai1_agent(T) | `src/api/ai1/agent/index.ts:111` |
| PUT `/admin-api/ai1/agent/update-public-status` | `updateAgentPublicStatus` @139 | `@RequestParam("id") Long id, @RequestParam("publicStatus") Boolean publicStatus` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiAgentService.updateAgentPublicStatus` → AiAgentServiceImpl:123 | ai1_agent(T)、ai1_knowledge(T)、ai1_mcp(T)、ai1_skill(T) | `src/api/ai1/agent/index.ts:117` |
| GET `/admin-api/ai1/agent/page` | `getAgentPage` @150 | `@Valid AiAgentPageReqVO pageReqVO` | `CommonResult<PageResult<AiAgentRespVO>>` | RBAC (`@PreAuthorize`) | `AiAgentService.getAgentPage` → AiAgentServiceImpl:294 | ai1_agent(T) | `src/api/ai1/agent/index.ts:99` |
| GET `/admin-api/ai1/agent/admin-simple-list` | `getAgentAdminSimpleList` @157 | `@RequestParam(value = "status", required = false) Integer status` | `CommonResult<List<AiAgentRespVO>>` | RBAC (`@PreAuthorize`) | `AiAgentService.getAgentSimpleList` → AiAgentServiceImpl:299 | ai1_agent(T) | `src/api/ai1/agent/index.ts:106` |

##### AiAgentMemoryController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/memory/AiAgentMemoryController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/agent/memory/get-my` | `getMemoryMy` @52 | `@RequestParam("agentId") Long agentId` | `CommonResult<AiAgentMemoryRespVO>` | 默认认证 / 无方法权限注解 | `AiAgentMemoryService.getMemoryMy` → AiAgentMemoryServiceImpl:137 | ai1_agent(T)、ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:20` |
| PUT `/admin-api/ai1/agent/memory/update-my` | `updateMemoryMy` @59 | `@Valid @RequestBody AiAgentMemoryUpdateMyReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiAgentMemoryService.updateMemoryMy` → AiAgentMemoryServiceImpl:143 | ai1_agent(T)、ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:25` |
| DELETE `/admin-api/ai1/agent/memory/clear-my` | `clearMemoryMy` @66 | `@RequestParam("agentId") Long agentId` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiAgentMemoryService.clearMemoryMy` → AiAgentMemoryServiceImpl:161 | ai1_agent(T)、ai1_agent_memory(T)、ai1_session(T)、ai1_session_message(T) | `src/api/ai1/memory/index.ts:30` |
| PUT `/admin-api/ai1/agent/memory/update` | `updateMemory` @76 | `@Valid @RequestBody AiAgentMemoryUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiAgentMemoryService.updateMemory` → AiAgentMemoryServiceImpl:90 | ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:45` |
| DELETE `/admin-api/ai1/agent/memory/delete` | `deleteMemory` @84 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiAgentMemoryService.deleteMemory` → AiAgentMemoryServiceImpl:100 | ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:50` |
| DELETE `/admin-api/ai1/agent/memory/delete-list` | `deleteMemoryList` @93 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiAgentMemoryService.deleteMemoryListByIds` → AiAgentMemoryServiceImpl:105 | ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:55` |
| GET `/admin-api/ai1/agent/memory/get` | `getMemory` @102 | `@RequestParam("id") Long id` | `CommonResult<AiAgentMemoryRespVO>` | RBAC (`@PreAuthorize`) | `AiAgentMemoryService.getMemory` → AiAgentMemoryServiceImpl:125 | ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:40` |
| GET `/admin-api/ai1/agent/memory/page` | `getMemoryPage` @111 | `@Valid AiAgentMemoryPageReqVO pageReqVO` | `CommonResult<PageResult<AiAgentMemoryRespVO>>` | RBAC (`@PreAuthorize`) | `AiAgentMemoryService.getMemoryPage` → AiAgentMemoryServiceImpl:130；`AiAgentService.getAgentList` → AiAgentServiceImpl:314；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_agent(T)、ai1_agent_memory(T) | `src/api/ai1/memory/index.ts:35` |

##### AiAsrController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/asr/AiAsrController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/asr/recognize` | `recognizeAsr` @42 | `@Valid @RequestBody AiAsrRecognizeReqVO reqVO` | `CommonResult<AiAsrRespVO>` | 默认认证 / 无方法权限注解 | `AiAsrService.recognizeAsr` → AiAsrServiceImpl:56 | ai1_asr(A)、ai1_model_provider(A) | `src/api/ai1/creation/asr/index.ts:29` |
| GET `/admin-api/ai1/asr/my-page` | `getAsrMyPage` @49 | `@Valid PageParam pageReqVO` | `CommonResult<PageResult<AiAsrRespVO>>` | 默认认证 / 无方法权限注解 | `AiAsrService.getAsrMyPage` → AiAsrServiceImpl:106 | ai1_asr(A) | `src/api/ai1/creation/asr/index.ts:34` |
| GET `/admin-api/ai1/asr/get-my` | `getAsrMy` @56 | `@RequestParam("id") Long id` | `CommonResult<AiAsrRespVO>` | 默认认证 / 无方法权限注解 | `AiAsrService.getAsrMy` → AiAsrServiceImpl:111 | ai1_asr(A) | `src/api/ai1/creation/asr/index.ts:39` |
| DELETE `/admin-api/ai1/asr/delete-my` | `deleteAsrMy` @64 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiAsrService.deleteAsrMy` → AiAsrServiceImpl:116 | ai1_asr(A) | `src/api/ai1/creation/asr/index.ts:44` |
| GET `/admin-api/ai1/asr/page` | `getAsrPage` @74 | `@Valid AiAsrPageReqVO pageReqVO` | `CommonResult<PageResult<AiAsrRespVO>>` | RBAC (`@PreAuthorize`) | `AiAsrService.getAsrPage` → AiAsrServiceImpl:134；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_asr(A) | `src/api/ai1/creation/asr/index.ts:51` |
| GET `/admin-api/ai1/asr/get` | `getAsr` @82 | `@RequestParam("id") Long id` | `CommonResult<AiAsrRespVO>` | RBAC (`@PreAuthorize`) | `AiAsrService.getAsr` → AiAsrServiceImpl:139；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_asr(A) | `src/api/ai1/creation/asr/index.ts:56` |
| DELETE `/admin-api/ai1/asr/delete` | `deleteAsr` @94 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiAsrService.deleteAsr` → AiAsrServiceImpl:144 | ai1_asr(A) | `src/api/ai1/creation/asr/index.ts:61` |

##### AiDramaAssetController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/AiDramaAssetController.java`；共 29 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/drama/asset/character/create` | `createCharacter` @32 | `@Valid @RequestBody AiDramaCharacterSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createCharacterMy` → AiDramaAssetServiceImpl:165 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:119` |
| PUT `/admin-api/ai1/drama/asset/character/update` | `updateCharacter` @38 | `@Valid @RequestBody AiDramaCharacterSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.updateCharacterMy` → AiDramaAssetServiceImpl:183 | ai1_drama_character(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:122` |
| DELETE `/admin-api/ai1/drama/asset/character/delete` | `deleteCharacter` @45 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteCharacterMy` → AiDramaAssetServiceImpl:193 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:125` |
| POST `/admin-api/ai1/drama/asset/appearance/create` | `createAppearance` @55 | `@Valid @RequestBody AiDramaAppearanceSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createAppearanceMy` → AiDramaAssetServiceImpl:238 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:128` |
| PUT `/admin-api/ai1/drama/asset/appearance/update` | `updateAppearance` @61 | `@Valid @RequestBody AiDramaAppearanceSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.updateAppearanceMy` → AiDramaAssetServiceImpl:253 | ai1_drama_character_appearance(A) | `src/api/ai1/creation/drama/asset/index.ts:131` |
| DELETE `/admin-api/ai1/drama/asset/appearance/delete` | `deleteAppearance` @68 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteAppearanceMy` → AiDramaAssetServiceImpl:263 | ai1_drama_character_appearance(A) | `src/api/ai1/creation/drama/asset/index.ts:134` |
| POST `/admin-api/ai1/drama/asset/appearance/generate-image` | `generateAppearanceImage` @76 | `@Valid @RequestBody AiDramaImageGenerateReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.generateAppearanceImageMy` → AiDramaAssetServiceImpl:271 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:138` |
| DELETE `/admin-api/ai1/drama/asset/appearance/delete-candidate` | `deleteAppearanceCandidate` @83 | `@RequestParam("id") Long id, @RequestParam("index") Integer index` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteAppearanceCandidateMy` → AiDramaAssetServiceImpl:279 | ai1_drama_character_appearance(A) | `src/api/ai1/creation/drama/asset/index.ts:144` |
| PUT `/admin-api/ai1/drama/asset/appearance/undo-image` | `undoAppearanceImage` @94 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.undoAppearanceImageMy` → AiDramaAssetServiceImpl:299 | ai1_drama_character_appearance(A) | `src/api/ai1/creation/drama/asset/index.ts:148` |
| POST `/admin-api/ai1/drama/asset/location/create` | `createLocation` @104 | `@Valid @RequestBody AiDramaLocationSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createLocationMy` → AiDramaAssetServiceImpl:404 | ai1_drama_location(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:151` |
| PUT `/admin-api/ai1/drama/asset/location/update` | `updateLocation` @110 | `@Valid @RequestBody AiDramaLocationSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.updateLocationMy` → AiDramaAssetServiceImpl:419 | ai1_drama_location(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:154` |
| DELETE `/admin-api/ai1/drama/asset/location/delete` | `deleteLocation` @117 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteLocationMy` → AiDramaAssetServiceImpl:428 | ai1_drama_location(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:157` |
| POST `/admin-api/ai1/drama/asset/location/generate-image` | `generateLocationImage` @125 | `@Valid @RequestBody AiDramaImageGenerateReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.generateLocationImageMy` → AiDramaAssetServiceImpl:436 | ai1_drama_location(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:161` |
| DELETE `/admin-api/ai1/drama/asset/location/delete-candidate` | `deleteLocationCandidate` @132 | `@RequestParam("id") Long id, @RequestParam("index") Integer index` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteLocationCandidateMy` → AiDramaAssetServiceImpl:444 | ai1_drama_location(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:167` |
| PUT `/admin-api/ai1/drama/asset/location/undo-image` | `undoLocationImage` @143 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.undoLocationImageMy` → AiDramaAssetServiceImpl:464 | ai1_drama_location(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:171` |
| POST `/admin-api/ai1/drama/asset/visual-asset/create` | `createVisualAsset` @153 | `@Valid @RequestBody AiDramaVisualAssetSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createVisualAssetMy` → AiDramaAssetServiceImpl:592 | ai1_drama_project(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/asset/index.ts:174` |
| PUT `/admin-api/ai1/drama/asset/visual-asset/update` | `updateVisualAsset` @159 | `@Valid @RequestBody AiDramaVisualAssetSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.updateVisualAssetMy` → AiDramaAssetServiceImpl:609 | ai1_drama_project(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/asset/index.ts:177` |
| DELETE `/admin-api/ai1/drama/asset/visual-asset/delete` | `deleteVisualAsset` @166 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteVisualAssetMy` → AiDramaAssetServiceImpl:624 | ai1_drama_project(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/asset/index.ts:180` |
| POST `/admin-api/ai1/drama/asset/visual-asset/generate-image` | `generateVisualAssetImage` @174 | `@Valid @RequestBody AiDramaImageGenerateReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.generateVisualAssetImageMy` → AiDramaAssetServiceImpl:634 | ai1_drama_project(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/asset/index.ts:184` |
| PUT `/admin-api/ai1/drama/asset/visual-asset/undo-image` | `undoVisualAssetImage` @181 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.undoVisualAssetImageMy` → AiDramaAssetServiceImpl:644 | ai1_drama_project(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/asset/index.ts:190` |
| POST `/admin-api/ai1/drama/asset/generate-missing-images` | `generateMissingImages` @189 | `@Valid @RequestBody AiDramaImageGenerateReqVO reqVO` | `CommonResult<Integer>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.generateMissingImagesMy` → AiDramaAssetServiceImpl:776 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_location(A)、ai1_drama_project(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/asset/index.ts:194` |
| POST `/admin-api/ai1/drama/asset/audio/create` | `createAudio` @197 | `@Valid @RequestBody AiDramaAudioCreateReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createAudioMy` → AiDramaAssetServiceImpl:1235 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:207` |
| PUT `/admin-api/ai1/drama/asset/audio/update` | `updateAudio` @203 | `@Valid @RequestBody AiDramaAudioUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.updateAudioMy` → AiDramaAssetServiceImpl:1254 | ai1_drama_audio(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:217` |
| POST `/admin-api/ai1/drama/asset/audio/generate` | `generateAudio` @210 | `@Valid @RequestBody AiDramaAudioGenerateReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.generateAudioMy` → AiDramaAssetServiceImpl:1280 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_project(A)、ai1_model_provider(A) | `src/api/ai1/creation/drama/asset/index.ts:221` |
| PUT `/admin-api/ai1/drama/asset/audio/select` | `selectAudio` @216 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.selectAudioMy` → AiDramaAssetServiceImpl:1331 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:227` |
| DELETE `/admin-api/ai1/drama/asset/audio/delete` | `deleteAudio` @224 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteAudioMy` → AiDramaAssetServiceImpl:1343 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:230` |
| POST `/admin-api/ai1/drama/asset/audio/create-music` | `createMusicAudio` @232 | `@Valid @RequestBody AiDramaAudioMusicReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createMusicAudioMy` → AiDramaAssetServiceImpl:1357 | ai1_drama_audio(A)、ai1_drama_project(A)、ai1_music(A) | `src/api/ai1/creation/drama/asset/index.ts:238` |
| POST `/admin-api/ai1/drama/asset/motion-reference/create` | `createMotionReference` @240 | `@Valid @RequestBody AiDramaMotionReferenceCreateReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.createMotionReferenceMy` → AiDramaAssetServiceImpl:1409 | ai1_drama_motion_reference(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:244` |
| DELETE `/admin-api/ai1/drama/asset/motion-reference/delete` | `deleteMotionReference` @246 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaAssetService.deleteMotionReferenceMy` → AiDramaAssetServiceImpl:1447 | ai1_drama_motion_reference(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/asset/index.ts:247` |

##### AiDramaCanvasController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/AiDramaCanvasController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/drama/canvas/get` | `getCanvas` @29 | `@RequestParam("projectId") Long projectId` | `CommonResult<AiDramaCanvasRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaCanvasService.getCanvasMy` → AiDramaCanvasServiceImpl:79 | ai1_drama_canvas(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/canvas/index.ts:27` |
| PUT `/admin-api/ai1/drama/canvas/save` | `saveCanvas` @40 | `@Valid @RequestBody AiDramaCanvasSaveReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaCanvasService.saveCanvasMy` → AiDramaCanvasServiceImpl:85 | ai1_drama_canvas(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/canvas/index.ts:35` |
| GET `/admin-api/ai1/drama/canvas/get-director` | `getDirector` @46 | `@RequestParam("projectId") Long projectId, @RequestParam("nodeId") String nodeId` | `CommonResult<AiDramaDirectorRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaCanvasService.getDirectorMy` → AiDramaCanvasServiceImpl:196 | ai1_drama_director(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/canvas/index.ts:39` |
| PUT `/admin-api/ai1/drama/canvas/save-director` | `saveDirector` @59 | `@Valid @RequestBody AiDramaDirectorSaveReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaCanvasService.saveDirectorMy` → AiDramaCanvasServiceImpl:202 | ai1_drama_canvas(A)、ai1_drama_director(A)、ai1_drama_project(A) | `src/api/ai1/creation/drama/canvas/index.ts:48` |

##### AiDramaProjectController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/AiDramaProjectController.java`；共 12 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/drama/project/create` | `createProject` @58 | `@Valid @RequestBody AiDramaProjectSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.createProject` → AiDramaProjectServiceImpl:96 | ai1_drama_project(A) | `src/api/ai1/creation/drama/project/index.ts:102` |
| PUT `/admin-api/ai1/drama/project/update-my` | `updateProjectMy` @64 | `@Valid @RequestBody AiDramaProjectSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.updateProjectMy` → AiDramaProjectServiceImpl:109 | ai1_drama_project(A) | `src/api/ai1/creation/drama/project/index.ts:105` |
| DELETE `/admin-api/ai1/drama/project/delete-my` | `deleteProjectMy` @71 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.deleteProjectMy` → AiDramaProjectServiceImpl:125 | ai1_drama_project(A) | `src/api/ai1/creation/drama/project/index.ts:108` |
| GET `/admin-api/ai1/drama/project/my-page` | `getProjectMyPage` @79 | `@Valid AiDramaProjectMyPageReqVO pageReqVO` | `CommonResult<PageResult<AiDramaProjectRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.getProjectMyPage` → AiDramaProjectServiceImpl:134；`AdminUserApi.getUserMap` → AdminUserApi:89；`AiDramaStoryboardService.getStoryboardMapByProjectIds` → AiDramaStoryboardService:46；`AiDramaScriptService.getLatestScriptIdMap` → AiDramaScriptServiceImpl:309 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/project/index.ts:111` |
| GET `/admin-api/ai1/drama/project/get-detail-my` | `getProjectDetailMy` @88 | `@RequestParam("id") Long id` | `CommonResult<AiDramaProjectDetailRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.validateProjectMy` → AiDramaProjectServiceImpl:139；`AiDramaAssetService.getCharacterList` → AiDramaAssetServiceImpl:151, AiDramaAssetServiceImpl:156；`AiDramaAssetService.getAppearanceMapByCharacterIds` → AiDramaAssetService:97；`AiDramaAssetService.getAudioMapByProjectId` → AiDramaAssetService:530；`AiDramaScriptService.getScriptByProjectId` → AiDramaScriptServiceImpl:298；`AiDramaStoryboardService.getStoryboardList` → AiDramaStoryboardServiceImpl:139；`AiDramaProjectService.getComposeStaleReason` → AiDramaProjectServiceImpl:409；`AiDramaAssetService.getLocationList` → AiDramaAssetServiceImpl:394；`AiDramaAssetService.getVisualAssetList` → AiDramaAssetServiceImpl:553, AiDramaAssetServiceImpl:563；`AiDramaAssetService.getAudioList` → AiDramaAssetServiceImpl:1225；`AiDramaAssetService.getMotionReferenceList` → AiDramaAssetServiceImpl:1404 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_location(A)、ai1_drama_motion_reference(A)、ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/project/index.ts:114` |
| POST `/admin-api/ai1/drama/project/compose` | `composeProject` @98 | `@Valid @RequestBody AiDramaComposeReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.composeProjectMy` → AiDramaProjectServiceImpl:148 | ai1_drama_audio(A)、ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/project/index.ts:117` |
| GET `/admin-api/ai1/drama/project/market-page` | `getProjectMarketPage` @107 | `@Valid AiDramaProjectPublicPageReqVO pageReqVO` | `CommonResult<PageResult<AiDramaPublicRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.getProjectPublicPage` → AiDramaProjectServiceImpl:306；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_drama_project(A) | `src/api/ai1/creation/drama/project/index.ts:121` |
| GET `/admin-api/ai1/drama/project/market-detail` | `getProjectMarketDetail` @114 | `@RequestParam("id") Long id` | `CommonResult<AiDramaPublicRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaProjectService.getProjectPublic` → AiDramaProjectServiceImpl:311；`AiDramaScriptService.getScriptByProjectId` → AiDramaScriptServiceImpl:298；`AiDramaAssetService.getCharacterList` → AiDramaAssetServiceImpl:151, AiDramaAssetServiceImpl:156；`AiDramaAssetService.getAppearanceMapByCharacterIds` → AiDramaAssetService:97；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_drama_character(A)、ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/project/index.ts:124` |
| GET `/admin-api/ai1/drama/project/page` | `getProjectPage` @137 | `@Valid AiDramaProjectPageReqVO pageReqVO` | `CommonResult<PageResult<AiDramaProjectRespVO>>` | RBAC (`@PreAuthorize`) | `AiDramaProjectService.getProjectPage` → AiDramaProjectServiceImpl:323；`AdminUserApi.getUserMap` → AdminUserApi:89；`AiDramaStoryboardService.getStoryboardMapByProjectIds` → AiDramaStoryboardService:46；`AiDramaScriptService.getLatestScriptIdMap` → AiDramaScriptServiceImpl:309 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/project/index.ts:128` |
| GET `/admin-api/ai1/drama/project/get-detail` | `getProjectDetail` @145 | `@RequestParam("id") Long id` | `CommonResult<AiDramaProjectDetailRespVO>` | RBAC (`@PreAuthorize`) | `AiDramaProjectService.validateProjectExists` → AiDramaProjectServiceImpl:333；`AiDramaAssetService.getCharacterList` → AiDramaAssetServiceImpl:151, AiDramaAssetServiceImpl:156；`AiDramaAssetService.getAppearanceMapByCharacterIds` → AiDramaAssetService:97；`AiDramaAssetService.getAudioMapByProjectId` → AiDramaAssetService:530；`AiDramaScriptService.getScriptByProjectId` → AiDramaScriptServiceImpl:298；`AiDramaStoryboardService.getStoryboardList` → AiDramaStoryboardServiceImpl:139；`AiDramaProjectService.getComposeStaleReason` → AiDramaProjectServiceImpl:409；`AiDramaAssetService.getLocationList` → AiDramaAssetServiceImpl:394；`AiDramaAssetService.getVisualAssetList` → AiDramaAssetServiceImpl:553, AiDramaAssetServiceImpl:563；`AiDramaAssetService.getAudioList` → AiDramaAssetServiceImpl:1225；`AiDramaAssetService.getMotionReferenceList` → AiDramaAssetServiceImpl:1404 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_location(A)、ai1_drama_motion_reference(A)、ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/project/index.ts:131` |
| PUT `/admin-api/ai1/drama/project/update-public` | `updateProjectPublicStatus` @153 | `@Valid @RequestBody AiDramaProjectUpdatePublicReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiDramaProjectService.updateProjectPublicStatus` → AiDramaProjectServiceImpl:355 | ai1_drama_project(A) | `src/api/ai1/creation/drama/project/index.ts:135` |
| DELETE `/admin-api/ai1/drama/project/delete` | `deleteProject` @161 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiDramaProjectService.deleteProject` → AiDramaProjectServiceImpl:367 | ai1_drama_audio(A)、ai1_drama_canvas(A)、ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_director(A)、ai1_drama_location(A)、ai1_drama_motion_reference(A)、ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/project/index.ts:140` |

##### AiDramaScriptController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/AiDramaScriptController.java`；共 14 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PUT `/admin-api/ai1/drama/script/update` | `updateScript` @39 | `@Valid @RequestBody AiDramaScriptUpdateReqVO updateReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.updateScriptMy` → AiDramaScriptServiceImpl:320 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:68` |
| GET `/admin-api/ai1/drama/script/list` | `getScriptList` @45 | `@RequestParam("projectId") Long projectId` | `CommonResult<List<AiDramaScriptRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.getScriptListMy` → AiDramaScriptServiceImpl:303 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:71` |
| POST `/admin-api/ai1/drama/script/generate` | `generateScript` @52 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<AiDramaScriptRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.generateScriptMy` → AiDramaScriptServiceImpl:367 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:75` |
| POST `/admin-api/ai1/drama/script/polish` | `polishScript` @58 | `@Valid @RequestBody AiDramaScriptPolishReqVO reqVO` | `CommonResult<AiDramaScriptRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.polishScriptMy` → AiDramaScriptServiceImpl:373 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:86` |
| POST `/admin-api/ai1/drama/script/analyze-asset-list` | `analyzeAssetList` @64 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.analyzeAssetListMy` → AiDramaScriptServiceImpl:379 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:93` |
| POST `/admin-api/ai1/drama/script/generate-storyboard-list` | `generateStoryboardList` @71 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.generateStoryboardListMy` → AiDramaScriptServiceImpl:385 | ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/script/index.ts:100` |
| POST `/admin-api/ai1/drama/script/plan-storyboard-list` | `planStoryboardList` @78 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<List<AiDramaStoryboardRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.planStoryboardListMy` → AiDramaScriptServiceImpl:406 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_location(A)、ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/script/index.ts:108` |
| POST `/admin-api/ai1/drama/script/import-storyboard-list` | `importStoryboardList` @85 | `@Valid @RequestBody AiDramaStoryboardImportReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.importStoryboardListMy` → AiDramaScriptServiceImpl:558 | ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/script/index.ts:119` |
| POST `/admin-api/ai1/drama/script/generate-photography-rules` | `generatePhotographyRules` @92 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.generateStoryboardDetailMy` → AiDramaScriptServiceImpl:400 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:123` |
| POST `/admin-api/ai1/drama/script/generate-acting-notes` | `generateActingNotes` @99 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.generateStoryboardDetailMy` → AiDramaScriptServiceImpl:400 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:130` |
| POST `/admin-api/ai1/drama/script/plan-frame-list` | `planFrameList` @106 | `@Valid @RequestBody AiDramaChatReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.generateStoryboardDetailMy` → AiDramaScriptServiceImpl:400 | ai1_drama_project(A)、ai1_drama_script(A) | `src/api/ai1/creation/drama/script/index.ts:163` |
| POST `/admin-api/ai1/drama/script/stream` | `streamChat` @113 | `@Valid @RequestBody AiDramaChatStreamReqVO reqVO` | `Flux<CommonResult<String>>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.streamChatMy` → AiDramaScriptServiceImpl:605 | ai1_drama_character(A)、ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_visual_asset(A) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/ai1/drama/script/create-stream` | `createProjectStream` @119 | `@Valid @RequestBody AiDramaScriptCreateReqVO reqVO` | `Flux<CommonResult<AiDramaScriptCreateRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.createProjectStreamMy` → AiDramaScriptServiceImpl:657 | ai1_drama_character(A)、ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_visual_asset(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/ai1/drama/script/stream-resume` | `resumeChatStream` @126 | `@RequestParam("projectId") Long projectId` | `Flux<CommonResult<String>>` | 默认认证 / 无方法权限注解 | `AiDramaScriptService.resumeChatStreamMy` → AiDramaScriptServiceImpl:644 | ai1_drama_project(A) | 未匹配字面 URL（不等于无调用） |

##### AiDramaStoryboardController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/AiDramaStoryboardController.java`；共 18 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/drama/storyboard/create` | `createStoryboard` @27 | `@Valid @RequestBody AiDramaStoryboardSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.createStoryboardMy` → AiDramaStoryboardServiceImpl:189 | ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:105` |
| PUT `/admin-api/ai1/drama/storyboard/update` | `updateStoryboard` @33 | `@Valid @RequestBody AiDramaStoryboardSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.updateStoryboardMy` → AiDramaStoryboardServiceImpl:221 | ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:108` |
| DELETE `/admin-api/ai1/drama/storyboard/delete` | `deleteStoryboard` @40 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.deleteStoryboardMy` → AiDramaStoryboardServiceImpl:235 | ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/storyboard/index.ts:111` |
| GET `/admin-api/ai1/drama/storyboard/get` | `getStoryboard` @48 | `@RequestParam("id") Long id` | `CommonResult<AiDramaStoryboardRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.getStoryboardMy` → AiDramaStoryboardServiceImpl:157 | ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:115` |
| GET `/admin-api/ai1/drama/storyboard/list` | `getStoryboardList` @56 | `@RequestParam("scriptId") Long scriptId` | `CommonResult<List<AiDramaStoryboardRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.getStoryboardListByScriptIdMy` → AiDramaStoryboardServiceImpl:167 | ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:119` |
| POST `/admin-api/ai1/drama/storyboard/generate-video` | `generateVideo` @64 | `@Valid @RequestBody AiDramaStoryboardVideoReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.generateStoryboardVideoMy` → AiDramaStoryboardServiceImpl:319 | ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/storyboard/index.ts:129` |
| POST `/admin-api/ai1/drama/storyboard/generate-video-batch` | `generateVideoBatch` @71 | `@Valid @RequestBody AiDramaStoryboardVideoReqVO reqVO` | `CommonResult<Integer>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.generateStoryboardVideoBatchMy` → AiDramaStoryboardServiceImpl:332 | ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/storyboard/index.ts:139` |
| POST `/admin-api/ai1/drama/storyboard/generate-frame` | `generateFrame` @77 | `@Valid @RequestBody AiDramaStoryboardFrameReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.generateStoryboardFrameMy` → AiDramaStoryboardServiceImpl:1314 | ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/storyboard/index.ts:146` |
| POST `/admin-api/ai1/drama/storyboard/generate-frame-batch` | `generateFrameBatch` @84 | `@Valid @RequestBody AiDramaStoryboardFrameBatchReqVO reqVO` | `CommonResult<Integer>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.generateStoryboardFrameBatchMy` → AiDramaStoryboardServiceImpl:1326 | ai1_drama_project(A)、ai1_drama_script(A)、ai1_drama_storyboard(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/storyboard/index.ts:165` |
| PUT `/admin-api/ai1/drama/storyboard/use-previous-last-frame` | `usePreviousLastFrame` @90 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.usePreviousLastFrameMy` → AiDramaStoryboardServiceImpl:1439 | ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:152` |
| POST `/admin-api/ai1/drama/storyboard/render-material` | `renderMaterial` @98 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.renderStoryboardMaterialMy` → AiDramaStoryboardServiceImpl:1476 | ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:156` |
| POST `/admin-api/ai1/drama/storyboard/import-video` | `importVideo` @106 | `@Valid @RequestBody AiDramaStoryboardImportVideoReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.importStoryboardVideoMy` → AiDramaStoryboardServiceImpl:1509 | ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:169` |
| GET `/admin-api/ai1/drama/storyboard/get-voice` | `getVoice` @115 | `@RequestParam("id") Long id` | `CommonResult<AiDramaStoryboardVoiceRespVO>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.getStoryboardVoiceMy` → AiDramaStoryboardServiceImpl:1539 | ai1_drama_audio(A)、ai1_drama_character(A)、ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:175` |
| PUT `/admin-api/ai1/drama/storyboard/update-speakers` | `updateSpeakers` @122 | `@Valid @RequestBody AiDramaStoryboardSpeakerReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.updateStoryboardSpeakersMy` → AiDramaStoryboardServiceImpl:1565 | ai1_drama_character(A)、ai1_drama_project(A)、ai1_drama_storyboard(A) | `src/api/ai1/creation/drama/storyboard/index.ts:180` |
| GET `/admin-api/ai1/drama/storyboard/video-submission/list` | `getVideoSubmissionList` @131 | `@RequestParam("storyboardId") Long storyboardId` | `CommonResult<List<AiDramaVideoSubmissionRespVO>>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.getVideoSubmissionListMy` → AiDramaStoryboardServiceImpl:1194 | ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/storyboard/index.ts:189` |
| PUT `/admin-api/ai1/drama/storyboard/video-submission/resolve` | `resolveVideoSubmission` @139 | `@Valid @RequestBody AiDramaVideoSubmissionResolveReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.resolveVideoSubmissionMy` → AiDramaStoryboardServiceImpl:1200 | ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/storyboard/index.ts:195` |
| PUT `/admin-api/ai1/drama/storyboard/video-submission/confirm-fail` | `confirmVideoSubmissionFail` @146 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.confirmVideoSubmissionFailMy` → AiDramaStoryboardServiceImpl:1227 | ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/storyboard/index.ts:202` |
| PUT `/admin-api/ai1/drama/storyboard/video-submission/use-video` | `useVideoSubmission` @154 | `@RequestParam("id") Long id, @RequestParam("previous") Boolean previous` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiDramaStoryboardService.useVideoSubmissionMy` → AiDramaStoryboardServiceImpl:1243 | ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/storyboard/index.ts:208` |

##### AiDramaTaskController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/AiDramaTaskController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/drama/task/page` | `getTaskPage` @35 | `@Valid AiDramaTaskPageReqVO pageReqVO` | `CommonResult<PageResult<AiDramaTaskRespVO>>` | RBAC (`@PreAuthorize`) | `AiDramaTaskService.getTaskPage` → AiDramaTaskServiceImpl:61, AiDramaTaskServiceImpl:120；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_location(A)、ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/task/index.ts:26` |
| PUT `/admin-api/ai1/drama/task/resubmit` | `resubmitTask` @46 | `@Valid @RequestBody AiDramaTaskActionReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiDramaTaskService.resubmitTask` → AiDramaTaskServiceImpl:204 | ai1_drama_character(A)、ai1_drama_character_appearance(A)、ai1_drama_location(A)、ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/task/index.ts:29` |
| PUT `/admin-api/ai1/drama/task/sync` | `syncTask` @54 | `@Valid @RequestBody AiDramaTaskActionReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiDramaTaskService.syncTask` → AiDramaTaskServiceImpl:238 | ai1_drama_storyboard(A)、ai1_drama_video_submission(A) | `src/api/ai1/creation/drama/task/index.ts:32` |
| PUT `/admin-api/ai1/drama/task/update-fail` | `updateTaskFail` @62 | `@Valid @RequestBody AiDramaTaskActionReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiDramaTaskService.updateTaskFail` → AiDramaTaskServiceImpl:246 | ai1_drama_character_appearance(A)、ai1_drama_location(A)、ai1_drama_project(A)、ai1_drama_storyboard(A)、ai1_drama_video_submission(A)、ai1_drama_visual_asset(A) | `src/api/ai1/creation/drama/task/index.ts:35` |

##### AiImageController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/AiImageController.java`；共 18 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/image/my-page` | `getImagePageMy` @43 | `@Validated PageParam pageReqVO` | `CommonResult<PageResult<AiImageRespVO>>` | 默认认证 / 无方法权限注解 | `AiImageService.getImagePageMy` → AiImageServiceImpl:103 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:167` |
| GET `/admin-api/ai1/image/market-page` | `getImageMarketPage` @50 | `@Validated AiImagePublicPageReqVO pageReqVO` | `CommonResult<PageResult<AiImageRespVO>>` | 默认认证 / 无方法权限注解 | `AiImageService.getImagePagePublic` → AiImageServiceImpl:108 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:171` |
| GET `/admin-api/ai1/image/market-detail` | `getImageMarketDetail` @57 | `@RequestParam("id") Long id` | `CommonResult<AiImageRespVO>` | 默认认证 / 无方法权限注解 | `AiImageService.getImagePublic` → AiImageServiceImpl:118 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:175` |
| GET `/admin-api/ai1/image/get-my` | `getImageMy` @74 | `@RequestParam("id") Long id` | `CommonResult<AiImageRespVO>` | 默认认证 / 无方法权限注解 | `AiImageService.getImage` → AiImageServiceImpl:113；`AiImageService.getImageListByParentId` → AiImageServiceImpl:136 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:179` |
| GET `/admin-api/ai1/image/my-list-by-ids` | `getImageListMyByIds` @97 | `@RequestParam("ids") List<Long> ids` | `CommonResult<List<AiImageRespVO>>` | 默认认证 / 无方法权限注解 | `AiImageService.getImageList` → AiImageServiceImpl:128 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:183` |
| POST `/admin-api/ai1/image/draw` | `drawImage` @107 | `@Valid @RequestBody AiImageDrawReqVO drawReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiImageService.drawImage` → AiImageServiceImpl:143 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:187` |
| POST `/admin-api/ai1/image/optimize-prompt` | `optimizePrompt` @113 | `@Valid @RequestBody AiImageOptimizePromptReqVO reqVO` | `CommonResult<String>` | 默认认证 / 无方法权限注解 | `AiImageService.optimizePrompt` → AiImageServiceImpl:285 | ai1_model(A) | `src/api/ai1/creation/image/index.ts:191` |
| DELETE `/admin-api/ai1/image/delete-my` | `deleteImageMy` @120 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiImageService.deleteImageMy` → AiImageServiceImpl:277 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:195` |
| POST `/admin-api/ai1/image/midjourney/imagine` | `midjourneyImagine` @130 | `@Valid @RequestBody AiMidjourneyImagineReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiImageService.midjourneyImagine` → AiImageServiceImpl:376 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:202` |
| POST `/admin-api/ai1/image/midjourney/blend` | `midjourneyBlend` @136 | `@Valid @RequestBody AiMidjourneyBlendReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiImageService.midjourneyBlend` → AiImageServiceImpl:434 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:206` |
| POST `/admin-api/ai1/image/midjourney/swap-face` | `midjourneySwapFace` @142 | `@Valid @RequestBody AiMidjourneySwapFaceReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiImageService.midjourneySwapFace` → AiImageServiceImpl:455 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:210` |
| POST `/admin-api/ai1/image/midjourney/notify` | `midjourneyNotify` @148 | `@Valid @RequestBody MidjourneyApi.Notify notify` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `AiImageService.midjourneyNotify` → AiImageServiceImpl:679 | ai1_image(A) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/ai1/image/midjourney/action` | `midjourneyAction` @157 | `@Valid @RequestBody AiMidjourneyActionReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiImageService.midjourneyAction` → AiImageServiceImpl:475 | ai1_image(A)、ai1_model_provider(A) | `src/api/ai1/creation/image/index.ts:214` |
| POST `/admin-api/ai1/image/midjourney/modal` | `midjourneyModal` @163 | `@Valid @RequestBody AiMidjourneyModalReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiImageService.midjourneyModal` → AiImageServiceImpl:503 | ai1_image(A)、ai1_model_provider(A) | `src/api/ai1/creation/image/index.ts:218` |
| GET `/admin-api/ai1/image/page` | `getImagePage` @170 | `@Valid AiImagePageReqVO pageReqVO` | `CommonResult<PageResult<AiImageRespVO>>` | RBAC (`@PreAuthorize`) | `AiImageService.getImagePage` → AiImageServiceImpl:310 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:225` |
| GET `/admin-api/ai1/image/get` | `getImage` @178 | `@RequestParam("id") Long id` | `CommonResult<AiImageRespVO>` | RBAC (`@PreAuthorize`) | `AiImageService.getImage` → AiImageServiceImpl:113；`AiImageService.getImageListByParentId` → AiImageServiceImpl:136 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:230` |
| PUT `/admin-api/ai1/image/update` | `updateImage` @196 | `@Valid @RequestBody AiImageUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiImageService.updateImage` → AiImageServiceImpl:315 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:235` |
| DELETE `/admin-api/ai1/image/delete` | `deleteImage` @204 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiImageService.deleteImage` → AiImageServiceImpl:334 | ai1_image(A) | `src/api/ai1/creation/image/index.ts:240` |

##### AiMindMapController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/mindmap/AiMindMapController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/mind-map/generate-stream` | `generateMindMap` @33 | `@RequestBody @Valid AiMindMapGenerateReqVO generateReqVO` | `Flux<CommonResult<AiMindMapGenerateRespVO>>` | 默认认证 / 无方法权限注解 | `AiMindMapService.generateMindMap` → AiMindMapServiceImpl:83 | ai1_mind_map(A)、ai1_request_log(A) | 未匹配字面 URL（不等于无调用） |
| DELETE `/admin-api/ai1/mind-map/delete` | `deleteMindMap` @42 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiMindMapService.deleteMindMap` → AiMindMapServiceImpl:216 | ai1_mind_map(A) | `src/api/ai1/creation/mindmap/index.ts:71` |
| GET `/admin-api/ai1/mind-map/get` | `getMindMap` @51 | `@RequestParam("id") Long id` | `CommonResult<AiMindMapRespVO>` | RBAC (`@PreAuthorize`) | `AiMindMapService.getMindMap` → AiMindMapServiceImpl:230 | ai1_mind_map(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/ai1/mind-map/page` | `getMindMapPage` @60 | `@Valid AiMindMapPageReqVO pageReqVO` | `CommonResult<PageResult<AiMindMapRespVO>>` | RBAC (`@PreAuthorize`) | `AiMindMapService.getMindMapPage` → AiMindMapServiceImpl:235 | ai1_mind_map(A) | `src/api/ai1/creation/mindmap/index.ts:67` |

##### AiMusicController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/AiMusicController.java`；共 15 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/music/generate` | `generateMusic` @47 | `@Valid @RequestBody AiMusicGenerateReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiMusicService.generateMusic` → AiMusicServiceImpl:115 | ai1_model_provider(A)、ai1_music(A) | `src/api/ai1/creation/music/index.ts:75` |
| POST `/admin-api/ai1/music/extend` | `extendMusic` @53 | `@Valid @RequestBody AiMusicExtendReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiMusicService.extendMusic` → AiMusicServiceImpl:141 | ai1_model_provider(A)、ai1_music(A) | `src/api/ai1/creation/music/index.ts:80` |
| POST `/admin-api/ai1/music/concat` | `concatMusic` @59 | `@Valid @RequestBody AiMusicConcatReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiMusicService.concatMusic` → AiMusicServiceImpl:166 | ai1_model_provider(A)、ai1_music(A) | `src/api/ai1/creation/music/index.ts:85` |
| POST `/admin-api/ai1/music/upload` | `uploadMusic` @65 | `@Valid @RequestBody AiMusicUploadReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiMusicService.uploadMusic` → AiMusicServiceImpl:185 | ai1_model_provider(A)、ai1_music(A) | `src/api/ai1/creation/music/index.ts:90` |
| POST `/admin-api/ai1/music/generate-lyric` | `generateLyric` @71 | `@Valid @RequestBody AiMusicLyricReqVO reqVO` | `CommonResult<AiMusicLyricRespVO>` | 默认认证 / 无方法权限注解 | `AiMusicService.generateLyric` → AiMusicServiceImpl:209 | ai1_model(A) | `src/api/ai1/creation/music/index.ts:95` |
| GET `/admin-api/ai1/music/my-page` | `getMusicMyPage` @79 | `@Valid PageParam pageReqVO` | `CommonResult<PageResult<AiMusicRespVO>>` | 默认认证 / 无方法权限注解 | `AiMusicService.getMusicMyPage` → AiMusicServiceImpl:323；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:102` |
| GET `/admin-api/ai1/music/market-page` | `getMusicMarketPage` @86 | `@Valid AiMusicPublicPageReqVO pageReqVO` | `CommonResult<PageResult<AiMusicRespVO>>` | 默认认证 / 无方法权限注解 | `AiMusicService.getMusicPublicPage` → AiMusicServiceImpl:328；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:107` |
| GET `/admin-api/ai1/music/get-detail` | `getMusicDetail` @93 | `@RequestParam("id") Long id` | `CommonResult<AiMusicRespVO>` | 默认认证 / 无方法权限注解 | `AiMusicService.getMusicDetail` → AiMusicServiceImpl:333；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:112` |
| PUT `/admin-api/ai1/music/update-my` | `updateMyMusic` @101 | `@Valid @RequestBody AiMusicUpdateMyReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiMusicService.updateMyMusic` → AiMusicServiceImpl:338 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:117` |
| DELETE `/admin-api/ai1/music/delete-my` | `deleteMusicMy` @108 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiMusicService.deleteMusicMy` → AiMusicServiceImpl:347 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:122` |
| POST `/admin-api/ai1/music/play` | `playMusic` @116 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiMusicService.playMusic` → AiMusicServiceImpl:356 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:127` |
| GET `/admin-api/ai1/music/page` | `getMusicPage` @126 | `@Valid AiMusicPageReqVO pageReqVO` | `CommonResult<PageResult<AiMusicRespVO>>` | RBAC (`@PreAuthorize`) | `AiMusicService.getMusicPage` → AiMusicServiceImpl:385；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:134` |
| GET `/admin-api/ai1/music/get` | `getMusic` @134 | `@RequestParam("id") Long id` | `CommonResult<AiMusicRespVO>` | RBAC (`@PreAuthorize`) | `AiMusicService.getMusic` → AiMusicServiceImpl:390；`AiModelProviderService.getModelProvider` → AiModelProviderServiceImpl:150；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_model_provider(A)、ai1_music(A) | `src/api/ai1/creation/music/index.ts:139` |
| PUT `/admin-api/ai1/music/update` | `updateMusic` @151 | `@Valid @RequestBody AiMusicUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiMusicService.updateMusic` → AiMusicServiceImpl:395 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:144` |
| DELETE `/admin-api/ai1/music/delete` | `deleteMusic` @159 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiMusicService.deleteMusic` → AiMusicServiceImpl:403 | ai1_music(A) | `src/api/ai1/creation/music/index.ts:149` |

##### AiOcrController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ocr/AiOcrController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/ocr/model-list` | `getOcrModelList` @50 | — | `CommonResult<List<AiModelRespVO>>` | 默认认证 / 无方法权限注解 | `AiModelService.getOcrModelList` → AiModelServiceImpl:520 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/creation/ocr/index.ts:37` |
| POST `/admin-api/ai1/ocr/recognize` | `recognizeOcr` @59 | `@Valid @RequestBody AiOcrRecognizeReqVO reqVO` | `CommonResult<AiOcrRespVO>` | 默认认证 / 无方法权限注解 | `AiOcrService.recognizeOcr` → AiOcrServiceImpl:54 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:42` |
| GET `/admin-api/ai1/ocr/my-page` | `getOcrMyPage` @66 | `@Valid PageParam pageReqVO` | `CommonResult<PageResult<AiOcrRespVO>>` | 默认认证 / 无方法权限注解 | `AiOcrService.getOcrMyPage` → AiOcrServiceImpl:89 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:47` |
| GET `/admin-api/ai1/ocr/get-my` | `getOcrMy` @73 | `@RequestParam("id") Long id` | `CommonResult<AiOcrRespVO>` | 默认认证 / 无方法权限注解 | `AiOcrService.getOcrMy` → AiOcrServiceImpl:94 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:52` |
| DELETE `/admin-api/ai1/ocr/delete-my` | `deleteOcrMy` @81 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiOcrService.deleteOcrMy` → AiOcrServiceImpl:99 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:57` |
| GET `/admin-api/ai1/ocr/page` | `getOcrPage` @91 | `@Valid AiOcrPageReqVO pageReqVO` | `CommonResult<PageResult<AiOcrRespVO>>` | RBAC (`@PreAuthorize`) | `AiOcrService.getOcrPage` → AiOcrServiceImpl:117；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:64` |
| GET `/admin-api/ai1/ocr/get` | `getOcr` @99 | `@RequestParam("id") Long id` | `CommonResult<AiOcrRespVO>` | RBAC (`@PreAuthorize`) | `AiOcrService.getOcr` → AiOcrServiceImpl:122；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:69` |
| DELETE `/admin-api/ai1/ocr/delete` | `deleteOcr` @111 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiOcrService.deleteOcr` → AiOcrServiceImpl:127 | ai1_ocr(A) | `src/api/ai1/creation/ocr/index.ts:74` |

##### AiPptController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ppt/AiPptController.java`；共 12 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/ppt/generate` | `generatePpt` @52 | `@Valid @RequestBody AiPptGenerateReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiPptService.generatePpt` → AiPptServiceImpl:154 | ai1_model(A)、ai1_model_provider(A)、ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:69` |
| POST `/admin-api/ai1/ppt/resume-my` | `resumePptMy` @58 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiPptService.resumePptMy` → AiPptServiceImpl:209 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:74` |
| POST `/admin-api/ai1/ppt/redraw-slide-my` | `redrawSlideMy` @66 | `@Valid @RequestBody AiPptRedrawReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiPptService.redrawSlideMy` → AiPptServiceImpl:230 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:79` |
| PUT `/admin-api/ai1/ppt/update-slide-image-my` | `updateSlideImageMy` @73 | `@Valid @RequestBody AiPptSlideImageReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiPptService.updateSlideImageMy` → AiPptServiceImpl:254 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:84` |
| GET `/admin-api/ai1/ppt/my-page` | `getPptMyPage` @82 | `@Valid PageParam pageReqVO` | `CommonResult<PageResult<AiPptRespVO>>` | 默认认证 / 无方法权限注解 | `AiPptService.getPptMyPage` → AiPptServiceImpl:577；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:91` |
| GET `/admin-api/ai1/ppt/get-my` | `getPptMy` @89 | `@RequestParam("id") Long id` | `CommonResult<AiPptRespVO>` | 默认认证 / 无方法权限注解 | `AiPptService.getPptMy` → AiPptServiceImpl:582 | 间接/外部/UNKNOWN | `src/api/ai1/creation/ppt/index.ts:96` |
| GET `/admin-api/ai1/ppt/export-my` | `exportPptMy` @97 | `@RequestParam("id") Long id, @RequestParam("format") String format, HttpServletResponse response` | `void` | 默认认证 / 无方法权限注解 | `AiPptService.getPptMy` → AiPptServiceImpl:582；`AiPptService.exportPpt` → AiPptServiceImpl:596 | 间接/外部/UNKNOWN | `src/api/ai1/creation/ppt/index.ts:102` |
| DELETE `/admin-api/ai1/ppt/delete-my` | `deletePptMy` @108 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiPptService.deletePptMy` → AiPptServiceImpl:587 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:110` |
| GET `/admin-api/ai1/ppt/page` | `getPptPage` @118 | `@Valid AiPptPageReqVO pageReqVO` | `CommonResult<PageResult<AiPptRespVO>>` | RBAC (`@PreAuthorize`) | `AiPptService.getPptPage` → AiPptServiceImpl:643；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:117` |
| GET `/admin-api/ai1/ppt/get` | `getPpt` @126 | `@RequestParam("id") Long id` | `CommonResult<AiPptRespVO>` | RBAC (`@PreAuthorize`) | `AiPptService.getPpt` → AiPptServiceImpl:648 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:122` |
| GET `/admin-api/ai1/ppt/export` | `exportPpt` @135 | `@RequestParam("id") Long id, @RequestParam("format") String format, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `AiPptService.validatePptExists` → AiPptServiceImpl:653；`AiPptService.exportPpt` → AiPptServiceImpl:596 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:128` |
| DELETE `/admin-api/ai1/ppt/delete` | `deletePpt` @147 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiPptService.deletePpt` → AiPptServiceImpl:662 | ai1_ppt(A) | `src/api/ai1/creation/ppt/index.ts:136` |

##### AiSpeechController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/speech/AiSpeechController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/speech/generate` | `generateSpeech` @52 | `@Valid @RequestBody AiSpeechGenerateReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiSpeechService.generateSpeech` → AiSpeechServiceImpl:87 | ai1_model_provider(A)、ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:36` |
| GET `/admin-api/ai1/speech/my-page` | `getSpeechMyPage` @58 | `@Valid PageParam pageReqVO` | `CommonResult<PageResult<AiSpeechRespVO>>` | 默认认证 / 无方法权限注解 | `AiSpeechService.getSpeechMyPage` → AiSpeechServiceImpl:190 | ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:41` |
| GET `/admin-api/ai1/speech/get-my` | `getSpeechMy` @65 | `@RequestParam("id") Long id` | `CommonResult<AiSpeechRespVO>` | 默认认证 / 无方法权限注解 | `AiSpeechService.getSpeechMy` → AiSpeechServiceImpl:195；`FileApi.presignGetUrlQuietly` → FileApi:77 | ai1_model_provider(A)、ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:46` |
| DELETE `/admin-api/ai1/speech/delete-my` | `deleteSpeechMy` @73 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiSpeechService.deleteSpeechMy` → AiSpeechServiceImpl:213 | ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:51` |
| GET `/admin-api/ai1/speech/page` | `getSpeechPage` @83 | `@Valid AiSpeechPageReqVO pageReqVO` | `CommonResult<PageResult<AiSpeechRespVO>>` | RBAC (`@PreAuthorize`) | `AiSpeechService.getSpeechPage` → AiSpeechServiceImpl:234；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:58` |
| GET `/admin-api/ai1/speech/get` | `getSpeech` @91 | `@RequestParam("id") Long id` | `CommonResult<AiSpeechRespVO>` | RBAC (`@PreAuthorize`) | `AiSpeechService.getSpeech` → AiSpeechServiceImpl:239；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:63` |
| DELETE `/admin-api/ai1/speech/delete` | `deleteSpeech` @103 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSpeechService.deleteSpeech` → AiSpeechServiceImpl:244 | ai1_speech(A) | `src/api/ai1/creation/speech/index.ts:68` |

##### AiVideoController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/AiVideoController.java`；共 9 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/video/generate` | `generateVideo` @50 | `@Valid @RequestBody AiVideoGenerateReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiVideoService.generateVideo` → AiVideoServiceImpl:108 | ai1_model_provider(A)、ai1_video(A) | `src/api/ai1/creation/video/index.ts:66` |
| GET `/admin-api/ai1/video/my-page` | `getVideoMyPage` @58 | `@Valid AiVideoMyPageReqVO pageReqVO` | `CommonResult<PageResult<AiVideoRespVO>>` | 默认认证 / 无方法权限注解 | `AiVideoService.getVideoMyPage` → AiVideoServiceImpl:190；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_video(A) | `src/api/ai1/creation/video/index.ts:73` |
| GET `/admin-api/ai1/video/market-page` | `getVideoMarketPage` @65 | `@Valid AiVideoPublicPageReqVO pageReqVO` | `CommonResult<PageResult<AiVideoRespVO>>` | 默认认证 / 无方法权限注解 | `AiVideoService.getVideoPublicPage` → AiVideoServiceImpl:195；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_video(A) | `src/api/ai1/creation/video/index.ts:78` |
| GET `/admin-api/ai1/video/get-detail` | `getVideoDetail` @72 | `@RequestParam("id") Long id` | `CommonResult<AiVideoRespVO>` | 默认认证 / 无方法权限注解 | `AiVideoService.getVideoDetail` → AiVideoServiceImpl:200；`AdminUserApi.getUserMap` → AdminUserApi:89 | 间接/外部/UNKNOWN | `src/api/ai1/creation/video/index.ts:83` |
| DELETE `/admin-api/ai1/video/delete-my` | `deleteVideoMy` @80 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiVideoService.deleteVideoMy` → AiVideoServiceImpl:205 | ai1_video(A) | `src/api/ai1/creation/video/index.ts:88` |
| GET `/admin-api/ai1/video/page` | `getVideoPage` @90 | `@Valid AiVideoPageReqVO pageReqVO` | `CommonResult<PageResult<AiVideoRespVO>>` | RBAC (`@PreAuthorize`) | `AiVideoService.getVideoPage` → AiVideoServiceImpl:231；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_video(A) | `src/api/ai1/creation/video/index.ts:95` |
| GET `/admin-api/ai1/video/get` | `getVideo` @98 | `@RequestParam("id") Long id` | `CommonResult<AiVideoRespVO>` | RBAC (`@PreAuthorize`) | `AiVideoService.getVideo` → AiVideoServiceImpl:236；`AiModelProviderService.getModelProvider` → AiModelProviderServiceImpl:150；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_model_provider(A)、ai1_video(A) | `src/api/ai1/creation/video/index.ts:100` |
| PUT `/admin-api/ai1/video/update` | `updateVideo` @115 | `@Valid @RequestBody AiVideoUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiVideoService.updateVideo` → AiVideoServiceImpl:241 | ai1_video(A) | `src/api/ai1/creation/video/index.ts:105` |
| DELETE `/admin-api/ai1/video/delete` | `deleteVideo` @123 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiVideoService.deleteVideo` → AiVideoServiceImpl:249 | ai1_video(A) | `src/api/ai1/creation/video/index.ts:110` |

##### AiWriteController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/write/AiWriteController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/write/generate-stream` | `generateWriteContent` @33 | `@RequestBody @Valid AiWriteGenerateReqVO generateReqVO` | `Flux<CommonResult<AiWriteGenerateRespVO>>` | 默认认证 / 无方法权限注解 | `AiWriteService.generateWriteContent` → AiWriteServiceImpl:68 | ai1_request_log(A)、ai1_write(A) | 未匹配字面 URL（不等于无调用） |
| DELETE `/admin-api/ai1/write/delete` | `deleteWrite` @42 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiWriteService.deleteWrite` → AiWriteServiceImpl:270 | ai1_write(A) | `src/api/ai1/creation/write/index.ts:113` |
| GET `/admin-api/ai1/write/get` | `getWrite` @51 | `@RequestParam("id") Long id` | `CommonResult<AiWriteRespVO>` | RBAC (`@PreAuthorize`) | `AiWriteService.getWrite` → AiWriteServiceImpl:284 | ai1_write(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/ai1/write/page` | `getWritePage` @60 | `@Valid AiWritePageReqVO pageReqVO` | `CommonResult<PageResult<AiWriteRespVO>>` | RBAC (`@PreAuthorize`) | `AiWriteService.getWritePage` → AiWriteServiceImpl:289 | ai1_write(A) | `src/api/ai1/creation/write/index.ts:109` |

##### AiKnowledgeChunkController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/AiKnowledgeChunkController.java`；共 9 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/knowledge/chunk/get` | `getKnowledgeChunk` @46 | `@RequestParam("id") Long id` | `CommonResult<AiKnowledgeChunkRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeChunkService.getKnowledgeChunk` → AiKnowledgeChunkServiceImpl:60；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_chunk(T) | `src/api/ai1/knowledge/chunk/index.ts:112` |
| GET `/admin-api/ai1/knowledge/chunk/page` | `getKnowledgeChunkPage` @60 | `@Valid AiKnowledgeChunkPageReqVO pageReqVO` | `CommonResult<PageResult<AiKnowledgeChunkRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeChunkService.getKnowledgeChunkPage` → AiKnowledgeChunkServiceImpl:95 | ai1_knowledge(T)、ai1_knowledge_chunk(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/chunk/index.ts:107` |
| POST `/admin-api/ai1/knowledge/chunk/create` | `createKnowledgeChunk` @72 | `@Valid @RequestBody AiKnowledgeChunkSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeChunkService.createKnowledgeChunk` → AiKnowledgeChunkServiceImpl:102 | ai1_knowledge(T)、ai1_knowledge_chunk(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/chunk/index.ts:122` |
| PUT `/admin-api/ai1/knowledge/chunk/update` | `updateKnowledgeChunk` @83 | `@Valid @RequestBody AiKnowledgeChunkSaveReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeChunkService.validateKnowledgeChunkExists` → AiKnowledgeChunkServiceImpl:247；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeChunkService.updateKnowledgeChunk` → AiKnowledgeChunkServiceImpl:123 | ai1_knowledge(T)、ai1_knowledge_chunk(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/chunk/index.ts:127` |
| PUT `/admin-api/ai1/knowledge/chunk/update-status` | `updateKnowledgeChunkStatus` @95 | `@Valid @RequestBody AiKnowledgeChunkUpdateStatusReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeChunkService.validateKnowledgeChunkExists` → AiKnowledgeChunkServiceImpl:247；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeChunkService.updateKnowledgeChunkStatus` → AiKnowledgeChunkServiceImpl:143 | ai1_knowledge(T)、ai1_knowledge_chunk(T) | `src/api/ai1/knowledge/chunk/index.ts:132` |
| DELETE `/admin-api/ai1/knowledge/chunk/delete` | `deleteKnowledgeChunk` @107 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeChunkService.validateKnowledgeChunkExists` → AiKnowledgeChunkServiceImpl:247；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeChunkService.deleteKnowledgeChunk` → AiKnowledgeChunkServiceImpl:158 | ai1_knowledge(T)、ai1_knowledge_chunk(T)、ai1_knowledge_document(A)、ai1_knowledge_document_image(A) | `src/api/ai1/knowledge/chunk/index.ts:117` |
| POST `/admin-api/ai1/knowledge/chunk/split` | `splitContent` @120 | `@Valid @RequestBody AiKnowledgeChunkSplitReqVO reqVO` | `CommonResult<List<AiKnowledgeChunkRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeIndexService.previewKnowledgeChunkList` → AiKnowledgeIndexServiceImpl:517 | ai1_knowledge(T) | `src/api/ai1/knowledge/chunk/index.ts:139` |
| POST `/admin-api/ai1/knowledge/chunk/split-estimate` | `estimateSplitCalls` @129 | `@Valid @RequestBody AiKnowledgeChunkSplitReqVO reqVO` | `CommonResult<AiKnowledgeChunkSplitEstimateRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeIndexService.estimateKnowledgeChunkSplitModelCallCount` → AiKnowledgeIndexServiceImpl:544 | ai1_knowledge(T) | `src/api/ai1/knowledge/chunk/index.ts:146` |
| POST `/admin-api/ai1/knowledge/chunk/search` | `searchKnowledgeChunk` @140 | `@Valid @RequestBody AiKnowledgeChunkSearchReqVO reqVO` | `CommonResult<AiKnowledgeChunkSearchRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeSearchService.searchKnowledgeChunk` → AiKnowledgeSearchServiceImpl:127 | ai1_knowledge(T)、ai1_knowledge_chunk(T)、ai1_knowledge_document(A)、ai1_knowledge_document_image(A) | `src/api/ai1/knowledge/chunk/index.ts:153`；`src/api/ai1/knowledge/chunk/index.ts:161` |

##### AiKnowledgeController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/AiKnowledgeController.java`；共 11 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/knowledge/my-page` | `getKnowledgeMyPage` @59 | `@Valid AiKnowledgePageReqVO pageReqVO` | `CommonResult<PageResult<AiKnowledgeRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.getKnowledgePage` → AiKnowledgeServiceImpl:262 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:84` |
| POST `/admin-api/ai1/knowledge/create-my` | `createKnowledgeMy` @67 | `@RequestBody @Valid AiKnowledgeSaveReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.createKnowledgeMy` → AiKnowledgeServiceImpl:68 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:99` |
| PUT `/admin-api/ai1/knowledge/update-my` | `updateKnowledgeMy` @73 | `@RequestBody @Valid AiKnowledgeSaveReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.updateKnowledgeMy` → AiKnowledgeServiceImpl:76 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:104` |
| PUT `/admin-api/ai1/knowledge/update-search-config` | `updateKnowledgeSearchConfig` @80 | `@RequestBody @Valid AiKnowledgeUpdateSearchConfigReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.updateKnowledgeSearchConfigMy` → AiKnowledgeServiceImpl:96 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:126` |
| POST `/admin-api/ai1/knowledge/rebuild-index` | `rebuildKnowledgeIndex` @87 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.rebuildKnowledgeIndexMy` → AiKnowledgeServiceImpl:134 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:131` |
| DELETE `/admin-api/ai1/knowledge/delete-my` | `deleteKnowledgeMy` @95 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.deleteKnowledgeMy` → AiKnowledgeServiceImpl:115 | ai1_agent(T)、ai1_knowledge(T)、ai1_knowledge_document(A)、ai1_knowledge_document_image(A) | `src/api/ai1/knowledge/index.ts:117` |
| GET `/admin-api/ai1/knowledge/market-page` | `getKnowledgeMarketPage` @105 | `@Valid AiKnowledgePageReqVO pageReqVO` | `CommonResult<PageResult<AiKnowledgeRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.getKnowledgePage` → AiKnowledgeServiceImpl:262；`AiKnowledgeDocumentService.getKnowledgeStatsMap` → AiKnowledgeDocumentServiceImpl:607；`AiModelService.getModelMap` → AiModelService:117；`AdminUserApi.getUserMap` → AdminUserApi:89；`AiAgentService.getAgentListByKnowledgeIds` → AiAgentServiceImpl:358 | ai1_agent(T)、ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/index.ts:89` |
| GET `/admin-api/ai1/knowledge/simple-list` | `getKnowledgeSimpleList` @123 | — | `CommonResult<List<AiKnowledgeRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.getUsableKnowledgeList` → AiKnowledgeServiceImpl:306, AiKnowledgeServiceImpl:334, AiKnowledgeServiceImpl:343 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:136` |
| GET `/admin-api/ai1/knowledge/get` | `getKnowledge` @133 | `@RequestParam("id") Long id` | `CommonResult<AiKnowledgeRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeReadable` → AiKnowledgeServiceImpl:275；`SecurityFrameworkService.hasPermission`；`AiKnowledgeDocumentService.getKnowledgeStatsMap` → AiKnowledgeDocumentServiceImpl:607；`AiModelService.getModelMap` → AiModelService:117；`AdminUserApi.getUserMap` → AdminUserApi:89；`AiAgentService.getAgentListByKnowledgeIds` → AiAgentServiceImpl:358 | ai1_agent(T)、ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/index.ts:94` |
| GET `/admin-api/ai1/knowledge/page` | `getKnowledgePage` @144 | `@Valid AiKnowledgePageReqVO pageReqVO` | `CommonResult<PageResult<AiKnowledgeRespVO>>` | RBAC (`@PreAuthorize`) | `AiKnowledgeService.getKnowledgePage` → AiKnowledgeServiceImpl:262 | ai1_knowledge(T) | `src/api/ai1/knowledge/index.ts:79` |
| PUT `/admin-api/ai1/knowledge/update-public-status` | `updateKnowledgePublicStatus` @151 | `@RequestParam("id") Long id, @RequestParam("publicStatus") Boolean publicStatus` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiKnowledgeService.updateKnowledgePublicStatus` → AiKnowledgeServiceImpl:295 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/index.ts:110` |

##### AiKnowledgeDocumentController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/AiKnowledgeDocumentController.java`；共 12 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/knowledge/document/page` | `getKnowledgeDocumentPage` @40 | `@Valid AiKnowledgeDocumentPageReqVO pageReqVO` | `CommonResult<PageResult<AiKnowledgeDocumentRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeDocumentService.getKnowledgeDocumentPage` → AiKnowledgeDocumentServiceImpl:503 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:126` |
| GET `/admin-api/ai1/knowledge/document/get` | `getKnowledgeDocument` @49 | `@RequestParam("id") Long id` | `CommonResult<AiKnowledgeDocumentRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:131` |
| GET `/admin-api/ai1/knowledge/document/get-process-list` | `getKnowledgeDocumentProcessList` @56 | `@RequestParam("ids") List<Long> ids` | `CommonResult<List<AiKnowledgeDocumentProcessRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.getKnowledgeDocumentProcessList` → AiKnowledgeDocumentServiceImpl:602；`AiKnowledgeDocumentService.getKnowledgeDocumentMap` → AiKnowledgeDocumentService:134；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:137` |
| GET `/admin-api/ai1/knowledge/document/preview` | `previewKnowledgeDocument` @65 | `@RequestParam("id") Long id, @RequestParam(value = "type", required = false) String type` | `CommonResult<AiKnowledgeDocumentPreviewRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.previewKnowledgeDocument` → AiKnowledgeDocumentServiceImpl:543；`AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:147` |
| POST `/admin-api/ai1/knowledge/document/import-preview` | `previewKnowledgeDocumentImport` @75 | `@RequestBody @Valid AiKnowledgeDocumentImportPreviewReqVO reqVO` | `CommonResult<List<AiKnowledgeDocumentImportPreviewRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeDocumentService.previewKnowledgeDocumentImport` → AiKnowledgeDocumentServiceImpl:92 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:155` |
| POST `/admin-api/ai1/knowledge/document/create` | `createKnowledgeDocument` @83 | `@RequestBody @Valid AiKnowledgeDocumentCreateReqVO reqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeDocumentService.createKnowledgeDocument` → AiKnowledgeDocumentServiceImpl:109 | ai1_knowledge(T) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/ai1/knowledge/document/create-list` | `createKnowledgeDocumentList` @90 | `@RequestBody @Valid AiKnowledgeDocumentCreateListReqVO reqVO` | `CommonResult<AiKnowledgeDocumentCreateListRespVO>` | 默认认证 / 无方法权限注解 | `AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeDocumentService.createKnowledgeDocumentList` → AiKnowledgeDocumentServiceImpl:119 | ai1_knowledge(T) | `src/api/ai1/knowledge/document/index.ts:160` |
| PUT `/admin-api/ai1/knowledge/document/update` | `updateKnowledgeDocument` @99 | `@Valid @RequestBody AiKnowledgeDocumentUpdateReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.updateKnowledgeDocument` → AiKnowledgeDocumentServiceImpl:387；`AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:165` |
| POST `/admin-api/ai1/knowledge/document/rechunk` | `rechunkKnowledgeDocument` @107 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.rechunkKnowledgeDocument` → AiKnowledgeDocumentServiceImpl:407；`AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:170` |
| POST `/admin-api/ai1/knowledge/document/reprocess` | `reprocessKnowledgeDocumentList` @116 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.reprocessKnowledgeDocumentList` → AiKnowledgeDocumentServiceImpl:426；`AiKnowledgeDocumentService.getKnowledgeDocumentMap` → AiKnowledgeDocumentService:134；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:176` |
| DELETE `/admin-api/ai1/knowledge/document/delete` | `deleteKnowledgeDocument` @125 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.deleteKnowledgeDocument` → AiKnowledgeDocumentServiceImpl:459；`AiKnowledgeDocumentService.validateKnowledgeDocumentExists` → AiKnowledgeDocumentServiceImpl:513；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_chunk(T)、ai1_knowledge_document(A)、ai1_knowledge_document_image(A) | `src/api/ai1/knowledge/document/index.ts:183` |
| DELETE `/admin-api/ai1/knowledge/document/delete-list` | `deleteKnowledgeDocumentList` @134 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.deleteKnowledgeDocumentList` → AiKnowledgeDocumentServiceImpl:470；`AiKnowledgeDocumentService.getKnowledgeDocumentMap` → AiKnowledgeDocumentService:134；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A) | `src/api/ai1/knowledge/document/index.ts:189` |

##### AiKnowledgeDocumentImageController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/AiKnowledgeDocumentImageController.java`；共 1 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/knowledge/document-image/list` | `getDocumentImageList` @41 | `@RequestParam("documentId") Long documentId` | `CommonResult<List<AiKnowledgeDocumentImageRespVO>>` | 默认认证 / 无方法权限注解 | `AiKnowledgeDocumentService.getKnowledgeDocument` → AiKnowledgeDocumentServiceImpl:508；`AiKnowledgeService.validateKnowledgeOwned` → AiKnowledgeServiceImpl:286；`AiKnowledgeDocumentImageService.getKnowledgeDocumentImageListByDocumentId` → AiKnowledgeDocumentImageServiceImpl:286 | ai1_knowledge(T)、ai1_knowledge_document(A)、ai1_knowledge_document_image(A) | `src/api/ai1/knowledge/document/index.ts:199` |

##### AiMcpController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/AiMcpController.java`；共 11 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/mcp/my-page` | `getMcpMyPage` @48 | `@Valid AiMcpPageReqVO pageReqVO` | `CommonResult<PageResult<AiMcpRespVO>>` | 默认认证 / 无方法权限注解 | `AiMcpService.getMcpPage` → AiMcpServiceImpl:157；`AiAgentService.getAgentListByMcpIds` → AiAgentServiceImpl:353 | ai1_agent(T)、ai1_mcp(T) | `src/api/ai1/mcp/index.ts:60` |
| POST `/admin-api/ai1/mcp/create-my` | `createMcpMy` @54 | `@Validated({Default.class, AiMcpSaveReqVO.CreateGroup.class}) @RequestBody AiMcpSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiMcpService.createMcpMy` → AiMcpServiceImpl:178 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:85` |
| PUT `/admin-api/ai1/mcp/update-my` | `updateMcpMy` @63 | `@Valid @RequestBody AiMcpSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiMcpService.updateMcpMy` → AiMcpServiceImpl:190 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:90` |
| DELETE `/admin-api/ai1/mcp/delete-my` | `deleteMcpMy` @73 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiMcpService.deleteMcpMy` → AiMcpServiceImpl:225 | ai1_agent(T)、ai1_mcp(T) | `src/api/ai1/mcp/index.ts:103` |
| GET `/admin-api/ai1/mcp/get-my` | `getMcpMy` @82 | `@RequestParam("id") Long id` | `CommonResult<AiMcpRespVO>` | 默认认证 / 无方法权限注解 | `AiMcpService.getMcp` → AiMcpServiceImpl:152 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:75` |
| POST `/admin-api/ai1/mcp/test-connect` | `testMcpConnect` @93 | `@Valid @RequestBody AiMcpTestReqVO reqVO` | `CommonResult<AiMcpConnectRespVO>` | RBAC (`@PreAuthorize`) | `AiMcpService.testMcpConnect` → AiMcpServiceImpl:170 | 间接/外部/UNKNOWN | `src/api/ai1/mcp/index.ts:108` |
| GET `/admin-api/ai1/mcp/simple-list` | `getMcpSimpleList` @101 | — | `CommonResult<List<AiMcpRespVO>>` | 默认认证 / 无方法权限注解 | `AiMcpService.getUsableMcpList` → AiMcpServiceImpl:263, AiMcpServiceImpl:291 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:80` |
| GET `/admin-api/ai1/mcp/market-page` | `getMcpMarketPage` @112 | `@Valid AiMcpPageReqVO pageReqVO` | `CommonResult<PageResult<AiMcpRespVO>>` | 默认认证 / 无方法权限注解 | `AiMcpService.getMcpPage` → AiMcpServiceImpl:157 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:65` |
| PUT `/admin-api/ai1/mcp/update-public-status` | `updateMcpPublicStatus` @127 | `@RequestParam("id") Long id, @RequestParam("publicStatus") Boolean publicStatus` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiMcpService.updateMcpPublicStatus` → AiMcpServiceImpl:249 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:96` |
| GET `/admin-api/ai1/mcp/get` | `getMcp` @138 | `@RequestParam("id") Long id` | `CommonResult<AiMcpRespVO>` | RBAC (`@PreAuthorize`) | `AiMcpService.getMcp` → AiMcpServiceImpl:152 | ai1_mcp(T) | `src/api/ai1/mcp/index.ts:70` |
| GET `/admin-api/ai1/mcp/page` | `getMcpPage` @151 | `@Valid AiMcpPageReqVO pageReqVO` | `CommonResult<PageResult<AiMcpRespVO>>` | RBAC (`@PreAuthorize`) | `AiMcpService.getMcpPage` → AiMcpServiceImpl:157；`AiAgentService.getAgentListByMcpIds` → AiAgentServiceImpl:353 | ai1_agent(T)、ai1_mcp(T) | `src/api/ai1/mcp/index.ts:55` |

##### AiModelController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/AiModelController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/model/create` | `createModel` @36 | `@Valid @RequestBody AiModelSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiModelService.createModel` → AiModelServiceImpl:103 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/index.ts:67` |
| PUT `/admin-api/ai1/model/update` | `updateModel` @43 | `@Valid @RequestBody AiModelSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiModelService.updateModel` → AiModelServiceImpl:119 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/index.ts:72` |
| DELETE `/admin-api/ai1/model/delete` | `deleteModel` @51 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiModelService.deleteModel` → AiModelServiceImpl:180 | ai1_agent(T)、ai1_knowledge(T)、ai1_model(A) | `src/api/ai1/model/index.ts:77` |
| GET `/admin-api/ai1/model/get` | `getModel` @60 | `@RequestParam("id") Long id` | `CommonResult<AiModelRespVO>` | RBAC (`@PreAuthorize`) | `AiModelService.getModel` → AiModelServiceImpl:224 | ai1_model(A) | `src/api/ai1/model/index.ts:62` |
| GET `/admin-api/ai1/model/page` | `getModelPage` @69 | `@Valid AiModelPageReqVO pageReqVO` | `CommonResult<PageResult<AiModelRespVO>>` | RBAC (`@PreAuthorize`) | `AiModelService.getModelPage` → AiModelServiceImpl:254 | ai1_model(A) | `src/api/ai1/model/index.ts:46` |
| POST `/admin-api/ai1/model/test` | `testModel` @77 | `@RequestParam("id") Long id` | `CommonResult<AiModelTestRespVO>` | RBAC (`@PreAuthorize`) | `AiModelService.testModel` → AiModelServiceImpl:288 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/index.ts:82` |
| GET `/admin-api/ai1/model/simple-list` | `getModelSimpleList` @85 | `@RequestParam(value = "type", required = false) Integer type, @RequestParam(value = "platform", required = false) String platform` | `CommonResult<List<AiModelRespVO>>` | 默认认证 / 无方法权限注解 | `AiModelService.getModelListByStatusAndType` → AiModelServiceImpl:282 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/index.ts:52` |

##### AiModelProviderController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/AiModelProviderController.java`；共 9 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/model-provider/create` | `createModelProvider` @37 | `@Valid @RequestBody AiModelProviderSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.createModelProvider` → AiModelProviderServiceImpl:96 | ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:44` |
| PUT `/admin-api/ai1/model-provider/update` | `updateModelProvider` @44 | `@Valid @RequestBody AiModelProviderSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.updateModelProvider` → AiModelProviderServiceImpl:110 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:49` |
| DELETE `/admin-api/ai1/model-provider/delete` | `deleteModelProvider` @52 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.deleteModelProvider` → AiModelProviderServiceImpl:130 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:54` |
| GET `/admin-api/ai1/model-provider/get` | `getModelProvider` @61 | `@RequestParam("id") Long id` | `CommonResult<AiModelProviderRespVO>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.getModelProvider` → AiModelProviderServiceImpl:150 | ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:39` |
| GET `/admin-api/ai1/model-provider/page` | `getModelProviderPage` @71 | `@Valid AiModelProviderPageReqVO pageReqVO` | `CommonResult<PageResult<AiModelProviderRespVO>>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.getModelProviderPage` → AiModelProviderServiceImpl:164 | ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:29` |
| GET `/admin-api/ai1/model-provider/simple-list` | `getModelProviderSimpleList` @80 | — | `CommonResult<List<AiModelProviderRespVO>>` | 默认认证 / 无方法权限注解 | `AiModelProviderService.getModelProviderList` → AiModelProviderServiceImpl:169, AiModelProviderServiceImpl:174 | ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:34` |
| POST `/admin-api/ai1/model-provider/test` | `testModelProvider` @89 | `@RequestParam("id") Long id` | `CommonResult<AiModelProviderConnectRespVO>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.testModelProvider` → AiModelProviderServiceImpl:194 | ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:59` |
| GET `/admin-api/ai1/model-provider/remote-model-list` | `getRemoteModelList` @97 | `@RequestParam("id") Long id` | `CommonResult<List<String>>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.getRemoteModelList` → AiModelProviderServiceImpl:219, AiModelProviderServiceImpl:320 | 间接/外部/UNKNOWN | `src/api/ai1/model/provider/index.ts:64` |
| POST `/admin-api/ai1/model-provider/import-model-list` | `importRemoteModelList` @105 | `@Valid @RequestBody AiModelProviderImportModelsReqVO reqVO` | `CommonResult<Integer>` | RBAC (`@PreAuthorize`) | `AiModelProviderService.importRemoteModelList` → AiModelProviderServiceImpl:228 | ai1_model(A)、ai1_model_provider(A) | `src/api/ai1/model/provider/index.ts:69` |

##### AiToolController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/AiToolController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/tool/create` | `createTool` @35 | `@Valid @RequestBody AiToolSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiToolService.createTool` → AiToolServiceImpl:38 | ai1_tool(A) | 未匹配字面 URL（不等于无调用） |
| PUT `/admin-api/ai1/tool/update` | `updateTool` @42 | `@Valid @RequestBody AiToolSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiToolService.updateTool` → AiToolServiceImpl:49 | ai1_tool(A) | 未匹配字面 URL（不等于无调用） |
| DELETE `/admin-api/ai1/tool/delete` | `deleteTool` @50 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiToolService.deleteTool` → AiToolServiceImpl:61 | ai1_tool(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/ai1/tool/get` | `getTool` @59 | `@RequestParam("id") Long id` | `CommonResult<AiToolRespVO>` | RBAC (`@PreAuthorize`) | `AiToolService.getTool` → AiToolServiceImpl:83 | ai1_tool(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/ai1/tool/page` | `getToolPage` @68 | `@Valid AiToolPageReqVO pageReqVO` | `CommonResult<PageResult<AiToolRespVO>>` | RBAC (`@PreAuthorize`) | `AiToolService.getToolPage` → AiToolServiceImpl:93 | ai1_tool(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/ai1/tool/simple-list` | `getToolSimpleList` @76 | — | `CommonResult<List<AiToolRespVO>>` | 默认认证 / 无方法权限注解 | `AiToolService.getToolListByStatus` → AiToolServiceImpl:98 | ai1_tool(A) | 未匹配字面 URL（不等于无调用） |

##### AiRequestLogController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/requestlog/AiRequestLogController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/request-log/get` | `getRequestLog` @46 | `@RequestParam("id") Long id` | `CommonResult<AiRequestLogRespVO>` | RBAC (`@PreAuthorize`) | `AiRequestLogService.getRequestLog` → AiRequestLogServiceImpl:187；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_request_log(A) | `src/api/ai1/requestlog/index.ts:50` |
| GET `/admin-api/ai1/request-log/page` | `getRequestLogPage` @58 | `@Valid AiRequestLogPageReqVO pageReqVO` | `CommonResult<PageResult<AiRequestLogRespVO>>` | RBAC (`@PreAuthorize`) | `AiRequestLogService.getRequestLogPage` → AiRequestLogServiceImpl:192；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_request_log(A) | `src/api/ai1/requestlog/index.ts:45` |
| GET `/admin-api/ai1/request-log/statistics` | `getRequestLogStatistics` @66 | `@Valid AiRequestLogPageReqVO pageReqVO` | `CommonResult<AiRequestLogStatisticsRespVO>` | RBAC (`@PreAuthorize`) | `AiRequestLogService.getRequestLogStatistics` → AiRequestLogServiceImpl:197 | ai1_request_log(A) | `src/api/ai1/requestlog/index.ts:55` |

##### AiSessionController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/AiSessionController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/session/create-my` | `createSessionMy` @55 | `@Valid @RequestBody AiSessionCreateMyReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `AiSessionService.createSessionMy` → AiSessionServiceImpl:53 | ai1_agent(T)、ai1_session(T) | `src/api/ai1/session/index.ts:25` |
| PUT `/admin-api/ai1/session/update-my` | `updateSessionMy` @61 | `@Valid @RequestBody AiSessionUpdateMyReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiSessionService.updateSessionMy` → AiSessionServiceImpl:65 | ai1_session(T) | `src/api/ai1/session/index.ts:30` |
| PUT `/admin-api/ai1/session/update-model-my` | `updateSessionModelMy` @68 | `@Valid @RequestBody AiSessionUpdateModelReqVO updateReqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiSessionService.updateSessionModelMy` → AiSessionServiceImpl:78 | ai1_session(T) | `src/api/ai1/session/index.ts:35` |
| DELETE `/admin-api/ai1/session/delete-my` | `deleteSessionMy` @75 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiSessionService.deleteSessionMy` → AiSessionServiceImpl:92 | ai1_session(T)、ai1_session_message(T) | `src/api/ai1/session/index.ts:45` |
| GET `/admin-api/ai1/session/get-my` | `getSessionMy` @83 | `@RequestParam("id") Long id` | `CommonResult<AiSessionRespVO>` | 默认认证 / 无方法权限注解 | `AiSessionService.validateSessionMy` → AiSessionServiceImpl:106；`AiAgentService.getAgentList` → AiAgentServiceImpl:314；`AiModelService.getModelMap` → AiModelService:117；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_agent(T)、ai1_session(T) | `src/api/ai1/session/index.ts:40` |
| GET `/admin-api/ai1/session/my-list` | `getSessionMyList` @91 | `@RequestParam(value = "agentId", required = false) Long agentId` | `CommonResult<List<AiSessionRespVO>>` | 默认认证 / 无方法权限注解 | `AiSessionService.getSessionListByUserId` → AiSessionServiceImpl:115；`AiAgentService.getAgentList` → AiAgentServiceImpl:314；`AiModelService.getModelMap` → AiModelService:117；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_agent(T)、ai1_session(T) | `src/api/ai1/session/index.ts:50` |
| GET `/admin-api/ai1/session/page` | `getSessionPage` @101 | `@Valid AiSessionPageReqVO pageReqVO` | `CommonResult<PageResult<AiSessionRespVO>>` | RBAC (`@PreAuthorize`) | `AiSessionService.getSessionPage` → AiSessionServiceImpl:135；`AiSessionMessageService.getSessionMessageCountMap` → AiSessionMessageServiceImpl:234；`AiAgentService.getAgentList` → AiAgentServiceImpl:314；`AiModelService.getModelMap` → AiModelService:117；`AdminUserApi.getUserMap` → AdminUserApi:89 | ai1_agent(T)、ai1_session(T)、ai1_session_message(T) | `src/api/ai1/session/index.ts:55` |

##### AiSessionMessageController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/AiSessionMessageController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/session/message/my-list` | `getSessionMessageMyList` @42 | `@RequestParam("sessionId") Long sessionId` | `CommonResult<List<AiSessionMessageRespVO>>` | 默认认证 / 无方法权限注解 | `AiSessionService.validateSessionMy` → AiSessionServiceImpl:106；`AiSessionMessageService.buildSessionMessageRespList` → AiSessionMessageServiceImpl:243；`AiSessionMessageService.getSessionMessageListBySessionId` → AiSessionMessageServiceImpl:219 | ai1_knowledge_chunk(T)、ai1_session(T)、ai1_session_message(T) | `src/api/ai1/session/message/index.ts:156` |
| POST `/admin-api/ai1/session/message/send-stream` | `sendSessionMessageStream` @51 | `@Valid @RequestBody AiSessionMessageSendReqVO sendReqVO` | `SseEmitter` | 默认认证 / 无方法权限注解 | `AiSessionMessageService.sendSessionMessageStream` → AiSessionMessageServiceImpl:73 | ai1_agent(T)、ai1_session(T)、ai1_session_message(T) | `src/api/ai1/session/message/index.ts:202` |
| POST `/admin-api/ai1/session/message/resume-stream` | `resumeSessionMessageStream` @58 | `@RequestParam("messageId") Long messageId, @RequestParam(value = "lastEventId", required = false) String lastEventId` | `SseEmitter` | 默认认证 / 无方法权限注解 | `AiSessionMessageService.resumeSessionMessageStream` → AiSessionMessageServiceImpl:184 | ai1_session(T)、ai1_session_message(T) | `src/api/ai1/session/message/index.ts:217` |
| POST `/admin-api/ai1/session/message/stop-my` | `stopSessionMessageMy` @67 | `@RequestParam("sessionId") Long sessionId` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AiSessionMessageService.stopSessionMessageMy` → AiSessionMessageServiceImpl:204 | ai1_session(T) | `src/api/ai1/session/message/index.ts:171` |
| GET `/admin-api/ai1/session/message/page` | `getSessionMessagePage` @77 | `@Valid AiSessionMessagePageReqVO pageReqVO` | `CommonResult<PageResult<AiSessionMessageRespVO>>` | RBAC (`@PreAuthorize`) | `AiSessionMessageService.getSessionMessagePage` → AiSessionMessageServiceImpl:224；`AiSessionMessageService.buildSessionMessageRespList` → AiSessionMessageServiceImpl:243 | ai1_knowledge_chunk(T)、ai1_session_message(T) | `src/api/ai1/session/message/index.ts:166` |
| GET `/admin-api/ai1/session/message/list` | `getSessionMessageList` @87 | `@RequestParam("sessionId") Long sessionId` | `CommonResult<List<AiSessionMessageRespVO>>` | RBAC (`@PreAuthorize`) | `AiSessionMessageService.buildSessionMessageRespList` → AiSessionMessageServiceImpl:243；`AiSessionMessageService.getSessionMessageListBySessionId` → AiSessionMessageServiceImpl:219 | ai1_knowledge_chunk(T)、ai1_session_message(T) | `src/api/ai1/session/message/index.ts:161` |

##### AiSkillController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/AiSkillController.java`；共 12 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/skill/my-page` | `getSkillMyPage` @56 | `@Valid AiSkillPageReqVO pageReqVO` | `CommonResult<PageResult<AiSkillRespVO>>` | 默认认证 / 无方法权限注解 | `AiSkillService.getSkillPage` → AiSkillServiceImpl:218 | ai1_skill(T) | `src/api/ai1/skill/index.ts:44` |
| POST `/admin-api/ai1/skill/create-my` | `createSkillMy` @63 | `@Valid @RequestBody AiSkillSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiSkillService.createSkillMy` → AiSkillServiceImpl:115 | ai1_skill(T) | `src/api/ai1/skill/index.ts:64` |
| POST `/admin-api/ai1/skill/import-my` | `importSkillMy` @70 | `@RequestParam("file") MultipartFile file` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiSkillService.importSkillMy` → AiSkillServiceImpl:124 | ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:71` |
| PUT `/admin-api/ai1/skill/update-my` | `updateSkillMy` @77 | `@Valid @RequestBody AiSkillSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillService.updateSkillMy` → AiSkillServiceImpl:147 | ai1_skill(T) | `src/api/ai1/skill/index.ts:89` |
| DELETE `/admin-api/ai1/skill/delete-my` | `deleteSkillMy` @85 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillService.deleteSkillMy` → AiSkillServiceImpl:159 | ai1_agent(T)、ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:102` |
| POST `/admin-api/ai1/skill/generate-draft` | `generateSkillDraft` @94 | `@Valid @RequestBody AiSkillDraftReqVO reqVO` | `CommonResult<String>` | RBAC (`@PreAuthorize`) | `AiSkillService.generateSkillDraft` → AiSkillServiceImpl:335 | ai1_model(A) | `src/api/ai1/skill/index.ts:76` |
| POST `/admin-api/ai1/skill/optimize-draft` | `optimizeSkillDraft` @101 | `@Valid @RequestBody AiSkillDraftOptimizeReqVO reqVO` | `CommonResult<String>` | RBAC (`@PreAuthorize`) | `AiSkillService.optimizeSkillDraft` → AiSkillServiceImpl:346 | ai1_model(A) | `src/api/ai1/skill/index.ts:84` |
| GET `/admin-api/ai1/skill/market-page` | `getSkillMarketPage` @110 | `@Valid AiSkillPageReqVO pageReqVO` | `CommonResult<PageResult<AiSkillRespVO>>` | 默认认证 / 无方法权限注解 | `AiSkillService.getSkillPage` → AiSkillServiceImpl:218 | ai1_skill(T) | `src/api/ai1/skill/index.ts:49` |
| GET `/admin-api/ai1/skill/simple-list` | `getSkillSimpleList` @117 | — | `CommonResult<List<AiSkillRespVO>>` | 默认认证 / 无方法权限注解 | `AiSkillService.getUsableSkillList` → AiSkillServiceImpl:233, AiSkillServiceImpl:264 | ai1_skill(T) | `src/api/ai1/skill/index.ts:59` |
| GET `/admin-api/ai1/skill/get` | `getSkill` @125 | `@RequestParam("id") Long id` | `CommonResult<AiSkillRespVO>` | 默认认证 / 无方法权限注解 | `SecurityFrameworkService.hasPermission`；`AiSkillService.validateSkillReadable` → AiSkillServiceImpl:183；`AiSkillFileService.getSkillFileCountMap` → AiSkillFileServiceImpl:296；`AiAgentService.getAgentListBySkillIds` → AiAgentServiceImpl:348 | ai1_agent(T)、ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:54` |
| GET `/admin-api/ai1/skill/page` | `getSkillPage` @136 | `@Valid AiSkillPageReqVO pageReqVO` | `CommonResult<PageResult<AiSkillRespVO>>` | RBAC (`@PreAuthorize`) | `AiSkillService.getSkillPage` → AiSkillServiceImpl:218 | ai1_skill(T) | `src/api/ai1/skill/index.ts:39` |
| PUT `/admin-api/ai1/skill/update-public-status` | `updateSkillPublicStatus` @143 | `@RequestParam("id") Long id, @RequestParam("publicStatus") Boolean publicStatus` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillService.updateSkillPublicStatus` → AiSkillServiceImpl:195 | ai1_skill(T) | `src/api/ai1/skill/index.ts:95` |

##### AiSkillFileController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/AiSkillFileController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/skill/file/list` | `getSkillFileList` @40 | `@RequestParam("skillId") Long skillId` | `CommonResult<List<AiSkillFileRespVO>>` | 默认认证 / 无方法权限注解 | `AiSkillFileService.getSkillFileListBySkillId` → AiSkillFileServiceImpl:291；`SecurityFrameworkService.hasPermission`；`AiSkillService.validateSkillReadable` → AiSkillServiceImpl:183 | ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:110` |
| GET `/admin-api/ai1/skill/file/get` | `getSkillFile` @49 | `@RequestParam("id") Long id` | `CommonResult<AiSkillFileRespVO>` | 默认认证 / 无方法权限注解 | `AiSkillFileService.getSkillFile` → AiSkillFileServiceImpl:286；`SecurityFrameworkService.hasPermission`；`AiSkillService.validateSkillReadable` → AiSkillServiceImpl:183 | ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:115` |
| POST `/admin-api/ai1/skill/file/create` | `createSkillFile` @61 | `@Valid @RequestBody AiSkillFileCreateReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiSkillFileService.createSkillFile` → AiSkillFileServiceImpl:171；`AiSkillService.validateSkillOwner` → AiSkillServiceImpl:173 | ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:125` |
| PUT `/admin-api/ai1/skill/file/rename` | `renameSkillFile` @69 | `@Valid @RequestBody AiSkillFileRenameReqVO renameReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillFileService.renameSkillFile` → AiSkillFileServiceImpl:198；`AiSkillFileService.getSkillFile` → AiSkillFileServiceImpl:286 | ai1_skill_file(T) | `src/api/ai1/skill/index.ts:130` |
| PUT `/admin-api/ai1/skill/file/move` | `moveSkillFile` @78 | `@Valid @RequestBody AiSkillFileMoveReqVO moveReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillFileService.moveSkillFile` → AiSkillFileServiceImpl:213；`AiSkillFileService.getSkillFile` → AiSkillFileServiceImpl:286 | ai1_skill_file(T) | `src/api/ai1/skill/index.ts:135` |
| PUT `/admin-api/ai1/skill/file/update-content` | `updateSkillFileContent` @87 | `@Valid @RequestBody AiSkillFileContentReqVO contentReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillFileService.updateSkillFileContent` → AiSkillFileServiceImpl:235；`AiSkillFileService.getSkillFile` → AiSkillFileServiceImpl:286 | ai1_skill(T)、ai1_skill_file(T) | `src/api/ai1/skill/index.ts:140` |
| DELETE `/admin-api/ai1/skill/file/delete` | `deleteSkillFile` @96 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiSkillFileService.deleteSkillFile` → AiSkillFileServiceImpl:257；`AiSkillFileService.getSkillFile` → AiSkillFileServiceImpl:286 | ai1_skill_file(T) | `src/api/ai1/skill/index.ts:145` |

##### AiUsageController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/AiUsageController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/ai1/usage/summary` | `getUsageSummary` @60 | `@Valid AiUsageReqVO reqVO` | `CommonResult<AiUsageSummaryRespVO>` | RBAC (`@PreAuthorize`) | `AiUsageService.getUsageSummary` → AiUsageServiceImpl:92 | ai1_request_log(A)、ai1_session_message(T) | `src/api/ai1/usage/index.ts:114` |
| GET `/admin-api/ai1/usage/trend` | `getUsageTrendList` @67 | `@Valid AiUsageReqVO reqVO` | `CommonResult<List<AiUsageTrendRespVO>>` | RBAC (`@PreAuthorize`) | `AiUsageService.getUsageTrendList` → AiUsageServiceImpl:122 | ai1_request_log(A)、ai1_session_message(T) | `src/api/ai1/usage/index.ts:121` |
| GET `/admin-api/ai1/usage/page` | `getUsageDetailPage` @74 | `@Valid AiUsageReqVO reqVO` | `CommonResult<PageResult<AiUsageDetailRespVO>>` | RBAC (`@PreAuthorize`) | `AiUsageService.getUsageDetailPage` → AiUsageServiceImpl:196；`AdminUserApi.getUserMap` → AdminUserApi:89；`AiAgentService.getAgentList` → AiAgentServiceImpl:314；`AiModelService.getModelList` → AiModelServiceImpl:196 | ai1_agent(T)、ai1_model(A)、ai1_request_log(A)、ai1_session_message(T) | `src/api/ai1/usage/index.ts:126` |
| GET `/admin-api/ai1/usage/summary-my` | `getUsageMy` @82 | `@RequestParam(value = "days", defaultValue = "7") Integer days` | `CommonResult<AiUsageMyRespVO>` | 默认认证 / 无方法权限注解 | `AiUsageService.getUsageMy` → AiUsageServiceImpl:243 | ai1_agent(T)、ai1_request_log(A)、ai1_session_message(T) | `src/api/ai1/usage/index.ts:109` |

##### AiWorkflowController

来源：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/workflow/AiWorkflowController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/ai1/workflow/create` | `createWorkflow` @29 | `@Valid @RequestBody AiWorkflowSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AiWorkflowService.createWorkflow` → AiWorkflowServiceImpl:39 | ai1_workflow(A) | `src/api/ai1/workflow/index.ts:12` |
| PUT `/admin-api/ai1/workflow/update` | `updateWorkflow` @36 | `@Valid @RequestBody AiWorkflowSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiWorkflowService.updateWorkflow` → AiWorkflowServiceImpl:50 | ai1_workflow(A) | `src/api/ai1/workflow/index.ts:16` |
| DELETE `/admin-api/ai1/workflow/delete` | `deleteWorkflow` @44 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AiWorkflowService.deleteWorkflow` → AiWorkflowServiceImpl:61 | ai1_workflow(A) | `src/api/ai1/workflow/index.ts:20` |
| GET `/admin-api/ai1/workflow/get` | `getWorkflow` @53 | `@RequestParam("id") Long id` | `CommonResult<AiWorkflowRespVO>` | RBAC (`@PreAuthorize`) | `AiWorkflowService.getWorkflow` → AiWorkflowServiceImpl:97 | ai1_workflow(A) | `src/api/ai1/workflow/index.ts:8` |
| GET `/admin-api/ai1/workflow/page` | `getWorkflowPage` @62 | `@Valid AiWorkflowPageReqVO pageReqVO` | `CommonResult<PageResult<AiWorkflowRespVO>>` | RBAC (`@PreAuthorize`) | `AiWorkflowService.getWorkflowPage` → AiWorkflowServiceImpl:102 | ai1_workflow(A) | `src/api/ai1/workflow/index.ts:4` |
| POST `/admin-api/ai1/workflow/test` | `testWorkflow` @70 | `@Valid @RequestBody AiWorkflowTestReqVO testReqVO` | `CommonResult<Object>` | RBAC (`@PreAuthorize`) | `AiWorkflowService.testWorkflow` → AiWorkflowServiceImpl:107 | ai1_workflow(A) | `src/api/ai1/workflow/index.ts:24` |

#### yudao-module-system

##### AuthController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/AuthController.java`；共 13 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/auth/login` | `login` @68 | `@RequestBody @Valid AuthLoginReqVO reqVO` | `CommonResult<AuthLoginRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthService.login` → AdminAuthServiceImpl:102 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T)、system_social_user(A)、system_social_user_bind(A)、system_users(T) | `src/api/login/index.ts:34` |
| POST `/admin-api/system/auth/logout` | `logout` @75 | `HttpServletRequest request` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`) | `SecurityProperties.getTokenHeader`；`SecurityProperties.getTokenParameter`；`AdminAuthService.logout` → AdminAuthServiceImpl:255 | system_login_log(A)、system_oauth2_access_token(T)、system_oauth2_refresh_token(T) | `src/api/login/index.ts:75` |
| POST `/admin-api/system/auth/refresh-token` | `refreshToken` @87 | `@RequestParam("refreshToken") String refreshToken` | `CommonResult<AuthLoginRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthService.refreshToken` → AdminAuthServiceImpl:249 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/auth/get-permission-info` | `getPermissionInfo` @95 | — | `CommonResult<AuthPermissionInfoRespVO>` | 默认认证 / 无方法权限注解；DataPermission 注解 | `AdminUserService.getUser` → AdminUserServiceImpl:369；`PermissionService.getUserRoleIdListByUserId` → PermissionServiceImpl:236；`RoleService.getRoleList` → RoleServiceImpl:206, RoleServiceImpl:211；`PermissionService.getRoleMenuListByRoleId` → PermissionServiceImpl:183, PermissionService:68；`MenuService.getMenuList` → MenuServiceImpl:130, MenuServiceImpl:196, MenuServiceImpl:213；`MenuService.filterDisableMenus` → MenuServiceImpl:150 | system_menu(G)、system_role(T)、system_role_menu(T)、system_user_role(A)、system_users(T) | `src/api/login/index.ts:81` |
| POST `/admin-api/system/auth/register` | `register` @122 | `@RequestBody @Valid AuthRegisterReqVO registerReqVO` | `CommonResult<AuthLoginRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthService.register` → AdminAuthServiceImpl:295 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T)、system_users(T) | `src/api/login/index.ts:60` |
| POST `/admin-api/system/auth/sms-login` | `smsLogin` @131 | `@RequestBody @Valid AuthSmsLoginReqVO reqVO` | `CommonResult<AuthLoginRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthService.smsLogin` → AdminAuthServiceImpl:154 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T)、system_users(T) | `src/api/login/index.ts:95` |
| POST `/admin-api/system/auth/send-sms-code` | `sendLoginSmsCode` @140 | `@RequestBody @Valid AuthSmsSendReqVO reqVO` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`) | `AdminAuthService.sendSmsCode` → AdminAuthServiceImpl:136 | system_users(T) | `src/api/login/index.ts:90` |
| POST `/admin-api/system/auth/reset-password` | `resetPassword` @148 | `@RequestBody @Valid AuthResetPasswordReqVO reqVO` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`) | `AdminAuthService.resetPassword` → AdminAuthServiceImpl:317 | system_users(T) | `src/api/login/index.ts:128` |
| GET `/admin-api/system/auth/social-auth-redirect` | `socialLogin` @158 | `@RequestParam("type") Integer type, @RequestParam("redirectUri") String redirectUri` | `CommonResult<String>` | 公开声明 (`@PermitAll`) | `SocialClientService.getAuthorizeUrl` → SocialClientServiceImpl:184 | 间接/外部/UNKNOWN | `src/api/system/user/socialUser.ts:29`；`src/api/login/index.ts:113` |
| POST `/admin-api/system/auth/social-login` | `socialQuickLogin` @171 | `@RequestBody @Valid AuthSocialLoginReqVO reqVO` | `CommonResult<AuthLoginRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthService.socialLogin` → AdminAuthServiceImpl:188 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T)、system_social_user(A)、system_social_user_bind(A)、system_users(T) | `src/api/login/index.ts:101` |
| POST `/admin-api/system/auth/create-qrcode` | `createAuthQrcode` @180 | — | `CommonResult<AuthQrcodeCreateRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthQrcodeService.createAuthQrcode` → AdminAuthQrcodeServiceImpl:30 | 间接/外部/UNKNOWN | `src/api/login/index.ts:45` |
| POST `/admin-api/system/auth/confirm-qrcode` | `confirmAuthQrcode` @188 | `@RequestBody @Valid AuthQrcodeConfirmReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AdminAuthQrcodeService.confirmAuthQrcode` → AdminAuthQrcodeServiceImpl:39 | 间接/外部/UNKNOWN | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/system/auth/qrcode-login` | `qrcodeLogin` @195 | `@RequestBody @Valid AuthQrcodePollReqVO reqVO` | `CommonResult<AuthQrcodePollRespVO>` | 公开声明 (`@PermitAll`) | `AdminAuthService.qrcodeLogin` → AdminAuthServiceImpl:120 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T)、system_users(T) | `src/api/login/index.ts:52` |

##### CaptchaController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/captcha/CaptchaController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/captcha/get` | `get` @27 | `@RequestBody CaptchaVO data, HttpServletRequest request` | `ResponseModel` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `CaptchaService.get` | 间接/外部/UNKNOWN | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/system/captcha/check` | `check` @37 | `@RequestBody CaptchaVO data, HttpServletRequest request` | `ResponseModel` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `CaptchaService.check` | 间接/外部/UNKNOWN | 未匹配字面 URL（不等于无调用） |

##### DeptController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/DeptController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/dept/create` | `createDept` @35 | `@Valid @RequestBody DeptSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `DeptService.createDept` → DeptServiceImpl:52 | system_dept(T) | `src/api/system/dept/index.ts:38` |
| PUT `/admin-api/system/dept/update` | `updateDept` @43 | `@Valid @RequestBody DeptSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DeptService.updateDept` → DeptServiceImpl:70 | system_dept(T) | `src/api/system/dept/index.ts:43` |
| DELETE `/admin-api/system/dept/delete` | `deleteDept` @51 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DeptService.deleteDept` → DeptServiceImpl:89 | system_dept(T) | `src/api/system/dept/index.ts:48` |
| DELETE `/admin-api/system/dept/delete-list` | `deleteDeptList` @60 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DeptService.deleteDeptList` → DeptServiceImpl:103 | system_dept(T) | `src/api/system/dept/index.ts:53` |
| GET `/admin-api/system/dept/list` | `getDeptList` @69 | `DeptListReqVO reqVO` | `CommonResult<List<DeptRespVO>>` | RBAC (`@PreAuthorize`) | `DeptService.getDeptList` → DeptServiceImpl:219, DeptServiceImpl:227 | system_dept(T) | `src/api/system/dept/index.ts:23`；`src/api/system/dept/index.ts:28` |
| GET `/admin-api/system/dept/list-all-simple` / `/admin-api/system/dept/simple-list` | `getSimpleDeptList` @77 | — | `CommonResult<List<DeptSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `DeptService.getDeptList` → DeptServiceImpl:219, DeptServiceImpl:227 | system_dept(T) | `src/api/system/dept/index.ts:18` |
| GET `/admin-api/system/dept/get` | `getDept` @85 | `@RequestParam("id") Long id` | `CommonResult<DeptRespVO>` | RBAC (`@PreAuthorize`) | `DeptService.getDept` → DeptServiceImpl:214 | system_dept(T) | `src/api/system/dept/index.ts:33` |

##### PostController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/PostController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/post/create` | `createPost` @43 | `@Valid @RequestBody PostSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `PostService.createPost` → PostServiceImpl:37 | system_post(A) | `src/api/system/post/index.ts:30` |
| PUT `/admin-api/system/post/update` | `updatePost` @51 | `@Valid @RequestBody PostSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `PostService.updatePost` → PostServiceImpl:48 | system_post(A) | `src/api/system/post/index.ts:35` |
| DELETE `/admin-api/system/post/delete` | `deletePost` @59 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `PostService.deletePost` → PostServiceImpl:58 | system_post(A) | `src/api/system/post/index.ts:40` |
| DELETE `/admin-api/system/post/delete-list` | `deletePostList` @67 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `PostService.deletePostList` → PostServiceImpl:66 | system_post(A) | `src/api/system/post/index.ts:45` |
| GET `/admin-api/system/post/get` | `getPost` @75 | `@RequestParam("id") Long id` | `CommonResult<PostRespVO>` | RBAC (`@PreAuthorize`) | `PostService.getPost` → PostServiceImpl:135 | system_post(A) | `src/api/system/post/index.ts:25` |
| GET `/admin-api/system/post/list-all-simple` / `/admin-api/system/post/simple-list` | `getSimplePostList` @84 | — | `CommonResult<List<PostSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `PostService.getPostList` → PostServiceImpl:117, PostServiceImpl:125 | system_post(A) | `src/api/system/post/index.ts:20` |
| GET `/admin-api/system/post/page` | `getPostPage` @94 | `@Validated PostPageReqVO pageReqVO` | `CommonResult<PageResult<PostRespVO>>` | RBAC (`@PreAuthorize`) | `PostService.getPostPage` → PostServiceImpl:130 | system_post(A) | `src/api/system/post/index.ts:15` |
| GET `/admin-api/system/post/export-excel` | `export` @102 | `HttpServletResponse response, @Validated PostPageReqVO reqVO` | `void` | RBAC (`@PreAuthorize`) | `PostService.getPostPage` → PostServiceImpl:130 | system_post(A) | `src/api/system/post/index.ts:50` |

##### DictDataController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/DictDataController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/dict-data/create` | `createDictData` @41 | `@Valid @RequestBody DictDataSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `DictDataService.createDictData` → DictDataServiceImpl:66 | system_dict_data(G)、system_dict_type(G) | `src/api/system/dict/dict.data.ts:38` |
| PUT `/admin-api/system/dict-data/update` | `updateDictData` @49 | `@Valid @RequestBody DictDataSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DictDataService.updateDictData` → DictDataServiceImpl:79 | system_dict_data(G)、system_dict_type(G) | `src/api/system/dict/dict.data.ts:43` |
| DELETE `/admin-api/system/dict-data/delete` | `deleteDictData` @57 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DictDataService.deleteDictData` → DictDataServiceImpl:93 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:48` |
| DELETE `/admin-api/system/dict-data/delete-list` | `deleteDictDataList` @66 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DictDataService.deleteDictDataList` → DictDataServiceImpl:102 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:53` |
| GET `/admin-api/system/dict-data/list-all-simple` / `/admin-api/system/dict-data/simple-list` | `getSimpleDictDataList` @75 | — | `CommonResult<List<DictDataSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `DictDataService.getDictDataList` → DictDataServiceImpl:49 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:18` |
| GET `/admin-api/system/dict-data/page` | `getDictTypePage` @84 | `@Valid DictDataPageReqVO pageReqVO` | `CommonResult<PageResult<DictDataRespVO>>` | RBAC (`@PreAuthorize`) | `DictDataService.getDictDataPage` → DictDataServiceImpl:56 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:23` |
| GET `/admin-api/system/dict-data/get` | `getDictData` @92 | `@RequestParam("id") Long id` | `CommonResult<DictDataRespVO>` | RBAC (`@PreAuthorize`) | `DictDataService.getDictData` → DictDataServiceImpl:61, DictDataServiceImpl:168 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:28` |
| GET `/admin-api/system/dict-data/export-excel` | `export` @101 | `HttpServletResponse response, @Valid DictDataPageReqVO exportReqVO` | `void` | RBAC (`@PreAuthorize`) | `DictDataService.getDictDataPage` → DictDataServiceImpl:56 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:58` |

##### DictTypeController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/DictTypeController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/dict-type/create` | `createDictType` @40 | `@Valid @RequestBody DictTypeSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `DictTypeService.createDictType` → DictTypeServiceImpl:51 | system_dict_type(G) | `src/api/system/dict/dict.type.ts:29` |
| PUT `/admin-api/system/dict-type/update` | `updateDictType` @48 | `@Valid @RequestBody DictTypeSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DictTypeService.updateDictType` → DictTypeServiceImpl:65 | system_dict_type(G) | `src/api/system/dict/dict.type.ts:34` |
| DELETE `/admin-api/system/dict-type/delete` | `deleteDictType` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DictTypeService.deleteDictType` → DictTypeServiceImpl:79 | system_dict_data(G)、system_dict_type(G) | `src/api/system/dict/dict.type.ts:39` |
| DELETE `/admin-api/system/dict-type/delete-list` | `deleteDictTypeList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DictTypeService.deleteDictTypeList` → DictTypeServiceImpl:91 | system_dict_data(G)、system_dict_type(G) | `src/api/system/dict/dict.type.ts:44` |
| GET `/admin-api/system/dict-type/page` | `pageDictTypes` @74 | `@Valid DictTypePageReqVO pageReqVO` | `CommonResult<PageResult<DictTypeRespVO>>` | RBAC (`@PreAuthorize`) | `DictTypeService.getDictTypePage` → DictTypeServiceImpl:36 | system_dict_type(G) | `src/api/system/dict/dict.type.ts:19` |
| GET `/admin-api/system/dict-type/get` | `getDictType` @84 | `@RequestParam("id") Long id` | `CommonResult<DictTypeRespVO>` | RBAC (`@PreAuthorize`) | `DictTypeService.getDictType` → DictTypeServiceImpl:41, DictTypeServiceImpl:46 | system_dict_type(G) | `src/api/system/dict/dict.type.ts:24` |
| GET `/admin-api/system/dict-type/list-all-simple` / `/admin-api/system/dict-type/simple-list` | `getSimpleDictTypeList` @91 | — | `CommonResult<List<DictTypeSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `DictTypeService.getDictTypeList` → DictTypeServiceImpl:106 | system_dict_type(G) | `src/api/system/dict/dict.type.ts:14` |
| GET `/admin-api/system/dict-type/export-excel` | `export` @100 | `HttpServletResponse response, @Valid DictTypePageReqVO exportReqVO` | `void` | RBAC (`@PreAuthorize`) | `DictTypeService.getDictTypePage` → DictTypeServiceImpl:36 | system_dict_type(G) | `src/api/system/dict/dict.type.ts:50` |

##### AreaController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/ip/AreaController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/area/tree` | `getAreaTree` @29 | — | `CommonResult<List<AreaNodeRespVO>>` | 默认认证 / 无方法权限注解 | 本地工具/直接响应；见 Controller 正文 | 间接/外部/UNKNOWN | `src/api/system/area/index.ts:5` |
| GET `/admin-api/system/area/get-by-ip` | `getAreaByIp` @37 | `@RequestParam("ip") String ip` | `CommonResult<String>` | 默认认证 / 无方法权限注解 | 本地工具/直接响应；见 Controller 正文 | 间接/外部/UNKNOWN | `src/api/system/area/index.ts:10` |

##### LoginLogController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/LoginLogController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/login-log/get` | `getLoginLog` @40 | `@RequestParam("id") Long id` | `CommonResult<LoginLogRespVO>` | RBAC (`@PreAuthorize`) | `LoginLogService.getLoginLog` → LoginLogServiceImpl:25 | system_login_log(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/login-log/page` | `getLoginLogPage` @48 | `@Valid LoginLogPageReqVO pageReqVO` | `CommonResult<PageResult<LoginLogRespVO>>` | RBAC (`@PreAuthorize`) | `LoginLogService.getLoginLogPage` → LoginLogServiceImpl:30 | system_login_log(A) | `src/api/system/loginLog/index.ts:19` |
| GET `/admin-api/system/login-log/export-excel` | `exportLoginLog` @56 | `HttpServletResponse response, @Valid LoginLogPageReqVO exportReqVO` | `void` | RBAC (`@PreAuthorize`) | `LoginLogService.getLoginLogPage` → LoginLogServiceImpl:30 | system_login_log(A) | `src/api/system/loginLog/index.ts:24` |

##### OperateLogController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/OperateLogController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/operate-log/get` | `getOperateLog` @43 | `@RequestParam("id") Long id` | `CommonResult<OperateLogRespVO>` | RBAC (`@PreAuthorize`) | `OperateLogService.getOperateLog` → OperateLogServiceImpl:35 | system_operate_log(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/operate-log/page` | `pageOperateLog` @52 | `@Valid OperateLogPageReqVO pageReqVO` | `CommonResult<PageResult<OperateLogRespVO>>` | RBAC (`@PreAuthorize`) | `OperateLogService.getOperateLogPage` → OperateLogServiceImpl:40, OperateLogServiceImpl:45 | system_operate_log(A) | `src/api/system/operatelog/index.ts:25` |
| GET `/admin-api/system/operate-log/export-excel` | `exportOperateLog` @62 | `HttpServletResponse response, @Valid OperateLogPageReqVO exportReqVO` | `void` | RBAC (`@PreAuthorize`) | `OperateLogService.getOperateLogPage` → OperateLogServiceImpl:40, OperateLogServiceImpl:45 | system_operate_log(A) | `src/api/system/operatelog/index.ts:29` |

##### MailAccountController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/MailAccountController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/mail-account/create` | `createMailAccount` @33 | `@Valid @RequestBody MailAccountSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `MailAccountService.createMailAccount` → MailAccountServiceImpl:41 | system_mail_account(G) | `src/api/system/mail/account/index.ts:27` |
| PUT `/admin-api/system/mail-account/update` | `updateMailAccount` @40 | `@Valid @RequestBody MailAccountSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MailAccountService.updateMailAccount` → MailAccountServiceImpl:49 | system_mail_account(G) | `src/api/system/mail/account/index.ts:32` |
| DELETE `/admin-api/system/mail-account/delete` | `deleteMailAccount` @48 | `@RequestParam Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MailAccountService.deleteMailAccount` → MailAccountServiceImpl:60 | system_mail_account(G)、system_mail_template(G) | `src/api/system/mail/account/index.ts:37` |
| DELETE `/admin-api/system/mail-account/delete-list` | `deleteMailAccountList` @57 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MailAccountService.deleteMailAccountList` → MailAccountServiceImpl:75 | system_mail_account(G)、system_mail_template(G) | `src/api/system/mail/account/index.ts:43` |
| GET `/admin-api/system/mail-account/get` | `getMailAccount` @66 | `@RequestParam("id") Long id` | `CommonResult<MailAccountRespVO>` | RBAC (`@PreAuthorize`) | `MailAccountService.getMailAccount` → MailAccountServiceImpl:94 | system_mail_account(G) | `src/api/system/mail/account/index.ts:22` |
| GET `/admin-api/system/mail-account/page` | `getMailAccountPage` @75 | `@Valid MailAccountPageReqVO pageReqVO` | `CommonResult<PageResult<MailAccountRespVO>>` | RBAC (`@PreAuthorize`) | `MailAccountService.getMailAccountPage` → MailAccountServiceImpl:105 | system_mail_account(G) | `src/api/system/mail/account/index.ts:17` |
| GET `/admin-api/system/mail-account/list-all-simple` / `/admin-api/system/mail-account/simple-list` | `getSimpleMailAccountList` @83 | — | `CommonResult<List<MailAccountSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `MailAccountService.getMailAccountList` → MailAccountServiceImpl:110 | system_mail_account(G) | `src/api/system/mail/account/index.ts:50` |

##### MailLogController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/MailLogController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/mail-log/page` | `getMailLogPage` @32 | `@Valid MailLogPageReqVO pageVO` | `CommonResult<PageResult<MailLogRespVO>>` | RBAC (`@PreAuthorize`) | `MailLogService.getMailLogPage` → MailLogServiceImpl:34 | system_mail_log(G) | `src/api/system/mail/log/index.ts:27` |
| GET `/admin-api/system/mail-log/get` | `getMailTemplate` @40 | `@RequestParam("id") Long id` | `CommonResult<MailLogRespVO>` | RBAC (`@PreAuthorize`) | `MailLogService.getMailLog` → MailLogServiceImpl:39 | system_mail_log(G) | `src/api/system/mail/log/index.ts:32` |

##### MailTemplateController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/MailTemplateController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/mail-template/create` | `createMailTemplate` @34 | `@Valid @RequestBody MailTemplateSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `MailTemplateService.createMailTemplate` → MailTemplateServiceImpl:60 | system_mail_template(G) | `src/api/system/mail/template/index.ts:44` |
| PUT `/admin-api/system/mail-template/update` | `updateMailTemplate` @41 | `@Valid @RequestBody MailTemplateSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MailTemplateService.updateMailTemplate` → MailTemplateServiceImpl:74 | system_mail_template(G) | `src/api/system/mail/template/index.ts:49` |
| DELETE `/admin-api/system/mail-template/delete` | `deleteMailTemplate` @49 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MailTemplateService.deleteMailTemplate` → MailTemplateServiceImpl:103 | system_mail_template(G) | `src/api/system/mail/template/index.ts:54` |
| DELETE `/admin-api/system/mail-template/delete-list` | `deleteMailTemplateList` @58 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MailTemplateService.deleteMailTemplateList` → MailTemplateServiceImpl:114 | system_mail_template(G) | `src/api/system/mail/template/index.ts:60` |
| GET `/admin-api/system/mail-template/get` | `getMailTemplate` @67 | `@RequestParam("id") Long id` | `CommonResult<MailTemplateRespVO>` | RBAC (`@PreAuthorize`) | `MailTemplateService.getMailTemplate` → MailTemplateServiceImpl:125 | system_mail_template(G) | `src/api/system/mail/template/index.ts:39` |
| GET `/admin-api/system/mail-template/page` | `getMailTemplatePage` @76 | `@Valid MailTemplatePageReqVO pageReqVO` | `CommonResult<PageResult<MailTemplateRespVO>>` | RBAC (`@PreAuthorize`) | `MailTemplateService.getMailTemplatePage` → MailTemplateServiceImpl:136 | system_mail_template(G) | `src/api/system/mail/template/index.ts:34` |
| GET `/admin-api/system/mail-template/list-all-simple` / `/admin-api/system/mail-template/simple-list` | `getSimpleMailTemplateList` @84 | — | `CommonResult<List<MailTemplateSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `MailTemplateService.getMailTemplateListByStatus` → MailTemplateServiceImpl:146 | system_mail_template(G) | `src/api/system/mail/template/index.ts:30` |
| POST `/admin-api/system/mail-template/send-mail` | `sendMail` @92 | `@Valid @RequestBody MailTemplateSendReqVO sendReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `MailSendService.sendSingleMailToAdmin` → MailSendService:30 | 间接/外部/UNKNOWN | `src/api/system/mail/template/index.ts:67` |

##### NoticeController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notice/NoticeController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/notice/create` | `createNotice` @48 | `@Valid @RequestBody NoticeSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `NoticeService.createNotice` → NoticeServiceImpl:30 | system_notice(A) | `src/api/system/notice/index.ts:26` |
| PUT `/admin-api/system/notice/update` | `updateNotice` @56 | `@Valid @RequestBody NoticeSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NoticeService.updateNotice` → NoticeServiceImpl:37 | system_notice(A) | `src/api/system/notice/index.ts:31` |
| DELETE `/admin-api/system/notice/delete` | `deleteNotice` @64 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NoticeService.deleteNotice` → NoticeServiceImpl:46 | system_notice(A) | `src/api/system/notice/index.ts:36` |
| DELETE `/admin-api/system/notice/delete-list` | `deleteNoticeList` @73 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NoticeService.deleteNoticeList` → NoticeServiceImpl:54 | system_notice(A) | `src/api/system/notice/index.ts:41` |
| GET `/admin-api/system/notice/page` | `getNoticePage` @82 | `@Validated NoticePageReqVO pageReqVO` | `CommonResult<PageResult<NoticeRespVO>>` | RBAC (`@PreAuthorize`) | `NoticeService.getNoticePage` → NoticeServiceImpl:59 | system_notice(A) | `src/api/system/notice/index.ts:16` |
| GET `/admin-api/system/notice/get` | `getNotice` @90 | `@RequestParam("id") Long id` | `CommonResult<NoticeRespVO>` | RBAC (`@PreAuthorize`) | `NoticeService.getNotice` → NoticeServiceImpl:64 | system_notice(A) | `src/api/system/notice/index.ts:21` |
| POST `/admin-api/system/notice/push` | `push` @99 | `@RequestParam("id") Long id, @RequestParam(value = "transport", defaultValue = TRANSPORT_WEBSOCKET) String transport` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NoticeService.getNotice` → NoticeServiceImpl:64；`SseSenderApi.sendObject` → SseSenderApi:42, SseSenderApi:46, SseSenderApi:50；`WebSocketSenderApi.sendObject` → WebSocketSenderApi:43, WebSocketSenderApi:47, WebSocketSenderApi:51 | system_notice(A) | `src/api/system/notice/index.ts:46` |

##### NotifyMessageController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/NotifyMessageController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/notify-message/get` | `getNotifyMessage` @38 | `@RequestParam("id") Long id` | `CommonResult<NotifyMessageRespVO>` | RBAC (`@PreAuthorize`) | `NotifyMessageService.getNotifyMessage` → NotifyMessageServiceImpl:51 | system_notify_message(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/notify-message/page` | `getNotifyMessagePage` @47 | `@Valid NotifyMessagePageReqVO pageVO` | `CommonResult<PageResult<NotifyMessageRespVO>>` | RBAC (`@PreAuthorize`) | `NotifyMessageService.getNotifyMessagePage` → NotifyMessageServiceImpl:41 | system_notify_message(A) | `src/api/system/notify/message/index.ts:21` |
| GET `/admin-api/system/notify-message/my-page` | `getMyMyNotifyMessagePage` @57 | `@Valid NotifyMessageMyPageReqVO pageVO` | `CommonResult<PageResult<NotifyMessageRespVO>>` | 默认认证 / 无方法权限注解 | `NotifyMessageService.getMyMyNotifyMessagePage` → NotifyMessageServiceImpl:46 | system_notify_message(A) | `src/api/system/notify/message/index.ts:26` |
| PUT `/admin-api/system/notify-message/update-read` | `updateNotifyMessageRead` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `NotifyMessageService.updateNotifyMessageRead` → NotifyMessageServiceImpl:66 | system_notify_message(A) | `src/api/system/notify/message/index.ts:32` |
| PUT `/admin-api/system/notify-message/update-all-read` | `updateAllNotifyMessageRead` @73 | — | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `NotifyMessageService.updateAllNotifyMessageRead` → NotifyMessageServiceImpl:71 | system_notify_message(A) | `src/api/system/notify/message/index.ts:38` |
| GET `/admin-api/system/notify-message/get-unread-list` | `getUnreadNotifyMessageList` @80 | `@RequestParam(name = "size", defaultValue = "10") Integer size` | `CommonResult<List<NotifyMessageRespVO>>` | 默认认证 / 无方法权限注解 | `NotifyMessageService.getUnreadNotifyMessageList` → NotifyMessageServiceImpl:56 | system_notify_message(A) | `src/api/system/notify/message/index.ts:43` |
| GET `/admin-api/system/notify-message/get-unread-count` | `getUnreadNotifyMessageCount` @90 | — | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `NotifyMessageService.getUnreadNotifyMessageCount` → NotifyMessageServiceImpl:61 | system_notify_message(A) | `src/api/system/notify/message/index.ts:48` |

##### NotifyTemplateController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/NotifyTemplateController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/notify-template/create` | `createNotifyTemplate` @41 | `@Valid @RequestBody NotifyTemplateSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `NotifyTemplateService.createNotifyTemplate` → NotifyTemplateServiceImpl:47 | system_notify_template(G) | `src/api/system/notify/template/index.ts:44` |
| PUT `/admin-api/system/notify-template/update` | `updateNotifyTemplate` @48 | `@Valid @RequestBody NotifyTemplateSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NotifyTemplateService.updateNotifyTemplate` → NotifyTemplateServiceImpl:61 | system_notify_template(G) | `src/api/system/notify/template/index.ts:49` |
| DELETE `/admin-api/system/notify-template/delete` | `deleteNotifyTemplate` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NotifyTemplateService.deleteNotifyTemplate` → NotifyTemplateServiceImpl:81 | system_notify_template(G) | `src/api/system/notify/template/index.ts:54` |
| DELETE `/admin-api/system/notify-template/delete-list` | `deleteNotifyTemplateList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `NotifyTemplateService.deleteNotifyTemplateList` → NotifyTemplateServiceImpl:91 | system_notify_template(G) | `src/api/system/notify/template/index.ts:60` |
| GET `/admin-api/system/notify-template/get` | `getNotifyTemplate` @74 | `@RequestParam("id") Long id` | `CommonResult<NotifyTemplateRespVO>` | RBAC (`@PreAuthorize`) | `NotifyTemplateService.getNotifyTemplate` → NotifyTemplateServiceImpl:102 | system_notify_template(G) | `src/api/system/notify/template/index.ts:39` |
| GET `/admin-api/system/notify-template/page` | `getNotifyTemplatePage` @83 | `@Valid NotifyTemplatePageReqVO pageVO` | `CommonResult<PageResult<NotifyTemplateRespVO>>` | RBAC (`@PreAuthorize`) | `NotifyTemplateService.getNotifyTemplatePage` → NotifyTemplateServiceImpl:114 | system_notify_template(G) | `src/api/system/notify/template/index.ts:34` |
| GET `/admin-api/system/notify-template/list-all-simple` / `/admin-api/system/notify-template/simple-list` | `getSimpleNotifyTemplateList` @91 | — | `CommonResult<List<NotifyTemplateSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `NotifyTemplateService.getNotifyTemplateListByStatus` → NotifyTemplateServiceImpl:119 | system_notify_template(G) | `src/api/system/notify/template/index.ts:29` |
| POST `/admin-api/system/notify-template/send-notify` | `sendNotify` @99 | `@Valid @RequestBody NotifyTemplateSendReqVO sendReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `NotifySendService.sendSingleNotifyToMember` → NotifySendServiceImpl:40；`NotifySendService.sendSingleNotifyToAdmin` → NotifySendServiceImpl:35 | system_notify_message(A) | `src/api/system/notify/template/index.ts:67` |

##### OAuth2ClientController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/OAuth2ClientController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/oauth2-client/create` | `createOAuth2Client` @33 | `@Valid @RequestBody OAuth2ClientSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `OAuth2ClientService.createOAuth2Client` → OAuth2ClientServiceImpl:43 | system_oauth2_client(G) | `src/api/system/oauth2/client.ts:36` |
| PUT `/admin-api/system/oauth2-client/update` | `updateOAuth2Client` @40 | `@Valid @RequestBody OAuth2ClientSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `OAuth2ClientService.updateOAuth2Client` → OAuth2ClientServiceImpl:54 | system_oauth2_client(G) | `src/api/system/oauth2/client.ts:41` |
| DELETE `/admin-api/system/oauth2-client/delete` | `deleteOAuth2Client` @48 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `OAuth2ClientService.deleteOAuth2Client` → OAuth2ClientServiceImpl:68 | system_oauth2_client(G) | `src/api/system/oauth2/client.ts:46` |
| DELETE `/admin-api/system/oauth2-client/delete-list` | `deleteOAuth2ClientList` @57 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `OAuth2ClientService.deleteOAuth2ClientList` → OAuth2ClientServiceImpl:78 | system_oauth2_client(G) | `src/api/system/oauth2/client.ts:52` |
| GET `/admin-api/system/oauth2-client/get` | `getOAuth2Client` @66 | `@RequestParam("id") Long id` | `CommonResult<OAuth2ClientRespVO>` | RBAC (`@PreAuthorize`) | `OAuth2ClientService.getOAuth2Client` → OAuth2ClientServiceImpl:104 | system_oauth2_client(G) | `src/api/system/oauth2/client.ts:31` |
| GET `/admin-api/system/oauth2-client/page` | `getOAuth2ClientPage` @75 | `@Valid OAuth2ClientPageReqVO pageVO` | `CommonResult<PageResult<OAuth2ClientRespVO>>` | RBAC (`@PreAuthorize`) | `OAuth2ClientService.getOAuth2ClientPage` → OAuth2ClientServiceImpl:116 | system_oauth2_client(G) | `src/api/system/oauth2/client.ts:26` |

##### OAuth2OpenController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/OAuth2OpenController.java`；共 5 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/oauth2/token` | `postAccessToken` @85 | `HttpServletRequest request, @RequestParam("grant_type") String grantType, @RequestParam(value = "code", required = false) String code, @RequestParam(value = "redirect_uri", required = false) String redirectUri, @RequestParam(value = "state", required = false) String state, @RequestParam(value = "username", required = false) String username, @RequestParam(value = "password", required = false) String password, @RequestParam(value = "scope", required = false) String scope, @RequestParam(value = "refresh_token", required = false) String refreshToken` | `CommonResult<OAuth2OpenAccessTokenRespVO>` | 公开声明 (`@PermitAll`) | `OAuth2ClientService.validOAuthClientFromCache` → OAuth2ClientServiceImpl:121, OAuth2ClientService:79；`OAuth2GrantService.grantAuthorizationCodeForAccessToken` → OAuth2GrantServiceImpl:49；`OAuth2GrantService.grantPassword` → OAuth2GrantServiceImpl:73；`OAuth2GrantService.grantClientCredentials` → OAuth2GrantServiceImpl:88；`OAuth2GrantService.grantRefreshToken` → OAuth2GrantServiceImpl:83 | system_oauth2_access_token(T)、system_oauth2_code(A)、system_oauth2_refresh_token(T) | 未匹配字面 URL（不等于无调用） |
| DELETE `/admin-api/system/oauth2/token` | `revokeToken` @146 | `HttpServletRequest request, @RequestParam("token") String token` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`) | `OAuth2ClientService.validOAuthClientFromCache` → OAuth2ClientServiceImpl:121, OAuth2ClientService:79；`OAuth2GrantService.revokeToken` → OAuth2GrantServiceImpl:94 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/system/oauth2/check-token` | `checkToken` @164 | `HttpServletRequest request, @RequestParam("token") String token` | `CommonResult<OAuth2OpenCheckTokenRespVO>` | 公开声明 (`@PermitAll`) | `OAuth2ClientService.validOAuthClientFromCache` → OAuth2ClientServiceImpl:121, OAuth2ClientService:79；`OAuth2TokenService.checkAccessToken` → OAuth2TokenServiceImpl:145 | system_oauth2_access_token(T)、system_oauth2_refresh_token(T) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/oauth2/authorize` | `authorize` @184 | `@RequestParam("clientId") String clientId` | `CommonResult<OAuth2OpenAuthorizeInfoRespVO>` | 默认认证 / 无方法权限注解 | `OAuth2ClientService.validOAuthClientFromCache` → OAuth2ClientServiceImpl:121, OAuth2ClientService:79；`OAuth2ApproveService.getApproveList` → OAuth2ApproveServiceImpl:83 | system_oauth2_approve(A) | `src/api/login/oauth2/index.ts:5`；`src/api/login/oauth2/index.ts:28` |
| POST `/admin-api/system/oauth2/authorize` | `approveOrDeny` @208 | `@RequestParam("response_type") String responseType, @RequestParam("client_id") String clientId, @RequestParam(value = "scope", required = false) String scope, @RequestParam("redirect_uri") String redirectUri, @RequestParam(value = "auto_approve") Boolean autoApprove, @RequestParam(value = "state", required = false) String state` | `CommonResult<String>` | 默认认证 / 无方法权限注解 | `OAuth2ClientService.validOAuthClientFromCache` → OAuth2ClientServiceImpl:121, OAuth2ClientService:79；`OAuth2ApproveService.checkForPreApproval` → OAuth2ApproveServiceImpl:42；`OAuth2ApproveService.updateAfterApproval` → OAuth2ApproveServiceImpl:64；`OAuth2GrantService.grantAuthorizationCodeForCode` → OAuth2GrantServiceImpl:41；`OAuth2GrantService.grantImplicit` → OAuth2GrantServiceImpl:35 | system_oauth2_access_token(T)、system_oauth2_approve(A)、system_oauth2_code(A)、system_oauth2_refresh_token(T) | `src/api/login/oauth2/index.ts:5`；`src/api/login/oauth2/index.ts:28` |

##### OAuth2TokenController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/OAuth2TokenController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/oauth2-token/page` | `getAccessTokenPage` @34 | `@Valid OAuth2AccessTokenPageReqVO reqVO` | `CommonResult<PageResult<OAuth2AccessTokenRespVO>>` | RBAC (`@PreAuthorize`) | `OAuth2TokenService.getAccessTokenPage` → OAuth2TokenServiceImpl:244 | system_oauth2_access_token(T) | `src/api/system/oauth2/token.ts:16` |
| DELETE `/admin-api/system/oauth2-token/delete` | `deleteAccessToken` @42 | `@RequestParam("accessToken") String accessToken` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminAuthService.logout` → AdminAuthServiceImpl:255 | system_login_log(A)、system_oauth2_access_token(T)、system_oauth2_refresh_token(T) | `src/api/system/oauth2/token.ts:21` |
| DELETE `/admin-api/system/oauth2-token/delete-list` | `deleteAccessTokenList` @51 | `@RequestParam("accessTokens") List<String> accessTokens` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminAuthService.logout` → AdminAuthServiceImpl:255 | system_login_log(A)、system_oauth2_access_token(T)、system_oauth2_refresh_token(T) | 未匹配字面 URL（不等于无调用） |

##### OAuth2UserController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/OAuth2UserController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/oauth2/user/get` | `getUserInfo` @51 | — | `CommonResult<OAuth2UserInfoRespVO>` | RBAC (`@PreAuthorize`) | `AdminUserService.getUser` → AdminUserServiceImpl:369；`DeptService.getDept` → DeptServiceImpl:214；`PostService.getPostList` → PostServiceImpl:117, PostServiceImpl:125 | system_dept(T)、system_post(A)、system_users(T) | 未匹配字面 URL（不等于无调用） |
| PUT `/admin-api/system/oauth2/user/update` | `updateUserInfo` @71 | `@Valid @RequestBody OAuth2UserUpdateReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminUserService.updateUserProfile` → AdminUserServiceImpl:203 | system_users(T) | 未匹配字面 URL（不等于无调用） |

##### MenuController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/MenuController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/menu/create` | `createMenu` @35 | `@Valid @RequestBody MenuSaveVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `MenuService.createMenu` → MenuServiceImpl:57 | system_menu(G) | `src/api/system/menu/index.ts:38` |
| PUT `/admin-api/system/menu/update` | `updateMenu` @43 | `@Valid @RequestBody MenuSaveVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MenuService.updateMenu` → MenuServiceImpl:75 | system_menu(G) | `src/api/system/menu/index.ts:43` |
| DELETE `/admin-api/system/menu/delete` | `deleteMenu` @51 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MenuService.deleteMenu` → MenuServiceImpl:96 | system_menu(G)、system_role_menu(T) | `src/api/system/menu/index.ts:48` |
| DELETE `/admin-api/system/menu/delete-list` | `deleteMenuList` @60 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `MenuService.deleteMenuList` → MenuServiceImpl:115 | system_menu(G)、system_role_menu(T) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/menu/list` | `getMenuList` @69 | `MenuListReqVO reqVO` | `CommonResult<List<MenuRespVO>>` | RBAC (`@PreAuthorize`) | `MenuService.getMenuListByTenant` → MenuServiceImpl:135 | system_menu(G)、system_tenant(G) | `src/api/system/menu/index.ts:28` |
| GET `/admin-api/system/menu/list-all-simple` / `/admin-api/system/menu/simple-list` | `getSimpleMenuList` @78 | — | `CommonResult<List<MenuSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `MenuService.getMenuListByTenant` → MenuServiceImpl:135；`MenuService.filterDisableMenus` → MenuServiceImpl:150 | system_menu(G)、system_tenant(G) | `src/api/system/menu/index.ts:23` |
| GET `/admin-api/system/menu/get` | `getMenu` @89 | `@RequestParam("id") Long id` | `CommonResult<MenuRespVO>` | RBAC (`@PreAuthorize`) | `MenuService.getMenu` → MenuServiceImpl:208 | system_menu(G) | `src/api/system/menu/index.ts:33` |

##### PermissionController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/PermissionController.java`；共 5 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/permission/list-role-menus` | `getRoleMenuList` @35 | `@RequestParam("roleId") Long roleId` | `CommonResult<Set<Long>>` | RBAC (`@PreAuthorize`) | `PermissionService.getRoleMenuListByRoleId` → PermissionServiceImpl:183, PermissionService:68 | system_menu(G)、system_role_menu(T) | `src/api/system/permission/index.ts:21` |
| POST `/admin-api/system/permission/assign-role-menu` | `assignRoleMenu` @41 | `@Validated @RequestBody PermissionAssignRoleMenuReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantService.handleTenantMenu` → TenantServiceImpl:295；`PermissionService.assignRoleMenu` → PermissionServiceImpl:140 | system_menu(G)、system_role_menu(T)、system_tenant(G)、system_tenant_package(G) | `src/api/system/permission/index.ts:26` |
| POST `/admin-api/system/permission/assign-role-data-scope` | `assignRoleDataScope` @53 | `@Valid @RequestBody PermissionAssignRoleDataScopeReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `PermissionService.assignRoleDataScope` → PermissionServiceImpl:270 | system_role(T) | `src/api/system/permission/index.ts:31` |
| GET `/admin-api/system/permission/list-user-roles` | `listAdminRoles` @63 | `@RequestParam("userId") Long userId` | `CommonResult<Set<Long>>` | RBAC (`@PreAuthorize`) | `PermissionService.getUserRoleIdListByUserId` → PermissionServiceImpl:236 | system_user_role(A) | `src/api/system/permission/index.ts:36` |
| POST `/admin-api/system/permission/assign-user-role` | `assignUserRole` @70 | `@Validated @RequestBody PermissionAssignUserRoleReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `PermissionService.assignUserRole` → PermissionServiceImpl:207 | system_user_role(A) | `src/api/system/permission/index.ts:41` |

##### RoleController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/RoleController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/role/create` | `createRole` @42 | `@Valid @RequestBody RoleSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `RoleService.createRole` → RoleServiceImpl:58 | system_role(T) | `src/api/system/role/index.ts:32` |
| PUT `/admin-api/system/role/update` | `updateRole` @49 | `@Valid @RequestBody RoleSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `RoleService.updateRole` → RoleServiceImpl:78 | system_role(T) | `src/api/system/role/index.ts:37` |
| DELETE `/admin-api/system/role/delete` | `deleteRole` @57 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `RoleService.deleteRole` → RoleServiceImpl:112 | system_role(T)、system_role_menu(T)、system_user_role(A) | `src/api/system/role/index.ts:42` |
| DELETE `/admin-api/system/role/delete-list` | `deleteRoleList` @66 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `RoleService.deleteRoleList` → RoleServiceImpl:127 | system_role(T)、system_role_menu(T)、system_user_role(A) | `src/api/system/role/index.ts:47` |
| GET `/admin-api/system/role/get` | `getRole` @75 | `@RequestParam("id") Long id` | `CommonResult<RoleRespVO>` | RBAC (`@PreAuthorize`) | `RoleService.getRole` → RoleServiceImpl:188 | system_role(T) | `src/api/system/role/index.ts:27` |
| GET `/admin-api/system/role/page` | `getRolePage` @83 | `RolePageReqVO pageReqVO` | `CommonResult<PageResult<RoleRespVO>>` | RBAC (`@PreAuthorize`) | `RoleService.getRolePage` → RoleServiceImpl:229 | system_role(T) | `src/api/system/role/index.ts:17` |
| GET `/admin-api/system/role/list-all-simple` / `/admin-api/system/role/simple-list` | `getSimpleRoleList` @91 | — | `CommonResult<List<RoleRespVO>>` | 默认认证 / 无方法权限注解 | `RoleService.getRoleListByStatus` → RoleServiceImpl:201 | system_role(T) | `src/api/system/role/index.ts:22` |
| GET `/admin-api/system/role/export-excel` | `export` @99 | `HttpServletResponse response, @Validated RolePageReqVO exportReqVO` | `void` | RBAC (`@PreAuthorize`) | `RoleService.getRolePage` → RoleServiceImpl:229 | system_role(T) | `src/api/system/role/index.ts:53` |

##### SmsCallbackController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/SmsCallbackController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/sms/callback/aliyun` | `receiveAliyunSmsStatus` @26 | `HttpServletRequest request` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `SmsSendService.receiveSmsStatus` → SmsSendServiceImpl:177 | system_sms_channel(G)、system_sms_log(G) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/system/sms/callback/tencent` | `receiveTencentSmsStatus` @36 | `HttpServletRequest request` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `SmsSendService.receiveSmsStatus` → SmsSendServiceImpl:177 | system_sms_channel(G)、system_sms_log(G) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/system/sms/callback/huawei` | `receiveHuaweiSmsStatus` @47 | `@RequestBody String requestBody` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `SmsSendService.receiveSmsStatus` → SmsSendServiceImpl:177 | system_sms_channel(G)、system_sms_log(G) | 未匹配字面 URL（不等于无调用） |
| POST `/admin-api/system/sms/callback/qiniu` | `receiveQiniuSmsStatus` @56 | `@RequestBody String requestBody` | `CommonResult<Boolean>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `SmsSendService.receiveSmsStatus` → SmsSendServiceImpl:177 | system_sms_channel(G)、system_sms_log(G) | 未匹配字面 URL（不等于无调用） |

##### SmsChannelController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/SmsChannelController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/sms-channel/create` | `createSmsChannel` @33 | `@Valid @RequestBody SmsChannelSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `SmsChannelService.createSmsChannel` → SmsChannelServiceImpl:41 | system_sms_channel(G) | `src/api/system/sms/smsChannel/index.ts:32` |
| PUT `/admin-api/system/sms-channel/update` | `updateSmsChannel` @40 | `@Valid @RequestBody SmsChannelSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SmsChannelService.updateSmsChannel` → SmsChannelServiceImpl:48 | system_sms_channel(G) | `src/api/system/sms/smsChannel/index.ts:37` |
| DELETE `/admin-api/system/sms-channel/delete` | `deleteSmsChannel` @48 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SmsChannelService.deleteSmsChannel` → SmsChannelServiceImpl:57 | system_sms_channel(G)、system_sms_template(G) | `src/api/system/sms/smsChannel/index.ts:42` |
| DELETE `/admin-api/system/sms-channel/delete-list` | `deleteSmsChannelList` @57 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SmsChannelService.deleteSmsChannelList` → SmsChannelServiceImpl:69 | system_sms_channel(G)、system_sms_template(G) | `src/api/system/sms/smsChannel/index.ts:47` |
| GET `/admin-api/system/sms-channel/get` | `getSmsChannel` @66 | `@RequestParam("id") Long id` | `CommonResult<SmsChannelRespVO>` | RBAC (`@PreAuthorize`) | `SmsChannelService.getSmsChannel` → SmsChannelServiceImpl:90 | system_sms_channel(G) | `src/api/system/sms/smsChannel/index.ts:27` |
| GET `/admin-api/system/sms-channel/page` | `getSmsChannelPage` @75 | `@Valid SmsChannelPageReqVO pageVO` | `CommonResult<PageResult<SmsChannelRespVO>>` | RBAC (`@PreAuthorize`) | `SmsChannelService.getSmsChannelPage` → SmsChannelServiceImpl:100 | system_sms_channel(G) | `src/api/system/sms/smsChannel/index.ts:17` |
| GET `/admin-api/system/sms-channel/list-all-simple` / `/admin-api/system/sms-channel/simple-list` | `getSimpleSmsChannelList` @83 | — | `CommonResult<List<SmsChannelSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `SmsChannelService.getSmsChannelList` → SmsChannelServiceImpl:95 | system_sms_channel(G) | `src/api/system/sms/smsChannel/index.ts:22` |

##### SmsLogController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/SmsLogController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/sms-log/page` | `getSmsLogPage` @41 | `@Valid SmsLogPageReqVO pageReqVO` | `CommonResult<PageResult<SmsLogRespVO>>` | RBAC (`@PreAuthorize`) | `SmsLogService.getSmsLogPage` → SmsLogServiceImpl:88 | system_sms_log(G) | `src/api/system/sms/smsLog/index.ts:31` |
| GET `/admin-api/system/sms-log/get` | `getSmsLog` @49 | `@RequestParam("id") Long id` | `CommonResult<SmsLogRespVO>` | RBAC (`@PreAuthorize`) | `SmsLogService.getSmsLog` → SmsLogServiceImpl:83 | system_sms_log(G) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/sms-log/export-excel` | `exportSmsLogExcel` @58 | `@Valid SmsLogPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `SmsLogService.getSmsLogPage` → SmsLogServiceImpl:88 | system_sms_log(G) | `src/api/system/sms/smsLog/index.ts:36` |

##### SmsTemplateController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/SmsTemplateController.java`；共 9 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/sms-template/create` | `createSmsTemplate` @43 | `@Valid @RequestBody SmsTemplateSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `SmsTemplateService.createSmsTemplate` → SmsTemplateServiceImpl:56 | system_sms_channel(G)、system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:46` |
| PUT `/admin-api/system/sms-template/update` | `updateSmsTemplate` @50 | `@Valid @RequestBody SmsTemplateSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SmsTemplateService.updateSmsTemplate` → SmsTemplateServiceImpl:76 | system_sms_channel(G)、system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:51` |
| DELETE `/admin-api/system/sms-template/delete` | `deleteSmsTemplate` @58 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SmsTemplateService.deleteSmsTemplate` → SmsTemplateServiceImpl:96 | system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:56` |
| DELETE `/admin-api/system/sms-template/delete-list` | `deleteSmsTemplateList` @67 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SmsTemplateService.deleteSmsTemplateList` → SmsTemplateServiceImpl:106 | system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:61` |
| GET `/admin-api/system/sms-template/get` | `getSmsTemplate` @76 | `@RequestParam("id") Long id` | `CommonResult<SmsTemplateRespVO>` | RBAC (`@PreAuthorize`) | `SmsTemplateService.getSmsTemplate` → SmsTemplateServiceImpl:117 | system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:41` |
| GET `/admin-api/system/sms-template/page` | `getSmsTemplatePage` @85 | `@Valid SmsTemplatePageReqVO pageVO` | `CommonResult<PageResult<SmsTemplateRespVO>>` | RBAC (`@PreAuthorize`) | `SmsTemplateService.getSmsTemplatePage` → SmsTemplateServiceImpl:129 | system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:36` |
| GET `/admin-api/system/sms-template/list-all-simple` / `/admin-api/system/sms-template/simple-list` | `getSimpleSmsTemplateList` @93 | — | `CommonResult<List<SmsTemplateSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `SmsTemplateService.getSmsTemplateListByStatus` → SmsTemplateServiceImpl:134 | system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:32` |
| GET `/admin-api/system/sms-template/export-excel` | `exportSmsTemplateExcel` @101 | `@Valid SmsTemplatePageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `SmsTemplateService.getSmsTemplatePage` → SmsTemplateServiceImpl:129 | system_sms_template(G) | `src/api/system/sms/smsTemplate/index.ts:67` |
| POST `/admin-api/system/sms-template/send-sms` | `sendSms` @114 | `@Valid @RequestBody SmsTemplateSendReqVO sendReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `SmsSendService.sendSingleSmsToAdmin` → SmsSendServiceImpl:58 | system_sms_log(G)、system_users(T) | `src/api/system/sms/smsTemplate/index.ts:74` |

##### SocialClientController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/SocialClientController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/social-client/create` | `createSocialClient` @37 | `@Valid @RequestBody SocialClientSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `SocialClientService.createSocialClient` → SocialClientServiceImpl:579 | system_social_client(T) | `src/api/system/social/client/index.ts:27` |
| PUT `/admin-api/system/social-client/update` | `updateSocialClient` @44 | `@Valid @RequestBody SocialClientSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SocialClientService.updateSocialClient` → SocialClientServiceImpl:590 | system_social_client(T) | `src/api/system/social/client/index.ts:32` |
| DELETE `/admin-api/system/social-client/delete` | `deleteSocialClient` @52 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SocialClientService.deleteSocialClient` → SocialClientServiceImpl:602 | system_social_client(T) | `src/api/system/social/client/index.ts:37` |
| DELETE `/admin-api/system/social-client/delete-list` | `deleteSocialClientList` @61 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `SocialClientService.deleteSocialClientList` → SocialClientServiceImpl:610 | system_social_client(T) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/social-client/get` | `getSocialClient` @70 | `@RequestParam("id") Long id` | `CommonResult<SocialClientRespVO>` | RBAC (`@PreAuthorize`) | `SocialClientService.getSocialClient` → SocialClientServiceImpl:641 | system_social_client(T) | `src/api/system/social/client/index.ts:22` |
| GET `/admin-api/system/social-client/page` | `getSocialClientPage` @79 | `@Valid SocialClientPageReqVO pageVO` | `CommonResult<PageResult<SocialClientRespVO>>` | RBAC (`@PreAuthorize`) | `SocialClientService.getSocialClientPage` → SocialClientServiceImpl:646 | system_social_client(T) | `src/api/system/social/client/index.ts:17` |
| POST `/admin-api/system/social-client/send-subscribe-message` | `sendSubscribeMessage` @87 | `@RequestBody SocialWxaSubscribeMessageSendReqDTO reqDTO` | `void` | RBAC (`@PreAuthorize`) | `SocialClientApi.sendWxaSubscribeMessage` → SocialClientApiImpl:75 | system_social_user(A)、system_social_user_bind(A) | 未匹配字面 URL（不等于无调用） |

##### SocialUserController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/SocialUserController.java`；共 5 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/social-user/bind` | `socialBind` @38 | `@RequestBody @Valid SocialUserBindReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `SocialUserService.bindSocialUser` → SocialUserServiceImpl:62 | system_social_user(A)、system_social_user_bind(A) | `src/api/system/user/socialUser.ts:6` |
| DELETE `/admin-api/system/social-user/unbind` | `socialUnbind` @47 | `@RequestBody SocialUserUnbindReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `SocialUserService.unbindSocialUser` → SocialUserServiceImpl:84 | system_social_user(A)、system_social_user_bind(A) | `src/api/system/user/socialUser.ts:18` |
| GET `/admin-api/system/social-user/get-bind-list` | `getBindSocialUserList` @54 | — | `CommonResult<List<SocialUserRespVO>>` | 默认认证 / 无方法权限注解 | `SocialUserService.getSocialUserList` → SocialUserServiceImpl:50 | system_social_user(A)、system_social_user_bind(A) | `src/api/system/social/user/index.ts:28` |
| GET `/admin-api/system/social-user/get` | `getSocialUser` @65 | `@RequestParam("id") Long id` | `CommonResult<SocialUserRespVO>` | RBAC (`@PreAuthorize`) | `SocialUserService.getSocialUser` → SocialUserServiceImpl:166 | system_social_user(A) | `src/api/system/social/user/index.ts:23` |
| GET `/admin-api/system/social-user/page` | `getSocialUserPage` @74 | `@Valid SocialUserPageReqVO pageVO` | `CommonResult<PageResult<SocialUserRespVO>>` | RBAC (`@PreAuthorize`) | `SocialUserService.getSocialUserPage` → SocialUserServiceImpl:171 | system_social_user(A) | `src/api/system/social/user/index.ts:18` |

##### TenantController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/TenantController.java`；共 10 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/tenant/get-id-by-name` | `getTenantIdByName` @44 | `@RequestParam("name") String name` | `CommonResult<Long>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `TenantService.getTenantByName` → TenantServiceImpl:257 | system_tenant(G) | `src/api/login/index.ts:65` |
| GET `/admin-api/system/tenant/simple-list` | `getTenantSimpleList` @54 | — | `CommonResult<List<TenantRespVO>>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `TenantService.getTenantListByStatus` → TenantServiceImpl:278 | system_tenant(G) | `src/api/system/tenant/index.ts:47` |
| GET `/admin-api/system/tenant/get-by-website` | `getTenantByWebsite` @64 | `@RequestParam("website") @Pattern(regexp = "^[a-zA-Z0-9.-]+(:\\d{1,5})?$", message = "网站域名格式不正确") String website` | `CommonResult<TenantRespVO>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `TenantService.getTenantByWebsite` → TenantServiceImpl:262 | system_tenant(G) | `src/api/login/index.ts:70` |
| POST `/admin-api/system/tenant/create` | `createTenant` @78 | `@Valid @RequestBody TenantSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `TenantService.createTenant` → TenantServiceImpl:100 | system_role(T)、system_role_menu(T)、system_tenant(G)、system_tenant_package(G)、system_user_post(A)、system_user_role(A)、system_users(T) | `src/api/system/tenant/index.ts:52` |
| PUT `/admin-api/system/tenant/update` | `updateTenant` @85 | `@Valid @RequestBody TenantSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantService.updateTenant` → TenantServiceImpl:144 | system_role(T)、system_role_menu(T)、system_tenant(G)、system_tenant_package(G) | `src/api/system/tenant/index.ts:57` |
| DELETE `/admin-api/system/tenant/delete` | `deleteTenant` @93 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantService.deleteTenant` → TenantServiceImpl:218 | system_tenant(G) | `src/api/system/tenant/index.ts:62` |
| DELETE `/admin-api/system/tenant/delete-list` | `deleteTenantList` @102 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantService.deleteTenantList` → TenantServiceImpl:226 | system_tenant(G) | `src/api/system/tenant/index.ts:67` |
| GET `/admin-api/system/tenant/get` | `getTenant` @111 | `@RequestParam("id") Long id` | `CommonResult<TenantRespVO>` | RBAC (`@PreAuthorize`) | `TenantService.getTenant` → TenantServiceImpl:247 | system_tenant(G) | `src/api/system/tenant/index.ts:42` |
| GET `/admin-api/system/tenant/page` | `getTenantPage` @120 | `@Valid TenantPageReqVO pageVO` | `CommonResult<PageResult<TenantRespVO>>` | RBAC (`@PreAuthorize`) | `TenantService.getTenantPage` → TenantServiceImpl:252 | system_tenant(G) | `src/api/system/tenant/index.ts:37` |
| GET `/admin-api/system/tenant/export-excel` | `exportTenantExcel` @128 | `@Valid TenantPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `TenantService.getTenantPage` → TenantServiceImpl:252 | system_tenant(G) | `src/api/system/tenant/index.ts:72` |

##### TenantPackageController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/TenantPackageController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/tenant-package/create` | `createTenantPackage` @35 | `@Valid @RequestBody TenantPackageSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `TenantPackageService.createTenantPackage` → TenantPackageServiceImpl:42 | system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:27` |
| PUT `/admin-api/system/tenant-package/update` | `updateTenantPackage` @42 | `@Valid @RequestBody TenantPackageSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantPackageService.updateTenantPackage` → TenantPackageServiceImpl:54 | system_tenant(G)、system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:32` |
| DELETE `/admin-api/system/tenant-package/delete` | `deleteTenantPackage` @50 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantPackageService.deleteTenantPackage` → TenantPackageServiceImpl:70 | system_tenant(G)、system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:37` |
| DELETE `/admin-api/system/tenant-package/delete-list` | `deleteTenantPackageList` @59 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `TenantPackageService.deleteTenantPackageList` → TenantPackageServiceImpl:80 | system_tenant(G)、system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:43` |
| GET `/admin-api/system/tenant-package/get` | `getTenantPackage` @68 | `@RequestParam("id") Long id` | `CommonResult<TenantPackageRespVO>` | RBAC (`@PreAuthorize`) | `TenantPackageService.getTenantPackage` → TenantPackageServiceImpl:107 | system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:22` |
| GET `/admin-api/system/tenant-package/page` | `getTenantPackagePage` @77 | `@Valid TenantPackagePageReqVO pageVO` | `CommonResult<PageResult<TenantPackageRespVO>>` | RBAC (`@PreAuthorize`) | `TenantPackageService.getTenantPackagePage` → TenantPackageServiceImpl:112 | system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:17` |
| GET `/admin-api/system/tenant-package/get-simple-list` / `/admin-api/system/tenant-package/simple-list` | `getTenantPackageList` @85 | — | `CommonResult<List<TenantPackageSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `TenantPackageService.getTenantPackageListByStatus` → TenantPackageServiceImpl:129 | system_tenant_package(G) | `src/api/system/tenantPackage/index.ts:50` |

##### UserController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/UserController.java`；共 15 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/system/user/create` | `createUser` @53 | `@Valid @RequestBody UserSaveReqVO reqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `AdminUserService.createUser` → AdminUserServiceImpl:106 | system_post(A)、system_tenant(G)、system_user_post(A)、system_users(T) | `src/api/system/user/index.ts:56` |
| PUT `/admin-api/system/user/update` | `updateUser` @61 | `@Valid @RequestBody UserSaveReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminUserService.updateUser` → AdminUserServiceImpl:161 | system_post(A)、system_user_post(A)、system_users(T) | `src/api/system/user/index.ts:61` |
| DELETE `/admin-api/system/user/delete` | `deleteUser` @69 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminUserService.deleteUser` → AdminUserServiceImpl:287 | system_oauth2_access_token(T)、system_oauth2_code(A)、system_oauth2_refresh_token(T)、system_role(T)、system_user_post(A)、system_user_role(A)、system_users(T) | `src/api/system/user/index.ts:66` |
| DELETE `/admin-api/system/user/delete-list` | `deleteUserList` @78 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminUserService.deleteUserList` → AdminUserServiceImpl:310 | system_oauth2_access_token(T)、system_oauth2_code(A)、system_oauth2_refresh_token(T)、system_role(T)、system_user_post(A)、system_user_role(A)、system_users(T) | `src/api/system/user/index.ts:71` |
| PUT `/admin-api/system/user/update-password` | `updateUserPassword` @87 | `@Valid @RequestBody UserUpdatePasswordReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminUserService.updateUserPassword` → AdminUserServiceImpl:231, AdminUserServiceImpl:243 | system_users(T) | `src/api/system/user/index.ts:90` |
| PUT `/admin-api/system/user/update-status` | `updateUserStatus` @95 | `@Valid @RequestBody UserUpdateStatusReqVO reqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `AdminUserService.updateUserStatus` → AdminUserServiceImpl:261 | system_oauth2_access_token(T)、system_oauth2_code(A)、system_oauth2_refresh_token(T)、system_role(T)、system_user_role(A)、system_users(T) | `src/api/system/user/index.ts:99` |
| GET `/admin-api/system/user/page` | `getUserPage` @103 | `@Valid UserPageReqVO pageReqVO` | `CommonResult<PageResult<UserRespVO>>` | RBAC (`@PreAuthorize`) | `AdminUserService.getUserPage` → AdminUserServiceImpl:354；`DeptService.getDeptMap` → DeptService:77 | system_dept(T)、system_user_role(A)、system_users(T) | `src/api/system/user/index.ts:41` |
| GET `/admin-api/system/user/list` | `getUserList` @119 | `@RequestParam("ids") List<Long> ids` | `CommonResult<List<UserRespVO>>` | RBAC (`@PreAuthorize`) | `AdminUserService.getUserList` → AdminUserServiceImpl:394；`DeptService.getDeptMap` → DeptService:77 | system_users(T) | `src/api/system/user/index.ts:46` |
| GET `/admin-api/system/user/list-all-simple` / `/admin-api/system/user/simple-list` | `getSimpleUserList` @133 | `@RequestParam(value = "deptId", required = false) Long deptId` | `CommonResult<List<UserSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `AdminUserService.getUserListByStatus` → AdminUserServiceImpl:635, AdminUserServiceImpl:640；`DeptService.getDeptMap` → DeptService:77 | system_users(T) | `src/api/system/user/index.ts:23` |
| GET `/admin-api/system/user/get` | `getUser` @146 | `@RequestParam("id") Long id` | `CommonResult<UserRespVO>` | RBAC (`@PreAuthorize`) | `AdminUserService.getUser` → AdminUserServiceImpl:369；`DeptService.getDept` → DeptServiceImpl:214 | system_dept(T)、system_users(T) | `src/api/system/user/index.ts:51` |
| GET `/admin-api/system/user/export-excel` | `exportUserList` @160 | `@Validated UserPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `AdminUserService.getUserPage` → AdminUserServiceImpl:354；`DeptService.getDeptMap` → DeptService:77 | system_dept(T)、system_user_role(A)、system_users(T) | `src/api/system/user/index.ts:76` |
| GET `/admin-api/system/user/get-import-template` | `importTemplate` @175 | `HttpServletResponse response` | `void` | 默认认证 / 无方法权限注解 | 本地工具/直接响应；见 Controller 正文 | 间接/外部/UNKNOWN | `src/api/system/user/index.ts:81` |
| POST `/admin-api/system/user/import` | `importExcel` @189 | `@RequestParam("file") MultipartFile file, @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport` | `CommonResult<UserImportRespVO>` | RBAC (`@PreAuthorize`) | `AdminUserService.importUserList` → AdminUserServiceImpl:564 | system_oauth2_access_token(T)、system_oauth2_code(A)、system_oauth2_refresh_token(T)、system_post(A)、system_role(T)、system_user_role(A)、system_users(T) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/system/user/get-simple` | `getSimpleUser` @204 | `@RequestParam("id") Long id` | `CommonResult<UserSimpleRespVO>` | 默认认证 / 无方法权限注解 | `AdminUserService.getUser` → AdminUserServiceImpl:369；`DeptService.getDept` → DeptServiceImpl:214 | system_dept(T)、system_users(T) | `src/api/system/user/index.ts:28` |
| GET `/admin-api/system/user/list-by-nickname` | `getSimpleUserListByNickname` @219 | `@RequestParam("nickname") String nickname` | `CommonResult<List<UserSimpleRespVO>>` | 默认认证 / 无方法权限注解 | `AdminUserService.getUserListByNickname` → AdminUserServiceImpl:439；`DeptService.getDeptMap` → DeptService:77 | system_users(T) | `src/api/system/user/index.ts:34` |

##### UserProfileController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/UserProfileController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/system/user/profile/get` | `getUserProfile` @50 | — | `CommonResult<UserProfileRespVO>` | 默认认证 / 无方法权限注解；DataPermission 注解 | `AdminUserService.getUser` → AdminUserServiceImpl:369；`RoleService.getRoleListFromCache` → RoleServiceImpl:219；`PermissionService.getUserRoleIdListByUserId` → PermissionServiceImpl:236；`DeptService.getDept` → DeptServiceImpl:214；`PostService.getPostList` → PostServiceImpl:117, PostServiceImpl:125 | system_dept(T)、system_post(A)、system_user_role(A)、system_users(T) | `src/api/system/user/profile.ts:40` |
| PUT `/admin-api/system/user/profile/update` | `updateUserProfile` @65 | `@Valid @RequestBody UserProfileUpdateReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AdminUserService.updateUserProfile` → AdminUserServiceImpl:203 | system_users(T) | `src/api/system/user/profile.ts:45` |
| PUT `/admin-api/system/user/profile/update-password` | `updateUserProfilePassword` @72 | `@Valid @RequestBody UserProfileUpdatePasswordReqVO reqVO` | `CommonResult<Boolean>` | 默认认证 / 无方法权限注解 | `AdminUserService.updateUserPassword` → AdminUserServiceImpl:231, AdminUserServiceImpl:243 | system_users(T) | `src/api/system/user/profile.ts:51` |

##### AppDictDataController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/app/dict/AppDictDataController.java`；共 1 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/app-api/system/dict-data/type` | `getDictDataListByType` @33 | `@RequestParam("type") String type` | `CommonResult<List<AppDictDataRespVO>>` | 公开声明 (`@PermitAll`) | `DictDataService.getDictDataList` → DictDataServiceImpl:49 | system_dict_data(G) | `src/api/system/dict/dict.data.ts:33` |

##### AppAreaController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/app/ip/AppAreaController.java`；共 1 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/app-api/system/area/tree` | `getAreaTree` @27 | — | `CommonResult<List<AppAreaNodeRespVO>>` | 公开声明 (`@PermitAll`) | 本地工具/直接响应；见 Controller 正文 | 间接/外部/UNKNOWN | `src/api/system/area/index.ts:5` |

##### AppTenantController

来源：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/app/tenant/AppTenantController.java`；共 1 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/app-api/system/tenant/get-by-website` | `getTenantByWebsite` @33 | `@RequestParam("website") @Pattern(regexp = "^[a-zA-Z0-9.-]+(:\\d{1,5})?$", message = "网站域名格式不正确") String website` | `CommonResult<AppTenantRespVO>` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `TenantService.getTenantByWebsite` → TenantServiceImpl:262 | system_tenant(G) | `src/api/login/index.ts:70` |

#### yudao-module-infra

##### CodegenController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/CodegenController.java`；共 11 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/infra/codegen/db/table/list` | `getDatabaseTableList` @49 | `@RequestParam(value = "dataSourceConfigId") Long dataSourceConfigId, @RequestParam(value = "name", required = false) String name, @RequestParam(value = "comment", required = false) String comment` | `CommonResult<List<DatabaseTableRespVO>>` | RBAC (`@PreAuthorize`) | `CodegenService.getDatabaseTableList` → CodegenServiceImpl:301 | infra_codegen_table(G) | `src/api/infra/codegen/index.ts:135` |
| GET `/admin-api/infra/codegen/table/list` | `getCodegenTableList` @64 | `@RequestParam(value = "dataSourceConfigId") Long dataSourceConfigId` | `CommonResult<List<CodegenTableRespVO>>` | RBAC (`@PreAuthorize`) | `CodegenService.getCodegenTableList` → CodegenServiceImpl:241 | infra_codegen_table(G) | `src/api/infra/codegen/index.ts:100` |
| GET `/admin-api/infra/codegen/table/page` | `getCodegenTablePage` @73 | `@Valid CodegenTablePageReqVO pageReqVO` | `CommonResult<PageResult<CodegenTableRespVO>>` | RBAC (`@PreAuthorize`) | `CodegenService.getCodegenTablePage` → CodegenServiceImpl:246 | infra_codegen_table(G) | `src/api/infra/codegen/index.ts:105` |
| GET `/admin-api/infra/codegen/detail` | `getCodegenDetail` @81 | `@RequestParam("tableId") Long tableId` | `CommonResult<CodegenDetailRespVO>` | RBAC (`@PreAuthorize`) | `CodegenService.getCodegenTable` → CodegenServiceImpl:251；`CodegenService.getCodegenColumnListByTableId` → CodegenServiceImpl:256 | infra_codegen_column(G)、infra_codegen_table(G) | `src/api/infra/codegen/index.ts:110` |
| POST `/admin-api/infra/codegen/create-list` | `createCodegenList` @93 | `@Valid @RequestBody CodegenCreateListReqVO reqVO` | `CommonResult<List<Long>>` | RBAC (`@PreAuthorize`) | `CodegenService.createCodegenList` → CodegenServiceImpl:70 | 间接/外部/UNKNOWN | `src/api/infra/codegen/index.ts:140` |
| PUT `/admin-api/infra/codegen/update` | `updateCodegen` @100 | `@Valid @RequestBody CodegenUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `CodegenService.updateCodegen` → CodegenServiceImpl:131 | infra_codegen_column(G)、infra_codegen_table(G) | `src/api/infra/codegen/index.ts:115` |
| PUT `/admin-api/infra/codegen/sync-from-db` | `syncCodegenFromDB` @108 | `@RequestParam("tableId") Long tableId` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `CodegenService.syncCodegenFromDB` → CodegenServiceImpl:157 | infra_codegen_column(G)、infra_codegen_table(G) | `src/api/infra/codegen/index.ts:120` |
| DELETE `/admin-api/infra/codegen/delete` | `deleteCodegen` @117 | `@RequestParam("tableId") Long tableId` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `CodegenService.deleteCodegen` → CodegenServiceImpl:219 | infra_codegen_column(G)、infra_codegen_table(G) | `src/api/infra/codegen/index.ts:145` |
| DELETE `/admin-api/infra/codegen/delete-list` | `deleteCodegenList` @126 | `@RequestParam("tableIds") List<Long> tableIds` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `CodegenService.deleteCodegenList` → CodegenServiceImpl:233 | infra_codegen_column(G)、infra_codegen_table(G) | `src/api/infra/codegen/index.ts:150` |
| GET `/admin-api/infra/codegen/preview` | `previewCodegen` @135 | `@RequestParam("tableId") Long tableId` | `CommonResult<List<CodegenPreviewRespVO>>` | RBAC (`@PreAuthorize`) | `CodegenService.generationCodes` → CodegenServiceImpl:261 | infra_codegen_column(G)、infra_codegen_table(G)、infra_data_source_config(G) | `src/api/infra/codegen/index.ts:125` |
| GET `/admin-api/infra/codegen/download` | `downloadCodegen` @144 | `@RequestParam("tableId") Long tableId, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `CodegenService.generationCodes` → CodegenServiceImpl:261 | infra_codegen_column(G)、infra_codegen_table(G)、infra_data_source_config(G) | `src/api/infra/codegen/index.ts:130` |

##### ConfigController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/config/ConfigController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/config/create` | `createConfig` @41 | `@Valid @RequestBody ConfigSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `ConfigService.createConfig` → ConfigServiceImpl:33 | infra_config(G) | `src/api/infra/config/index.ts:32` |
| PUT `/admin-api/infra/config/update` | `updateConfig` @48 | `@Valid @RequestBody ConfigSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `ConfigService.updateConfig` → ConfigServiceImpl:45 | infra_config(G) | `src/api/infra/config/index.ts:37` |
| DELETE `/admin-api/infra/config/delete` | `deleteConfig` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `ConfigService.deleteConfig` → ConfigServiceImpl:57 | infra_config(G) | `src/api/infra/config/index.ts:42` |
| DELETE `/admin-api/infra/config/delete-list` | `deleteConfigList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `ConfigService.deleteConfigList` → ConfigServiceImpl:69 | infra_config(G) | `src/api/infra/config/index.ts:47` |
| GET `/admin-api/infra/config/get` | `getConfig` @74 | `@RequestParam("id") Long id` | `CommonResult<ConfigRespVO>` | RBAC (`@PreAuthorize`) | `ConfigService.getConfig` → ConfigServiceImpl:83 | infra_config(G) | `src/api/infra/config/index.ts:22` |
| GET `/admin-api/infra/config/get-value-by-key` | `getConfigKey` @82 | `@RequestParam("key") String key` | `CommonResult<String>` | 默认认证 / 无方法权限注解 | `ConfigService.getConfigByKey` → ConfigServiceImpl:88 | infra_config(G) | `src/api/infra/config/index.ts:27` |
| GET `/admin-api/infra/config/page` | `getConfigPage` @96 | `@Valid ConfigPageReqVO pageReqVO` | `CommonResult<PageResult<ConfigRespVO>>` | RBAC (`@PreAuthorize`) | `ConfigService.getConfigPage` → ConfigServiceImpl:93 | infra_config(G) | `src/api/infra/config/index.ts:17` |
| GET `/admin-api/infra/config/export-excel` | `exportConfig` @104 | `ConfigPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `ConfigService.getConfigPage` → ConfigServiceImpl:93 | infra_config(G) | `src/api/infra/config/index.ts:52` |

##### DataSourceConfigController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/db/DataSourceConfigController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/data-source-config/create` | `createDataSourceConfig` @31 | `@Valid @RequestBody DataSourceConfigSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `DataSourceConfigService.createDataSourceConfig` → DataSourceConfigServiceImpl:37 | infra_data_source_config(G) | `src/api/infra/dataSourceConfig/index.ts:14` |
| PUT `/admin-api/infra/data-source-config/update` | `updateDataSourceConfig` @38 | `@Valid @RequestBody DataSourceConfigSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DataSourceConfigService.updateDataSourceConfig` → DataSourceConfigServiceImpl:48 | infra_data_source_config(G) | `src/api/infra/dataSourceConfig/index.ts:19` |
| DELETE `/admin-api/infra/data-source-config/delete` | `deleteDataSourceConfig` @46 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DataSourceConfigService.deleteDataSourceConfig` → DataSourceConfigServiceImpl:59 | infra_data_source_config(G) | `src/api/infra/dataSourceConfig/index.ts:24` |
| DELETE `/admin-api/infra/data-source-config/delete-list` | `deleteDataSourceConfigList` @55 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `DataSourceConfigService.deleteDataSourceConfigList` → DataSourceConfigServiceImpl:67 | infra_data_source_config(G) | `src/api/infra/dataSourceConfig/index.ts:30` |
| GET `/admin-api/infra/data-source-config/get` | `getDataSourceConfig` @64 | `@RequestParam("id") Long id` | `CommonResult<DataSourceConfigRespVO>` | RBAC (`@PreAuthorize`) | `DataSourceConfigService.getDataSourceConfig` → DataSourceConfigServiceImpl:78 | infra_data_source_config(G) | `src/api/infra/dataSourceConfig/index.ts:37` |
| GET `/admin-api/infra/data-source-config/list` | `getDataSourceConfigList` @73 | — | `CommonResult<List<DataSourceConfigRespVO>>` | RBAC (`@PreAuthorize`) | `DataSourceConfigService.getDataSourceConfigList` → DataSourceConfigServiceImpl:88 | infra_data_source_config(G) | `src/api/infra/dataSourceConfig/index.ts:42` |

##### Demo01ContactController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo01/Demo01ContactController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/demo01-contact/create` | `createDemo01Contact` @39 | `@Valid @RequestBody Demo01ContactSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo01ContactService.createDemo01Contact` → Demo01ContactServiceImpl:32 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:28` |
| PUT `/admin-api/infra/demo01-contact/update` | `updateDemo01Contact` @46 | `@Valid @RequestBody Demo01ContactSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo01ContactService.updateDemo01Contact` → Demo01ContactServiceImpl:41 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:33` |
| DELETE `/admin-api/infra/demo01-contact/delete` | `deleteDemo01Contact` @54 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo01ContactService.deleteDemo01Contact` → Demo01ContactServiceImpl:50 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:38` |
| DELETE `/admin-api/infra/demo01-contact/delete-list` | `deleteDemo0iContactList` @63 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo01ContactService.deleteDemo0iContactList` → Demo01ContactServiceImpl:58 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:43` |
| GET `/admin-api/infra/demo01-contact/get` | `getDemo01Contact` @72 | `@RequestParam("id") Long id` | `CommonResult<Demo01ContactRespVO>` | RBAC (`@PreAuthorize`) | `Demo01ContactService.getDemo01Contact` → Demo01ContactServiceImpl:79 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:23` |
| GET `/admin-api/infra/demo01-contact/page` | `getDemo01ContactPage` @81 | `@Valid Demo01ContactPageReqVO pageReqVO` | `CommonResult<PageResult<Demo01ContactRespVO>>` | RBAC (`@PreAuthorize`) | `Demo01ContactService.getDemo01ContactPage` → Demo01ContactServiceImpl:84 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:18` |
| GET `/admin-api/infra/demo01-contact/export-excel` | `exportDemo01ContactExcel` @89 | `@Valid Demo01ContactPageReqVO pageReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `Demo01ContactService.getDemo01ContactPage` → Demo01ContactServiceImpl:84 | yudao_demo01_contact(A) | `src/api/infra/demo/demo01/index.ts:48` |

##### Demo02CategoryController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo02/Demo02CategoryController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/demo02-category/create` | `createDemo02Category` @37 | `@Valid @RequestBody Demo02CategorySaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo02CategoryService.createDemo02Category` → Demo02CategoryServiceImpl:31 | yudao_demo02_category(A) | `src/api/infra/demo/demo02/index.ts:21` |
| PUT `/admin-api/infra/demo02-category/update` | `updateDemo02Category` @44 | `@Valid @RequestBody Demo02CategorySaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo02CategoryService.updateDemo02Category` → Demo02CategoryServiceImpl:45 | yudao_demo02_category(A) | `src/api/infra/demo/demo02/index.ts:26` |
| DELETE `/admin-api/infra/demo02-category/delete` | `deleteDemo02Category` @52 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo02CategoryService.deleteDemo02Category` → Demo02CategoryServiceImpl:59 | yudao_demo02_category(A) | `src/api/infra/demo/demo02/index.ts:31` |
| GET `/admin-api/infra/demo02-category/get` | `getDemo02Category` @61 | `@RequestParam("id") Long id` | `CommonResult<Demo02CategoryRespVO>` | RBAC (`@PreAuthorize`) | `Demo02CategoryService.getDemo02Category` → Demo02CategoryServiceImpl:125 | yudao_demo02_category(A) | `src/api/infra/demo/demo02/index.ts:16` |
| GET `/admin-api/infra/demo02-category/list` | `getDemo02CategoryList` @70 | `@Valid Demo02CategoryListReqVO listReqVO` | `CommonResult<List<Demo02CategoryRespVO>>` | RBAC (`@PreAuthorize`) | `Demo02CategoryService.getDemo02CategoryList` → Demo02CategoryServiceImpl:130 | yudao_demo02_category(A) | `src/api/infra/demo/demo02/index.ts:11` |
| GET `/admin-api/infra/demo02-category/export-excel` | `exportDemo02CategoryExcel` @78 | `@Valid Demo02CategoryListReqVO listReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `Demo02CategoryService.getDemo02CategoryList` → Demo02CategoryServiceImpl:130 | yudao_demo02_category(A) | `src/api/infra/demo/demo02/index.ts:36` |

##### Demo03StudentErpController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/erp/Demo03StudentErpController.java`；共 19 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/demo03-student-erp/create` | `createDemo03Student` @41 | `@Valid @RequestBody Demo03StudentErpSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.createDemo03Student` → Demo03StudentErpServiceImpl:42 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:42` |
| PUT `/admin-api/infra/demo03-student-erp/update` | `updateDemo03Student` @48 | `@Valid @RequestBody Demo03StudentErpSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.updateDemo03Student` → Demo03StudentErpServiceImpl:51 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:47` |
| DELETE `/admin-api/infra/demo03-student-erp/delete` | `deleteDemo03Student` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.deleteDemo03Student` → Demo03StudentErpServiceImpl:61 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:52` |
| DELETE `/admin-api/infra/demo03-student-erp/delete-list` | `deleteDemo03StudentList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.deleteDemo03StudentList` → Demo03StudentErpServiceImpl:74 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:58` |
| GET `/admin-api/infra/demo03-student-erp/get` | `getDemo03Student` @74 | `@RequestParam("id") Long id` | `CommonResult<Demo03StudentErpRespVO>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03Student` → Demo03StudentErpServiceImpl:99 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:37` |
| GET `/admin-api/infra/demo03-student-erp/page` | `getDemo03StudentPage` @83 | `@Valid Demo03StudentErpPageReqVO pageReqVO` | `CommonResult<PageResult<Demo03StudentErpRespVO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03StudentPage` → Demo03StudentErpServiceImpl:104 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:32` |
| GET `/admin-api/infra/demo03-student-erp/export-excel` | `exportDemo03StudentExcel` @91 | `@Valid Demo03StudentErpPageReqVO pageReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03StudentPage` → Demo03StudentErpServiceImpl:104 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/erp/index.ts:64` |
| GET `/admin-api/infra/demo03-student-erp/demo03-course/page` | `getDemo03CoursePage` @106 | `PageParam pageReqVO, @RequestParam("studentId") Long studentId` | `CommonResult<PageResult<Demo03CourseDO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03CoursePage` → Demo03StudentErpServiceImpl:111 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/erp/index.ts:71` |
| POST `/admin-api/infra/demo03-student-erp/demo03-course/create` | `createDemo03Course` @115 | `@Valid @RequestBody Demo03CourseDO demo03Course` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.createDemo03Course` → Demo03StudentErpServiceImpl:116 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/erp/index.ts:75` |
| PUT `/admin-api/infra/demo03-student-erp/demo03-course/update` | `updateDemo03Course` @122 | `@Valid @RequestBody Demo03CourseDO demo03Course` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.updateDemo03Course` → Demo03StudentErpServiceImpl:122 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/erp/index.ts:80` |
| DELETE `/admin-api/infra/demo03-student-erp/demo03-course/delete` | `deleteDemo03Course` @130 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.deleteDemo03Course` → Demo03StudentErpServiceImpl:131 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/erp/index.ts:85` |
| DELETE `/admin-api/infra/demo03-student-erp/demo03-course/delete-list` | `deleteDemo03CourseList` @139 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.deleteDemo03CourseList` → Demo03StudentErpServiceImpl:137 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/erp/index.ts:91` |
| GET `/admin-api/infra/demo03-student-erp/demo03-course/get` | `getDemo03Course` @148 | `@RequestParam("id") Long id` | `CommonResult<Demo03CourseDO>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03Course` → Demo03StudentErpServiceImpl:143 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/erp/index.ts:97` |
| GET `/admin-api/infra/demo03-student-erp/demo03-grade/page` | `getDemo03GradePage` @158 | `PageParam pageReqVO, @RequestParam("studentId") Long studentId` | `CommonResult<PageResult<Demo03GradeDO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03GradePage` → Demo03StudentErpServiceImpl:164 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/erp/index.ts:104` |
| POST `/admin-api/infra/demo03-student-erp/demo03-grade/create` | `createDemo03Grade` @167 | `@Valid @RequestBody Demo03GradeDO demo03Grade` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.createDemo03Grade` → Demo03StudentErpServiceImpl:169 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/erp/index.ts:108` |
| PUT `/admin-api/infra/demo03-student-erp/demo03-grade/update` | `updateDemo03Grade` @174 | `@Valid @RequestBody Demo03GradeDO demo03Grade` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.updateDemo03Grade` → Demo03StudentErpServiceImpl:180 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/erp/index.ts:113` |
| DELETE `/admin-api/infra/demo03-student-erp/demo03-grade/delete` | `deleteDemo03Grade` @182 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.deleteDemo03Grade` → Demo03StudentErpServiceImpl:189 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/erp/index.ts:118` |
| DELETE `/admin-api/infra/demo03-student-erp/demo03-grade/delete-list` | `deleteDemo03GradeList` @191 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.deleteDemo03GradeList` → Demo03StudentErpServiceImpl:195 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/erp/index.ts:124` |
| GET `/admin-api/infra/demo03-student-erp/demo03-grade/get` | `getDemo03Grade` @200 | `@RequestParam("id") Long id` | `CommonResult<Demo03GradeDO>` | RBAC (`@PreAuthorize`) | `Demo03StudentErpService.getDemo03Grade` → Demo03StudentErpServiceImpl:201 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/erp/index.ts:130` |

##### Demo03StudentInnerController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/inner/Demo03StudentInnerController.java`；共 9 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/demo03-student-inner/create` | `createDemo03Student` @41 | `@Valid @RequestBody Demo03StudentInnerSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.createDemo03Student` → Demo03StudentInnerServiceImpl:45 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:44` |
| PUT `/admin-api/infra/demo03-student-inner/update` | `updateDemo03Student` @48 | `@Valid @RequestBody Demo03StudentInnerSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.updateDemo03Student` → Demo03StudentInnerServiceImpl:59 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:49` |
| DELETE `/admin-api/infra/demo03-student-inner/delete` | `deleteDemo03Student` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.deleteDemo03Student` → Demo03StudentInnerServiceImpl:73 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:54` |
| DELETE `/admin-api/infra/demo03-student-inner/delete-list` | `deleteDemo03StudentList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.deleteDemo03StudentList` → Demo03StudentInnerServiceImpl:86 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:60` |
| GET `/admin-api/infra/demo03-student-inner/get` | `getDemo03Student` @74 | `@RequestParam("id") Long id` | `CommonResult<Demo03StudentInnerRespVO>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.getDemo03Student` → Demo03StudentInnerServiceImpl:111 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:39` |
| GET `/admin-api/infra/demo03-student-inner/page` | `getDemo03StudentPage` @83 | `@Valid Demo03StudentInnerPageReqVO pageReqVO` | `CommonResult<PageResult<Demo03StudentInnerRespVO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.getDemo03StudentPage` → Demo03StudentInnerServiceImpl:116 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:34` |
| GET `/admin-api/infra/demo03-student-inner/export-excel` | `exportDemo03StudentExcel` @91 | `@Valid Demo03StudentInnerPageReqVO pageReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.getDemo03StudentPage` → Demo03StudentInnerServiceImpl:116 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/inner/index.ts:66` |
| GET `/admin-api/infra/demo03-student-inner/demo03-course/list-by-student-id` | `getDemo03CourseListByStudentId` @106 | `@RequestParam("studentId") Long studentId` | `CommonResult<List<Demo03CourseDO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.getDemo03CourseListByStudentId` → Demo03StudentInnerServiceImpl:123 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/inner/index.ts:74` |
| GET `/admin-api/infra/demo03-student-inner/demo03-grade/get-by-student-id` | `getDemo03GradeByStudentId` @116 | `@RequestParam("studentId") Long studentId` | `CommonResult<Demo03GradeDO>` | RBAC (`@PreAuthorize`) | `Demo03StudentInnerService.getDemo03GradeByStudentId` → Demo03StudentInnerServiceImpl:166 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/inner/index.ts:83` |

##### Demo03StudentNormalController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/normal/Demo03StudentNormalController.java`；共 9 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/demo03-student-normal/create` | `createDemo03Student` @41 | `@Valid @RequestBody Demo03StudentNormalSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.createDemo03Student` → Demo03StudentNormalServiceImpl:45 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:44` |
| PUT `/admin-api/infra/demo03-student-normal/update` | `updateDemo03Student` @48 | `@Valid @RequestBody Demo03StudentNormalSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.updateDemo03Student` → Demo03StudentNormalServiceImpl:59 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:49` |
| DELETE `/admin-api/infra/demo03-student-normal/delete` | `deleteDemo03Student` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.deleteDemo03Student` → Demo03StudentNormalServiceImpl:73 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:54` |
| DELETE `/admin-api/infra/demo03-student-normal/delete-list` | `deleteDemo03StudentList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.deleteDemo03StudentList` → Demo03StudentNormalServiceImpl:86 | yudao_demo03_course(A)、yudao_demo03_grade(A)、yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:60` |
| GET `/admin-api/infra/demo03-student-normal/get` | `getDemo03Student` @74 | `@RequestParam("id") Long id` | `CommonResult<Demo03StudentNormalRespVO>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.getDemo03Student` → Demo03StudentNormalServiceImpl:111 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:39` |
| GET `/admin-api/infra/demo03-student-normal/page` | `getDemo03StudentPage` @83 | `@Valid Demo03StudentNormalPageReqVO pageReqVO` | `CommonResult<PageResult<Demo03StudentNormalRespVO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.getDemo03StudentPage` → Demo03StudentNormalServiceImpl:116 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:34` |
| GET `/admin-api/infra/demo03-student-normal/export-excel` | `exportDemo03StudentExcel` @91 | `@Valid Demo03StudentNormalPageReqVO pageReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.getDemo03StudentPage` → Demo03StudentNormalServiceImpl:116 | yudao_demo03_student(A) | `src/api/infra/demo/demo03/normal/index.ts:66` |
| GET `/admin-api/infra/demo03-student-normal/demo03-course/list-by-student-id` | `getDemo03CourseListByStudentId` @106 | `@RequestParam("studentId") Long studentId` | `CommonResult<List<Demo03CourseDO>>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.getDemo03CourseListByStudentId` → Demo03StudentNormalServiceImpl:123 | yudao_demo03_course(A) | `src/api/infra/demo/demo03/normal/index.ts:74` |
| GET `/admin-api/infra/demo03-student-normal/demo03-grade/get-by-student-id` | `getDemo03GradeByStudentId` @116 | `@RequestParam("studentId") Long studentId` | `CommonResult<Demo03GradeDO>` | RBAC (`@PreAuthorize`) | `Demo03StudentNormalService.getDemo03GradeByStudentId` → Demo03StudentNormalServiceImpl:166 | yudao_demo03_grade(A) | `src/api/infra/demo/demo03/normal/index.ts:83` |

##### FileConfigController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/FileConfigController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/file-config/create` | `createFileConfig` @33 | `@Valid @RequestBody FileConfigSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `FileConfigService.createFileConfig` → FileConfigServiceImpl:79 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:48` |
| PUT `/admin-api/infra/file-config/update` | `updateFileConfig` @40 | `@Valid @RequestBody FileConfigSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `FileConfigService.updateFileConfig` → FileConfigServiceImpl:88 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:53` |
| PUT `/admin-api/infra/file-config/update-master` | `updateFileConfigMaster` @48 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `FileConfigService.updateFileConfigMaster` → FileConfigServiceImpl:102 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:43` |
| DELETE `/admin-api/infra/file-config/delete` | `deleteFileConfig` @56 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `FileConfigService.deleteFileConfig` → FileConfigServiceImpl:126 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:58` |
| DELETE `/admin-api/infra/file-config/delete-list` | `deleteFileConfigList` @65 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `FileConfigService.deleteFileConfigList` → FileConfigServiceImpl:140 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:63` |
| GET `/admin-api/infra/file-config/get` | `getFileConfig` @74 | `@RequestParam("id") Long id` | `CommonResult<FileConfigRespVO>` | RBAC (`@PreAuthorize`) | `FileConfigService.getFileConfig` → FileConfigServiceImpl:180 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:38` |
| GET `/admin-api/infra/file-config/page` | `getFileConfigPage` @83 | `@Valid FileConfigPageReqVO pageVO` | `CommonResult<PageResult<FileConfigRespVO>>` | RBAC (`@PreAuthorize`) | `FileConfigService.getFileConfigPage` → FileConfigServiceImpl:185 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:33` |
| GET `/admin-api/infra/file-config/test` | `testFileConfig` @91 | `@RequestParam("id") Long id` | `CommonResult<String>` | RBAC (`@PreAuthorize`) | `FileConfigService.testFileConfig` → FileConfigServiceImpl:190 | infra_file_config(G) | `src/api/infra/fileConfig/index.ts:68` |

##### FileController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/FileController.java`；共 8 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/file/upload` | `uploadFile` @46 | `@Valid FileUploadReqVO uploadReqVO` | `CommonResult<String>` | 默认认证 / 无方法权限注解 | `FileService.createFile` → FileServiceImpl:115, FileServiceImpl:147, FileServiceImpl:302 | infra_file(G) | `src/api/infra/file/index.ts:45` |
| GET `/admin-api/infra/file/presigned-url` | `getFilePresignedUrl` @59 | `@RequestParam("name") String name, @RequestParam(value = "directory", required = false) String directory` | `CommonResult<FilePresignedUrlRespVO>` | 默认认证 / 无方法权限注解 | `FileService.presignPutUrl` → FileServiceImpl:272 | 间接/外部/UNKNOWN | `src/api/infra/file/index.ts:33` |
| POST `/admin-api/infra/file/create` | `createFile` @71 | `@Valid @RequestBody FileCreateReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `FileService.createFile` → FileServiceImpl:115, FileServiceImpl:147, FileServiceImpl:302 | infra_file(G) | `src/api/infra/file/index.ts:40` |
| GET `/admin-api/infra/file/get` | `getFile` @77 | `@RequestParam("id") Long id` | `CommonResult<FileRespVO>` | RBAC (`@PreAuthorize`) | `FileService.getFile` → FileServiceImpl:342 | infra_file(G) | 未匹配字面 URL（不等于无调用） |
| DELETE `/admin-api/infra/file/delete` | `deleteFile` @85 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `FileService.deleteFile` → FileServiceImpl:347 | infra_file(G) | `src/api/infra/file/index.ts:22` |
| DELETE `/admin-api/infra/file/delete-list` | `deleteFileList` @94 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `FileService.deleteFileList` → FileServiceImpl:364 | infra_file(G) | `src/api/infra/file/index.ts:27` |
| GET `/admin-api/infra/file/{configId}/get/**` | `getFileContent` @103 | `HttpServletRequest request, HttpServletResponse response, @PathVariable("configId") Long configId` | `void` | 公开声明 (`@PermitAll`)；显式租户上下文例外 | `FileService.getFileStream` → FileServiceImpl:401；`FileService.getFileByConfigIdAndPath` → FileServiceImpl:413 | infra_file(G) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/infra/file/page` | `getFilePage` @134 | `@Valid FilePageReqVO pageVO` | `CommonResult<PageResult<FileRespVO>>` | RBAC (`@PreAuthorize`) | `FileService.getFilePage` → FileServiceImpl:109 | infra_file(G) | `src/api/infra/file/index.ts:17` |

##### JobController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/JobController.java`；共 11 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/admin-api/infra/job/create` | `createJob` @44 | `@Valid @RequestBody JobSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC (`@PreAuthorize`) | `JobService.createJob` → JobServiceImpl:47 | infra_job(G) | `src/api/infra/job/index.ts:28` |
| PUT `/admin-api/infra/job/update` | `updateJob` @52 | `@Valid @RequestBody JobSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `JobService.updateJob` → JobServiceImpl:73 | infra_job(G) | `src/api/infra/job/index.ts:33` |
| PUT `/admin-api/infra/job/update-status` | `updateJobStatus` @61 | `@RequestParam(value = "id") Long id, @RequestParam("status") Integer status` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `JobService.updateJobStatus` → JobServiceImpl:108 | infra_job(G) | `src/api/infra/job/index.ts:57` |
| DELETE `/admin-api/infra/job/delete` | `deleteJob` @74 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `JobService.deleteJob` → JobServiceImpl:162 | infra_job(G) | `src/api/infra/job/index.ts:38` |
| DELETE `/admin-api/infra/job/delete-list` | `deleteJobList` @84 | `@RequestParam("ids") List<Long> ids` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `JobService.deleteJobList` → JobServiceImpl:174 | infra_job(G) | `src/api/infra/job/index.ts:43` |
| PUT `/admin-api/infra/job/trigger` | `triggerJob` @94 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `JobService.triggerJob` → JobServiceImpl:132 | infra_job(G) | `src/api/infra/job/index.ts:62` |
| POST `/admin-api/infra/job/sync` | `syncJob` @103 | — | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `JobService.syncJob` → JobServiceImpl:142 | infra_job(G) | `src/api/infra/job/index.ts:72` |
| GET `/admin-api/infra/job/get` | `getJob` @111 | `@RequestParam("id") Long id` | `CommonResult<JobRespVO>` | RBAC (`@PreAuthorize`) | `JobService.getJob` → JobServiceImpl:200 | infra_job(G) | `src/api/infra/job/index.ts:23` |
| GET `/admin-api/infra/job/page` | `getJobPage` @120 | `@Valid JobPageReqVO pageVO` | `CommonResult<PageResult<JobRespVO>>` | RBAC (`@PreAuthorize`) | `JobService.getJobPage` → JobServiceImpl:205 | infra_job(G) | `src/api/infra/job/index.ts:18` |
| GET `/admin-api/infra/job/export-excel` | `exportJobExcel` @128 | `@Valid JobPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `JobService.getJobPage` → JobServiceImpl:205 | infra_job(G) | `src/api/infra/job/index.ts:48` |
| GET `/admin-api/infra/job/get_next_times` | `getJobNextTimes` @141 | `@RequestParam("id") Long id, @RequestParam(value = "count", required = false, defaultValue = "5") Integer count` | `CommonResult<List<LocalDateTime>>` | RBAC (`@PreAuthorize`) | `JobService.getJob` → JobServiceImpl:200 | infra_job(G) | `src/api/infra/job/index.ts:67` |

##### JobLogController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/JobLogController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/infra/job-log/get` | `getJobLog` @41 | `@RequestParam("id") Long id` | `CommonResult<JobLogRespVO>` | RBAC (`@PreAuthorize`) | `JobLogService.getJobLog` → JobLogServiceImpl:71 | infra_job_log(G) | `src/api/infra/jobLog/index.ts:25` |
| GET `/admin-api/infra/job-log/page` | `getJobLogPage` @50 | `@Valid JobLogPageReqVO pageVO` | `CommonResult<PageResult<JobLogRespVO>>` | RBAC (`@PreAuthorize`) | `JobLogService.getJobLogPage` → JobLogServiceImpl:76 | infra_job_log(G) | `src/api/infra/jobLog/index.ts:20` |
| GET `/admin-api/infra/job-log/export-excel` | `exportJobLogExcel` @58 | `@Valid JobLogPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `JobLogService.getJobLogPage` → JobLogServiceImpl:76 | infra_job_log(G) | `src/api/infra/jobLog/index.ts:31` |

##### ApiAccessLogController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/logger/ApiAccessLogController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/infra/api-access-log/get` | `getApiAccessLog` @41 | `@RequestParam("id") Long id` | `CommonResult<ApiAccessLogRespVO>` | RBAC (`@PreAuthorize`) | `ApiAccessLogService.getApiAccessLog` → ApiAccessLogServiceImpl:49 | infra_api_access_log(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/infra/api-access-log/page` | `getApiAccessLogPage` @50 | `@Valid ApiAccessLogPageReqVO pageReqVO` | `CommonResult<PageResult<ApiAccessLogRespVO>>` | RBAC (`@PreAuthorize`) | `ApiAccessLogService.getApiAccessLogPage` → ApiAccessLogServiceImpl:54 | infra_api_access_log(A) | `src/api/infra/apiAccessLog/index.ts:28` |
| GET `/admin-api/infra/api-access-log/export-excel` | `exportApiAccessLogExcel` @58 | `@Valid ApiAccessLogPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `ApiAccessLogService.getApiAccessLogPage` → ApiAccessLogServiceImpl:54 | infra_api_access_log(A) | `src/api/infra/apiAccessLog/index.ts:33` |

##### ApiErrorLogController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/logger/ApiErrorLogController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PUT `/admin-api/infra/api-error-log/update-status` | `updateApiErrorLogProcess` @40 | `@RequestParam("id") Long id, @RequestParam("processStatus") Integer processStatus` | `CommonResult<Boolean>` | RBAC (`@PreAuthorize`) | `ApiErrorLogService.updateApiErrorLogProcess` → ApiErrorLogServiceImpl:67 | infra_api_error_log(A) | `src/api/infra/apiErrorLog/index.ts:38` |
| GET `/admin-api/infra/api-error-log/get` | `getApiErrorLog` @53 | `@RequestParam("id") Long id` | `CommonResult<ApiErrorLogRespVO>` | RBAC (`@PreAuthorize`) | `ApiErrorLogService.getApiErrorLog` → ApiErrorLogServiceImpl:62 | infra_api_error_log(A) | 未匹配字面 URL（不等于无调用） |
| GET `/admin-api/infra/api-error-log/page` | `getApiErrorLogPage` @62 | `@Valid ApiErrorLogPageReqVO pageReqVO` | `CommonResult<PageResult<ApiErrorLogRespVO>>` | RBAC (`@PreAuthorize`) | `ApiErrorLogService.getApiErrorLogPage` → ApiErrorLogServiceImpl:57 | infra_api_error_log(A) | `src/api/infra/apiErrorLog/index.ts:32` |
| GET `/admin-api/infra/api-error-log/export-excel` | `exportApiErrorLogExcel` @70 | `@Valid ApiErrorLogPageReqVO exportReqVO, HttpServletResponse response` | `void` | RBAC (`@PreAuthorize`) | `ApiErrorLogService.getApiErrorLogPage` → ApiErrorLogServiceImpl:57 | infra_api_error_log(A) | `src/api/infra/apiErrorLog/index.ts:45` |

##### RedisController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/redis/RedisController.java`；共 1 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/infra/redis/get-monitor-info` | `getRedisMonitorInfo` @29 | — | `CommonResult<RedisMonitorRespVO>` | RBAC (`@PreAuthorize`) | `StringRedisTemplate.execute` | 间接/外部/UNKNOWN | `src/api/infra/redis/index.ts:7` |

##### SseController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/sse/SseController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET `/admin-api/infra/sse/get-config` | `getSseConfig` @59 | — | `CommonResult<SseConfigRespVO>` | 默认认证 / 无方法权限注解 | `SseProperties.getPath`；`SseProperties.getHeartbeatInterval`；`SseProperties.getRetryInterval` | 间接/外部/UNKNOWN | `src/api/infra/sse/index.ts:18` |
| POST `/admin-api/infra/sse/send-demo` | `sendDemoMessage` @73 | `@Valid @RequestBody SseDemoSendReqVO reqVO` | `CommonResult<String>` | RBAC (`@PreAuthorize`) | `SseMessageSender.send` | 间接/外部/UNKNOWN | `src/api/infra/sse/index.ts:23` |

##### AppFileController

来源：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/app/file/AppFileController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 表策略（直接/有限传递） | 前端 API 同路径字面证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST `/app-api/infra/file/upload` | `uploadFile` @34 | `@Valid AppFileUploadReqVO uploadReqVO` | `CommonResult<String>` | 默认认证 / 无方法权限注解 | `FileService.createFile` → FileServiceImpl:115, FileServiceImpl:147, FileServiceImpl:302 | infra_file(G) | `src/api/infra/file/index.ts:45` |
| GET `/app-api/infra/file/presigned-url` | `getFilePresignedUrl` @47 | `@RequestParam("name") String name, @RequestParam(value = "directory", required = false) String directory` | `CommonResult<FilePresignedUrlRespVO>` | 默认认证 / 无方法权限注解 | `FileService.presignPutUrl` → FileServiceImpl:272 | 间接/外部/UNKNOWN | `src/api/infra/file/index.ts:33` |
| POST `/app-api/infra/file/create` | `createFile` @59 | `@Valid @RequestBody FileCreateReqVO createReqVO` | `CommonResult<Long>` | 默认认证 / 无方法权限注解 | `FileService.createFile` → FileServiceImpl:115, FileServiceImpl:147, FileServiceImpl:302 | infra_file(G) | `src/api/infra/file/index.ts:40` |

### 4.4 实现类与组件定位索引

第 4.3 节有实现类:行号的完整路径如下；接口/组件调用没有解析到本范围实现时，仅记录 Controller 源码中真实调用，具体实现及运行时 Bean UNKNOWN。

- AiAgentServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/agent/AiAgentServiceImpl.java`
- AiAsrServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/asr/AiAsrServiceImpl.java`
- AiDramaAssetService：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetService.java`
- AiDramaAssetServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaAssetServiceImpl.java`
- AiDramaCanvasServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaCanvasServiceImpl.java`
- AiDramaProjectServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaProjectServiceImpl.java`
- AiDramaScriptServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaScriptServiceImpl.java`
- AiDramaStoryboardService：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaStoryboardService.java`
- AiDramaStoryboardServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaStoryboardServiceImpl.java`
- AiDramaTaskServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/drama/AiDramaTaskServiceImpl.java`
- AiImageServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/image/AiImageServiceImpl.java`
- AiMindMapServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/mindmap/AiMindMapServiceImpl.java`
- AiMusicServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/music/AiMusicServiceImpl.java`
- AiOcrServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/ocr/AiOcrServiceImpl.java`
- AiPptServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/ppt/AiPptServiceImpl.java`
- AiSpeechServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/speech/AiSpeechServiceImpl.java`
- AiVideoServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/video/AiVideoServiceImpl.java`
- AiWriteServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/creation/write/AiWriteServiceImpl.java`
- AiKnowledgeChunkServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeChunkServiceImpl.java`
- AiKnowledgeDocumentImageServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentImageServiceImpl.java`
- AiKnowledgeDocumentService：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentService.java`
- AiKnowledgeDocumentServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeDocumentServiceImpl.java`
- AiKnowledgeServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/AiKnowledgeServiceImpl.java`
- AiKnowledgeIndexServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/index/AiKnowledgeIndexServiceImpl.java`
- AiKnowledgeSearchServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/knowledge/search/AiKnowledgeSearchServiceImpl.java`
- AiMcpServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/AiMcpServiceImpl.java`
- AiAgentMemoryServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/memory/AiAgentMemoryServiceImpl.java`
- AiModelProviderServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelProviderServiceImpl.java`
- AiModelService：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelService.java`
- AiModelServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiModelServiceImpl.java`
- AiToolServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/model/AiToolServiceImpl.java`
- AiRequestLogServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/requestlog/AiRequestLogServiceImpl.java`
- AiSessionMessageServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionMessageServiceImpl.java`
- AiSessionServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/session/AiSessionServiceImpl.java`
- AiSkillFileServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/skill/AiSkillFileServiceImpl.java`
- AiSkillServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/skill/AiSkillServiceImpl.java`
- AiUsageServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/usage/AiUsageServiceImpl.java`
- AiWorkflowServiceImpl：`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/workflow/AiWorkflowServiceImpl.java`
- FileApi：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/api/file/FileApi.java`
- SseSenderApi：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/api/sse/SseSenderApi.java`
- WebSocketSenderApi：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/api/websocket/WebSocketSenderApi.java`
- CodegenServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/codegen/CodegenServiceImpl.java`
- ConfigServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/config/ConfigServiceImpl.java`
- DataSourceConfigServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/db/DataSourceConfigServiceImpl.java`
- Demo01ContactServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo01/Demo01ContactServiceImpl.java`
- Demo02CategoryServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo02/Demo02CategoryServiceImpl.java`
- Demo03StudentErpServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/erp/Demo03StudentErpServiceImpl.java`
- Demo03StudentInnerServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/inner/Demo03StudentInnerServiceImpl.java`
- Demo03StudentNormalServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/demo/demo03/normal/Demo03StudentNormalServiceImpl.java`
- FileConfigServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/FileConfigServiceImpl.java`
- FileServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/FileServiceImpl.java`
- JobLogServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/job/JobLogServiceImpl.java`
- JobServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/job/JobServiceImpl.java`
- ApiAccessLogServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/logger/ApiAccessLogServiceImpl.java`
- ApiErrorLogServiceImpl：`yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/logger/ApiErrorLogServiceImpl.java`
- SocialClientApiImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/api/social/SocialClientApiImpl.java`
- AdminUserApi：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/api/user/AdminUserApi.java`
- AdminAuthQrcodeServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/auth/AdminAuthQrcodeServiceImpl.java`
- AdminAuthServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/auth/AdminAuthServiceImpl.java`
- DeptService：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dept/DeptService.java`
- DeptServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dept/DeptServiceImpl.java`
- PostServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dept/PostServiceImpl.java`
- DictDataServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dict/DictDataServiceImpl.java`
- DictTypeServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/dict/DictTypeServiceImpl.java`
- LoginLogServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/LoginLogServiceImpl.java`
- OperateLogServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/OperateLogServiceImpl.java`
- MailAccountServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailAccountServiceImpl.java`
- MailLogServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailLogServiceImpl.java`
- MailSendService：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailSendService.java`
- MailTemplateServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/mail/MailTemplateServiceImpl.java`
- NoticeServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notice/NoticeServiceImpl.java`
- NotifyMessageServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notify/NotifyMessageServiceImpl.java`
- NotifySendServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notify/NotifySendServiceImpl.java`
- NotifyTemplateServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/notify/NotifyTemplateServiceImpl.java`
- OAuth2ApproveServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2ApproveServiceImpl.java`
- OAuth2ClientService：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2ClientService.java`
- OAuth2ClientServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2ClientServiceImpl.java`
- OAuth2GrantServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2GrantServiceImpl.java`
- OAuth2TokenServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceImpl.java`
- MenuServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/MenuServiceImpl.java`
- PermissionService：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionService.java`
- PermissionServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/PermissionServiceImpl.java`
- RoleServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/RoleServiceImpl.java`
- SmsChannelServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsChannelServiceImpl.java`
- SmsLogServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsLogServiceImpl.java`
- SmsSendServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsSendServiceImpl.java`
- SmsTemplateServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/sms/SmsTemplateServiceImpl.java`
- SocialClientServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/social/SocialClientServiceImpl.java`
- SocialUserServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/social/SocialUserServiceImpl.java`
- TenantPackageServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantPackageServiceImpl.java`
- TenantServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/tenant/TenantServiceImpl.java`
- AdminUserServiceImpl：`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/user/AdminUserServiceImpl.java`

## 5. VO 结构索引

下面展开第 4.3 节签名中出现的可定位 VO/DTO/BO，以及它们的父级类型与直接引用的同范围结构；字段是 Java 声明名与类型，不能保证 JSON 字段、日期格式、实际必填、默认、校验和嵌套序列化完全一致。请求约束应以 VO 的注解、Service 校验和框架配置为准。框架 `PageParam`/`PageResult` 见上文；跨模块 DTO 等未定位者列为 UNKNOWN。

- AiAgentMemoryPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/memory/vo/AiAgentMemoryPageReqVO.java`：`agentId` Long；`userId` Long。
- AiAgentMemoryRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/memory/vo/AiAgentMemoryRespVO.java`：`id` Long；`agentId` Long；`agentName` String；`userId` Long；`userNickname` String；`content` String；`lastMessageId` Long；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiAgentMemoryUpdateMyReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/memory/vo/AiAgentMemoryUpdateMyReqVO.java`：`agentId` Long；`content` String。
- AiAgentMemoryUpdateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/memory/vo/AiAgentMemoryUpdateReqVO.java`：`id` Long；`content` String。
- AiAgentDraftGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/vo/AiAgentDraftGenerateReqVO.java`：`description` String；`modelId` Long。
- AiAgentDraftRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/vo/AiAgentDraftRespVO.java`：`name` String；`description` String；`welcomeMessage` String；`presetQuestions` List<String>；`systemPrompt` String。
- AiAgentPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/vo/AiAgentPageReqVO.java`：`name` String；`status` Integer；`category` Integer；`publicStatus` Boolean；`userId` Long。
- AiAgentRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/vo/AiAgentRespVO.java`：`id` Long；`code` String；`name` String；`description` String；`avatar` String；`category` Integer；`sort` Integer；`userId` Long；`publicStatus` Boolean；`status` Integer；`systemPrompt` String；`providerId` Long；`providerName` String；`modelId` Long；`modelName` String；`temperature` Double；`maxTokens` Integer；`welcomeMessage` String；`presetQuestions` List<String>；`skillEnabled` Boolean；`skillIds` List<Long>；`mcpEnabled` Boolean；`mcpIds` List<Long>；`knowledgeEnabled` Boolean；`knowledgeBaseIds` List<Long>；`webSearchEnabled` Boolean；`memoryEnabled` Boolean；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiAgentSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/vo/AiAgentSaveReqVO.java`：`id` Long；`name` String；`description` String；`avatar` String；`category` Integer；`sort` Integer；`systemPrompt` String；`providerId` Long；`modelId` Long；`temperature` Double；`maxTokens` Integer；`welcomeMessage` String；`presetQuestions` List<String>；`skillEnabled` Boolean；`skillIds` List<Long>；`mcpEnabled` Boolean；`mcpIds` List<Long>；`knowledgeEnabled` Boolean；`knowledgeBaseIds` List<Long>；`webSearchEnabled` Boolean；`memoryEnabled` Boolean。
- AiAgentUpdateStatusReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/agent/vo/AiAgentUpdateStatusReqVO.java`：`id` Long；`status` Integer。
- AiAsrPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/asr/vo/AiAsrPageReqVO.java`：`userId` Long；`platform` String；`status` Integer；`fileName` String；`createTime` LocalDateTime[]。
- AiAsrRecognizeReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/asr/vo/AiAsrRecognizeReqVO.java`：`modelId` Long；`fileUrl` String。
- AiAsrRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/asr/vo/AiAsrRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`modelId` Long；`modelName` String；`platform` String；`model` String；`fileName` String；`audioUrl` String；`status` Integer；`originalText` String；`errorMessage` String；`duration` Integer；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiDramaImageGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/AiDramaImageGenerateReqVO.java`：`id` Long；`modelId` Long。
- AiDramaAudioCreateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/audio/AiDramaAudioCreateReqVO.java`：`projectId` Long；`characterId` Long；`type` Integer；`name` String；`fileUrl` String；`duration` Double；`storyboardIds` List<Long>。
- AiDramaAudioGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/audio/AiDramaAudioGenerateReqVO.java`：`projectId` Long；`characterId` Long；`modelId` Long；`voice` String；`text` String；`speed` Double。
- AiDramaAudioMusicReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/audio/AiDramaAudioMusicReqVO.java`：`projectId` Long；`musicId` Long；`storyboardIds` List<Long>。
- AiDramaAudioRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/audio/AiDramaAudioRespVO.java`：`id` Long；`projectId` Long；`characterId` Long；`type` Integer；`name` String；`text` String；`voice` String；`storyboardId` Long；`duration` Double；`fileUrl` String；`storyboardIds` List<Long>；`volume` Double；`startOffset` Double；`musicId` Long；`createTime` LocalDateTime。
- AiDramaAudioUpdateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/audio/AiDramaAudioUpdateReqVO.java`：`id` Long；`name` String；`storyboardIds` List<Long>；`volume` Double；`startOffset` Double。
- AiDramaAppearanceRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/character/AiDramaAppearanceRespVO.java`：`id` Long；`characterId` Long；`appearanceIndex` Integer；`changeReason` String；`description` String；`referenceImageUrl` String；`imageUrls` List<String>；`imageDescriptions` List<String>；`selectedIndex` Integer；`previousImageUrls` List<String>；`modelId` Long；`status` Integer；`errorMessage` String；`updateTime` LocalDateTime。
- AiDramaAppearanceSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/character/AiDramaAppearanceSaveReqVO.java`：`id` Long；`characterId` Long；`changeReason` String；`description` String；`referenceImageUrl` String；`selectedIndex` Integer。
- AiDramaCharacterRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/character/AiDramaCharacterRespVO.java`：`id` Long；`projectId` Long；`name` String；`aliases` String；`roleLevel` String；`sex` Integer；`ageRange` String；`personalityTags` List<String>；`costumeTier` Integer；`description` String；`prompt` String；`referenceImageUrl` String；`voiceDescription` String；`sampleText` String；`sampleAudioId` Long；`appearances` List<AiDramaAppearanceRespVO>；`audios` List<AiDramaAudioRespVO>。
- AiDramaCharacterSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/character/AiDramaCharacterSaveReqVO.java`：`id` Long；`projectId` Long；`name` String；`aliases` String；`roleLevel` String；`sex` Integer；`ageRange` String；`personalityTags` List<String>；`costumeTier` Integer；`description` String；`prompt` String；`referenceImageUrl` String；`voiceDescription` String；`sampleText` String。
- AiDramaLocationRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/location/AiDramaLocationRespVO.java`：`id` Long；`projectId` Long；`name` String；`description` String；`crowd` Boolean；`crowdDescription` String；`availableSlots` List<String>；`descriptions` List<String>；`referenceImageUrl` String；`imageUrls` List<String>；`imageDescriptions` List<String>；`selectedIndex` Integer；`previousImageUrls` List<String>；`modelId` Long；`status` Integer；`errorMessage` String；`updateTime` LocalDateTime。
- AiDramaLocationSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/location/AiDramaLocationSaveReqVO.java`：`id` Long；`projectId` Long；`name` String；`description` String；`crowd` Boolean；`crowdDescription` String；`availableSlots` List<String>；`descriptions` List<String>；`referenceImageUrl` String；`selectedIndex` Integer。
- AiDramaMotionReferenceCreateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/motion/AiDramaMotionReferenceCreateReqVO.java`：`projectId` Long；`name` String；`fileUrl` String。
- AiDramaMotionReferenceRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/motion/AiDramaMotionReferenceRespVO.java`：`id` Long；`projectId` Long；`name` String；`fileUrl` String；`duration` Double；`createTime` LocalDateTime。
- AiDramaVisualAssetRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/visualAsset/AiDramaVisualAssetRespVO.java`：`id` Long；`projectId` Long；`storyboardId` Long；`parentId` Long；`kind` Integer；`title` String；`prompt` String；`referenceImages` AiDramaVisualAssetDO.ReferenceImages；`imageUrl` String；`modelId` Long；`model` String；`status` Integer；`errorMessage` String；`updateTime` LocalDateTime。
- AiDramaVisualAssetSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/asset/visualAsset/AiDramaVisualAssetSaveReqVO.java`：`id` Long；`projectId` Long；`title` String；`prompt` String；`referenceImageUrl` String；`shotNumbers` List<Integer>。
- AiDramaCanvasRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/canvas/AiDramaCanvasRespVO.java`：`revision` Long；`document` Map<String, Object>。
- AiDramaCanvasSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/canvas/AiDramaCanvasSaveReqVO.java`：`projectId` Long；`revision` Long；`document` Map<String, Object>。
- AiDramaDirectorRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/canvas/AiDramaDirectorRespVO.java`：`revision` Long；`document` Map<String, Object>。
- AiDramaDirectorSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/canvas/AiDramaDirectorSaveReqVO.java`：`projectId` Long；`nodeId` String；`revision` Long；`document` Map<String, Object>。
- AiDramaComposeReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaComposeReqVO.java`：`projectId` Long；`storyboardIds` List<Long>；`aspectRatio` String；`transitionType` Integer；`transitionDuration` Double；`narrationAudioId` Long；`watermarkText` String。
- AiDramaProjectDetailRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectDetailRespVO.java`：`project` AiDramaProjectRespVO；`script` AiDramaScriptRespVO；`characters` List<AiDramaCharacterRespVO>；`locations` List<AiDramaLocationRespVO>；`visualAssets` List<AiDramaVisualAssetRespVO>；`audios` List<AiDramaAudioRespVO>；`motionReferences` List<AiDramaMotionReferenceRespVO>；`storyboards` List<AiDramaStoryboardRespVO>。
- AiDramaProjectMyPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectMyPageReqVO.java`：`name` String；`status` Integer；`composeStatus` Integer；`publicStatus` Boolean。
- AiDramaProjectPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectPageReqVO.java`：`userId` Long；`name` String；`status` Integer；`composeStatus` Integer；`publicStatus` Boolean；`aspectRatio` String；`createTime` LocalDateTime[]。
- AiDramaProjectPublicPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectPublicPageReqVO.java`：`keyword` String；`aspectRatio` String；`durationType` Integer。
- AiDramaProjectRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`name` String；`description` String；`idea` String；`style` Integer；`aestheticSkillId` Long；`directorSkillId` Long；`storyboardSkillIds` List<Long>；`status` Integer；`publicStatus` Boolean；`composeAspectRatio` String；`composeTransitionType` Integer；`composeTransitionDurationSeconds` Double；`composeStatus` Integer；`composeProgress` Integer；`composeFileUrl` String；`composeDuration` Double；`composeStoryboardCount` Integer；`composeErrorMessage` String；`composeFinishTime` LocalDateTime；`composeStale` Boolean；`composeStaleReason` String；`storyboardCount` Integer；`storyboardSuccessCount` Integer；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiDramaProjectSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectSaveReqVO.java`：`id` Long；`name` String；`description` String；`idea` String；`style` Integer；`aestheticSkillId` Long；`directorSkillId` Long；`storyboardSkillIds` List<Long>；`composeAspectRatio` String。
- AiDramaProjectUpdatePublicReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaProjectUpdatePublicReqVO.java`：`id` Long；`publicStatus` Boolean。
- AiDramaPublicRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/project/AiDramaPublicRespVO.java`：`id` Long；`name` String；`style` Integer；`aspectRatio` String；`composeFileUrl` String；`composeDuration` Double；`storyboardCount` Integer；`userId` Long；`userNickname` String；`owner` Boolean；`updateTime` LocalDateTime；`outline` String；`characters` List<Cast>。
- AiDramaChatReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaChatReqVO.java`：`projectId` Long；`modelId` Long。
- AiDramaChatStreamReqVO extends `AiDramaChatReqVO` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaChatStreamReqVO.java`：`type` Integer；`note` String。
- AiDramaScriptCreateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaScriptCreateReqVO.java`：`name` String；`description` String；`idea` String；`style` Integer；`aestheticSkillId` Long；`directorSkillId` Long；`storyboardSkillIds` List<Long>；`composeAspectRatio` String；`modelId` Long。
- AiDramaScriptCreateRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaScriptCreateRespVO.java`：`content` String；`projectId` Long。
- AiDramaScriptPolishReqVO extends `AiDramaChatReqVO` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaScriptPolishReqVO.java`：`note` String。
- AiDramaScriptRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaScriptRespVO.java`：`id` Long；`projectId` Long；`title` String；`tone` String；`outline` String；`content` String；`source` Integer；`creationMode` Integer；`sourceMaterial` String；`worldbuilding` String；`revisionNote` String；`createTime` LocalDateTime。
- AiDramaScriptUpdateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/script/AiDramaScriptUpdateReqVO.java`：`id` Long；`projectId` Long；`title` String；`tone` String；`outline` String；`content` String；`creationMode` Integer；`sourceMaterial` String；`worldbuilding` String；`revisionNote` String。
- AiDramaStoryboardFrameBatchReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardFrameBatchReqVO.java`：`projectId` Long；`modelId` Long；`startSceneNo` Integer；`endSceneNo` Integer。
- AiDramaStoryboardFrameReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardFrameReqVO.java`：`id` Long；`modelId` Long；`revisePrompt` String。
- AiDramaStoryboardImportReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardImportReqVO.java`：`projectId` Long；`scriptId` Long；`storyboards` List<AiDramaStoryboardSaveReqVO>。
- AiDramaStoryboardImportVideoReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardImportVideoReqVO.java`：`id` Long；`fileUrl` String。
- AiDramaStoryboardRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardRespVO.java`：`id` Long；`projectId` Long；`scriptId` Long；`sceneNo` Integer；`title` String；`sourceText` String；`sceneText` String；`sceneType` Integer；`shotType` String；`cameraMove` String；`duration` Integer；`photographyRules` Map<String, Object>；`actingNotes` List<AiDramaStoryboardDO.ActingNote>；`imagePrompt` String；`videoPrompt` String；`dialogues` List<AiDramaStoryboardDO.Dialogue>；`characters` List<AiDramaStoryboardDO.CharacterRef>；`locationId` Long；`visualAssetIds` List<Long>；`continuity` AiDramaStoryboardDO.Continuity；`taskId` String；`videoStatus` Integer；`videoUrl` String；`lastFrameUrl` String；`videoModelId` Long；`videoModel` String；`videoResolution` String；`errorMessage` String；`planWarnings` List<String>；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiDramaStoryboardSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardSaveReqVO.java`：`id` Long；`projectId` Long；`scriptId` Long；`sceneNo` Integer；`title` String；`sourceText` String；`sceneText` String；`sceneType` Integer；`shotType` String；`cameraMove` String；`duration` Integer；`photographyRules` Map<String, Object>；`actingNotes` List<AiDramaStoryboardDO.ActingNote>；`imagePrompt` String；`videoPrompt` String；`dialogues` List<AiDramaStoryboardDO.Dialogue>；`characters` List<AiDramaStoryboardDO.CharacterRef>；`locationId` Long；`visualAssetIds` List<Long>；`continuity` AiDramaStoryboardDO.Continuity；`videoModelId` Long；`videoResolution` String。
- AiDramaStoryboardSpeakerReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardSpeakerReqVO.java`：`id` Long；`characterIds` List<Long>。
- AiDramaStoryboardVideoReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardVideoReqVO.java`：`id` Long；`modelId` Long；`scriptId` Long；`resolution` String；`requestId` String。
- AiDramaStoryboardVoiceRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaStoryboardVoiceRespVO.java`：`explicit` Boolean；`speakers` List<Speaker>；`referenceAudios` List<ReferenceAudio>。
- AiDramaVideoSubmissionResolveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaVideoSubmissionResolveReqVO.java`：`id` Long；`taskId` String。
- AiDramaVideoSubmissionRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/storyboard/AiDramaVideoSubmissionRespVO.java`：`id` Long；`requestId` String；`storyboardId` Long；`parametersHash` String；`modelId` Long；`model` String；`taskId` String；`status` Integer；`videoUrl` String；`lastFrameUrl` String；`errorMessage` String；`previousVideo` AiDramaVideoSubmissionDO.VideoSnapshot；`createTime` LocalDateTime。
- AiDramaTaskActionReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/task/AiDramaTaskActionReqVO.java`：`type` Integer；`id` Long。
- AiDramaTaskPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/task/AiDramaTaskPageReqVO.java`：`type` Integer；`status` Integer；`userId` Long；`projectId` Long；`modelId` Long；`updateTime` LocalDateTime[]。
- AiDramaTaskRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/drama/vo/task/AiDramaTaskRespVO.java`：`type` Integer；`id` Long；`projectId` Long；`projectName` String；`userId` Long；`userNickname` String；`title` String；`status` Integer；`errorMessage` String；`prompt` String；`modelId` Long；`taskId` String；`resultUrl` String；`timeout` Boolean；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiImageDrawReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/AiImageDrawReqVO.java`：`modelId` Long；`prompt` String；`negativePrompt` String；`referenceImageUrls` List<String>；`width` Integer；`height` Integer；`sizeLevel` String；`aspectRatio` String；`quality` String；`seed` Long；`steps` Integer；`cfgScale` Double；`sampler` String；`stylePreset` String；`clipGuidancePreset` String。
- AiImageOptimizePromptReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/AiImageOptimizePromptReqVO.java`：`prompt` String。
- AiImagePageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/AiImagePageReqVO.java`：`userId` Long；`platform` String；`mode` Integer；`prompt` String；`status` Integer；`publicStatus` Boolean；`createTime` LocalDateTime[]。
- AiImagePublicPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/AiImagePublicPageReqVO.java`：无直接字段或为特殊声明（见原文件）。
- AiImageRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/AiImageRespVO.java`：`id` Long；`userId` Long；`platform` String；`mode` Integer；`modelId` Long；`model` String；`providerId` Long；`prompt` String；`negativePrompt` String；`inputImages` List<AiImageDO.InputImage>；`width` Integer；`height` Integer；`status` Integer；`progress` Integer；`publicStatus` Boolean；`picUrl` String；`errorMessage` String；`options` AiImageDO.Options；`midjourneyOptions` AiImageDO.MidjourneyOptions；`seedreamOptions` AiImageDO.SeedreamOptions；`taskId` String；`parentId` Long；`finishTime` LocalDateTime；`createTime` LocalDateTime；`children` List<AiImageRespVO>。
- AiImageUpdateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/AiImageUpdateReqVO.java`：`id` Long；`publicStatus` Boolean。
- AiMidjourneyActionReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/midjourney/AiMidjourneyActionReqVO.java`：`id` Long；`customId` String。
- AiMidjourneyBlendReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/midjourney/AiMidjourneyBlendReqVO.java`：`modelId` Long；`imageUrls` List<String>；`dimensions` String。
- AiMidjourneyImagineReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/midjourney/AiMidjourneyImagineReqVO.java`：`modelId` Long；`mode` Integer；`prompt` String；`negativePrompt` String；`version` String；`aspectRatio` String；`quality` Double；`stylize` Integer；`chaos` Integer；`seed` Long；`tile` Boolean；`raw` Boolean；`hd` Boolean；`referenceImageUrls` List<String>；`imageWeight` Double；`crefUrl` String；`characterWeight` Integer；`srefUrl` String；`styleWeight` Integer；`styleVersion` Integer。
- AiMidjourneyModalReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/midjourney/AiMidjourneyModalReqVO.java`：`id` Long；`prompt` String；`maskUrl` String。
- AiMidjourneySwapFaceReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/image/vo/midjourney/AiMidjourneySwapFaceReqVO.java`：`modelId` Long；`sourceUrl` String；`targetUrl` String。
- AiMindMapGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/mindmap/vo/AiMindMapGenerateReqVO.java`：`prompt` String；`modelId` Long。
- AiMindMapGenerateRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/mindmap/vo/AiMindMapGenerateRespVO.java`：`id` Long；`content` String；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long。
- AiMindMapPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/mindmap/vo/AiMindMapPageReqVO.java`：`userId` Long；`prompt` String；`createTime` LocalDateTime[]。
- AiMindMapRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/mindmap/vo/AiMindMapRespVO.java`：`id` Long；`userId` Long；`prompt` String；`generatedContent` String；`platform` String；`model` String；`errorMessage` String；`requestId` String；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`createTime` LocalDateTime。
- AiMusicConcatReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicConcatReqVO.java`：`id` Long。
- AiMusicExtendReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicExtendReqVO.java`：`id` Long；`extendSeconds` Integer；`lyric` String；`tags` String；`title` String。
- AiMusicGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicGenerateReqVO.java`：`generateMode` Integer；`modelId` Long；`prompt` String；`lyric` String；`tags` String；`title` String；`makeInstrumental` Boolean。
- AiMusicLyricReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicLyricReqVO.java`：`prompt` String。
- AiMusicLyricRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicLyricRespVO.java`：`title` String；`lyric` String。
- AiMusicPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicPageReqVO.java`：`userId` Long；`title` String；`status` Integer；`generateMode` Integer；`publicStatus` Boolean；`keyword` String；`createTime` LocalDateTime[]。
- AiMusicPublicPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicPublicPageReqVO.java`：`title` String。
- AiMusicRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`generateMode` Integer；`platform` String；`modelId` Long；`model` String；`providerId` Long；`providerName` String；`title` String；`prompt` String；`lyric` String；`tags` String；`makeInstrumental` Boolean；`refMusicId` Long；`extendSeconds` Integer；`coverUrl` String；`audioUrl` String；`videoUrl` String；`duration` Double；`status` Integer；`progress` Integer；`errorMessage` String；`publicStatus` Boolean；`playCount` Integer；`taskId` String；`clipId` String；`finishTime` LocalDateTime；`createTime` LocalDateTime。
- AiMusicUpdateMyReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicUpdateMyReqVO.java`：`id` Long；`title` String；`coverUrl` String。
- AiMusicUpdateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicUpdateReqVO.java`：`id` Long；`publicStatus` Boolean。
- AiMusicUploadReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/music/vo/AiMusicUploadReqVO.java`：`modelId` Long；`fileUrl` String；`title` String。
- AiOcrPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ocr/vo/AiOcrPageReqVO.java`：`userId` Long；`platform` String；`status` Integer；`fileName` String；`createTime` LocalDateTime[]。
- AiOcrRecognizeReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ocr/vo/AiOcrRecognizeReqVO.java`：`modelId` Long；`fileUrl` String。
- AiOcrRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ocr/vo/AiOcrRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`modelId` Long；`modelName` String；`platform` String；`model` String；`fileName` String；`imageUrl` String；`status` Integer；`originalText` String；`errorMessage` String；`duration` Integer；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiPptGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ppt/vo/AiPptGenerateReqVO.java`：`source` Integer；`content` String；`fileUrl` String；`prompt` String；`mode` Integer；`language` String；`pageCount` Integer；`imageModelId` Long。
- AiPptPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ppt/vo/AiPptPageReqVO.java`：`userId` Long；`title` String；`status` Integer；`createTime` LocalDateTime[]。
- AiPptRedrawReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ppt/vo/AiPptRedrawReqVO.java`：`id` Long；`slideIndex` Integer；`prompt` String。
- AiPptRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ppt/vo/AiPptRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`title` String；`source` Integer；`content` String；`fileUrl` String；`prompt` String；`mode` Integer；`language` String；`pageCount` Integer；`chatModelId` Long；`imageModelId` Long；`slides` List<Slide>；`coverUrl` String；`slideCount` Integer；`finishCount` Integer；`status` Integer；`errorMessage` String；`finishTime` LocalDateTime；`createTime` LocalDateTime。
- AiPptSlideImageReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/ppt/vo/AiPptSlideImageReqVO.java`：`id` Long；`slideIndex` Integer；`imageUrl` String。
- AiSpeechGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/speech/vo/AiSpeechGenerateReqVO.java`：`modelId` Long；`inputText` String；`voice` String；`format` String；`speed` Double。
- AiSpeechPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/speech/vo/AiSpeechPageReqVO.java`：`userId` Long；`platform` String；`status` Integer；`inputText` String；`createTime` LocalDateTime[]。
- AiSpeechRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/speech/vo/AiSpeechRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`modelId` Long；`platform` String；`model` String；`inputText` String；`voice` String；`format` String；`speed` Double；`status` Integer；`audioUrl` String；`audioSize` Integer；`errorMessage` String；`createTime` LocalDateTime；`finishTime` LocalDateTime。
- AiVideoGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/vo/AiVideoGenerateReqVO.java`：`type` Integer；`mode` String；`modelId` Long；`prompt` String；`resolution` String；`ratio` String；`duration` Integer；`options` AiVideoDO.Options；`inputUrls` Map<String, List<String>>。
- AiVideoMyPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/vo/AiVideoMyPageReqVO.java`：`type` Integer。
- AiVideoPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/vo/AiVideoPageReqVO.java`：`userId` Long；`type` Integer；`platform` String；`status` Integer；`publicStatus` Boolean；`prompt` String；`createTime` LocalDateTime[]。
- AiVideoPublicPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/vo/AiVideoPublicPageReqVO.java`：`type` Integer；`prompt` String。
- AiVideoRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/vo/AiVideoRespVO.java`：`id` Long；`userId` Long；`userNickname` String；`type` Integer；`mode` String；`platform` String；`modelId` Long；`model` String；`providerId` Long；`providerName` String；`prompt` String；`resolution` String；`ratio` String；`duration` Integer；`options` AiVideoDO.Options；`inputUrls` Map<String, List<String>>；`status` Integer；`progress` Integer；`taskId` String；`errorMessage` String；`finishTime` LocalDateTime；`videoUrl` String；`coverUrl` String；`publicStatus` Boolean；`createTime` LocalDateTime。
- AiVideoUpdateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/video/vo/AiVideoUpdateReqVO.java`：`id` Long；`publicStatus` Boolean。
- AiWriteGenerateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/write/vo/AiWriteGenerateReqVO.java`：`type` Integer；`modelId` Long；`prompt` String；`originalContent` String；`length` Integer；`format` Integer；`tone` Integer；`language` Integer；`sceneParams` SceneParams。
- AiWriteGenerateRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/write/vo/AiWriteGenerateRespVO.java`：`id` Long；`content` String；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long。
- AiWritePageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/write/vo/AiWritePageReqVO.java`：`userId` Long；`type` Integer；`platform` String；`createTime` LocalDateTime[]。
- AiWriteRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/creation/write/vo/AiWriteRespVO.java`：`id` Long；`userId` Long；`type` Integer；`platform` String；`model` String；`prompt` String；`generatedContent` String；`originalContent` String；`length` Integer；`format` Integer；`tone` Integer；`language` Integer；`sceneParams` AiWriteGenerateReqVO.SceneParams；`errorMessage` String；`requestId` String；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`createTime` LocalDateTime。
- AiKnowledgeChunkPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkPageReqVO.java`：`id` Long；`documentId` Long；`content` String；`status` Integer。
- AiKnowledgeChunkRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkRespVO.java`：`id` Long；`knowledgeId` Long；`documentId` Long；`documentName` String；`vectorId` String；`content` String；`contentLength` Integer；`tokens` Integer；`retrievalCount` Integer；`status` Integer；`sort` Integer；`paragraphIndex` Integer；`source` Integer；`contentHash` String；`createTime` LocalDateTime。
- AiKnowledgeChunkSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkSaveReqVO.java`：`id` Long；`documentId` Long；`content` String。
- AiKnowledgeChunkSearchReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkSearchReqVO.java`：`knowledgeId` Long；`content` String；`searchConfig` AiKnowledgeSaveReqVO.SearchConfig；`rerankModelId` Long；`retrievalMode` String。
- AiKnowledgeChunkSearchRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkSearchRespVO.java`：`mode` String；`degraded` Boolean；`degradeReasons` List<String>；`effective` Effective；`diagnostics` Diagnostics；`list` List<Item>。
- AiKnowledgeChunkSplitEstimateRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkSplitEstimateRespVO.java`：`estimatedModelCalls` Integer。
- AiKnowledgeChunkSplitReqVO extends `AiKnowledgeChunkRuleReqVO` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkSplitReqVO.java`：`knowledgeId` Long；`url` String；`fileType` String。
- AiKnowledgeChunkUpdateStatusReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/chunk/AiKnowledgeChunkUpdateStatusReqVO.java`：`id` Long；`status` Integer。
- AiKnowledgeChunkRuleReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeChunkRuleReqVO.java`：`chunkStrategy` Integer；`chunkMaxTokens` Integer；`chunkOverlapTokens` Integer；`delimiter` String；`chunkRegex` String；`chunkModelId` Long。
- AiKnowledgeDocumentCreateListReqVO extends `AiKnowledgeChunkRuleReqVO` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentCreateListReqVO.java`：`knowledgeId` Long；`expectedDedupStrategy` Integer；`expectedDedupAction` Integer；`list` List<Document>。
- AiKnowledgeDocumentCreateListRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentCreateListRespVO.java`：`ids` List<Long>；`items` List<Item>。
- AiKnowledgeDocumentCreateReqVO extends `AiKnowledgeChunkRuleReqVO` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentCreateReqVO.java`：`knowledgeId` Long；`name` String；`url` String；`source` Integer；`fileType` String；`fileSize` Long。
- AiKnowledgeDocumentImportPreviewReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentImportPreviewReqVO.java`：`knowledgeId` Long；`list` List<Document>。
- AiKnowledgeDocumentImportPreviewRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentImportPreviewRespVO.java`：`name` String；`url` String；`result` Integer；`duplicated` Boolean；`duplicateType` Integer；`matchedDocumentId` Long；`matchedDocumentName` String；`contentHash` String；`parseError` String；`dedupStrategy` Integer；`dedupAction` Integer；`message` String。
- AiKnowledgeDocumentPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentPageReqVO.java`：`knowledgeId` Long；`name` String；`processStatus` Integer。
- AiKnowledgeDocumentPreviewRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentPreviewRespVO.java`：`id` Long；`name` String；`url` String；`fileType` String；`type` String；`content` String；`mdContent` String；`mdSource` String；`mdEmptyReason` String；`summary` Summary。
- AiKnowledgeDocumentProcessRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentProcessRespVO.java`：`id` Long；`processStatus` Integer；`processErrorMessage` String；`processDuration` Long；`chunkCount` Integer；`imageCount` Integer。
- AiKnowledgeDocumentRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentRespVO.java`：`id` Long；`knowledgeId` Long；`name` String；`url` String；`fileType` String；`fileSize` Long；`source` Integer；`processStatus` Integer；`processErrorMessage` String；`processDuration` Long；`chunkCount` Integer；`imageCount` Integer；`pageCount` Integer；`elementCount` Integer；`tableCount` Integer；`contentLength` Integer；`tokens` Integer；`retrievalCount` Integer；`contentHash` String；`chunkStrategy` Integer；`chunkMaxTokens` Integer；`chunkOverlapTokens` Integer；`delimiter` String；`chunkRegex` String；`chunkModelId` Long；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiKnowledgeDocumentUpdateReqVO extends `AiKnowledgeChunkRuleReqVO` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/document/AiKnowledgeDocumentUpdateReqVO.java`：`id` Long；`name` String。
- AiKnowledgeDocumentImageRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/image/AiKnowledgeDocumentImageRespVO.java`：`id` Long；`knowledgeId` Long；`documentId` Long；`sort` Integer；`pageNo` Integer；`caption` String；`figureNo` String；`figureTitle` String；`sectionTitle` String；`chunkId` Long；`ocrText` String；`url` String。
- AiKnowledgePageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/knowledge/AiKnowledgePageReqVO.java`：`name` String；`status` Integer；`createTime` LocalDateTime[]；`publicStatus` Boolean；`userId` Long。
- AiKnowledgeRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/knowledge/AiKnowledgeRespVO.java`：`id` Long；`name` String；`description` String；`avatar` String；`userId` Long；`ownerName` String；`publicStatus` Boolean；`status` Integer；`embeddingModelId` Long；`embeddingModel` String；`embeddingModelName` String；`rerankModelId` Long；`rerankModel` String；`ocrModelId` Long；`retrievalMode` String；`searchIndexStatus` Integer；`searchConfig` AiKnowledgeDO.SearchConfig；`parseConfig` AiKnowledgeDO.ParseConfig；`dedupConfig` AiKnowledgeDO.DedupConfig；`documentCount` Integer；`chunkCount` Integer；`agentNames` List<String>；`agentCount` Integer；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiKnowledgeSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/knowledge/AiKnowledgeSaveReqVO.java`：`id` Long；`name` String；`description` String；`avatar` String；`embeddingModelId` Long；`rerankModelId` Long；`ocrModelId` Long；`retrievalMode` String；`status` Integer；`searchConfig` SearchConfig；`parseConfig` ParseConfig；`dedupConfig` DedupConfig。
- AiKnowledgeUpdateSearchConfigReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/vo/knowledge/AiKnowledgeUpdateSearchConfigReqVO.java`：`id` Long；`searchConfig` AiKnowledgeSaveReqVO.SearchConfig；`rerankModelId` Long。
- AiMcpConnectRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/vo/AiMcpConnectRespVO.java`：`connectable` Boolean；`serverName` String；`serverVersion` String；`instructions` String；`toolCount` Integer；`elapsedMs` Long；`message` String；`tools` List<Tool>。
- AiMcpPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/vo/AiMcpPageReqVO.java`：`name` String；`status` Integer；`publicStatus` Boolean；`userId` Long。
- AiMcpRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/vo/AiMcpRespVO.java`：`id` Long；`name` String；`transport` String；`url` String；`headers` Map<String, String>；`config` String；`status` Integer；`description` String；`requestTimeoutMs` Long；`allowedTools` List<String>；`snapshotTools` List<AiMcpDO.Tool>；`userId` Long；`publicStatus` Boolean；`agentNames` List<String>；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiMcpSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/vo/AiMcpSaveReqVO.java`：`id` Long；`name` String；`transport` String；`url` String；`headers` Map<String, String>；`config` String；`status` Integer；`description` String；`requestTimeoutMs` Long；`allowedTools` List<String>。
- AiMcpTestReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/mcp/vo/AiMcpTestReqVO.java`：`transport` String；`url` String；`headers` Map<String, String>；`config` String；`requestTimeoutMs` Long。
- AiModelPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/model/AiModelPageReqVO.java`：`name` String；`model` String；`platform` String；`providerId` Long；`type` Integer。
- AiModelRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/model/AiModelRespVO.java`：`id` Long；`providerId` Long；`name` String；`description` String；`iconUrl` String；`model` String；`platform` String；`type` Integer；`sort` Integer；`status` Integer；`temperature` Double；`maxTokens` Integer；`inputModalities` List<String>；`reasoningConfig` AiModelSaveReqVO.ReasoningConfig；`createTime` LocalDateTime。
- AiModelSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/model/AiModelSaveReqVO.java`：`id` Long；`providerId` Long；`name` String；`description` String；`iconUrl` String；`model` String；`platform` String；`type` Integer；`sort` Integer；`status` Integer；`temperature` Double；`maxTokens` Integer；`inputModalities` List<String>；`reasoningConfig` ReasoningConfig。
- AiModelTestRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/model/AiModelTestRespVO.java`：`success` Boolean；`type` Integer；`message` String；`elapsedMs` Long；`dimension` Integer。
- AiModelProviderConnectRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/provider/AiModelProviderConnectRespVO.java`：`connectable` Boolean；`httpCode` Integer；`message` String；`elapsedMs` Long。
- AiModelProviderImportModelsReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/provider/AiModelProviderImportModelsReqVO.java`：`providerId` Long；`models` List<String>。
- AiModelProviderPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/provider/AiModelProviderPageReqVO.java`：`name` String；`platform` String；`status` Integer。
- AiModelProviderRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/provider/AiModelProviderRespVO.java`：`id` Long；`name` String；`apiKey` String；`platform` String；`url` String；`status` Integer；`headers` Map<String, String>；`remark` String；`avatar` String；`createTime` LocalDateTime。
- AiModelProviderSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/provider/AiModelProviderSaveReqVO.java`：`id` Long；`name` String；`apiKey` String；`platform` String；`url` String；`status` Integer；`headers` Map<String, String>；`remark` String；`avatar` String。
- AiToolPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/tool/AiToolPageReqVO.java`：`name` String；`description` String；`status` Integer；`createTime` LocalDateTime[]。
- AiToolRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/tool/AiToolRespVO.java`：`id` Long；`name` String；`description` String；`status` Integer；`createTime` LocalDateTime。
- AiToolSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/model/vo/tool/AiToolSaveReqVO.java`：`id` Long；`name` String；`description` String；`status` Integer。
- AiRequestLogPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/requestlog/vo/AiRequestLogPageReqVO.java`：`requestId` String；`userId` Long；`bizType` Integer；`agentId` Long；`sessionId` Long；`platform` String；`modelId` Long；`model` String；`status` Integer；`beginTime` LocalDateTime[]。
- AiRequestLogRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/requestlog/vo/AiRequestLogRespVO.java`：`id` Long；`requestId` String；`userId` Long；`userNickname` String；`bizType` Integer；`bizId` Long；`agentId` Long；`sessionId` Long；`platform` String；`modelId` Long；`model` String；`status` Integer；`errorMessage` String；`beginTime` LocalDateTime；`endTime` LocalDateTime；`duration` Long；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`responseMetadata` Map<String, Object>；`createTime` LocalDateTime。
- AiRequestLogStatisticsRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/requestlog/vo/AiRequestLogStatisticsRespVO.java`：`requestCount` Long；`successCount` Long；`failCount` Long；`cancelCount` Long；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`knownUsageCount` Long；`unknownUsageCount` Long。
- AiSessionMessagePageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/message/AiSessionMessagePageReqVO.java`：`sessionId` Long。
- AiSessionMessageRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/message/AiSessionMessageRespVO.java`：`id` Long；`sessionId` Long；`role` String；`parts` List<AiSessionMessageDO.Part>；`status` Integer；`modelId` Long；`model` String；`requestId` String；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`attachments` List<Attachment>；`chunks` List<AiToolContext.ChunkRef>；`webSearchPages` List<AiWebSearchResponse.WebPage>；`createTime` LocalDateTime。
- AiSessionMessageSendReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/message/AiSessionMessageSendReqVO.java`：`sessionId` Long；`content` String；`webSearch` Boolean；`attachmentUrls` List<String>；`reasoningLevel` String。
- AiSessionCreateMyReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/session/AiSessionCreateMyReqVO.java`：`agentId` Long。
- AiSessionPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/session/AiSessionPageReqVO.java`：`agentId` Long；`title` String；`userId` Long；`createTime` LocalDateTime[]。
- AiSessionRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/session/AiSessionRespVO.java`：`id` Long；`agentId` Long；`agentName` String；`agentAvatar` String；`userId` Long；`userNickname` String；`title` String；`pinned` Boolean；`pinnedTime` LocalDateTime；`modelId` Long；`modelName` String；`messageCount` Long；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiSessionUpdateModelReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/session/AiSessionUpdateModelReqVO.java`：`id` Long；`modelId` Long。
- AiSessionUpdateMyReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/session/vo/session/AiSessionUpdateMyReqVO.java`：`id` Long；`title` String；`pinned` Boolean。
- AiSkillFileContentReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/file/AiSkillFileContentReqVO.java`：`id` Long；`content` String。
- AiSkillFileCreateReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/file/AiSkillFileCreateReqVO.java`：`skillId` Long；`parentId` Long；`name` String；`type` Integer。
- AiSkillFileMoveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/file/AiSkillFileMoveReqVO.java`：`id` Long；`parentId` Long。
- AiSkillFileRenameReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/file/AiSkillFileRenameReqVO.java`：`id` Long；`name` String。
- AiSkillFileRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/file/AiSkillFileRespVO.java`：`id` Long；`skillId` Long；`parentId` Long；`name` String；`type` Integer；`fileType` String；`content` String；`fileSize` Integer；`locked` Boolean；`sort` Integer；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- AiSkillDraftOptimizeReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/skill/AiSkillDraftOptimizeReqVO.java`：`skillId` Long；`requirement` String；`content` String。
- AiSkillDraftReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/skill/AiSkillDraftReqVO.java`：`skillId` Long；`requirement` String。
- AiSkillPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/skill/AiSkillPageReqVO.java`：`name` String；`status` Integer；`publicStatus` Boolean；`userId` Long。
- AiSkillRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/skill/AiSkillRespVO.java`：`id` Long；`name` String；`description` String；`version` String；`status` Integer；`userId` Long；`publicStatus` Boolean；`createTime` LocalDateTime；`updateTime` LocalDateTime；`fileCount` Integer；`agentNames` List<String>。
- AiSkillSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/skill/vo/skill/AiSkillSaveReqVO.java`：`id` Long；`name` String；`description` String；`version` String；`status` Integer。
- AiUsageDetailRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/vo/AiUsageDetailRespVO.java`：`userId` Long；`userNickname` String；`agentId` Long；`agentName` String；`modelId` Long；`modelName` String；`date` String；`sessionCount` Long；`messageCount` Long；`requestCount` Long；`failCount` Long；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`avgDuration` Long；`cacheHitRate` BigDecimal；`cacheCoveredRequestCount` Long；`cacheEligibleRequestCount` Long；`cacheReadInputTokens` Long；`cacheCoveredInputTokens` Long；`lastUsedTime` LocalDateTime。
- AiUsageMyRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/vo/AiUsageMyRespVO.java`：`days` Integer；`beginTime` LocalDateTime；`endTime` LocalDateTime；`sessionCount` Long；`messageCount` Long；`previousSessionCount` Long；`previousMessageCount` Long；`requestCount` Long；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`unknownUsageCount` Long；`trends` List<Trend>；`agents` List<Agent>。
- AiUsageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/vo/AiUsageReqVO.java`：`beginTime` LocalDateTime[]；`agentId` Long；`modelId` Long；`userId` Long；`granularity` String；`dimension` String。
- AiUsageSummaryRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/vo/AiUsageSummaryRespVO.java`：`activeUserCount` Long；`activeAgentCount` Long；`sessionCount` Long；`messageCount` Long；`requestCount` Long；`successCount` Long；`failCount` Long；`cancelCount` Long；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`knownUsageCount` Long；`unknownUsageCount` Long；`avgDuration` Long；`cacheHitRate` BigDecimal；`cacheCoveredRequestCount` Long；`cacheEligibleRequestCount` Long；`cacheReadInputTokens` Long；`cacheCoveredInputTokens` Long。
- AiUsageTrendRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/usage/vo/AiUsageTrendRespVO.java`：`time` String；`activeUserCount` Long；`sessionCount` Long；`messageCount` Long；`requestCount` Long；`failCount` Long；`inputTokens` Long；`outputTokens` Long；`totalTokens` Long；`cacheHitRate` BigDecimal；`cacheCoveredRequestCount` Long；`cacheEligibleRequestCount` Long；`cacheReadInputTokens` Long；`cacheCoveredInputTokens` Long。
- AiWorkflowPageReqVO extends `PageParam` — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/workflow/vo/AiWorkflowPageReqVO.java`：`name` String；`code` String；`status` Integer；`createTime` LocalDateTime[]。
- AiWorkflowRespVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/workflow/vo/AiWorkflowRespVO.java`：`id` Long；`code` String；`name` String；`remark` String；`status` Integer；`graph` String；`createTime` LocalDateTime。
- AiWorkflowSaveReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/workflow/vo/AiWorkflowSaveReqVO.java`：`id` Long；`code` String；`name` String；`remark` String；`graph` String；`status` Integer。
- AiWorkflowTestReqVO — `yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/workflow/vo/AiWorkflowTestReqVO.java`：`id` Long；`graph` String；`params` Map<String, Object>。
- CodegenCreateListReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/CodegenCreateListReqVO.java`：`dataSourceConfigId` Long；`tableNames` List<String>。
- CodegenDetailRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/CodegenDetailRespVO.java`：`table` CodegenTableRespVO；`columns` List<CodegenColumnRespVO>。
- CodegenPreviewRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/CodegenPreviewRespVO.java`：`filePath` String；`code` String。
- CodegenUpdateReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/CodegenUpdateReqVO.java`：`table` CodegenTableSaveReqVO；`columns` List<CodegenColumnSaveReqVO>。
- CodegenColumnRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/column/CodegenColumnRespVO.java`：`id` Long；`tableId` Long；`columnName` String；`dataType` String；`columnComment` String；`nullable` Boolean；`primaryKey` Boolean；`ordinalPosition` Integer；`javaType` String；`javaField` String；`dictType` String；`example` String；`createOperation` Boolean；`updateOperation` Boolean；`listOperation` Boolean；`listOperationCondition` String；`listOperationResult` Boolean；`htmlType` String；`createTime` LocalDateTime。
- CodegenColumnSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/column/CodegenColumnSaveReqVO.java`：`id` Long；`tableId` Long；`columnName` String；`dataType` String；`columnComment` String；`nullable` Boolean；`primaryKey` Boolean；`ordinalPosition` Integer；`javaType` String；`javaField` String；`dictType` String；`example` String；`createOperation` Boolean；`updateOperation` Boolean；`listOperation` Boolean；`listOperationCondition` String；`listOperationResult` Boolean；`htmlType` String。
- CodegenTablePageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/table/CodegenTablePageReqVO.java`：`tableName` String；`tableComment` String；`className` String；`createTime` LocalDateTime[]。
- CodegenTableRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/table/CodegenTableRespVO.java`：`id` Long；`scene` Integer；`tableName` String；`tableComment` String；`remark` String；`moduleName` String；`businessName` String；`className` String；`classComment` String；`author` String；`templateType` Integer；`frontType` Integer；`parentMenuId` Long；`masterTableId` Long；`subJoinColumnId` Long；`subJoinMany` Boolean；`treeParentColumnId` Long；`treeNameColumnId` Long；`dataSourceConfigId` Integer；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- CodegenTableSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/table/CodegenTableSaveReqVO.java`：`id` Long；`scene` Integer；`tableName` String；`tableComment` String；`remark` String；`moduleName` String；`businessName` String；`className` String；`classComment` String；`author` String；`templateType` Integer；`frontType` Integer；`parentMenuId` Long；`masterTableId` Long；`subJoinColumnId` Long；`subJoinMany` Boolean；`treeParentColumnId` Long；`treeNameColumnId` Long。
- DatabaseTableRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/codegen/vo/table/DatabaseTableRespVO.java`：`name` String；`comment` String。
- ConfigPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/config/vo/ConfigPageReqVO.java`：`name` String；`key` String；`type` Integer；`createTime` LocalDateTime[]。
- ConfigRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/config/vo/ConfigRespVO.java`：`id` Long；`category` String；`name` String；`key` String；`value` String；`type` Integer；`visible` Boolean；`remark` String；`createTime` LocalDateTime。
- ConfigSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/config/vo/ConfigSaveReqVO.java`：`id` Long；`category` String；`name` String；`key` String；`value` String；`visible` Boolean；`remark` String。
- DataSourceConfigRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/db/vo/DataSourceConfigRespVO.java`：`id` Long；`name` String；`url` String；`username` String；`createTime` LocalDateTime。
- DataSourceConfigSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/db/vo/DataSourceConfigSaveReqVO.java`：`id` Long；`name` String；`url` String；`username` String；`password` String。
- Demo01ContactPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo01/vo/Demo01ContactPageReqVO.java`：`name` String；`sex` Integer；`createTime` LocalDateTime[]。
- Demo01ContactRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo01/vo/Demo01ContactRespVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`avatar` String；`createTime` LocalDateTime。
- Demo01ContactSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo01/vo/Demo01ContactSaveReqVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`avatar` String。
- Demo02CategoryListReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo02/vo/Demo02CategoryListReqVO.java`：`name` String；`parentId` Long；`createTime` LocalDateTime[]。
- Demo02CategoryRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo02/vo/Demo02CategoryRespVO.java`：`id` Long；`name` String；`parentId` Long；`createTime` LocalDateTime。
- Demo02CategorySaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo02/vo/Demo02CategorySaveReqVO.java`：`id` Long；`name` String；`parentId` Long。
- Demo03StudentErpPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/erp/vo/Demo03StudentErpPageReqVO.java`：`name` String；`sex` Integer；`description` String；`createTime` LocalDateTime[]。
- Demo03StudentErpRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/erp/vo/Demo03StudentErpRespVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`createTime` LocalDateTime。
- Demo03StudentErpSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/erp/vo/Demo03StudentErpSaveReqVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String。
- Demo03StudentInnerPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/inner/vo/Demo03StudentInnerPageReqVO.java`：`name` String；`sex` Integer；`description` String；`createTime` LocalDateTime[]。
- Demo03StudentInnerRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/inner/vo/Demo03StudentInnerRespVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`createTime` LocalDateTime。
- Demo03StudentInnerSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/inner/vo/Demo03StudentInnerSaveReqVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`demo03Courses` List<Demo03CourseDO>；`demo03Grade` Demo03GradeDO。
- Demo03StudentNormalPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/normal/vo/Demo03StudentNormalPageReqVO.java`：`name` String；`sex` Integer；`description` String；`createTime` LocalDateTime[]。
- Demo03StudentNormalRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/normal/vo/Demo03StudentNormalRespVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`createTime` LocalDateTime。
- Demo03StudentNormalSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/demo/demo03/normal/vo/Demo03StudentNormalSaveReqVO.java`：`id` Long；`name` String；`sex` Integer；`birthday` LocalDateTime；`description` String；`demo03Courses` List<Demo03CourseDO>；`demo03Grade` Demo03GradeDO。
- FileConfigPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/config/FileConfigPageReqVO.java`：`name` String；`storage` Integer；`createTime` LocalDateTime[]。
- FileConfigRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/config/FileConfigRespVO.java`：`id` Long；`name` String；`storage` Integer；`master` Boolean；`config` FileClientConfig；`remark` String；`createTime` LocalDateTime。
- FileConfigSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/config/FileConfigSaveReqVO.java`：`id` Long；`name` String；`storage` Integer；`config` Map<String, Object>；`remark` String。
- FileCreateReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/file/FileCreateReqVO.java`：`configId` Long；`path` String；`name` String；`url` String；`type` String；`size` Long。
- FilePageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/file/FilePageReqVO.java`：`path` String；`type` String；`createTime` LocalDateTime[]。
- FilePresignedUrlRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/file/FilePresignedUrlRespVO.java`：`configId` Long；`uploadUrl` String；`url` String；`path` String。
- FileRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/file/FileRespVO.java`：`id` Long；`configId` Long；`path` String；`name` String；`url` String；`type` String；`size` Long；`createTime` LocalDateTime。
- FileUploadReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/file/vo/file/FileUploadReqVO.java`：`file` MultipartFile；`directory` String。
- JobPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/vo/job/JobPageReqVO.java`：`name` String；`status` Integer；`handlerName` String。
- JobRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/vo/job/JobRespVO.java`：`id` Long；`name` String；`status` Integer；`handlerName` String；`handlerParam` String；`cronExpression` String；`retryCount` Integer；`retryInterval` Integer；`monitorTimeout` Integer；`createTime` LocalDateTime。
- JobSaveReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/vo/job/JobSaveReqVO.java`：`id` Long；`name` String；`handlerName` String；`handlerParam` String；`cronExpression` String；`retryCount` Integer；`retryInterval` Integer；`monitorTimeout` Integer。
- JobLogPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/vo/log/JobLogPageReqVO.java`：`jobId` Long；`handlerName` String；`beginTime` LocalDateTime；`endTime` LocalDateTime；`status` Integer。
- JobLogRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/job/vo/log/JobLogRespVO.java`：`id` Long；`jobId` Long；`handlerName` String；`handlerParam` String；`executeIndex` Integer；`beginTime` LocalDateTime；`endTime` LocalDateTime；`duration` Integer；`status` Integer；`result` String；`createTime` LocalDateTime。
- ApiAccessLogPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/logger/vo/apiaccesslog/ApiAccessLogPageReqVO.java`：`userId` Long；`userType` Integer；`applicationName` String；`requestUrl` String；`beginTime` LocalDateTime[]；`duration` Integer；`resultCode` Integer。
- ApiAccessLogRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/logger/vo/apiaccesslog/ApiAccessLogRespVO.java`：`id` Long；`traceId` String；`userId` Long；`userType` Integer；`applicationName` String；`requestMethod` String；`requestUrl` String；`requestParams` String；`responseBody` String；`userIp` String；`userAgent` String；`operateModule` String；`operateName` String；`operateType` Integer；`beginTime` LocalDateTime；`endTime` LocalDateTime；`duration` Integer；`resultCode` Integer；`resultMsg` String；`createTime` LocalDateTime。
- ApiErrorLogPageReqVO extends `PageParam` — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/logger/vo/apierrorlog/ApiErrorLogPageReqVO.java`：`userId` Long；`userType` Integer；`applicationName` String；`requestUrl` String；`exceptionTime` LocalDateTime[]；`processStatus` Integer。
- ApiErrorLogRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/logger/vo/apierrorlog/ApiErrorLogRespVO.java`：`id` Long；`traceId` String；`userId` Long；`userType` Integer；`applicationName` String；`requestMethod` String；`requestUrl` String；`requestParams` String；`userIp` String；`userAgent` String；`exceptionTime` LocalDateTime；`exceptionName` String；`exceptionMessage` String；`exceptionRootCauseMessage` String；`exceptionStackTrace` String；`exceptionClassName` String；`exceptionFileName` String；`exceptionMethodName` String；`exceptionLineNumber` Integer；`processStatus` Integer；`processTime` LocalDateTime；`processUserId` Integer；`createTime` LocalDateTime。
- RedisMonitorRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/redis/vo/RedisMonitorRespVO.java`：`info` Properties；`dbSize` Long；`commandStats` List<CommandStat>。
- SseConfigRespVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/sse/vo/SseConfigRespVO.java`：`sseEnabled` Boolean；`ssePath` String；`sseHeartbeatInterval` Long；`sseRetryInterval` Long；`websocketEnabled` Boolean。
- SseDemoSendReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/sse/vo/SseDemoSendReqVO.java`：`toUserId` Long；`text` String。
- AppFileUploadReqVO — `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/app/file/vo/AppFileUploadReqVO.java`：`file` MultipartFile；`directory` String。
- SocialWxaSubscribeMessageSendReqDTO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/api/social/dto/SocialWxaSubscribeMessageSendReqDTO.java`：`userId` Long；`userType` Integer；`templateTitle` String；`page` String；`messages` Map<String, String>。
- AuthLoginReqVO extends `CaptchaVerificationReqVO` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthLoginReqVO.java`：`username` String；`password` String；`socialType` Integer；`socialCode` String；`socialState` String。
- AuthLoginRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthLoginRespVO.java`：`userId` Long；`accessToken` String；`refreshToken` String；`expiresTime` LocalDateTime。
- AuthPermissionInfoRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthPermissionInfoRespVO.java`：`user` UserVO；`roles` Set<String>；`permissions` Set<String>；`menus` List<MenuVO>。
- AuthQrcodeConfirmReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthQrcodeConfirmReqVO.java`：`qrcodeId` String。
- AuthQrcodeCreateRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthQrcodeCreateRespVO.java`：`qrcodeId` String；`secret` String；`qrContent` String；`expiresIn` Integer。
- AuthQrcodePollReqVO extends `AuthQrcodeConfirmReqVO` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthQrcodePollReqVO.java`：`secret` String。
- AuthQrcodePollRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthQrcodePollRespVO.java`：`status` Integer；`login` AuthLoginRespVO。
- AuthRegisterReqVO extends `CaptchaVerificationReqVO` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthRegisterReqVO.java`：`username` String；`nickname` String；`password` String。
- AuthResetPasswordReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthResetPasswordReqVO.java`：`password` String；`mobile` String；`code` String。
- AuthSmsLoginReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthSmsLoginReqVO.java`：`mobile` String；`code` String。
- AuthSmsSendReqVO extends `CaptchaVerificationReqVO` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthSmsSendReqVO.java`：`mobile` String；`scene` Integer。
- AuthSocialLoginReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/AuthSocialLoginReqVO.java`：`type` Integer；`code` String；`state` String。
- CaptchaVerificationReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/auth/vo/CaptchaVerificationReqVO.java`：`captchaVerification` String。
- DeptListReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/dept/DeptListReqVO.java`：`name` String；`status` Integer。
- DeptRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/dept/DeptRespVO.java`：`id` Long；`name` String；`parentId` Long；`sort` Integer；`leaderUserId` Long；`phone` String；`email` String；`status` Integer；`createTime` LocalDateTime。
- DeptSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/dept/DeptSaveReqVO.java`：`id` Long；`name` String；`parentId` Long；`sort` Integer；`leaderUserId` Long；`phone` String；`email` String；`status` Integer。
- DeptSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/dept/DeptSimpleRespVO.java`：`id` Long；`name` String；`parentId` Long。
- PostPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/post/PostPageReqVO.java`：`code` String；`name` String；`status` Integer。
- PostRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/post/PostRespVO.java`：`id` Long；`name` String；`code` String；`sort` Integer；`status` Integer；`remark` String；`createTime` LocalDateTime。
- PostSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/post/PostSaveReqVO.java`：`id` Long；`name` String；`code` String；`sort` Integer；`status` Integer；`remark` String。
- PostSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/vo/post/PostSimpleRespVO.java`：`id` Long；`name` String。
- DictDataPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/data/DictDataPageReqVO.java`：`label` String；`dictType` String；`status` Integer。
- DictDataRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/data/DictDataRespVO.java`：`id` Long；`sort` Integer；`label` String；`value` String；`dictType` String；`status` Integer；`colorType` String；`cssClass` String；`remark` String；`createTime` LocalDateTime。
- DictDataSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/data/DictDataSaveReqVO.java`：`id` Long；`sort` Integer；`label` String；`value` String；`dictType` String；`status` Integer；`colorType` String；`cssClass` String；`remark` String。
- DictDataSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/data/DictDataSimpleRespVO.java`：`dictType` String；`value` String；`label` String；`colorType` String；`cssClass` String。
- DictTypePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/type/DictTypePageReqVO.java`：`name` String；`type` String；`status` Integer；`createTime` LocalDateTime[]。
- DictTypeRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/type/DictTypeRespVO.java`：`id` Long；`name` String；`type` String；`status` Integer；`remark` String；`createTime` LocalDateTime。
- DictTypeSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/type/DictTypeSaveReqVO.java`：`id` Long；`name` String；`type` String；`status` Integer；`remark` String。
- DictTypeSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/vo/type/DictTypeSimpleRespVO.java`：`id` Long；`name` String；`type` String。
- AreaNodeRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/ip/vo/AreaNodeRespVO.java`：`id` Integer；`name` String；`children` List<AreaNodeRespVO>。
- LoginLogPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/vo/loginlog/LoginLogPageReqVO.java`：`userIp` String；`username` String；`status` Boolean；`createTime` LocalDateTime[]。
- LoginLogRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/vo/loginlog/LoginLogRespVO.java`：`id` Long；`logType` Integer；`userId` Long；`userType` Integer；`traceId` String；`username` String；`result` Integer；`userIp` String；`userAgent` String；`createTime` LocalDateTime。
- OperateLogPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/vo/operatelog/OperateLogPageReqVO.java`：`userId` Long；`bizId` Long；`type` String；`subType` String；`action` String；`createTime` LocalDateTime[]。
- OperateLogRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/vo/operatelog/OperateLogRespVO.java`：`id` Long；`traceId` String；`userId` Long；`userName` String；`userType` Integer；`type` String；`subType` String；`bizId` Long；`action` String；`extra` String；`requestMethod` String；`requestUrl` String；`userIp` String；`userAgent` String；`createTime` LocalDateTime。
- MailAccountPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/account/MailAccountPageReqVO.java`：`mail` String；`username` String。
- MailAccountRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/account/MailAccountRespVO.java`：`id` Long；`mail` String；`username` String；`password` String；`host` String；`port` Integer；`sslEnable` Boolean；`starttlsEnable` Boolean；`timeout` Integer；`createTime` LocalDateTime。
- MailAccountSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/account/MailAccountSaveReqVO.java`：`id` Long；`mail` String；`username` String；`password` String；`host` String；`port` Integer；`sslEnable` Boolean；`starttlsEnable` Boolean；`timeout` Integer。
- MailAccountSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/account/MailAccountSimpleRespVO.java`：`id` Long；`mail` String。
- MailLogPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/log/MailLogPageReqVO.java`：`userId` Long；`userType` Integer；`toMail` String；`accountId` Long；`templateId` Long；`sendStatus` Integer；`sendTime` LocalDateTime[]。
- MailLogRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/log/MailLogRespVO.java`：`id` Long；`userId` Long；`userType` Byte；`toMails` List<String>；`ccMails` List<String>；`bccMails` List<String>；`accountId` Long；`fromMail` String；`templateId` Long；`templateCode` String；`templateNickname` String；`templateTitle` String；`templateContent` String；`templateParams` Map<String, Object>；`sendStatus` Byte；`sendTime` LocalDateTime；`sendMessageId` String；`sendException` String；`createTime` LocalDateTime。
- MailTemplatePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/template/MailTemplatePageReqVO.java`：`status` Integer；`code` String；`name` String；`accountId` Long；`createTime` LocalDateTime[]。
- MailTemplateRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/template/MailTemplateRespVO.java`：`id` Long；`name` String；`code` String；`accountId` Long；`nickname` String；`title` String；`content` String；`params` List<String>；`status` Integer；`remark` String；`createTime` LocalDateTime。
- MailTemplateSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/template/MailTemplateSaveReqVO.java`：`id` Long；`name` String；`code` String；`accountId` Long；`nickname` String；`title` String；`content` String；`status` Integer；`remark` String。
- MailTemplateSendReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/template/MailTemplateSendReqVO.java`：`toMails` List<String>；`ccMails` List<String>；`bccMails` List<String>；`templateCode` String；`templateParams` Map<String, Object>。
- MailTemplateSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/mail/vo/template/MailTemplateSimpleRespVO.java`：`id` Long；`name` String；`code` String。
- NoticePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notice/vo/NoticePageReqVO.java`：`title` String；`status` Integer。
- NoticeRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notice/vo/NoticeRespVO.java`：`id` Long；`title` String；`type` Integer；`content` String；`status` Integer；`createTime` LocalDateTime。
- NoticeSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notice/vo/NoticeSaveReqVO.java`：`id` Long；`title` String；`type` Integer；`content` String；`status` Integer。
- NotifyMessageMyPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/message/NotifyMessageMyPageReqVO.java`：`readStatus` Boolean；`createTime` LocalDateTime[]。
- NotifyMessagePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/message/NotifyMessagePageReqVO.java`：`userId` Long；`userType` Integer；`templateCode` String；`templateType` Integer；`createTime` LocalDateTime[]。
- NotifyMessageRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/message/NotifyMessageRespVO.java`：`id` Long；`userId` Long；`userType` Byte；`templateId` Long；`templateCode` String；`templateNickname` String；`templateContent` String；`templateType` Integer；`templateParams` Map<String, Object>；`readStatus` Boolean；`readTime` LocalDateTime；`createTime` LocalDateTime。
- NotifyTemplatePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/template/NotifyTemplatePageReqVO.java`：`code` String；`name` String；`status` Integer；`createTime` LocalDateTime[]。
- NotifyTemplateRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/template/NotifyTemplateRespVO.java`：`id` Long；`name` String；`code` String；`type` Integer；`nickname` String；`content` String；`params` List<String>；`status` Integer；`remark` String；`createTime` LocalDateTime。
- NotifyTemplateSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/template/NotifyTemplateSaveReqVO.java`：`id` Long；`name` String；`code` String；`type` Integer；`nickname` String；`content` String；`status` Integer；`remark` String。
- NotifyTemplateSendReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/template/NotifyTemplateSendReqVO.java`：`userId` Long；`userType` Integer；`templateCode` String；`templateParams` Map<String, Object>。
- NotifyTemplateSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/vo/template/NotifyTemplateSimpleRespVO.java`：`id` Long；`name` String；`code` String。
- OAuth2ClientPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/client/OAuth2ClientPageReqVO.java`：`name` String；`status` Integer。
- OAuth2ClientRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/client/OAuth2ClientRespVO.java`：`id` Long；`clientId` String；`secret` String；`name` String；`logo` String；`description` String；`status` Integer；`accessTokenValiditySeconds` Integer；`refreshTokenValiditySeconds` Integer；`redirectUris` List<String>；`authorizedGrantTypes` List<String>；`scopes` List<String>；`autoApproveScopes` List<String>；`authorities` List<String>；`resourceIds` List<String>；`additionalInformation` String；`createTime` LocalDateTime。
- OAuth2ClientSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/client/OAuth2ClientSaveReqVO.java`：`id` Long；`clientId` String；`secret` String；`name` String；`logo` String；`description` String；`status` Integer；`accessTokenValiditySeconds` Integer；`refreshTokenValiditySeconds` Integer；`redirectUris` List<@NotEmpty(message = ) @URL(message = ) String>；`authorizedGrantTypes` List<String>；`scopes` List<String>；`autoApproveScopes` List<String>；`authorities` List<String>；`resourceIds` List<String>；`additionalInformation` String。
- OAuth2OpenAccessTokenRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/open/OAuth2OpenAccessTokenRespVO.java`：`accessToken` String；`refreshToken` String；`tokenType` String；`expiresIn` Long；`scope` String。
- OAuth2OpenAuthorizeInfoRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/open/OAuth2OpenAuthorizeInfoRespVO.java`：`client` Client；`scopes` List<KeyValue<String, Boolean>>。
- OAuth2OpenCheckTokenRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/open/OAuth2OpenCheckTokenRespVO.java`：`userId` Long；`userType` Integer；`tenantId` Long；`clientId` String；`scopes` List<String>；`accessToken` String；`exp` Long。
- OAuth2AccessTokenPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/token/OAuth2AccessTokenPageReqVO.java`：`userId` Long；`userType` Integer；`clientId` String。
- OAuth2AccessTokenRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/token/OAuth2AccessTokenRespVO.java`：`id` Long；`accessToken` String；`refreshToken` String；`userId` Long；`userType` Integer；`clientId` String；`createTime` LocalDateTime；`expiresTime` LocalDateTime。
- OAuth2UserInfoRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/user/OAuth2UserInfoRespVO.java`：`id` Long；`username` String；`nickname` String；`email` String；`mobile` String；`sex` Integer；`avatar` String；`dept` Dept；`posts` List<Post>。
- OAuth2UserUpdateReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/oauth2/vo/user/OAuth2UserUpdateReqVO.java`：`nickname` String；`email` String；`mobile` String；`sex` Integer。
- MenuListReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/menu/MenuListReqVO.java`：`name` String；`status` Integer。
- MenuRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/menu/MenuRespVO.java`：`id` Long；`name` String；`permission` String；`type` Integer；`sort` Integer；`parentId` Long；`path` String；`icon` String；`component` String；`componentName` String；`status` Integer；`visible` Boolean；`keepAlive` Boolean；`alwaysShow` Boolean；`createTime` LocalDateTime。
- MenuSaveVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/menu/MenuSaveVO.java`：`id` Long；`name` String；`permission` String；`type` Integer；`sort` Integer；`parentId` Long；`path` String；`icon` String；`component` String；`componentName` String；`status` Integer；`visible` Boolean；`keepAlive` Boolean；`alwaysShow` Boolean。
- MenuSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/menu/MenuSimpleRespVO.java`：`id` Long；`name` String；`parentId` Long；`type` Integer。
- PermissionAssignRoleDataScopeReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/permission/PermissionAssignRoleDataScopeReqVO.java`：`roleId` Long；`dataScope` Integer；`dataScopeDeptIds` Set<Long>。
- PermissionAssignRoleMenuReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/permission/PermissionAssignRoleMenuReqVO.java`：`roleId` Long；`menuIds` Set<Long>。
- PermissionAssignUserRoleReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/permission/PermissionAssignUserRoleReqVO.java`：`userId` Long；`roleIds` Set<Long>。
- RolePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/role/RolePageReqVO.java`：`name` String；`code` String；`status` Integer；`createTime` LocalDateTime[]。
- RoleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/role/RoleRespVO.java`：`id` Long；`name` String；`code` String；`sort` Integer；`status` Integer；`type` Integer；`remark` String；`dataScope` Integer；`dataScopeDeptIds` Set<Long>；`createTime` LocalDateTime。
- RoleSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/role/RoleSaveReqVO.java`：`id` Long；`name` String；`code` String；`sort` Integer；`status` Integer；`remark` String。
- RoleSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/permission/vo/role/RoleSimpleRespVO.java`：`id` Long；`name` String。
- SmsChannelPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/channel/SmsChannelPageReqVO.java`：`status` Integer；`signature` String；`createTime` LocalDateTime[]。
- SmsChannelRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/channel/SmsChannelRespVO.java`：`id` Long；`signature` String；`code` String；`status` Integer；`remark` String；`apiKey` String；`apiSecret` String；`callbackUrl` String；`createTime` LocalDateTime。
- SmsChannelSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/channel/SmsChannelSaveReqVO.java`：`id` Long；`signature` String；`code` String；`status` Integer；`remark` String；`apiKey` String；`apiSecret` String；`callbackUrl` String。
- SmsChannelSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/channel/SmsChannelSimpleRespVO.java`：`id` Long；`signature` String；`code` String。
- SmsLogPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/log/SmsLogPageReqVO.java`：`channelId` Long；`templateId` Long；`mobile` String；`sendStatus` Integer；`sendTime` LocalDateTime[]；`receiveStatus` Integer；`receiveTime` LocalDateTime[]。
- SmsLogRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/log/SmsLogRespVO.java`：`id` Long；`channelId` Long；`channelCode` String；`templateId` Long；`templateCode` String；`templateType` Integer；`templateContent` String；`templateParams` Map<String, Object>；`apiTemplateId` String；`mobile` String；`userId` Long；`userType` Integer；`sendStatus` Integer；`sendTime` LocalDateTime；`apiSendCode` String；`apiSendMsg` String；`apiRequestId` String；`apiSerialNo` String；`receiveStatus` Integer；`receiveTime` LocalDateTime；`apiReceiveCode` String；`apiReceiveMsg` String；`createTime` LocalDateTime。
- SmsTemplatePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/template/SmsTemplatePageReqVO.java`：`type` Integer；`status` Integer；`code` String；`content` String；`apiTemplateId` String；`channelId` Long；`createTime` LocalDateTime[]。
- SmsTemplateRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/template/SmsTemplateRespVO.java`：`id` Long；`type` Integer；`status` Integer；`code` String；`name` String；`content` String；`params` List<String>；`remark` String；`apiTemplateId` String；`channelId` Long；`channelCode` String；`createTime` LocalDateTime。
- SmsTemplateSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/template/SmsTemplateSaveReqVO.java`：`id` Long；`type` Integer；`status` Integer；`code` String；`name` String；`content` String；`remark` String；`apiTemplateId` String；`channelId` Long。
- SmsTemplateSendReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/template/SmsTemplateSendReqVO.java`：`mobile` String；`templateCode` String；`templateParams` Map<String, Object>。
- SmsTemplateSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/sms/vo/template/SmsTemplateSimpleRespVO.java`：`id` Long；`name` String；`code` String。
- SocialClientPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/client/SocialClientPageReqVO.java`：`name` String；`socialType` Integer；`userType` Integer；`clientId` String；`status` Integer。
- SocialClientRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/client/SocialClientRespVO.java`：`id` Long；`name` String；`socialType` Integer；`userType` Integer；`clientId` String；`clientSecret` String；`agentId` String；`publicKey` String；`status` Integer；`createTime` LocalDateTime。
- SocialClientSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/client/SocialClientSaveReqVO.java`：`id` Long；`name` String；`socialType` Integer；`userType` Integer；`clientId` String；`clientSecret` String；`agentId` String；`publicKey` String；`status` Integer。
- SocialUserBindReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/user/SocialUserBindReqVO.java`：`type` Integer；`code` String；`state` String。
- SocialUserPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/user/SocialUserPageReqVO.java`：`type` Integer；`nickname` String；`openid` String；`createTime` LocalDateTime[]。
- SocialUserRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/user/SocialUserRespVO.java`：`id` Long；`type` Integer；`openid` String；`token` String；`rawTokenInfo` String；`nickname` String；`avatar` String；`rawUserInfo` String；`code` String；`state` String；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- SocialUserUnbindReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/social/vo/user/SocialUserUnbindReqVO.java`：`type` Integer；`openid` String。
- TenantPackagePageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/packages/TenantPackagePageReqVO.java`：`name` String；`status` Integer；`remark` String；`createTime` LocalDateTime[]。
- TenantPackageRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/packages/TenantPackageRespVO.java`：`id` Long；`name` String；`status` Integer；`remark` String；`menuIds` Set<Long>；`createTime` LocalDateTime。
- TenantPackageSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/packages/TenantPackageSaveReqVO.java`：`id` Long；`name` String；`status` Integer；`remark` String；`menuIds` Set<Long>。
- TenantPackageSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/packages/TenantPackageSimpleRespVO.java`：`id` Long；`name` String。
- TenantPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/tenant/TenantPageReqVO.java`：`name` String；`contactName` String；`contactMobile` String；`status` Integer；`createTime` LocalDateTime[]。
- TenantRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/tenant/TenantRespVO.java`：`id` Long；`name` String；`contactName` String；`contactMobile` String；`status` Integer；`websites` List<String>；`packageId` Long；`expireTime` LocalDateTime；`accountCount` Integer；`createTime` LocalDateTime。
- TenantSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/tenant/vo/tenant/TenantSaveReqVO.java`：`id` Long；`name` String；`contactName` String；`contactMobile` String；`status` Integer；`websites` List<String>；`packageId` Long；`expireTime` LocalDateTime；`accountCount` Integer；`username` String；`password` String。
- UserProfileRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/profile/UserProfileRespVO.java`：`id` Long；`username` String；`nickname` String；`email` String；`mobile` String；`sex` Integer；`avatar` String；`loginIp` String；`loginDate` LocalDateTime；`createTime` LocalDateTime；`roles` List<RoleSimpleRespVO>；`dept` DeptSimpleRespVO；`posts` List<PostSimpleRespVO>。
- UserProfileUpdatePasswordReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/profile/UserProfileUpdatePasswordReqVO.java`：`oldPassword` String；`newPassword` String。
- UserProfileUpdateReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/profile/UserProfileUpdateReqVO.java`：`nickname` String；`email` String；`mobile` String；`sex` Integer；`avatar` String。
- UserImportRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserImportRespVO.java`：`createUsernames` List<String>；`updateUsernames` List<String>；`failureUsernames` Map<String, String>。
- UserPageReqVO extends `PageParam` — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserPageReqVO.java`：`username` String；`mobile` String；`status` Integer；`createTime` LocalDateTime[]；`deptId` Long；`roleId` Long。
- UserRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserRespVO.java`：`id` Long；`username` String；`nickname` String；`remark` String；`deptId` Long；`deptName` String；`postIds` Set<Long>；`email` String；`mobile` String；`sex` Integer；`avatar` String；`status` Integer；`loginIp` String；`loginDate` LocalDateTime；`createTime` LocalDateTime。
- UserSaveReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserSaveReqVO.java`：`id` Long；`username` String；`nickname` String；`remark` String；`deptId` Long；`postIds` Set<Long>；`email` String；`mobile` String；`sex` Integer；`avatar` String；`password` String。
- UserSimpleRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserSimpleRespVO.java`：`id` Long；`nickname` String；`avatar` String；`sex` Integer；`deptId` Long；`deptName` String。
- UserUpdatePasswordReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserUpdatePasswordReqVO.java`：`id` Long；`password` String。
- UserUpdateStatusReqVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/user/vo/user/UserUpdateStatusReqVO.java`：`id` Long；`status` Integer。
- AppDictDataRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/app/dict/vo/AppDictDataRespVO.java`：`id` Long；`label` String；`value` String；`dictType` String。
- AppAreaNodeRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/app/ip/vo/AppAreaNodeRespVO.java`：`id` Integer；`name` String；`children` List<AppAreaNodeRespVO>。
- AppTenantRespVO — `yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/app/tenant/vo/AppTenantRespVO.java`：`id` Long；`name` String。

未在本次扫描三个模块中定位到的签名/关联类型（可能来自框架、外部依赖或嵌套类）：CaptchaVO。其完整字段契约为 UNKNOWN。

## 6. 复用结论与后续确认项

| 类别 | 本轮数据库/API 证据结论 |
|---|---|
| 可复用基础 | system 用户/部门/租户/RBAC、infra 文件与日志、Web 通用响应/分页、MyBatis Mapper、租户 SQL 拦截器：保留既有基础设施，不另建第二套。实际运行仍需验收。 |
| 需扩展 | PMS kb 为业务知识域候选（16 表、62 API，详见 §8）；AI Agent、会话/消息、模型供应商、MCP、技能、请求用量、AI 知识库管理接口可作为候选；先解决 AI 模块启用、完整 DDL、资源授权、企业归属与 RAGFlow 数据对应。 |
| 业务缺口 | 集团/企业成员多对多、跨企业共享、文档 ACL、版本/审核/生命周期、知识路由和专门执行事件持久化需要后续需求与架构专项设计。 |
| 阻塞 | AI1 37 张表无正式初始化 DDL；17 张测试表不能替代；20 张 DO_ONLY；实际数据库初始化、索引约束、数据隔离、HTTP 可达性、生产迁移、前端契约一致性均 NOT_VERIFIED。 |

## 7. 静态覆盖复核

下列原基线计数保留；PMS kb 追加覆盖见 §8.4。综合计数：101 张实体表（48 主 DDL + 17 AI 测试 DDL + 16 PMS 测试 DDL + 20 DO_ONLY），98 Controller、678 映射方法、691 展开路径，387 个本地 VO/DTO/BO 文件。

- Controller：84 个；映射方法：616 个；路径展开：629 个。每个映射方法生成一行；别名归并同一方法。
- 实体表：85 张；主 SQL 48 张；AI 测试 SQL 17 张；DO_ONLY 20 张；所有实体有 Mapper 及至少一个范围内直接使用调用。
- 展开本地 VO/DTO/BO 文件：348 个；前端同字面路径匹配方法：575 个（按方法，不是运行覆盖）。
- SQL 及 API 库存基于当前工作树文件；未使用网络、Swagger、数据库连接、接口访问、运行测试或更改任何流程。未提交、未推送。后续真实环境验证需要产品所有者批准。

## 8. PMS 知识库补充库存

本节补充 `yudao-module-pms` 的 `kb` 范围；原第 2–7 节仍为 AI1/system/infra 基线，不盘点 PMS 项目管理、事项等非知识库资源。业务解释与复用方向参见同目录 `KNOWLEDGE-MODULE-AUDIT.md` 第 6、8 节。源码/前端工作树静态证据，所有运行状态均为 `NOT_VERIFIED`。

### 8.1 表、字段、约束与实际 Mapper 调用

PMS 模块 `src/test/resources/sql/create_tables.sql` 中存在 16 张知识库 fixture 表；`sql/` 共 19 个初始化/辅助 SQL 文件未发现对应建表。`DDL-T(PMS)` 指 PMS 测试 DDL，不是生产迁移。全部 16 个 DO 均 extends `BaseDO`，未在其类上发现 `@TenantIgnore`：按 §3.1 的 `A` 口径记载；测试表均有 `tenant_id`、审计字段和 `deleted`，实际部署及租户过滤仍待验收。约束及类型只针对 fixture。

| 表 | 来源与列数 | 租户 | DO / Mapper |
|---|---|---|---|
| pms_knowledge_content_permission | DDL-T(PMS) / 10 | A | PmsKnowledgeContentPermissionDO / PmsKnowledgeContentPermissionMapper |
| pms_knowledge_content_permission_member | DDL-T(PMS) / 11 | A | PmsKnowledgeContentPermissionMemberDO / PmsKnowledgeContentPermissionMemberMapper |
| pms_knowledge_document | DDL-T(PMS) / 20 | A | PmsKnowledgeDocumentDO / PmsKnowledgeDocumentMapper |
| pms_knowledge_document_label | DDL-T(PMS) / 9 | A | PmsKnowledgeDocumentLabelDO / PmsKnowledgeDocumentLabelMapper |
| pms_knowledge_folder | DDL-T(PMS) / 14 | A | PmsKnowledgeFolderDO / PmsKnowledgeFolderMapper |
| pms_knowledge_document_comment | DDL-T(PMS) / 12 | A | PmsKnowledgeDocumentCommentDO / PmsKnowledgeDocumentCommentMapper |
| pms_knowledge_document_like | DDL-T(PMS) / 9 | A | PmsKnowledgeDocumentLikeDO / PmsKnowledgeDocumentLikeMapper |
| pms_knowledge_document_share | DDL-T(PMS) / 13 | A | PmsKnowledgeDocumentShareDO / PmsKnowledgeDocumentShareMapper |
| pms_knowledge_favorite | DDL-T(PMS) / 11 | A | PmsKnowledgeFavoriteDO / PmsKnowledgeFavoriteMapper |
| pms_knowledge_view_record | DDL-T(PMS) / 11 | A | PmsKnowledgeViewRecordDO / PmsKnowledgeViewRecordMapper |
| pms_knowledge_group | DDL-T(PMS) / 11 | A | PmsKnowledgeGroupDO / PmsKnowledgeGroupMapper |
| pms_knowledge_group_relation | DDL-T(PMS) / 11 | A | PmsKnowledgeGroupRelationDO / PmsKnowledgeGroupRelationMapper |
| pms_knowledge_library | DDL-T(PMS) / 14 | A | PmsKnowledgeLibraryDO / PmsKnowledgeLibraryMapper |
| pms_knowledge_library_member | DDL-T(PMS) / 11 | A | PmsKnowledgeLibraryMemberDO / PmsKnowledgeLibraryMemberMapper |
| pms_knowledge_library_template | DDL-T(PMS) / 13 | A | PmsKnowledgeLibraryTemplateDO / PmsKnowledgeLibraryTemplateMapper |
| pms_knowledge_recycle_record | DDL-T(PMS) / 13 | A | PmsKnowledgeRecycleRecordDO / PmsKnowledgeRecycleRecordMapper |

**`pms_knowledge_content_permission`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:387`；字段：`id` bigint, `library_id` bigint, `open_status` bit, `open_level` tinyint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/content/PmsKnowledgeContentPermissionDO.java:18`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/content/PmsKnowledgeContentPermissionMapper.java:12`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:57` → `insert` (:86), `selectByIds` (:101), `insert` (:113), `selectByIds` (:200), `selectListByLibraryIds` (:242)。

**`pms_knowledge_content_permission_member`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:401`；字段：`id` bigint, `permission_id` bigint, `user_id` bigint, `dept_id` bigint, `level` tinyint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/content/PmsKnowledgeContentPermissionMemberDO.java:19`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/content/PmsKnowledgeContentPermissionMemberMapper.java:12`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:59` → `insert` (:89), `selectListByPermissionIds` (:105), `insertBatch` (:119), `selectListByPermissionId` (:186), `selectListByPermissionIds` (:217)。

**`pms_knowledge_document`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:363`；字段：`id` bigint, `library_id` bigint, `permission_id` bigint, `folder_id` bigint, `parent_id` bigint, `title` varchar(255), `content` text, `type` int, `file_type` varchar(50), `file_size` bigint, `status` int, `label_ids` varchar(5000), `delete_user_id` bigint, `delete_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/content/PmsKnowledgeDocumentDO.java:26`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/content/PmsKnowledgeDocumentMapper.java:27`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentLabelServiceImpl.java:41` → `selectPageByLabelIdAndStatuses` (:121)；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentServiceImpl.java:54` → `insert` (:89), `updateById` (:105), `updateBatch` (:164), `selectById` (:192), `selectByIds` (:197)；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentShareServiceImpl.java:51` → `selectById` (:163), `selectById` (:180)。

**`pms_knowledge_document_label`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:542`；字段：`id` bigint, `name` varchar(255), `color` varchar(20), `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/content/PmsKnowledgeDocumentLabelDO.java:16`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/content/PmsKnowledgeDocumentLabelMapper.java:11`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentLabelServiceImpl.java:39` → `insert` (:52), `updateById` (:62), `deleteById` (:72), `selectById` (:77), `selectList` (:82)。

**`pms_knowledge_folder`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:345`；字段：`id` bigint, `library_id` bigint, `permission_id` bigint, `parent_id` bigint, `title` varchar(255), `status` int, `delete_user_id` bigint, `delete_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/content/PmsKnowledgeFolderDO.java:22`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/content/PmsKnowledgeFolderMapper.java:16`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeFolderServiceImpl.java:47` → `insert` (:88), `updateById` (:106), `updateBatch` (:179), `selectById` (:209), `selectByIds` (:214)；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeFolderReadServiceImpl.java:31` → `selectById` (:40), `selectByIds` (:58)。

**`pms_knowledge_document_comment`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:416`；字段：`id` bigint, `document_id` bigint, `user_id` bigint, `main_id` bigint, `reply_user_id` bigint, `content` varchar(2000), `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/interaction/PmsKnowledgeDocumentCommentDO.java:18`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/interaction/PmsKnowledgeDocumentCommentMapper.java:12`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentCommentServiceImpl.java:37` → `insert` (:61), `deleteByMainId` (:77), `deleteById` (:79), `selectListByDocumentId` (:88), `deleteByDocumentIds` (:96)。

**`pms_knowledge_document_like`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:482`；字段：`id` bigint, `document_id` bigint, `user_id` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I `idx_like_tenant_document_create_time ("tenant_id", "document_id", "create_time")` (:494); `idx_like_tenant_user_document ("tenant_id", "user_id", "document_id")` (:496)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/interaction/PmsKnowledgeDocumentLikeDO.java:18`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/interaction/PmsKnowledgeDocumentLikeMapper.java:12`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentLikeServiceImpl.java:25` → `selectByDocumentIdAndUserId` (:37), `insert` (:41), `selectByDocumentIdAndUserId` (:52), `deleteById` (:54), `selectListByDocumentId` (:60)。

**`pms_knowledge_document_share`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:522`；字段：`id` bigint, `document_id` bigint, `share_user_ids` varchar(5000), `token` varchar(64), `status` tinyint, `close_user_id` bigint, `close_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U `UNIQUE ("token")`；I `idx_share_tenant_document ("tenant_id", "document_id")` (:539)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/interaction/PmsKnowledgeDocumentShareDO.java:24`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/interaction/PmsKnowledgeDocumentShareMapper.java:12`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentShareServiceImpl.java:49` → `selectByDocumentId` (:69), `insert` (:85), `updateToReopen` (:87), `updateById` (:109), `updateById` (:131)。

**`pms_knowledge_favorite`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:457`；字段：`id` bigint, `library_id` bigint, `type` int, `entity_id` bigint, `user_id` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I `idx_favorite_tenant_user_create_time_id ("tenant_id", "user_id", "create_time", "id")` (:471); `idx_favorite_tenant_user_library_create_time_id ("tenant_id", "user_id", "library_id", "create_time", "id")` (:473); `idx_favorite_tenant_user_type_entity ("tenant_id", "user_id", "type", "entity_id")` (:475); `idx_favorite_tenant_library ("tenant_id", "library_id")` (:477); `idx_favorite_tenant_type_entity ("tenant_id", "type", "entity_id")` (:479)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/interaction/PmsKnowledgeFavoriteDO.java:19`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/interaction/PmsKnowledgeFavoriteMapper.java:14`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeFavoriteServiceImpl.java:39` → `selectByUserIdAndTypeAndEntityId` (:49), `insert` (:55), `selectByUserIdAndTypeAndEntityId` (:62), `deleteById` (:65), `selectListByUserId` (:74)。

**`pms_knowledge_view_record`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:499`；字段：`id` bigint, `library_id` bigint, `type` int, `entity_id` bigint, `user_id` bigint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I `idx_view_tenant_user_create_time_id ("tenant_id", "user_id", "create_time", "id")` (:513); `idx_view_tenant_user_type_entity ("tenant_id", "user_id", "type", "entity_id")` (:515); `idx_view_tenant_library_create_time_id ("tenant_id", "library_id", "create_time", "id")` (:517); `idx_view_tenant_type_entity ("tenant_id", "type", "entity_id")` (:519)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/interaction/PmsKnowledgeViewRecordDO.java:19`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/interaction/PmsKnowledgeViewRecordMapper.java:13`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeViewRecordServiceImpl.java:43` → `updateLibraryIdAndCreateTimeByUserIdAndTypeAndEntityId` (:55), `insert` (:65), `selectListByUserIdAndCreateTimeAfter` (:78), `deleteByLibraryId` (:111), `deleteByTypeAndEntityIds` (:117)。

**`pms_knowledge_group`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:555`；字段：`id` bigint, `user_id` bigint, `name` varchar(100), `sort` int, `type` tinyint, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I `idx_group_tenant_user_type ("tenant_id", "user_id", "type")` (:569); `idx_group_tenant_user_sort ("tenant_id", "user_id", "sort")` (:571)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/library/PmsKnowledgeGroupDO.java:18`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/library/PmsKnowledgeGroupMapper.java:12`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeGroupServiceImpl.java:48` → `selectLastByUserId` (:62), `insert` (:69), `updateById` (:85), `selectListByIdsAndUserId` (:94), `updateBatch` (:99)。

**`pms_knowledge_group_relation`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:574`；字段：`id` bigint, `user_id` bigint, `group_id` bigint, `library_id` bigint, `sort` int, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I `idx_group_relation_tenant_user_group_library ("tenant_id", "user_id", "group_id", "library_id")` (:588); `idx_group_relation_tenant_user_library ("tenant_id", "user_id", "library_id")` (:590); `idx_group_relation_tenant_library ("tenant_id", "library_id")` (:592)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/library/PmsKnowledgeGroupRelationDO.java:17`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/library/PmsKnowledgeGroupRelationMapper.java:16`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeGroupServiceImpl.java:50` → `deleteByUserIdAndGroupId` (:114), `selectGroupLibraryCountMapByUserIdAndLibraryIds` (:137), `selectGroupedLibraryCountByUserIdAndLibraryIds` (:139), `deleteByUserIdAndLibraryId` (:203), `deleteByUserIdAndLibraryId` (:210)。

**`pms_knowledge_library`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:312`；字段：`id` bigint, `name` varchar(255), `description` varchar(300), `open_status` bit, `cover_url` varchar(255), `status` int, `delete_user_id` bigint, `delete_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/library/PmsKnowledgeLibraryDO.java:20`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/library/PmsKnowledgeLibraryMapper.java:18`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryServiceImpl.java:37` → `insert` (:59), `updateForEdit` (:84), `updateById` (:99), `updateToRestoreById` (:106), `deleteById` (:111)。

**`pms_knowledge_library_member`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:330`；字段：`id` bigint, `library_id` bigint, `user_id` bigint, `dept_id` bigint, `level` int, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/library/PmsKnowledgeLibraryMemberDO.java:19`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/library/PmsKnowledgeLibraryMemberMapper.java:14`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java:68` → `selectListByLibraryIds` (:257), `selectListByLibraryId` (:331)；`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java:57` → `insertBatch` (:197), `selectListByLibraryId` (:203), `selectListByLibraryId` (:217), `deleteByLibraryIdAndLevels` (:238), `insertBatch` (:242)。

**`pms_knowledge_library_template`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:44`；字段：`id` bigint, `name` varchar(100), `description` varchar(500), `cover_url` varchar(255), `status` tinyint, `sort` int, `documents` varchar(1000000), `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I —；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/library/PmsKnowledgeLibraryTemplateDO.java:23`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/library/PmsKnowledgeLibraryTemplateMapper.java:13`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryTemplateServiceImpl.java:41` → `insert` (:54), `updateById` (:66), `deleteById` (:76), `selectPage` (:87), `selectListByStatus` (:92)。

**`pms_knowledge_recycle_record`** — DDL-T(PMS)；租户模式 `A`。

- DDL：`yudao-module-pms/src/test/resources/sql/create_tables.sql:432`；字段：`id` bigint, `library_id` bigint, `type` int, `entity_id` bigint, `name` varchar(255), `delete_user_id` bigint, `delete_time` timestamp, `creator` varchar(64), `create_time` timestamp, `updater` varchar(64), `update_time` timestamp, `deleted` bit, `tenant_id` bigint。
- 约束及索引：PK `PRIMARY KEY ("id")`；U —；I `idx_tenant_type_entity ("tenant_id", "type", "entity_id")` (:448); `idx_tenant_delete_time_id ("tenant_id", "delete_time", "id")` (:450); `idx_tenant_library_delete_time ("tenant_id", "library_id", "delete_time")` (:452); `idx_tenant_delete_user_type ("tenant_id", "delete_user_id", "type")` (:454)；FK —。
- DO：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/dataobject/kb/recycle/PmsKnowledgeRecycleRecordDO.java:21`；Mapper：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/dal/mysql/kb/recycle/PmsKnowledgeRecycleRecordMapper.java:13`。
- Service 实际 Mapper 引用：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/recycle/PmsKnowledgeRecycleServiceImpl.java:78` → `selectListByTypeAndDeleteUserId` (:172), `selectListByLibraryId` (:180), `deleteById` (:324), `selectListByDeleteTimeBefore` (:354), `selectById` (:361)。

主要逻辑关联（非物理 FK）：`library_id` → knowledge_library；`folder_id`/文件夹 `parent_id` → knowledge_folder；文档 `parent_id` → 上级文档；`permission_id` → knowledge_content_permission；`document_id` → knowledge_document；`label_ids` → knowledge_document_label（集合）；`group_id` → knowledge_group；互动及回收的 `type/entity_id` 为按对象类型区分的逻辑关系；`user_id`/`dept_id` 对接 system 身份；`tenant_id` 为租户上下文。模板的 `documents`、文档标签 ID 集合和分享成员 ID 集合是列内结构化数据，不是额外关系表。具体关联见各 DO、Mapper、Service。

### 8.2 HTTP API 实际源码库存

以下为默认 `/admin-api` 前缀（见 §4.1）；全部为 `CommonResult<T>`，分页继承 `PageParam` 的 `pageNo/pageSize`。权限列只反映 Controller 声明，不代表运行时完成认证及对象授权；业务授权在库成员与内容权限等 Service，相关企业场景策略需单独验收。前端仅检查同路径字面证据，不假定已经执行。实际组件列为 Controller 方法直接可见的注入 Service/API 调用，Controller 本地 helper 和更深调用不在此列展开。

#### PmsKnowledgeContentPermissionController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/PmsKnowledgeContentPermissionController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| GET `/admin-api/pms/kb/content-permission/get` | `getContentPermission` @51 | `@RequestParam("id") Long id` | `CommonResult<PmsKnowledgeContentPermissionRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeContentPermissionService.getContentPermission` → PmsKnowledgeContentPermissionServiceImpl:168；`PmsKnowledgeContentPermissionService.getContentPermissionMemberList` → PmsKnowledgeContentPermissionServiceImpl:179；`PmsKnowledgeContentPermissionService.getCurrentUserContentPermissionLevel` → PmsKnowledgeContentPermissionServiceImpl:190 | `src/api/pms/kb/content/permission/index.ts:27` |
| PUT `/admin-api/pms/kb/content-permission/update` | `updateContentPermission` @64 | `@Valid @RequestBody PmsKnowledgeContentPermissionUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeContentPermissionService.updateContentPermission` → PmsKnowledgeContentPermissionServiceImpl:303 | `src/api/pms/kb/content/permission/index.ts:34` |

#### PmsKnowledgeDocumentController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/PmsKnowledgeDocumentController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/document/create` | `createDocument` @79 | `@Valid @RequestBody PmsKnowledgeDocumentCreateReqVO createReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentService.createDocument` → PmsKnowledgeDocumentServiceImpl:76 | `src/api/pms/kb/content/document/index.ts:86` |
| PUT `/admin-api/pms/kb/document/update` | `updateDocument` @86 | `@Valid @RequestBody PmsKnowledgeDocumentUpdateReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentService.updateDocument` → PmsKnowledgeDocumentServiceImpl:94 | `src/api/pms/kb/content/document/index.ts:91` |
| DELETE `/admin-api/pms/kb/document/delete` | `deleteDocument` @94 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeDocumentService.deleteDocument` → PmsKnowledgeDocumentServiceImpl:110 | `src/api/pms/kb/content/document/index.ts:96` |
| PUT `/admin-api/pms/kb/document/move` | `moveDocument` @103 | `@Valid @RequestBody PmsKnowledgeDocumentMoveReqVO moveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentService.moveDocument` → PmsKnowledgeDocumentServiceImpl:124 | `src/api/pms/kb/content/document/index.ts:101` |
| GET `/admin-api/pms/kb/document/get` | `getDocument` @111 | `@RequestParam("id") Long id, @RequestParam(value = "view", defaultValue = "false") Boolean view` | `CommonResult<PmsKnowledgeDocumentRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentService.getDocument` → PmsKnowledgeDocumentServiceImpl:179；`PmsKnowledgeViewRecordService.createViewRecord` → PmsKnowledgeViewRecordServiceImpl:52 | `src/api/pms/kb/content/document/index.ts:79` |
| GET `/admin-api/pms/kb/document/search-page` | `getDocumentSearchPage` @130 | `@Valid PmsKnowledgeDocumentSearchPageReqVO pageReqVO` | `CommonResult<PageResult<PmsKnowledgeDocumentRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentService.getDocumentSearchPage` → PmsKnowledgeDocumentServiceImpl:277 | `src/api/pms/kb/content/document/index.ts:107` |

#### PmsKnowledgeDocumentLabelController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/PmsKnowledgeDocumentLabelController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/document-label/create` | `createDocumentLabel` @58 | `@Valid @RequestBody PmsKnowledgeDocumentLabelSaveReqVO saveReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentLabelService.createDocumentLabel` → PmsKnowledgeDocumentLabelServiceImpl:49 | `src/api/pms/kb/content/document/label/index.ts:27` |
| PUT `/admin-api/pms/kb/document-label/update` | `updateDocumentLabel` @66 | `@Valid @RequestBody PmsKnowledgeDocumentLabelSaveReqVO saveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentLabelService.updateDocumentLabel` → PmsKnowledgeDocumentLabelServiceImpl:57 | `src/api/pms/kb/content/document/label/index.ts:32` |
| DELETE `/admin-api/pms/kb/document-label/delete` | `deleteDocumentLabel` @75 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeDocumentLabelService.deleteDocumentLabel` → PmsKnowledgeDocumentLabelServiceImpl:67 | `src/api/pms/kb/content/document/label/index.ts:37` |
| GET `/admin-api/pms/kb/document-label/get` | `getDocumentLabel` @84 | `@RequestParam("id") Long id` | `CommonResult<PmsKnowledgeDocumentLabelRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentLabelService.getDocumentLabel` → PmsKnowledgeDocumentLabelServiceImpl:76 | `src/api/pms/kb/content/document/label/index.ts:15` |
| GET `/admin-api/pms/kb/document-label/list` | `getDocumentLabelList` @93 | — | `CommonResult<List<PmsKnowledgeDocumentLabelRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentLabelService.getDocumentLabelList` → PmsKnowledgeDocumentLabelServiceImpl:81 | `src/api/pms/kb/content/document/label/index.ts:22` |
| GET `/admin-api/pms/kb/document-label/document-page` | `getDocumentPageByLabel` @101 | `@Valid PmsKnowledgeDocumentLabelPageReqVO pageReqVO` | `CommonResult<PageResult<PmsKnowledgeDocumentRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentLabelService.getDocumentPageByLabel` → PmsKnowledgeDocumentLabelServiceImpl:105 | `src/api/pms/kb/content/document/label/index.ts:43` |

#### PmsKnowledgeFolderController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/PmsKnowledgeFolderController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/folder/create` | `createFolder` @64 | `@Valid @RequestBody PmsKnowledgeFolderSaveReqVO saveReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeFolderService.createFolder` → PmsKnowledgeFolderServiceImpl:68 | `src/api/pms/kb/content/folder/index.ts:59` |
| PUT `/admin-api/pms/kb/folder/update` | `updateFolder` @71 | `@Valid @RequestBody PmsKnowledgeFolderSaveReqVO saveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeFolderService.updateFolder` → PmsKnowledgeFolderServiceImpl:93 | `src/api/pms/kb/content/folder/index.ts:64` |
| DELETE `/admin-api/pms/kb/folder/delete` | `deleteFolder` @79 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeFolderService.deleteFolder` → PmsKnowledgeFolderServiceImpl:112 | `src/api/pms/kb/content/folder/index.ts:69` |
| PUT `/admin-api/pms/kb/folder/move` | `moveFolder` @88 | `@Valid @RequestBody PmsKnowledgeFolderMoveReqVO moveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeFolderService.moveFolder` → PmsKnowledgeFolderServiceImpl:131 | `src/api/pms/kb/content/folder/index.ts:74` |
| GET `/admin-api/pms/kb/folder/get` | `getFolder` @96 | `@RequestParam("id") Long id, @RequestParam(value = "view", defaultValue = "false") Boolean view` | `CommonResult<PmsKnowledgeFolderRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeFolderService.getFolder` → PmsKnowledgeFolderServiceImpl:197；`PmsKnowledgeViewRecordService.createViewRecord` → PmsKnowledgeViewRecordServiceImpl:52 | `src/api/pms/kb/content/folder/index.ts:54` |
| GET `/admin-api/pms/kb/folder/tree` | `getFolderTree` @113 | `@RequestParam("libraryId") Long libraryId` | `CommonResult<PmsKnowledgeTreeRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeFolderService.getFolderList` → PmsKnowledgeFolderServiceImpl:213；`PmsKnowledgeDocumentService.getDocumentList` → PmsKnowledgeDocumentServiceImpl:196；`PmsKnowledgeLibraryMemberService.isLibraryWritable` → PmsKnowledgeLibraryMemberServiceImpl:114；`PmsKnowledgeLibraryMemberService.isLibraryAdmin` → PmsKnowledgeLibraryMemberServiceImpl:119 | `src/api/pms/kb/content/folder/index.ts:49` |

#### PmsKnowledgeDocumentCommentController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/PmsKnowledgeDocumentCommentController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/document-comment/create` | `createDocumentComment` @51 | `@Valid @RequestBody PmsKnowledgeDocumentCommentSaveReqVO saveReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentCommentService.createDocumentComment` → PmsKnowledgeDocumentCommentServiceImpl:44 | `src/api/pms/kb/interaction/comment/index.ts:27` |
| DELETE `/admin-api/pms/kb/document-comment/delete` | `deleteDocumentComment` @58 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentCommentService.deleteDocumentComment` → PmsKnowledgeDocumentCommentServiceImpl:67 | `src/api/pms/kb/interaction/comment/index.ts:32` |
| GET `/admin-api/pms/kb/document-comment/list` | `getDocumentCommentList` @67 | `@RequestParam("documentId") Long documentId` | `CommonResult<List<PmsKnowledgeDocumentCommentRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentCommentService.getDocumentCommentList` → PmsKnowledgeDocumentCommentServiceImpl:83 | `src/api/pms/kb/interaction/comment/index.ts:20` |

#### PmsKnowledgeDocumentLikeController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/PmsKnowledgeDocumentLikeController.java`；共 2 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/document-like/create` | `createDocumentLike` @29 | `@RequestParam("documentId") Long documentId` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentLikeService.createDocumentLike` → PmsKnowledgeDocumentLikeServiceImpl:31 | `src/api/pms/kb/interaction/like/index.ts:5` |
| DELETE `/admin-api/pms/kb/document-like/delete` | `deleteDocumentLike` @38 | `@RequestParam("documentId") Long documentId` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentLikeService.deleteDocumentLike` → PmsKnowledgeDocumentLikeServiceImpl:46 | `src/api/pms/kb/interaction/like/index.ts:10` |

#### PmsKnowledgeDocumentShareController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/PmsKnowledgeDocumentShareController.java`；共 5 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/document-share/open` | `openShare` @47 | `@Valid @RequestBody PmsKnowledgeDocumentShareSaveReqVO reqVO` | `CommonResult<PmsKnowledgeDocumentShareRespVO>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentShareService.openShare` → PmsKnowledgeDocumentShareServiceImpl:62 | `src/api/pms/kb/interaction/share/index.ts:39` |
| PUT `/admin-api/pms/kb/document-share/update-member-list` | `updateShareMemberList` @57 | `@Valid @RequestBody PmsKnowledgeDocumentShareUpdateMemberListReqVO reqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentShareService.updateShareMemberList` → PmsKnowledgeDocumentShareServiceImpl:96 | `src/api/pms/kb/interaction/share/index.ts:47` |
| PUT `/admin-api/pms/kb/document-share/close` | `closeShare` @66 | `@RequestParam("documentId") Long documentId` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeDocumentShareService.closeShare` → PmsKnowledgeDocumentShareServiceImpl:121 | `src/api/pms/kb/interaction/share/index.ts:52` |
| GET `/admin-api/pms/kb/document-share/get` | `getDocumentShare` @75 | `@RequestParam("documentId") Long documentId` | `CommonResult<PmsKnowledgeDocumentShareRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeDocumentShareService.getActiveDocumentShare` → PmsKnowledgeDocumentShareServiceImpl:137 | `src/api/pms/kb/interaction/share/index.ts:29` |
| GET `/admin-api/pms/kb/document-share/get-by-token` | `getDocumentByToken` @84 | `@RequestParam("token") @NotBlank(message = "分享令牌不能为空") String token` | `CommonResult<PmsKnowledgeDocumentSharePublicRespVO>` | 公开声明（`@PermitAll`）；存在方法级租户策略注解，实际隔离待验收 | `PmsKnowledgeDocumentShareService.getDocumentByShareToken` → PmsKnowledgeDocumentShareServiceImpl:155；`FileApi.presignGetUrl` | `src/api/pms/kb/interaction/share/index.ts:58` |

#### PmsKnowledgeFavoriteController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/PmsKnowledgeFavoriteController.java`；共 4 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/favorite/create` | `createFavorite` @40 | `@Valid @RequestBody PmsKnowledgeFavoriteSaveReqVO saveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeFavoriteService.createFavorite` → PmsKnowledgeFavoriteServiceImpl:44 | `src/api/pms/kb/interaction/favorite/index.ts:6` |
| DELETE `/admin-api/pms/kb/favorite/delete` | `deleteFavorite` @48 | `@RequestParam("type") @InEnum(PmsKnowledgeObjectTypeEnum.class) Integer type, @RequestParam("entityId") Long entityId` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeFavoriteService.deleteFavorite` → PmsKnowledgeFavoriteServiceImpl:60 | `src/api/pms/kb/interaction/favorite/index.ts:11` |
| GET `/admin-api/pms/kb/favorite/page` | `getFavoritePage` @60 | `@Valid PmsKnowledgeFavoritePageReqVO pageReqVO` | `CommonResult<PageResult<PmsKnowledgeInteractionItemRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeFavoriteService.getFavoritePage` → PmsKnowledgeFavoriteServiceImpl:70 | `src/api/pms/kb/interaction/favorite/index.ts:17` |
| GET `/admin-api/pms/kb/favorite/list` | `getFavoriteListByLibraryId` @68 | `@RequestParam("libraryId") Long libraryId` | `CommonResult<List<PmsKnowledgeInteractionItemRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeFavoriteService.getFavoriteListByLibraryId` → PmsKnowledgeFavoriteServiceImpl:89 | `src/api/pms/kb/interaction/favorite/index.ts:25` |

#### PmsKnowledgeViewRecordController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/PmsKnowledgeViewRecordController.java`；共 1 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| GET `/admin-api/pms/kb/view-record/recent-list` | `getRecentViewRecordList` @29 | `@RequestParam(value = "libraryId", required = false) Long libraryId` | `CommonResult<PmsKnowledgeRecentListRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeViewRecordService.getRecentViewRecordList` → PmsKnowledgeViewRecordServiceImpl:69 | `src/api/pms/kb/interaction/view-record/index.ts:14` |

#### PmsKnowledgeGroupController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/PmsKnowledgeGroupController.java`；共 7 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/group/create` | `createGroup` @44 | `@Valid @RequestBody PmsKnowledgeGroupSaveReqVO saveReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library:create` | `PmsKnowledgeGroupService.createGroup` → PmsKnowledgeGroupServiceImpl:56 | `src/api/pms/kb/library/group/index.ts:31` |
| PUT `/admin-api/pms/kb/group/update` | `updateGroup` @51 | `@Valid @RequestBody PmsKnowledgeGroupSaveReqVO saveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeGroupService.updateGroup` → PmsKnowledgeGroupServiceImpl:74 | `src/api/pms/kb/library/group/index.ts:36` |
| PUT `/admin-api/pms/kb/group/update-sort` | `updateGroupSort` @59 | `@Valid @RequestBody PmsKnowledgeGroupSortReqVO sortReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeGroupService.updateGroupSort` → PmsKnowledgeGroupServiceImpl:91 | `src/api/pms/kb/library/group/index.ts:41` |
| DELETE `/admin-api/pms/kb/group/delete` | `deleteGroup` @68 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeGroupService.deleteGroup` → PmsKnowledgeGroupServiceImpl:105 | `src/api/pms/kb/library/group/index.ts:46` |
| GET `/admin-api/pms/kb/group/list` | `getGroupList` @77 | — | `CommonResult<List<PmsKnowledgeGroupRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeGroupService.getGroupList` → PmsKnowledgeGroupServiceImpl:120；`PmsKnowledgeGroupService.getGroupLibraryCountMap` → PmsKnowledgeGroupServiceImpl:129 | `src/api/pms/kb/library/group/index.ts:21` |
| GET `/admin-api/pms/kb/group/get` | `getGroup` @89 | `@RequestParam("id") Long id` | `CommonResult<PmsKnowledgeGroupRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeGroupService.getGroup` → PmsKnowledgeGroupServiceImpl:155 | `src/api/pms/kb/library/group/index.ts:26` |
| PUT `/admin-api/pms/kb/group/move` | `moveLibraryToGroup` @98 | `@Valid @RequestBody PmsKnowledgeLibraryMoveGroupReqVO moveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeGroupService.moveLibraryToGroup` → PmsKnowledgeGroupServiceImpl:197 | `src/api/pms/kb/library/group/index.ts:51` |

#### PmsKnowledgeLibraryController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/PmsKnowledgeLibraryController.java`；共 5 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/library/create` | `createLibrary` @71 | `@Valid @RequestBody PmsKnowledgeLibrarySaveReqVO saveReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library:create` | `PmsKnowledgeLibraryService.createLibrary` → PmsKnowledgeLibraryServiceImpl:55 | `src/api/pms/kb/library/index.ts:57` |
| PUT `/admin-api/pms/kb/library/update` | `updateLibrary` @78 | `@Valid @RequestBody PmsKnowledgeLibrarySaveReqVO saveReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeLibraryService.updateLibrary` → PmsKnowledgeLibraryServiceImpl:74 | `src/api/pms/kb/library/index.ts:62` |
| DELETE `/admin-api/pms/kb/library/delete` | `deleteLibrary` @86 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeLibraryService.deleteLibrary` → PmsKnowledgeLibraryServiceImpl:89 | `src/api/pms/kb/library/index.ts:67` |
| GET `/admin-api/pms/kb/library/get` | `getLibrary` @95 | `@RequestParam("id") Long id` | `CommonResult<PmsKnowledgeLibraryRespVO>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeLibraryMemberService.validateLibraryReadable` → PmsKnowledgeLibraryMemberServiceImpl:74 | `src/api/pms/kb/library/index.ts:45` |
| GET `/admin-api/pms/kb/library/page` | `getLibraryPage` @105 | `@Valid PmsKnowledgeLibraryPageReqVO pageReqVO` | `CommonResult<PageResult<PmsKnowledgeLibraryRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeLibraryService.getLibraryPage` → PmsKnowledgeLibraryServiceImpl:120 | `src/api/pms/kb/library/index.ts:40` |

#### PmsKnowledgeLibraryMemberController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/PmsKnowledgeLibraryMemberController.java`；共 3 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| GET `/admin-api/pms/kb/library-member/list` | `getLibraryMemberList` @53 | `@RequestParam("libraryId") Long libraryId` | `CommonResult<List<PmsKnowledgeLibraryMemberRespVO>>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeLibraryMemberService.getLibraryMemberList` → PmsKnowledgeLibraryMemberServiceImpl:201 | `src/api/pms/kb/library/member/index.ts:25` |
| PUT `/admin-api/pms/kb/library-member/update-list` | `updateLibraryMemberList` @62 | `@Valid @RequestBody PmsKnowledgeLibraryUpdateMemberListReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:update` | `PmsKnowledgeLibraryMemberService.updateLibraryMemberList` → PmsKnowledgeLibraryMemberServiceImpl:208 | `src/api/pms/kb/library/member/index.ts:32` |
| DELETE `/admin-api/pms/kb/library-member/exit` | `exitLibrary` @70 | `@RequestParam("libraryId") Long libraryId` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:query` | `PmsKnowledgeLibraryMemberService.exitLibrary` → PmsKnowledgeLibraryMemberServiceImpl:261 | `src/api/pms/kb/library/member/index.ts:37` |

#### PmsKnowledgeLibraryTemplateController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/PmsKnowledgeLibraryTemplateController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| POST `/admin-api/pms/kb/library-template/create` | `createLibraryTemplate` @47 | `@Valid @RequestBody PmsKnowledgeLibraryTemplateSaveReqVO createReqVO` | `CommonResult<Long>` | RBAC：`pms:kb:library-template:create` | `PmsKnowledgeLibraryTemplateService.createLibraryTemplate` → PmsKnowledgeLibraryTemplateServiceImpl:46 | `src/api/pms/kb/library/template/index.ts:44` |
| PUT `/admin-api/pms/kb/library-template/update` | `updateLibraryTemplate` @55 | `@Valid @RequestBody PmsKnowledgeLibraryTemplateSaveReqVO updateReqVO` | `CommonResult<Boolean>` | RBAC：`pms:kb:library-template:update` | `PmsKnowledgeLibraryTemplateService.updateLibraryTemplate` → PmsKnowledgeLibraryTemplateServiceImpl:59 | `src/api/pms/kb/library/template/index.ts:49` |
| DELETE `/admin-api/pms/kb/library-template/delete` | `deleteLibraryTemplate` @64 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library-template:delete` | `PmsKnowledgeLibraryTemplateService.deleteLibraryTemplate` → PmsKnowledgeLibraryTemplateServiceImpl:71 | `src/api/pms/kb/library/template/index.ts:54` |
| GET `/admin-api/pms/kb/library-template/get` | `getLibraryTemplate` @73 | `@RequestParam("id") Long id` | `CommonResult<PmsKnowledgeLibraryTemplateRespVO>` | RBAC：`pms:kb:library-template:query` | `PmsKnowledgeLibraryTemplateService.getLibraryTemplate` → PmsKnowledgeLibraryTemplateServiceImpl:80 | `src/api/pms/kb/library/template/index.ts:37` |
| GET `/admin-api/pms/kb/library-template/simple-list` | `getSimpleLibraryTemplateList` @82 | — | `CommonResult<List<PmsKnowledgeLibraryTemplateRespVO>>` | 默认认证 / 无方法权限注解 | `PmsKnowledgeLibraryTemplateService.getLibraryTemplateList` → PmsKnowledgeLibraryTemplateServiceImpl:91 | `src/api/pms/kb/library/index.ts:51` |
| GET `/admin-api/pms/kb/library-template/page` | `getLibraryTemplatePage` @92 | `@Valid PmsKnowledgeLibraryTemplatePageReqVO pageReqVO` | `CommonResult<PageResult<PmsKnowledgeLibraryTemplateRespVO>>` | RBAC：`pms:kb:library-template:query` | 本地组装 / 直接组件 UNKNOWN | `src/api/pms/kb/library/template/index.ts:29` |

#### PmsKnowledgeRecycleController

来源：`yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/recycle/PmsKnowledgeRecycleController.java`；共 6 个映射方法。

| Method / URL | Controller 方法@行 | 请求签名 | 返回 | 权限控制类别 | 实际组件调用 / 实现位置 | 前端 API 同路径字面证据 |
|---|---|---|---|---|---|---|
| GET `/admin-api/pms/kb/recycle/library-list` | `getLibraryRecycleList` @52 | — | `CommonResult<List<PmsKnowledgeRecycleRespVO>>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeRecycleService.getLibraryRecycleList` → PmsKnowledgeRecycleServiceImpl:171 | `src/api/pms/kb/recycle/index.ts:43` |
| GET `/admin-api/pms/kb/recycle/content-list` | `getContentRecycleList` @60 | `@RequestParam("libraryId") Long libraryId` | `CommonResult<List<PmsKnowledgeRecycleRespVO>>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeRecycleService.getContentRecycleList` → PmsKnowledgeRecycleServiceImpl:176 | `src/api/pms/kb/recycle/index.ts:49` |
| GET `/admin-api/pms/kb/recycle/content-detail` | `getContentRecycleDetail` @71 | `@RequestParam("id") Long id` | `CommonResult<PmsKnowledgeRecycleDetailRespVO>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeRecycleService.getContentRecycleDetail` → PmsKnowledgeRecycleServiceImpl:194 | `src/api/pms/kb/recycle/index.ts:57` |
| GET `/admin-api/pms/kb/recycle/content-preview` | `getContentRecyclePreview` @80 | `@RequestParam("id") Long id, @RequestParam(value = "entityId", required = false) Long entityId` | `CommonResult<PmsKnowledgeRecyclePreviewRespVO>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeRecycleService.getContentRecyclePreview` → PmsKnowledgeRecycleServiceImpl:231 | `src/api/pms/kb/recycle/index.ts:65` |
| PUT `/admin-api/pms/kb/recycle/restore` | `restoreContentRecycle` @92 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeRecycleService.restoreContentRecycle` → PmsKnowledgeRecycleServiceImpl:306 | `src/api/pms/kb/recycle/index.ts:72` |
| DELETE `/admin-api/pms/kb/recycle/permanent-delete` | `deleteContentRecycle` @101 | `@RequestParam("id") Long id` | `CommonResult<Boolean>` | RBAC：`pms:kb:library:delete` | `PmsKnowledgeRecycleService.deleteContentRecycle` → PmsKnowledgeRecycleServiceImpl:329 | `src/api/pms/kb/recycle/index.ts:77` |

### 8.3 PMS Service 与 VO 结构索引

下列 Service 实现类定位用于 §8.2 组件列（路径与方法行组合定位）：

- PmsKnowledgeContentPermissionServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeContentPermissionServiceImpl.java`。
- PmsKnowledgeDocumentLabelServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentLabelServiceImpl.java`。
- PmsKnowledgeDocumentServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeDocumentServiceImpl.java`。
- PmsKnowledgeFolderServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/content/PmsKnowledgeFolderServiceImpl.java`。
- PmsKnowledgeDocumentCommentServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentCommentServiceImpl.java`。
- PmsKnowledgeDocumentLikeServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentLikeServiceImpl.java`。
- PmsKnowledgeDocumentShareServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeDocumentShareServiceImpl.java`。
- PmsKnowledgeFavoriteServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeFavoriteServiceImpl.java`。
- PmsKnowledgeFolderReadServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeFolderReadServiceImpl.java`。
- PmsKnowledgeInteractionTargetServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeInteractionTargetServiceImpl.java`。
- PmsKnowledgeViewRecordServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/interaction/PmsKnowledgeViewRecordServiceImpl.java`。
- PmsKnowledgeGroupServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeGroupServiceImpl.java`。
- PmsKnowledgeLibraryMemberServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryMemberServiceImpl.java`。
- PmsKnowledgeLibraryServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryServiceImpl.java`。
- PmsKnowledgeLibraryTemplateServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/library/PmsKnowledgeLibraryTemplateServiceImpl.java`。
- PmsKnowledgeRecycleServiceImpl — `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/service/kb/recycle/PmsKnowledgeRecycleServiceImpl.java`。

本节仅列源码字段（包括嵌套类字段）和继承关系；实际 Bean Validation、序列化及服务默认值须按具体接口核对。`PageParam` 见 §4.1。

- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/document/PmsKnowledgeDocumentCreateReqVO.java` — PmsKnowledgeDocumentCreateReqVO：`libraryId` Long；`folderId` Long；`parentId` Long；`title` String；`type` Integer；`content` String；`fileType` String；`fileSize` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/document/PmsKnowledgeDocumentMoveReqVO.java` — PmsKnowledgeDocumentMoveReqVO：`id` Long；`targetLibraryId` Long；`targetFolderId` Long；`targetParentId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/document/PmsKnowledgeDocumentRespVO.java` — PmsKnowledgeDocumentRespVO：`id` Long；`libraryId` Long；`permissionId` Long；`currentUserLevel` Integer；`downloadStatus` Boolean；`libraryName` String；`folderId` Long；`parentId` Long；`title` String；`contentSummary` String；`content` String；`previewUrl` String；`type` Integer；`fileType` String；`fileSize` Long；`status` Integer；`labelIds` List<Long>；`creatorUserId` Long；`creatorUserName` String；`favoriteStatus` Boolean；`likeStatus` Boolean；`likeUsers` List<LikeUser>；`createTime` LocalDateTime；`updateTime` LocalDateTime；嵌套 LikeUser：`id` Long；`nickname` String；`avatar` String。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/document/PmsKnowledgeDocumentSearchPageReqVO.java` — PmsKnowledgeDocumentSearchPageReqVO extends `PageParam`：`keyword` String；`libraryId` Long；`creatorUserId` Long；`updateTime` LocalDateTime[]。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/document/PmsKnowledgeDocumentUpdateReqVO.java` — PmsKnowledgeDocumentUpdateReqVO：`id` Long；`title` String；`content` String；`labelIds` List<Long>；`fileType` String；`fileSize` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/folder/PmsKnowledgeFolderMoveReqVO.java` — PmsKnowledgeFolderMoveReqVO：`id` Long；`targetLibraryId` Long；`targetParentId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/folder/PmsKnowledgeFolderRespVO.java` — PmsKnowledgeFolderRespVO：`id` Long；`libraryId` Long；`permissionId` Long；`currentUserLevel` Integer；`parentId` Long；`title` String；`childFolderCount` Integer；`documentCount` Integer；`status` Integer；`favoriteStatus` Boolean；`createTime` LocalDateTime；`updateTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/folder/PmsKnowledgeFolderSaveReqVO.java` — PmsKnowledgeFolderSaveReqVO：`id` Long；`libraryId` Long；`parentId` Long；`title` String。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/folder/PmsKnowledgeTreeRespVO.java` — PmsKnowledgeTreeRespVO：`libraryId` Long；`writeStatus` Boolean；`manageStatus` Boolean；`folders` List<FolderNode>；`documents` List<DocumentNode>；嵌套 FolderNode：`id` Long；`permissionId` Long；`currentUserLevel` Integer；`parentId` Long；`title` String；`children` List<FolderNode>；`documents` List<DocumentNode>；嵌套 DocumentNode：`id` Long；`permissionId` Long；`currentUserLevel` Integer；`parentId` Long；`title` String；`type` Integer；`fileType` String；`children` List<DocumentNode>。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/label/PmsKnowledgeDocumentLabelPageReqVO.java` — PmsKnowledgeDocumentLabelPageReqVO extends `PageParam`：`labelId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/label/PmsKnowledgeDocumentLabelRespVO.java` — PmsKnowledgeDocumentLabelRespVO：`id` Long；`name` String；`color` String；`createTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/label/PmsKnowledgeDocumentLabelSaveReqVO.java` — PmsKnowledgeDocumentLabelSaveReqVO：`id` Long；`name` String；`color` String。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/permission/PmsKnowledgeContentPermissionRespVO.java` — PmsKnowledgeContentPermissionRespVO：`id` Long；`libraryId` Long；`openStatus` Boolean；`openLevel` Integer；`creatorUserId` Long；`currentUserLevel` Integer；`members` List<Member>；嵌套 Member：`id` Long；`userId` Long；`userName` String；`deptId` Long；`deptName` String；`level` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/content/vo/permission/PmsKnowledgeContentPermissionUpdateReqVO.java` — PmsKnowledgeContentPermissionUpdateReqVO：`id` Long；`openStatus` Boolean；`openLevel` Integer；`members` List<Member>；嵌套 Member：`userId` Long；`deptId` Long；`level` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/comment/PmsKnowledgeDocumentCommentRespVO.java` — PmsKnowledgeDocumentCommentRespVO：`id` Long；`documentId` Long；`userId` Long；`userName` String；`mainId` Long；`replyUserId` Long；`replyUserName` String；`content` String；`createTime` LocalDateTime；`children` List<PmsKnowledgeDocumentCommentRespVO>。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/comment/PmsKnowledgeDocumentCommentSaveReqVO.java` — PmsKnowledgeDocumentCommentSaveReqVO：`documentId` Long；`mainId` Long；`replyUserId` Long；`content` String。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/favorite/PmsKnowledgeFavoritePageReqVO.java` — PmsKnowledgeFavoritePageReqVO extends `PageParam`：`type` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/favorite/PmsKnowledgeFavoriteSaveReqVO.java` — PmsKnowledgeFavoriteSaveReqVO：`type` Integer；`entityId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/PmsKnowledgeInteractionItemRespVO.java` — PmsKnowledgeInteractionItemRespVO：`id` Long；`type` Integer；`entityId` Long；`libraryId` Long；`libraryName` String；`name` String；`description` String；`folderId` Long；`documentId` Long；`fileType` String；`fileSize` Long；`targetUpdateTime` LocalDateTime；`createTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/share/PmsKnowledgeDocumentSharePublicRespVO.java` — PmsKnowledgeDocumentSharePublicRespVO：`id` Long；`title` String；`content` String；`previewUrl` String；`type` Integer；`fileType` String；`updateTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/share/PmsKnowledgeDocumentShareRespVO.java` — PmsKnowledgeDocumentShareRespVO：`id` Long；`documentId` Long；`shareUserIds` List<Long>；`token` String；`status` Integer；`createTime` LocalDateTime；`closeUserId` Long；`closeTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/share/PmsKnowledgeDocumentShareSaveReqVO.java` — PmsKnowledgeDocumentShareSaveReqVO：`documentId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/share/PmsKnowledgeDocumentShareUpdateMemberListReqVO.java` — PmsKnowledgeDocumentShareUpdateMemberListReqVO：`documentId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/interaction/vo/viewrecord/PmsKnowledgeRecentListRespVO.java` — PmsKnowledgeRecentListRespVO：`todayItems` List<PmsKnowledgeInteractionItemRespVO>；`yesterdayItems` List<PmsKnowledgeInteractionItemRespVO>；`recent30DayItems` List<PmsKnowledgeInteractionItemRespVO>。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/group/PmsKnowledgeGroupRespVO.java` — PmsKnowledgeGroupRespVO：`id` Long；`name` String；`sort` Integer；`type` Integer；`libraryCount` Integer；`createTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/group/PmsKnowledgeGroupSaveReqVO.java` — PmsKnowledgeGroupSaveReqVO：`id` Long；`name` String。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/group/PmsKnowledgeGroupSortReqVO.java` — PmsKnowledgeGroupSortReqVO：无独立字段 / UNKNOWN；嵌套 Item：`id` Long；`sort` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/group/PmsKnowledgeLibraryMoveGroupReqVO.java` — PmsKnowledgeLibraryMoveGroupReqVO：`libraryId` Long；`groupId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/library/PmsKnowledgeLibraryPageReqVO.java` — PmsKnowledgeLibraryPageReqVO extends `PageParam`：`name` String；`groupId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/library/PmsKnowledgeLibraryRespVO.java` — PmsKnowledgeLibraryRespVO：`id` Long；`name` String；`description` String；`openStatus` Boolean；`coverUrl` String；`creatorUserId` Long；`creatorUserName` String；`memberCount` Integer；`documentCount` Long；`fileCount` Long；`writeStatus` Boolean；`adminStatus` Boolean；`exitStatus` Boolean；`favoriteStatus` Boolean；`createTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/library/PmsKnowledgeLibrarySaveReqVO.java` — PmsKnowledgeLibrarySaveReqVO：`id` Long；`name` String；`description` String；`openStatus` Boolean；`coverUrl` String；`adminUserIds` List<Long>；`memberUserIds` List<Long>；`templateId` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/member/PmsKnowledgeLibraryMemberRespVO.java` — PmsKnowledgeLibraryMemberRespVO：`id` Long；`userId` Long；`nickname` String；`avatar` String；`deptId` Long；`deptName` String；`parentDeptId` Long；`parentDeptName` String；`level` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/member/PmsKnowledgeLibraryUpdateMemberListReqVO.java` — PmsKnowledgeLibraryUpdateMemberListReqVO：`libraryId` Long；`members` List<Member>；嵌套 Member：`userId` Long；`deptId` Long；`level` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/template/PmsKnowledgeLibraryTemplatePageReqVO.java` — PmsKnowledgeLibraryTemplatePageReqVO extends `PageParam`：`name` String；`status` Integer。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/template/PmsKnowledgeLibraryTemplateRespVO.java` — PmsKnowledgeLibraryTemplateRespVO：`id` Long；`name` String；`description` String；`coverUrl` String；`status` Integer；`sort` Integer；`documents` List<PmsKnowledgeLibraryTemplateSaveReqVO.Document>；`createTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/library/vo/template/PmsKnowledgeLibraryTemplateSaveReqVO.java` — PmsKnowledgeLibraryTemplateSaveReqVO：`id` Long；`name` String；`description` String；`coverUrl` String；`status` Integer；`sort` Integer；`documents` List<Document>；嵌套 Document：`title` String；`content` String。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/recycle/vo/PmsKnowledgeRecycleDetailRespVO.java` — PmsKnowledgeRecycleDetailRespVO：`root` PmsKnowledgeRecycleRespVO；`children` List<Item>；嵌套 Item：`id` Long；`type` Integer；`name` String；`parentId` Long；`folderId` Long；`deleteTime` LocalDateTime。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/recycle/vo/PmsKnowledgeRecyclePreviewRespVO.java` — PmsKnowledgeRecyclePreviewRespVO：`id` Long；`type` Integer；`name` String；`content` String；`fileType` String；`fileSize` Long。
- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/controller/admin/kb/recycle/vo/PmsKnowledgeRecycleRespVO.java` — PmsKnowledgeRecycleRespVO：`id` Long；`libraryId` Long；`type` Integer；`entityId` Long；`name` String；`fileSize` Long；`deleteUserId` Long；`deleteUserName` String；`deleteTime` LocalDateTime；`parentId` Long；`folderId` Long。

### 8.4 覆盖与发布边界

- 16 DO / 16 Mapper 均与 PMS fixture 建表一一对应，全部识别到 Service 实际 Mapper 调用；16 个主键、21 个普通索引、1 个唯一约束（分享表 token），fixture 无显式物理外键。
- 14 Controller / 62 个映射方法 / 62 个展开路径（无路径别名）；分布：ContentPermission=2、Document=6、DocumentLabel=6、Folder=6、DocumentComment=3、DocumentLike=2、DocumentShare=5、Favorite=4、ViewRecord=1、Group=7、Library=5、LibraryMember=3、LibraryTemplate=6、Recycle=6。
- 39 个本地 VO 文件，16 个 kb Service 实现类；前端同路径字面匹配 62/62 个方法。
- 根 `pom.xml:31` 与 `yudao-server/pom.xml:149` 的 PMS 模块/依赖目前均被注释；源码存在不代表默认应用已启用。完整部署 DDL、启动、权限、索引、接口和前端契约 `NOT_VERIFIED`。
- 与 AI1 的知识库、文档解析/索引和 RAG ACL 为独立域；已有 PMS 业务库、成员/内容权限、文档目录、互动及回收能力可评估复用，不应把 PMS 测试 DDL 当生产 schema；详见 `KNOWLEDGE-MODULE-AUDIT.md`。
