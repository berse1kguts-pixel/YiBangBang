-- ------------------------------------------------------------------------------
-- 衣帮帮制衣 MES · 仓储与库存管理模块（Warehouse Management）DDL 脚本
-- 遵循准则：代码求真、轻量原生、闭环流转、对接金蝶出入库
-- 包含表：
--   1. wh_material_issue / wh_material_issue_item  (生产领料与补料发料台账)
--   2. wh_packing_box / wh_packing_box_item        (后道成衣外箱与装箱明细)
--   3. wh_product_inbound / wh_product_inbound_box (成衣完工入库与箱单明细)
--   4. wh_kd_sync_log                              (金蝶出入库单据协同与补偿日志)
--   5. 注册「仓储管理」一级菜单与 4 个二级菜单，并赋权给各租户管理员
-- ------------------------------------------------------------------------------

-- ==============================================================
-- 1. 生产领料主表 (wh_material_issue)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_material_issue` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `issue_no` VARCHAR(64) NOT NULL COMMENT 'MES领料单号 (如 ISS20261119001)',
  `issue_type` VARCHAR(32) NOT NULL DEFAULT 'NORMAL' COMMENT '领料类型: NORMAL(正常领料), REPLENISH(超定额补料), SAMPLE(打样领料)',
  `task_id` BIGINT DEFAULT NULL COMMENT '关联本地 mo_task.id',
  `task_no` VARCHAR(64) DEFAULT NULL COMMENT '生产任务单号快照',
  `schedule_order_id` BIGINT DEFAULT NULL COMMENT '关联生产排产单ID',
  `product_id` BIGINT DEFAULT NULL COMMENT '成衣产品ID',
  `product_number` VARCHAR(64) DEFAULT NULL COMMENT '成衣款号',
  `product_name` VARCHAR(128) DEFAULT NULL COMMENT '成衣款名',
  `work_section` VARCHAR(32) NOT NULL DEFAULT 'CUTTING' COMMENT '领用工段: CUTTING(裁床领面料), SEWING(车缝领辅料), PACKING(后道领包材)',
  `team_id` BIGINT DEFAULT NULL COMMENT '领用班组ID',
  `team_name` VARCHAR(100) DEFAULT NULL COMMENT '领用班组名称',
  `status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT(待出库), ISSUED(已发料出库), SYNCED(金蝶已过账), CANCEL(已作废)',
  `kd_bill_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶生产领料单内码ID',
  `kd_bill_no` VARCHAR(64) DEFAULT NULL COMMENT '金蝶生产领料单号',
  `sync_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '金蝶同步状态: PENDING(待同步), SUCCESS(成功), FAILED(失败)',
  `sync_time` DATETIME DEFAULT NULL COMMENT '最后同步金蝶时间',
  `sync_error` VARCHAR(500) DEFAULT NULL COMMENT '金蝶同步失败原因',
  `issuer_id` VARCHAR(64) DEFAULT NULL COMMENT '发料仓管员ID',
  `issuer_name` VARCHAR(50) DEFAULT NULL COMMENT '发料仓管员姓名',
  `receiver_name` VARCHAR(50) DEFAULT NULL COMMENT '车间领料人姓名',
  `issue_time` DATETIME DEFAULT NULL COMMENT '发料出库时间',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '领料备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_issue_no` (`tenant_id`, `issue_no`),
  KEY `idx_tenant_task` (`tenant_id`, `task_no`),
  KEY `idx_tenant_status` (`tenant_id`, `status`),
  KEY `idx_tenant_sync` (`tenant_id`, `sync_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生产领料与补料发料单主表';

-- ==============================================================
-- 2. 生产领料明细表 (wh_material_issue_item)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_material_issue_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `issue_id` BIGINT NOT NULL COMMENT '关联 wh_material_issue.id',
  `task_material_id` BIGINT DEFAULT NULL COMMENT '关联 mo_task_material.id',
  `material_id` VARCHAR(64) DEFAULT NULL COMMENT '物料ID/金蝶物料内码',
  `material_number` VARCHAR(64) NOT NULL COMMENT '物料编码 (布号/辅料编码)',
  `material_name` VARCHAR(200) NOT NULL COMMENT '物料名称',
  `material_spec` VARCHAR(100) DEFAULT NULL COMMENT '物料规格/门幅/克重',
  `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '缸号/来料批次号',
  `unit_name` VARCHAR(50) DEFAULT '米' COMMENT '计量单位 (米/公斤/条/轴)',
  `plan_qty` DECIMAL(18,4) NOT NULL DEFAULT '0.0000' COMMENT '理论应领用量 (BOM定额*任务数)',
  `actual_qty` DECIMAL(18,4) NOT NULL DEFAULT '0.0000' COMMENT '实际发料用量 (扫码称重/实领)',
  `diff_qty` DECIMAL(18,4) GENERATED ALWAYS AS (`actual_qty` - `plan_qty`) VIRTUAL COMMENT '差异用量(正超领/负节约)',
  `warehouse_id` VARCHAR(64) DEFAULT NULL COMMENT '出库仓库ID (关联 md_warehouse.kd_id)',
  `warehouse_name` VARCHAR(100) DEFAULT NULL COMMENT '出库仓库名称',
  `barcode` VARCHAR(128) DEFAULT NULL COMMENT '扫码发料条码/匹条码',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_issue_id` (`tenant_id`, `issue_id`),
  KEY `idx_material` (`tenant_id`, `material_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生产领料单明细表';

-- ==============================================================
-- 3. 后道成衣外箱主表 (wh_packing_box)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_packing_box` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `box_no` VARCHAR(64) NOT NULL COMMENT '外箱箱唛编号 (如 BOX202611190001)',
  `task_id` BIGINT DEFAULT NULL COMMENT '关联生产任务单ID',
  `task_no` VARCHAR(64) DEFAULT NULL COMMENT '任务单号快照',
  `product_number` VARCHAR(64) NOT NULL COMMENT '成衣款号',
  `product_name` VARCHAR(128) NOT NULL COMMENT '成衣款名',
  `pack_type` VARCHAR(32) NOT NULL DEFAULT 'SOLID' COMMENT '装箱类型: SOLID(独色独码整装), MIX(混色混码配比装)',
  `total_qty` INT NOT NULL DEFAULT '0' COMMENT '本箱成衣总件数',
  `gross_weight` DECIMAL(10,2) DEFAULT NULL COMMENT '毛重 (kg)',
  `net_weight` DECIMAL(10,2) DEFAULT NULL COMMENT '净重 (kg)',
  `box_size` VARCHAR(50) DEFAULT NULL COMMENT '外箱规尺寸 (如 60*40*30cm)',
  `status` VARCHAR(32) NOT NULL DEFAULT 'SEALED' COMMENT '状态: PACKING(装箱中), SEALED(已封箱封条), INBOUNDED(已扫码入库), SHIPPED(已出库发货)',
  `packer_id` VARCHAR(64) DEFAULT NULL COMMENT '装箱打包人ID',
  `packer_name` VARCHAR(50) DEFAULT NULL COMMENT '装箱打包人姓名',
  `sealed_time` DATETIME DEFAULT NULL COMMENT '封箱时间',
  `inbound_id` BIGINT DEFAULT NULL COMMENT '关联入库单ID',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '箱唛备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_box_no` (`tenant_id`, `box_no`),
  KEY `idx_tenant_task` (`tenant_id`, `task_no`),
  KEY `idx_tenant_status` (`tenant_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后道成衣外箱/装箱主表';

-- ==============================================================
-- 4. 外箱装箱明细表 (wh_packing_box_item)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_packing_box_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `box_id` BIGINT NOT NULL COMMENT '关联 wh_packing_box.id',
  `bundle_id` BIGINT DEFAULT NULL COMMENT '关联裁床分扎 cut_bundle.id',
  `bundle_no` VARCHAR(64) DEFAULT NULL COMMENT '扎号条码',
  `color` VARCHAR(50) NOT NULL COMMENT '颜色',
  `size` VARCHAR(50) NOT NULL COMMENT '尺码',
  `qty` INT NOT NULL DEFAULT '1' COMMENT '装入件数',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_box_id` (`tenant_id`, `box_id`),
  KEY `idx_bundle` (`tenant_id`, `bundle_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外箱装箱明细表 (扎件构成)';

-- ==============================================================
-- 5. 成衣生产入库主表 (wh_product_inbound)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_product_inbound` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `inbound_no` VARCHAR(64) NOT NULL COMMENT 'MES入库单号 (如 INB20261119001)',
  `inbound_type` VARCHAR(32) NOT NULL DEFAULT 'PRODUCT' COMMENT '入库类型: PRODUCT(成衣生产完工入库), REWORK(返修复检入库)',
  `task_id` BIGINT DEFAULT NULL COMMENT '生产任务单ID',
  `task_no` VARCHAR(64) DEFAULT NULL COMMENT '任务单号快照',
  `product_number` VARCHAR(64) NOT NULL COMMENT '成衣款号',
  `product_name` VARCHAR(128) NOT NULL COMMENT '成衣款名',
  `warehouse_id` VARCHAR(64) NOT NULL COMMENT '入库仓库ID (关联 md_warehouse.kd_id)',
  `warehouse_name` VARCHAR(100) NOT NULL COMMENT '入库仓库名称 (如 成衣成品仓)',
  `total_box_qty` INT NOT NULL DEFAULT '0' COMMENT '入库总箱数',
  `total_piece_qty` INT NOT NULL DEFAULT '0' COMMENT '入库成衣总件数',
  `status` VARCHAR(32) NOT NULL DEFAULT 'INBOUNDED' COMMENT '状态: INBOUNDED(已扫码入库), SYNCED(金蝶已过账), CANCEL(已作废)',
  `kd_bill_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶产品入库单内码ID',
  `kd_bill_no` VARCHAR(64) DEFAULT NULL COMMENT '金蝶产品入库单号',
  `sync_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '金蝶同步状态: PENDING(待同步), SUCCESS(成功), FAILED(失败)',
  `sync_time` DATETIME DEFAULT NULL COMMENT '最后同步金蝶时间',
  `sync_error` VARCHAR(500) DEFAULT NULL COMMENT '金蝶同步失败原因',
  `inbound_user_id` VARCHAR(64) DEFAULT NULL COMMENT '入库仓管员ID',
  `inbound_user_name` VARCHAR(50) DEFAULT NULL COMMENT '入库仓管员姓名',
  `inbound_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库确认时间',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '入库备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_inbound_no` (`tenant_id`, `inbound_no`),
  KEY `idx_tenant_task` (`tenant_id`, `task_no`),
  KEY `idx_tenant_status` (`tenant_id`, `status`),
  KEY `idx_tenant_sync` (`tenant_id`, `sync_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成衣生产入库单主表';

-- ==============================================================
-- 6. 成品入库关联外箱表 (wh_product_inbound_box)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_product_inbound_box` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `inbound_id` BIGINT NOT NULL COMMENT '关联 wh_product_inbound.id',
  `box_id` BIGINT NOT NULL COMMENT '关联 wh_packing_box.id',
  `box_no` VARCHAR(64) NOT NULL COMMENT '箱唛编号',
  `piece_qty` INT NOT NULL DEFAULT '0' COMMENT '该箱成衣件数',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_inbound_box` (`tenant_id`, `inbound_id`),
  KEY `idx_box_id` (`tenant_id`, `box_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成品入库关联箱明细表';

-- ==============================================================
-- 7. 金蝶出入库单据协同与补偿日志 (wh_kd_sync_log)
-- ==============================================================
CREATE TABLE IF NOT EXISTS `wh_kd_sync_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `biz_type` VARCHAR(32) NOT NULL COMMENT '业务类型: ISSUE(生产领料单), INBOUND(产品入库单)',
  `biz_id` BIGINT NOT NULL COMMENT 'MES单据ID (issue_id 或 inbound_id)',
  `biz_no` VARCHAR(64) NOT NULL COMMENT 'MES单号',
  `kd_bill_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶返回内码ID',
  `kd_bill_no` VARCHAR(64) DEFAULT NULL COMMENT '金蝶单据编号',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态: SUCCESS(成功), FAILED(失败), RETRYING(重试中)',
  `retry_count` INT NOT NULL DEFAULT '0' COMMENT '已重试次数',
  `request_payload` LONGTEXT DEFAULT NULL COMMENT '发送给金蝶的请求JSON',
  `response_payload` LONGTEXT DEFAULT NULL COMMENT '金蝶返回的响应JSON',
  `error_msg` VARCHAR(1000) DEFAULT NULL COMMENT '错误信息快照',
  `cost_ms` BIGINT DEFAULT '0' COMMENT '调用耗时(毫秒)',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sync_biz` (`tenant_id`, `biz_type`, `biz_id`),
  KEY `idx_sync_status` (`tenant_id`, `status`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶出入库单据协同日志';

-- ==============================================================
-- 8. 注册「仓储管理」菜单与权限分配
-- ==============================================================
-- 一级目录: 仓储管理
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_order`, `status`, `visible`, `remark`)
SELECT 0, '仓储管理', 'warehouse_mgmt', 'DIR', NULL, '📦', 32, 1, 1, '车间领料、成品装箱与金蝶出入库闭环'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'warehouse_mgmt');

-- 二级菜单 1: 生产领料管理
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_order`, `status`, `visible`, `remark`)
SELECT m.`id`, '生产领料管理', 'wh_issue_manage', 'MENU', '/app/warehouse/issue', '📋', 10, 1, 1, '面料/辅料按工单领料发料台账'
FROM `sys_menu` m
WHERE m.`menu_code` = 'warehouse_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'wh_issue_manage');

-- 二级菜单 2: 成品装箱管理
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_order`, `status`, `visible`, `remark`)
SELECT m.`id`, '成品装箱管理', 'wh_packing_manage', 'MENU', '/app/warehouse/packing', '📦', 20, 1, 1, '成衣后道装箱、箱唛生成与外箱条码打印'
FROM `sys_menu` m
WHERE m.`menu_code` = 'warehouse_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'wh_packing_manage');

-- 二级菜单 3: 成品入库管理
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_order`, `status`, `visible`, `remark`)
SELECT m.`id`, '成品入库管理', 'wh_inbound_manage', 'MENU', '/app/warehouse/inbound', '📥', 30, 1, 1, '质检合格成衣入库、按箱入库与金蝶入库单'
FROM `sys_menu` m
WHERE m.`menu_code` = 'warehouse_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'wh_inbound_manage');

-- 二级菜单 4: 金蝶库存看板
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_order`, `status`, `visible`, `remark`)
SELECT m.`id`, '金蝶库存看板', 'wh_stock_view', 'MENU', '/app/warehouse/stock', '📊', 40, 1, 1, '面料仓/辅料仓/成品仓金蝶现存量实时监控'
FROM `sys_menu` m
WHERE m.`menu_code` = 'warehouse_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'wh_stock_view');

-- 二级菜单 5: 金蝶单据协同
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_order`, `status`, `visible`, `remark`)
SELECT m.`id`, '金蝶单据协同', 'wh_sync_log', 'MENU', '/app/warehouse/kd-sync', '🔄', 50, 1, 1, '领料单与入库单同步金蝶日志与一键重推'
FROM `sys_menu` m
WHERE m.`menu_code` = 'warehouse_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'wh_sync_log');

-- 赋权给所有现有租户
INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` IN ('warehouse_mgmt', 'wh_issue_manage', 'wh_packing_manage', 'wh_inbound_manage', 'wh_stock_view', 'wh_sync_log');

-- 赋权给所有租户的管理员角色
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE r.`role_code` IN ('admin', 'TENANT_ADMIN')
  AND m.`menu_code` IN ('warehouse_mgmt', 'wh_issue_manage', 'wh_packing_manage', 'wh_inbound_manage', 'wh_stock_view', 'wh_sync_log');

SELECT '仓储与库存管理模块（DDL 与菜单注册）初始化完成' AS result;
