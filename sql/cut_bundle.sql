-- ------------------------------------------------------------------------------
-- 裁片分包（扎包）与条码打印
-- 说明：
--   1. 一次分包生成一条批次主记录（cut_bundle_batch），批次下按扎保存明细（cut_bundle）
--   2. 一个扎包只包含一个颜色 + 一个尺码
--   3. 分包数量由用户手动填写，累计不能超过该床次已报工件数
--   4. 成套分包：一扎 = 颜色 + 尺码 + N 件成衣，不涉及部位
--   5. 本期只做分包与标签打印，流转记录后续扩展
-- ------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `cut_bundle_batch` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `batch_no` VARCHAR(64) NOT NULL COMMENT '分包批次号',
  `cut_plan_id` BIGINT NOT NULL COMMENT '关联 cut_plan.id',
  `cut_plan_no` VARCHAR(64) NOT NULL COMMENT '裁剪单号快照',
  `schedule_no` VARCHAR(64) DEFAULT NULL COMMENT '排产单号快照',
  `bed_id` BIGINT NOT NULL COMMENT '关联 cut_plan_bed.id',
  `bed_no` VARCHAR(50) NOT NULL COMMENT '床号快照',
  `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码',
  `product_name` VARCHAR(150) DEFAULT NULL COMMENT '商品名称',
  `bundle_count` INT NOT NULL DEFAULT '0' COMMENT '批次扎数',
  `total_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '批次总件数',
  `status` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '状态: NORMAL-正常, VOID-已作废',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_by` VARCHAR(50) DEFAULT NULL COMMENT '创建人',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_batch_no` (`tenant_id`, `batch_no`),
  KEY `idx_batch_plan` (`tenant_id`, `cut_plan_id`),
  KEY `idx_batch_bed` (`tenant_id`, `bed_id`),
  KEY `idx_batch_time` (`tenant_id`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁片分包批次';

CREATE TABLE IF NOT EXISTS `cut_bundle` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `bundle_no` VARCHAR(64) NOT NULL COMMENT '扎包号',
  `batch_id` BIGINT DEFAULT NULL COMMENT '关联 cut_bundle_batch.id',
  `cut_plan_id` BIGINT NOT NULL COMMENT '关联 cut_plan.id',
  `cut_plan_no` VARCHAR(64) NOT NULL COMMENT '裁剪单号快照',
  `bed_id` BIGINT NOT NULL COMMENT '关联 cut_plan_bed.id',
  `bed_no` VARCHAR(50) NOT NULL COMMENT '床号快照',
  `cut_plan_size_id` BIGINT NOT NULL COMMENT '关联 cut_plan_size.id',
  `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码',
  `product_name` VARCHAR(150) DEFAULT NULL COMMENT '商品名称',
  `color_name` VARCHAR(50) DEFAULT NULL COMMENT '颜色名称',
  `size_code` VARCHAR(50) DEFAULT NULL COMMENT '尺码编码',
  `qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '本扎成衣件数 N',
  `status` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '状态: NORMAL-正常, VOID-已作废',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_by` VARCHAR(50) DEFAULT NULL COMMENT '创建人',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_bundle_no` (`tenant_id`, `bundle_no`),
  KEY `idx_bundle_batch` (`tenant_id`, `batch_id`),
  KEY `idx_bundle_plan` (`tenant_id`, `cut_plan_id`),
  KEY `idx_bundle_bed` (`tenant_id`, `bed_id`),
  KEY `idx_bundle_size` (`tenant_id`, `cut_plan_size_id`),
  KEY `idx_bundle_time` (`tenant_id`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁片扎包';

SELECT '裁片分包表初始化完成' AS result;
