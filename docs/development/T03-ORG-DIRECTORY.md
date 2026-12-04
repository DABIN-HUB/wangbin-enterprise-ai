# T03 首批：集团、企业目录与当前登录主体

2026-12-04：所有者确认 Q05/Q07/Q08/Q10/Q11/Q22 的建议。第一批只实现 `DEV-ENT-001-01` 和 `DEV-SEC-001-01` 的登录主体部分，不以开发授权替代 T02 验收。Q04 不在本批裁定。

## 本批开发顺序和接口

1. 复用 System 认证。只在有效的原登录租户下识别启用的后台账号；拒绝跨租户管理访问。它不是企业成员身份，也不返回知识授权。
2. 在 System 新建目录 API。所有对象由服务端生成 UUID；独立企业 `groupId=null`，归属可以变更而不修改企业 ID。目录对象通过独立的管理委派与账号及其登录租户关联，创建者在创建事务内取得该对象的目录管理委派。无默认存量授权，不授予知识或工具权限。
3. 在前端 `system/starcore/org/index` 接入动态菜单与 API。管理者可新增集团或独立企业、查看归属、更换或解除主集团、停用及查看变更历史。无权操作不按成功展示。
4. 仅提供新 StarCore 表和菜单的 MySQL 安装 SQL，位置 `sql/starcore-enterprise-ai.sql`；不修改框架原 SQL、不自动执行。

统一前缀 `/system/starcore/org`，复用框架 `CommonResult`。`type` 取 `GROUP`、`ENTERPRISE`；`id/groupId` 是字符串；`version` 是整数。目录页面权限 `starcore:org:query`，按钮 `starcore:org:create`、`starcore:org:update`，服务端还核对象级目录管理委派。

| 方法与路径 | 参数/请求体 | data |
|---|---|---|
| GET `/subject` | 无；仅返回本人账号，不接受指定用户/企业 | `{userId,loginTenantId}`，二者均为字符串 |
| GET `/page` | `type,pageNo,pageSize`，可选 `name`、`groupId`（后者仅限企业） | `{list,total}`；行 `{id,type,name,groupId,enabled,version}` |
| POST `/create` | `{type,name}`；企业从独立状态创建 | 新对象 ID 字符串 |
| PUT `/affiliation` | `{enterpriseId,groupId,version,reason}`；明确传 `null` 解除；省略目标不得解释为解除 | `true` |
| PUT `/disable` | `{id,version,reason}`；停用不可自动注销数据，先处理仍有关联的集团 | `true` |
| GET `/history` | `id,pageNo,pageSize` | `{list,total}`；行 `{action,fromGroupId,toGroupId,reason,changedAt}`；时间为字符串。操作 `CREATE/AFFILIATION/DISABLE` |

写操作校验当前版本；发生并发冲突时先刷新，由管理者重新判断，不自动重放。历史与目录写入同一事务；集团变更不生成任何成员、角色、知识授权或跨企业共享。涉及当前和目标集团的调整须有对应目录范围；条目不可见时不使用任意 ID 查询其详情。集团查询不包含下属企业的知识或私有成员数据。
