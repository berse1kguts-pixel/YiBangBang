-- ==============================================================================
-- 工厂档案（外协加工厂基础资料）
-- 说明：sys_menu 真实字段为 sort_no（非 sort_order）
-- ==============================================================================

CREATE TABLE IF NOT EXISTS `md_factory` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `factory_code` VARCHAR(64) NOT NULL COMMENT '工厂编码（如 FAC_001）',
  `factory_name` VARCHAR(128) NOT NULL COMMENT '工厂名称',
  `contact_person` VARCHAR(50) DEFAULT NULL COMMENT '联系人',
  `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
  `address` VARCHAR(255) DEFAULT NULL COMMENT '地址',
  `process_caps` VARCHAR(500) DEFAULT NULL COMMENT '可承接工序ID串（逗号分隔，取 md_process.id）',
  `process_caps_name` VARCHAR(500) DEFAULT NULL COMMENT '可承接工序名称快照',
  `settle_type` VARCHAR(32) NOT NULL DEFAULT 'PIECE' COMMENT '结算方式：PIECE-按件 / PROCESS-按工序 / MONTH-按月',
  `status` VARCHAR(32) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-启用 / DISABLED-停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-否 1-是',
  `created_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_factory_code` (`tenant_id`, `factory_code`),
  KEY `idx_tenant_status` (`tenant_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外协加工厂档案';

-- 注册「工厂档案」菜单，挂在基础数据（master_data）下
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '工厂档案', 'factory_archive', 'MENU', '/app/master/factory', '🏗️', 40, 1, 1, '外协加工厂基础档案'
FROM `sys_menu` m
WHERE m.`menu_code` = 'master_data'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'factory_archive');

-- 已注册过的环境同步更换菜单图标（避免与其他菜单图标重复）
UPDATE `sys_menu`
SET `icon` = '🏗️'
WHERE `menu_code` = 'factory_archive'
  AND (`icon` IS NULL OR `icon` = '🏭');

-- 赋权给所有现有租户（新建租户由 TenantManageServiceImpl.create 自动授予全部启用菜单）
INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'factory_archive';

-- 赋权给管理员角色（自定义角色如需开放，可在「角色管理」中勾选）
INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE r.`role_code` IN ('PROD_MANAGER', 'CUT_LEADER', 'QC_INSPECTOR', 'ROLE_MERCHANDISER')
  AND m.`menu_code` = 'factory_archive';

-- 验证：SELECT id, parent_id, menu_code, route_path, sort_no FROM sys_menu WHERE menu_code = 'factory_archive';
