-- ==============================================================================
-- 班组计划与分配 v2 重构
-- 设计口径：一个排产明细行（颜色/尺码）对每个班组都是独立的一整批，
--          例如同一行 1000 件，裁剪组分 1000、缝制组也分 1000，互不占用。
--          一次分配 = 一个批次；批次内记录多行 × 多天的分配件数。不设工序字段。
-- ==============================================================================

-- 1. 分配批次主表（一次分配 = 一条批次）
CREATE TABLE IF NOT EXISTS `manpower_assign_batch` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL,
  `batch_no` VARCHAR(64) NOT NULL COMMENT '分配批次号',
  `team_id` BIGINT NOT NULL,
  `team_name` VARCHAR(64) DEFAULT NULL COMMENT '班组名称快照',
  `start_date` DATE NOT NULL COMMENT '分配起始日期',
  `end_date` DATE NOT NULL COMMENT '分配结束日期',
  `assign_mode` VARCHAR(16) NOT NULL DEFAULT 'MANUAL' COMMENT 'AUTO-自动平均排 MANUAL-手动排',
  `item_count` INT NOT NULL DEFAULT 0 COMMENT '明细行数',
  `total_qty` DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '分配总件数',
  `assigned_by` VARCHAR(64) DEFAULT NULL,
  `assigned_time` DATETIME DEFAULT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_no` (`tenant_id`, `batch_no`),
  KEY `idx_batch_date` (`tenant_id`, `start_date`, `end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班组计划分配批次';

-- 2. 分配明细表：去掉工序，改挂批次，唯一键改为 明细行×班组×日期
ALTER TABLE `manpower_assign`
  DROP INDEX `uk_tenant_assign`,
  DROP COLUMN `step_code`,
  DROP COLUMN `step_name`,
  ADD COLUMN `batch_id` BIGINT DEFAULT NULL COMMENT '分配批次ID' AFTER `id`,
  ADD COLUMN `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '分配批次号' AFTER `batch_id`,
  ADD UNIQUE KEY `uk_tenant_assign` (`tenant_id`, `schedule_item_id`, `team_id`, `work_date`);

-- 3. 菜单改名并调整到「裁片分包与流转」下方
UPDATE `sys_menu` SET `menu_name` = '班组计划与分配' WHERE `menu_code` = 'production_team_plan';
UPDATE `sys_menu` SET `sort_no` = 15 WHERE `menu_code` = 'production_report';
UPDATE `sys_menu` SET `sort_no` = 14 WHERE `menu_code` = 'production_team_plan';

SELECT '班组计划与分配 v2 重构完成' AS result;
