-- ==============================================================================
-- 委外加工（委外单头 + 扎包明细 + 委外回收单 + 回收明细）
-- 设计边界：账面/库存归金蝶，MES 只管扎包级实物流转（详见 docs/工程复盘避坑指南）
-- 说明：sys_menu 真实字段为 sort_no（非 sort_order）
-- ==============================================================================

-- ------------------------------------------------------------------
-- 1. 委外单头
-- ------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `os_outsource_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `order_no` VARCHAR(64) NOT NULL COMMENT '委外单号（如 WJ20261202001）',
  `factory_id` BIGINT NOT NULL COMMENT '外协工厂ID(md_factory.id)',
  `factory_name` VARCHAR(128) NOT NULL COMMENT '工厂名称快照',
  `outsource_type` VARCHAR(32) DEFAULT 'OTHER' COMMENT '委外类型：SEWING/PRINTING/EMBROIDERY/WASHING/PLEATING/BEADING/OTHER',
  `process_name` VARCHAR(128) DEFAULT NULL COMMENT '外协加工工序/工艺',
  `process_require` VARCHAR(500) DEFAULT NULL COMMENT '工艺要求/加工说明',
  `contact_person` VARCHAR(64) DEFAULT NULL COMMENT '工厂联系人快照',
  `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '工厂联系电话快照',
  `priority` VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT '优先级：NORMAL-普通 URGENT-加急',
  `expect_return_time` DATE DEFAULT NULL COMMENT '预计回厂日期',
  `send_time` DATETIME DEFAULT NULL COMMENT '发出时间',
  `send_by` VARCHAR(64) DEFAULT NULL COMMENT '发出人',
  `status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT-待发出 OUTSOURCING-委外中 PARTIAL_RETURNED-部分回收 RETURNED-全部回收 INSPECTED-已检合格 REWORK-返工中 SCRAPPED-已报废 CLOSED-已结束 CANCELLED-已取消',
  `total_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '发出总件数',
  `returned_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '已回收件数',
  `inspected_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '已质检件数',
  `qc_result` VARCHAR(16) DEFAULT NULL COMMENT '质检汇总：PASS-合格 REWORK-返工 SCRAP-报废',
  `last_return_time` DATETIME DEFAULT NULL COMMENT '最近回收时间',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_order_no` (`tenant_id`, `order_no`),
  KEY `idx_tenant_status` (`tenant_id`, `status`),
  KEY `idx_tenant_factory` (`tenant_id`, `factory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='委外加工单头';

-- ------------------------------------------------------------------
-- 2. 委外单明细（扎包）
-- ------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `os_bundle_dispatch` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `order_id` BIGINT DEFAULT NULL COMMENT '委外单头ID(os_outsource_order.id)',
  `dispatch_no` VARCHAR(64) NOT NULL COMMENT '明细号（如 WJ20261202001-01）',
  `bundle_id` BIGINT NOT NULL COMMENT '扎包ID(cut_bundle.id)',
  `bundle_no` VARCHAR(64) NOT NULL COMMENT '扎包号快照',
  `factory_id` BIGINT NOT NULL COMMENT '外协工厂ID(md_factory.id)',
  `factory_name` VARCHAR(128) NOT NULL COMMENT '工厂名称快照',
  `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '兼容旧数据：原批次号',
  `outsource_type` VARCHAR(32) DEFAULT NULL COMMENT '委外类型快照',
  `process_name` VARCHAR(128) DEFAULT NULL COMMENT '外协加工工序/工艺快照',
  `process_require` VARCHAR(500) DEFAULT NULL COMMENT '工艺要求快照',
  `contact_person` VARCHAR(64) DEFAULT NULL COMMENT '工厂联系人快照',
  `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '工厂联系电话快照',
  `priority` VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT '优先级：NORMAL-普通 URGENT-加急',
  `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码快照',
  `product_name` VARCHAR(128) DEFAULT NULL COMMENT '商品名称快照',
  `color_name` VARCHAR(64) DEFAULT NULL COMMENT '颜色快照',
  `size_code` VARCHAR(32) DEFAULT NULL COMMENT '尺码快照',
  `qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '发出件数',
  `returned_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '已回收件数',
  `send_time` DATETIME DEFAULT NULL COMMENT '发出时间',
  `expect_return_time` DATE DEFAULT NULL COMMENT '预计回厂日期',
  `actual_return_time` DATETIME DEFAULT NULL COMMENT '最近回收时间',
  `return_qty` DECIMAL(12,4) DEFAULT NULL COMMENT '最近一次回收件数',
  `status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '明细状态：DRAFT-待发出 SENT-已发出 PARTIAL_RETURNED-部分回收 RETURNED-已回收待检 INSPECTED-已检合格 REWORK-返工 SCRAPPED-报废 CLOSED-已结束 CANCELLED-已取消',
  `prev_status` VARCHAR(32) DEFAULT NULL COMMENT '发出前扎包状态（回厂合格后恢复，继续扫码流转）',
  `qc_record_id` BIGINT DEFAULT NULL COMMENT '关联质检记录ID(qc_record.id)',
  `qc_result` VARCHAR(32) DEFAULT NULL COMMENT '质检结果快照：PASS/REWORK/SCRAP',
  `kd_bill_no` VARCHAR(64) DEFAULT NULL COMMENT '预留：金蝶委外单号',
  `kd_sync_status` VARCHAR(20) DEFAULT 'NONE' COMMENT '预留：NONE/PENDING/SUCCESS/FAILED',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_dispatch_no` (`tenant_id`, `dispatch_no`),
  KEY `idx_tenant_status` (`tenant_id`, `status`),
  KEY `idx_tenant_order` (`tenant_id`, `order_id`),
  KEY `idx_tenant_bundle` (`tenant_id`, `bundle_id`),
  KEY `idx_tenant_batch` (`tenant_id`, `batch_no`),
  KEY `idx_tenant_factory` (`tenant_id`, `factory_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='委外加工单明细（扎包）';

