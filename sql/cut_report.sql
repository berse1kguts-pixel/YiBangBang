-- ------------------------------------------------------------------------------
-- 裁剪报工与床次工票二维码
-- 说明：
--   1. cut_plan 增加裁剪班组（计划级），下达前必须选择
--   2. cut_plan_bed 增加累计报工数 actual_qty 与工票二维码令牌 qr_token（下达时生成）
--   3. 新增 cut_report / cut_report_size 记录裁剪报工单及颜色尺码明细
--   4. 报工时累计回写 cut_plan_size.actual_qty、cut_plan_bed.actual_qty、
--      cut_plan.actual_cut_qty 与 ps_schedule_item.cut_qty
-- ------------------------------------------------------------------------------

-- 1. 裁剪计划：裁剪班组
ALTER TABLE `cut_plan`
  ADD COLUMN `team_id` BIGINT DEFAULT NULL COMMENT '裁剪班组ID' AFTER `actual_cut_qty`,
  ADD COLUMN `team_name` VARCHAR(100) DEFAULT NULL COMMENT '裁剪班组名称快照' AFTER `team_id`;

-- 2. 裁剪床次：累计报工数与工票二维码令牌
ALTER TABLE `cut_plan_bed`
  ADD COLUMN `actual_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '本床累计报工件数' AFTER `plan_qty`,
  ADD COLUMN `qr_token` VARCHAR(64) DEFAULT NULL COMMENT '床次工票二维码令牌' AFTER `remark`,
  ADD UNIQUE KEY `uk_bed_qr_token` (`qr_token`);

-- 3. 裁剪报工单
CREATE TABLE IF NOT EXISTS `cut_report` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `report_no` VARCHAR(64) NOT NULL COMMENT '报工单号',
  `report_type` VARCHAR(20) NOT NULL DEFAULT 'CUTTING' COMMENT '报工类型: CUTTING-裁剪报工',
  `cut_plan_id` BIGINT NOT NULL COMMENT '关联 cut_plan.id',
  `cut_plan_no` VARCHAR(64) NOT NULL COMMENT '裁剪单号快照',
  `bed_id` BIGINT NOT NULL COMMENT '关联 cut_plan_bed.id',
  `bed_no` VARCHAR(50) NOT NULL COMMENT '床号快照',
  `team_id` BIGINT DEFAULT NULL COMMENT '裁剪班组ID',
  `team_name` VARCHAR(100) DEFAULT NULL COMMENT '裁剪班组名称快照',
  `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码',
  `product_name` VARCHAR(150) DEFAULT NULL COMMENT '商品名称',
  `total_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '本次报工总件数',
  `source` VARCHAR(20) NOT NULL DEFAULT 'PC' COMMENT '报工来源: PC-电脑, QR-扫码',
  `report_user` VARCHAR(50) DEFAULT NULL COMMENT '报工人',
  `report_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报工时间',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_report_no` (`tenant_id`, `report_no`),
  KEY `idx_report_plan` (`tenant_id`, `cut_plan_id`),
  KEY `idx_report_bed` (`tenant_id`, `bed_id`),
  KEY `idx_report_type` (`tenant_id`, `report_type`, `report_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁剪报工单';

-- 4. 裁剪报工尺码明细
CREATE TABLE IF NOT EXISTS `cut_report_size` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `report_id` BIGINT NOT NULL COMMENT '关联 cut_report.id',
  `cut_plan_size_id` BIGINT NOT NULL COMMENT '关联 cut_plan_size.id',
  `color_name` VARCHAR(50) DEFAULT NULL COMMENT '颜色名称快照',
  `size_code` VARCHAR(50) DEFAULT NULL COMMENT '尺码编码快照',
  `report_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '本次报工件数',
  PRIMARY KEY (`id`),
  KEY `idx_report_size` (`report_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁剪报工尺码明细';

-- 5. 存量计划补齐裁剪班组（取租户下第一个启用的裁剪班组），避免历史单据无法报工
UPDATE `cut_plan` p
JOIN `production_team` t ON t.`tenant_id` = p.`tenant_id`
  AND t.`id` = (
    SELECT MIN(t2.`id`) FROM `production_team` t2
    WHERE t2.`tenant_id` = p.`tenant_id`
      AND t2.`status` = 'ENABLED'
      AND FIND_IN_SET('CUTTING', t2.`process_codes`) > 0
  )
SET p.`team_id` = t.`id`, p.`team_name` = t.`team_name`
WHERE p.`team_id` IS NULL;

SELECT '裁剪报工与床次工票数据库初始化完成' AS result;
