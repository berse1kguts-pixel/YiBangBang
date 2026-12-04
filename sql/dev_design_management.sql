-- ==============================================================================
-- 衣帮帮 MES · 研发设计模块（立项 / 制版 / 审版 / 核价）建表与菜单注册脚本
-- 目标库：MySQL 8.x / ybb_mes
-- 参考：docs/dev-design-and-cad-migration-spec.md
--       docs/cad-config-and-pattern-collaboration-design-spec.md
--
-- 【与规格文档的必要差异，均为适配目标库真实结构的修正】
-- 1. sys_menu 排序字段实际为 `sort_no`，文档写作 `sort_order` -> 已修正；
-- 2. sys_role_menu 含 NOT NULL 的 `tenant_id`，文档 INSERT 缺列 -> 已补；
-- 3. TEXT / JSON / LONGTEXT 列在 MySQL 8 不允许字面量 DEFAULT NULL -> 去掉 DEFAULT，保持隐式 NULL；
-- 4. dev_product_development 的 (tenant_id, project_no, is_deleted) 唯一键在「删除两次」时会撞键，
--    改为普通索引，编号唯一性由后端 Service 在 is_deleted=0 范围内校验。
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. 租户 WebCAD 在线转码与预览配置表
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cad_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `app_key` VARCHAR(128) NOT NULL DEFAULT '' COMMENT 'WebCAD AppKey',
  `app_secret` VARCHAR(1024) NOT NULL DEFAULT '' COMMENT 'WebCAD AppSecret (AES 加密存储)',
  `gateway_url` VARCHAR(255) NOT NULL DEFAULT 'https://2dviewer.apistore.huaweicloud.com/openapi/v1' COMMENT 'API网关地址',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1-启用, 0-停用',
  `remark` VARCHAR(500) DEFAULT '' COMMENT '备注说明',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_cad_config` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户WebCAD在线图纸预览配置表';

-- ------------------------------------------------------------------------------
-- 2. 产品开发与设计项目表
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `dev_product_development` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `project_no` VARCHAR(64) NOT NULL COMMENT '项目编号 (如 PRJ202611001)',
  `project_name` VARCHAR(128) NOT NULL COMMENT '项目名称',
  `style_no` VARCHAR(64) DEFAULT NULL COMMENT '关联款式编号/款号',
  `develop_wave` VARCHAR(64) DEFAULT NULL COMMENT '开发波段 (如 2026秋季第一波段)',
  `launch_time` VARCHAR(32) DEFAULT NULL COMMENT '计划上市时间 (YYYY-MM-DD)',
  `design_leader_id` VARCHAR(64) DEFAULT NULL COMMENT '设计负责人用户ID',
  `design_leader_name` VARCHAR(64) DEFAULT NULL COMMENT '设计负责人姓名',
  `project_members` VARCHAR(500) DEFAULT NULL COMMENT '项目协同成员姓名/ID(逗号分隔)',
  `pattern_maker_id` VARCHAR(64) DEFAULT NULL COMMENT '制版版师用户ID',
  `pattern_maker_name` VARCHAR(64) DEFAULT NULL COMMENT '制版版师姓名',
  `brand_position` VARCHAR(32) DEFAULT 'MASS' COMMENT '品牌定位: LUXURY/MID_HIGH/MID/MASS',
  `style_theme` VARCHAR(128) DEFAULT NULL COMMENT '风格主题',
  `target_customer_tags` VARCHAR(255) DEFAULT NULL COMMENT '目标客群标签',
  `plan_file_url` VARCHAR(500) DEFAULT NULL COMMENT '企划方案PDF文档URL',
  `trend_report_url` VARCHAR(500) DEFAULT NULL COMMENT '趋势报告URL',
  `reference_images` TEXT COMMENT '参考款式图URL列表 (JSON Array)',
  `is_pattern` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已制版: 1-是, 0-否',
  `pattern_time` DATETIME DEFAULT NULL COMMENT '制版完成时间',
  `review_status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '审版状态: DRAFT/PENDING/APPROVED/REJECTED',
  `is_synced_kd` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已同步金蝶商品: 1-是, 0-否',
  `kd_material_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶生成的物料/商品内码ID',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注说明',
  `created_by` VARCHAR(64) DEFAULT NULL,
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_by` VARCHAR(64) DEFAULT NULL,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-正常, 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_project_no` (`tenant_id`, `project_no`),
  KEY `idx_tenant_review` (`tenant_id`, `review_status`),
  KEY `idx_tenant_pattern_maker` (`tenant_id`, `pattern_maker_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='产品开发与设计项目表';

