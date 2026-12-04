-- StarCore 001 / T03 组织目录。MySQL 8 / InnoDB。手动版本迁移，不由应用启动执行。
-- 前置：固定版 System 基础库、可识别且唯一的 /system 根菜单。此段不依赖 AI1 或 PMS。
-- 新库创建；存量库先核对同名对象及版本，不用 IF NOT EXISTS 掩盖结构差异。
-- DDL 隐式提交：如前次只执行了一部分，不可重跑整个版本段，先核对对象和备份。
CREATE TABLE starcore_org_node (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    tenant_id BIGINT NOT NULL COMMENT '登录管理域，非企业业务租户映射',
    kind VARCHAR(12) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    name VARCHAR(100) NOT NULL,
    group_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '当前主集团，独立企业为空',
    enabled BIT(1) NOT NULL DEFAULT b'1',
    revision INT NOT NULL,
    creator VARCHAR(64) NOT NULL, updater VARCHAR(64) NOT NULL,
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id), UNIQUE KEY uk_sc_org_tenant_node (tenant_id, id),
    KEY ix_sc_org_parent (tenant_id, group_id, enabled), KEY ix_sc_org_name (tenant_id, kind, name, id),
    CONSTRAINT fk_sc_org_parent FOREIGN KEY (tenant_id, group_id) REFERENCES starcore_org_node (tenant_id, id),
    CONSTRAINT ck_sc_org_kind CHECK (kind = 'ENTERPRISE' OR (kind = 'GROUP' AND group_id IS NULL)),
    CONSTRAINT ck_sc_org_revision CHECK (revision > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织目录；不授予企业内容权限';

CREATE TABLE starcore_org_steward (
    id BIGINT NOT NULL AUTO_INCREMENT, tenant_id BIGINT NOT NULL,
    node_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL, user_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL, updater VARCHAR(64) NOT NULL,
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id), UNIQUE KEY uk_sc_org_steward (tenant_id, node_id, user_id),
    KEY ix_sc_org_steward_user (tenant_id, user_id, deleted, node_id),
    CONSTRAINT fk_sc_org_steward FOREIGN KEY (tenant_id, node_id) REFERENCES starcore_org_node (tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对象级目录管理委派，非企业成员';

CREATE TABLE starcore_org_history (
    id BIGINT NOT NULL AUTO_INCREMENT, tenant_id BIGINT NOT NULL,
    node_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL, revision INT NOT NULL,
    action VARCHAR(16) NOT NULL, from_group_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL,
    to_group_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL, reason VARCHAR(300) NULL,
    creator VARCHAR(64) NOT NULL, updater VARCHAR(64) NOT NULL,
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id), UNIQUE KEY uk_sc_org_history (tenant_id, node_id, revision),
    CONSTRAINT fk_sc_org_history FOREIGN KEY (tenant_id, node_id) REFERENCES starcore_org_node (tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='目录版本事件；创建者为实际操作账号';

-- 菜单段按序串行安装。不覆盖已有路由或权限配置，不预设角色、租户、账号编号。
START TRANSACTION;
SET @sc_system = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/system' AND type = 1 AND deleted = 0);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, keep_alive)
SELECT '集团与企业目录', 'starcore:org:query', 2, 90, @sc_system, 'starcore-org', 'ep:office-building', 'system/starcore/org/index', 'StarcoreOrgDirectory', b'0'
WHERE @sc_system IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE deleted = 0 AND
   (permission = 'starcore:org:query' OR component = 'system/starcore/org/index' OR (parent_id = @sc_system AND path = 'starcore-org')));
SET @sc_org = (SELECT id FROM system_menu WHERE parent_id = @sc_system AND path = 'starcore-org' AND type = 2 AND deleted = 0
    AND permission = 'starcore:org:query' AND component = 'system/starcore/org/index');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path)
SELECT '新建目录对象', 'starcore:org:create', 3, 1, @sc_org, '' WHERE @sc_org IS NOT NULL AND NOT EXISTS
    (SELECT 1 FROM system_menu WHERE permission = 'starcore:org:create' AND deleted = 0);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path)
SELECT '调整归属或停用', 'starcore:org:update', 3, 2, @sc_org, '' WHERE @sc_org IS NOT NULL AND NOT EXISTS
    (SELECT 1 FROM system_menu WHERE permission = 'starcore:org:update' AND deleted = 0);
COMMIT;
