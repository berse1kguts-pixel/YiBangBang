-- ==============================================================================
-- 委外重构：委外单头 + 回收单（已上线库执行）
-- 说明：MySQL 不支持 ADD COLUMN IF NOT EXISTS，脚本用 information_schema 判断后动态执行，
--       可直接整文件交给 mysql 客户端重复运行；全新库直接执行 outsourcing.sql 即可。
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
-- 2. 委外回收单头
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
-- 3. 委外回收单明细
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

-- ------------------------------------------------------------------
-- 4. 明细表补列：order_id / returned_qty
-- ------------------------------------------------------------------
SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'order_id') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `order_id` BIGINT DEFAULT NULL COMMENT '委外单头ID(os_outsource_order.id)' AFTER `tenant_id`",
    'SELECT 1')
);
PREPARE s1 FROM @ddl; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'returned_qty') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `returned_qty` DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '已回收件数' AFTER `qty`",
    'SELECT 1')
);
PREPARE s2 FROM @ddl; EXECUTE s2; DEALLOCATE PREPARE s2;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND INDEX_NAME = 'idx_tenant_order') = 0,
    'ALTER TABLE `os_bundle_dispatch` ADD KEY `idx_tenant_order` (`tenant_id`, `order_id`)',
    'SELECT 1')
);
PREPARE s3 FROM @ddl; EXECUTE s3; DEALLOCATE PREPARE s3;

-- ------------------------------------------------------------------
-- 5. 存量数据：把旧「一扎一单」按 batch_no 归并成委外单头
-- ------------------------------------------------------------------
UPDATE `os_bundle_dispatch`
SET `batch_no` = `dispatch_no`
WHERE `batch_no` IS NULL OR `batch_no` = '';

UPDATE `os_bundle_dispatch`
SET `returned_qty` = COALESCE(`return_qty`, 0)
WHERE `returned_qty` = 0 AND `return_qty` IS NOT NULL AND `return_qty` > 0;

INSERT INTO `os_outsource_order`
  (`tenant_id`, `order_no`, `factory_id`, `factory_name`, `outsource_type`, `process_name`, `process_require`,
   `contact_person`, `contact_phone`, `priority`, `expect_return_time`, `send_time`, `send_by`, `status`,
   `total_qty`, `returned_qty`, `inspected_qty`, `qc_result`, `last_return_time`, `remark`, `created_by`, `created_time`, `updated_time`)
SELECT
  d.`tenant_id`,
  d.`batch_no`,
  MAX(d.`factory_id`),
  MAX(d.`factory_name`),
  MAX(d.`outsource_type`),
  MAX(d.`process_name`),
  MAX(d.`process_require`),
  MAX(d.`contact_person`),
  MAX(d.`contact_phone`),
  MAX(d.`priority`),
  MAX(d.`expect_return_time`),
  MIN(d.`send_time`),
  MAX(d.`created_by`),
  CASE
    WHEN SUM(d.`status` = 'REWORK') > 0 THEN 'REWORK'
    WHEN SUM(d.`status` IN ('INSPECTED', 'SCRAPPED')) = COUNT(*) THEN IF(SUM(d.`status` = 'SCRAPPED') = COUNT(*), 'SCRAPPED', 'INSPECTED')
    WHEN SUM(d.`status` = 'RETURNED') = COUNT(*) THEN 'RETURNED'
    WHEN SUM(COALESCE(d.`returned_qty`, 0) > 0) > 0 THEN 'PARTIAL_RETURNED'
    WHEN SUM(d.`status` = 'CANCELLED') = COUNT(*) THEN 'CANCELLED'
    WHEN SUM(d.`status` = 'CLOSED') = COUNT(*) THEN 'CLOSED'
    ELSE 'OUTSOURCING'
  END,
  SUM(d.`qty`),
  SUM(COALESCE(d.`returned_qty`, 0)),
  SUM(CASE WHEN d.`status` IN ('INSPECTED', 'SCRAPPED') THEN d.`qty` ELSE 0 END),
  CASE
    WHEN SUM(d.`qc_result` = 'REWORK') > 0 THEN 'REWORK'
    WHEN SUM(d.`qc_result` = 'SCRAP') > 0 THEN 'SCRAP'
    WHEN SUM(d.`qc_result` = 'PASS') > 0 THEN 'PASS'
    ELSE NULL
  END,
  MAX(d.`actual_return_time`),
  MAX(d.`remark`),
  MAX(d.`created_by`),
  MIN(d.`created_time`),
  NOW()
FROM `os_bundle_dispatch` d
WHERE d.`order_id` IS NULL
  AND d.`batch_no` IS NOT NULL
  AND d.`batch_no` <> ''
  AND NOT EXISTS (
    SELECT 1 FROM `os_outsource_order` o
    WHERE o.`tenant_id` = d.`tenant_id` AND o.`order_no` = d.`batch_no`
  )
GROUP BY d.`tenant_id`, d.`batch_no`;

UPDATE `os_bundle_dispatch` d
JOIN `os_outsource_order` o
  ON o.`tenant_id` = d.`tenant_id`
 AND o.`order_no` = d.`batch_no`
SET d.`order_id` = o.`id`
WHERE d.`order_id` IS NULL;

-- 存量明细状态补全：待发/已发（旧数据没有 DRAFT/SENT，统一按已发出处理）
UPDATE `os_bundle_dispatch`
SET `status` = 'SENT'
WHERE `status` = 'OUTSOURCING';