-- ------------------------------------------------------------------
-- 3. 委外回收单头
-- ------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `os_outsource_return` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `return_no` VARCHAR(64) NOT NULL COMMENT '回收单号（如 HS20261202001）',
  `order_id` BIGINT NOT NULL COMMENT '委外单头ID',
  `order_no` VARCHAR(64) NOT NULL COMMENT '委外单号快照',
  `factory_id` BIGINT DEFAULT NULL COMMENT '外协工厂ID',
  `factory_name` VARCHAR(128) DEFAULT NULL COMMENT '工厂名称快照',
  `return_time` DATETIME DEFAULT NULL COMMENT '回收时间',
  `return_by` VARCHAR(64) DEFAULT NULL COMMENT '回收登记人',
  `status` VARCHAR(32) NOT NULL DEFAULT 'REGISTERED' COMMENT '状态：REGISTERED-已回收待检 INSPECTED-已质检',
  `total_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '本次回收件数',
  `inspected_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '已质检件数',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_return_no` (`tenant_id`, `return_no`),
  KEY `idx_tenant_order` (`tenant_id`, `order_id`),
  KEY `idx_tenant_status` (`tenant_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='委外回收单头';

-- ------------------------------------------------------------------
-- 4. 委外回收单明细
-- ------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `os_outsource_return_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `return_id` BIGINT NOT NULL COMMENT '回收单头ID',
  `dispatch_id` BIGINT NOT NULL COMMENT '委外单明细ID(os_bundle_dispatch.id)',
  `bundle_id` BIGINT DEFAULT NULL COMMENT '扎包ID',
  `bundle_no` VARCHAR(64) DEFAULT NULL COMMENT '扎包号快照',
  `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码快照',
  `product_name` VARCHAR(128) DEFAULT NULL COMMENT '商品名称快照',
  `color_name` VARCHAR(64) DEFAULT NULL COMMENT '颜色快照',
  `size_code` VARCHAR(32) DEFAULT NULL COMMENT '尺码快照',
  `return_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '回收件数',
  `defect_qty` INT NOT NULL DEFAULT 0 COMMENT '不良件数',
  `inspect_result` VARCHAR(16) DEFAULT NULL COMMENT '质检结果：PASS/REWORK/SCRAP',
  `qc_record_id` BIGINT DEFAULT NULL COMMENT '质检记录ID',
  `disposition` VARCHAR(255) DEFAULT NULL COMMENT '处理意见',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_return` (`tenant_id`, `return_id`),
  KEY `idx_tenant_dispatch` (`tenant_id`, `dispatch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='委外回收单明细';

-- 扎包状态扩展：外协中（cut_bundle.status 为 VARCHAR，无需改表结构，仅需代码枚举支持）
-- ALTER TABLE `cut_bundle` 无需变更

-- 注册「委外发出与回收」菜单，挂在生产管理（production）下，排在裁片分包与流转之后
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '委外发出与回收', 'outsource_dispatch', 'MENU', '/app/production/outsource', '🚚', 45, 1, 1, '委外单发出、回收登记与在途追踪'
FROM `sys_menu` m
WHERE m.`menu_code` = 'production'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'outsource_dispatch');

INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'outsource_dispatch';

INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE r.`role_code` IN ('PROD_MANAGER', 'CUT_LEADER', 'QC_INSPECTOR', 'ROLE_MERCHANDISER')
  AND m.`menu_code` = 'outsource_dispatch';

-- 验证：SELECT id, parent_id, menu_code, route_path, sort_no FROM sys_menu WHERE menu_code = 'outsource_dispatch';
