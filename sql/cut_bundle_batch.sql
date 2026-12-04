-- ------------------------------------------------------------------------------
-- 裁片分包：批次主表（cut_bundle_batch）迁移脚本
-- 适用：已执行过旧版 sql/cut_bundle.sql 的数据库
-- 说明：
--   1. 新增分包批次主表，一次分包 = 一条主记录
--   2. cut_bundle 增加 batch_id，指向所属批次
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

ALTER TABLE `cut_bundle`
  ADD COLUMN `batch_id` BIGINT DEFAULT NULL COMMENT '关联 cut_bundle_batch.id' AFTER `bundle_no`,
  ADD KEY `idx_bundle_batch` (`tenant_id`, `batch_id`);

SELECT '裁片分包批次表迁移完成' AS result;