-- ------------------------------------------------------------------------------
-- 3. 款式制版说明与工艺设计表
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `dev_layout_style_desc` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_development_id` BIGINT NOT NULL COMMENT '关联 dev_product_development.id',
  `silhouette` VARCHAR(255) DEFAULT NULL COMMENT '廓形特征',
  `fabric_feature` VARCHAR(500) DEFAULT NULL COMMENT '面料特性描述',
  `craft_requirement` TEXT COMMENT '核心工艺要求',
  `cad_file_url` VARCHAR(500) DEFAULT NULL COMMENT '原始CAD图纸URL (.dwg/.dxf)',
  `cad_ocf_url` VARCHAR(500) DEFAULT NULL COMMENT '转码后OCF矢量切片文件URL',
  `cad_convert_status` VARCHAR(20) DEFAULT 'NONE' COMMENT '转码状态: NONE/CONVERTING/SUCCESS/FAILED',
  `size_params` JSON COMMENT '部位放码尺寸JSON规格',
  `craft_desc_rich` LONGTEXT COMMENT '工艺详细说明富文本',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_product_dev` (`tenant_id`, `product_development_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='款式制版说明与工艺设计表';

-- ------------------------------------------------------------------------------
-- 4. 制版工艺图纸与相册表
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `dev_layout_craft_image` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_development_id` BIGINT NOT NULL COMMENT '关联 dev_product_development.id',
  `image_url` VARCHAR(500) NOT NULL COMMENT '图纸/部件细节图片访问URL',
  `image_name` VARCHAR(128) DEFAULT NULL COMMENT '图片原文件名',
  `sort_order` INT NOT NULL DEFAULT 10 COMMENT '展示排序',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_dev_image` (`tenant_id`, `product_development_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='制版工艺图纸与相册表';

-- ------------------------------------------------------------------------------
-- 5. 设计评审与审版记录表
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `dev_design_review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_development_id` BIGINT NOT NULL COMMENT '关联 dev_product_development.id',
  `review_status` VARCHAR(32) NOT NULL COMMENT '评审结果: APPROVED/REJECTED',
  `review_remark` TEXT COMMENT '审版意见与修改要求',
  `reviewer_id` VARCHAR(64) DEFAULT NULL COMMENT '评审人ID',
  `reviewer_name` VARCHAR(64) NOT NULL COMMENT '评审人姓名',
  `review_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评审时间',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_dev_review` (`tenant_id`, `product_development_id`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设计评审与审版记录表';

-- ------------------------------------------------------------------------------
-- 6. 成本核价与出厂确价表
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `dev_firm_pricing` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_development_id` BIGINT NOT NULL COMMENT '关联 dev_product_development.id',
  `fabric_bom_json` JSON COMMENT '面料BOM成本明细',
  `accessory_bom_json` JSON COMMENT '辅料BOM成本明细',
  `style_colors` VARCHAR(255) DEFAULT NULL COMMENT '款式颜色列表 (逗号分隔)',
  `style_sizes` VARCHAR(255) DEFAULT NULL COMMENT '款式尺码列表 (逗号分隔)',
  `fabric_cost` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '面料成本小计',
  `accessory_cost` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '辅料成本小计',
  `processing_fee` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '车缝加工工价',
  `pattern_fee` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '制版打样分摊费',
  `logistics_fee` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '后整与物流运输费',
  `other_fee` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '其他杂费/税费',
  `unit_base_price` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '单件基准总成本价',
  `suggest_selling_price` DECIMAL(12,2) DEFAULT '0.00' COMMENT '建议出厂/销售价',
  `status` VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED' COMMENT '确价状态: DRAFT/CONFIRMED',
  `created_by` VARCHAR(64) DEFAULT NULL,
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_pricing_product` (`tenant_id`, `product_development_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成本核价与出厂确价表';

-- ==============================================================================
-- 7. 注册「研发设计」菜单与多租户权限
--    注意：sys_menu 真实字段为 sort_no（非 sort_order）；sys_role_menu 必须带 tenant_id
-- ==============================================================================
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT 0, '研发设计', 'dev_design_mgmt', 'DIR', NULL, '📐', 25, 1, 1, '服装产品开发、制版设计、审版与成本核价'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'dev_design_mgmt');

INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '产品开发', 'dev_project_manage', 'MENU', '/app/dev/project', '💡', 10, 1, 1, '企划选款与开发项目立项'
FROM `sys_menu` m WHERE m.`menu_code` = 'dev_design_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'dev_project_manage');

INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '制版设计', 'dev_layout_manage', 'MENU', '/app/dev/layout', '🖊️', 20, 1, 1, '版师工作台、款式说明与WebCAD在线图纸'
FROM `sys_menu` m WHERE m.`menu_code` = 'dev_design_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'dev_layout_manage');

INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '设计评审', 'dev_review_manage', 'MENU', '/app/dev/review', '🧐', 30, 1, 1, '设计总监审版、意见反馈与通过驳回'
FROM `sys_menu` m WHERE m.`menu_code` = 'dev_design_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'dev_review_manage');

INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '成本核价', 'dev_pricing_manage', 'MENU', '/app/dev/pricing', '💰', 40, 1, 1, '面辅料BOM成本核算、工费与出厂确价'
FROM `sys_menu` m WHERE m.`menu_code` = 'dev_design_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'dev_pricing_manage');

-- 赋权给所有现有租户（新建租户由 TenantManageServiceImpl.create 自动授予全部启用菜单）
INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` IN ('dev_design_mgmt', 'dev_project_manage', 'dev_layout_manage', 'dev_review_manage', 'dev_pricing_manage');

-- 赋权给管理员角色（自定义角色如需开放，可在「角色管理」中勾选）
INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE r.`role_code` IN ('admin', 'TENANT_ADMIN')
  AND m.`menu_code` IN ('dev_design_mgmt', 'dev_project_manage', 'dev_layout_manage', 'dev_review_manage', 'dev_pricing_manage');

-- ==============================================================================
-- 执行完成后请确认：
--   SELECT id, menu_code, route_path, sort_no FROM sys_menu WHERE menu_code LIKE 'dev_%';
-- ==============================================================================
