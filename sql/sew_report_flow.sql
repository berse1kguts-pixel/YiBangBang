-- ------------------------------------------------------------------------------
-- 缝制扫码报工 + 扎单流转
-- 说明：
--   1. 报工即流转：扫扎号 → 选工序 → 报工，一次操作同时写报工、流转轨迹、更新扎状态
--   2. 一扎 = 颜色 + 尺码 + N 件成衣；整扎一次报完，数量 = N
--   3. 工序来自商品工艺路线（md_routing / md_routing_step），无路线则阻止报工
--   4. 工序自由选择，不强制按顺序；同工序编码去重
-- ------------------------------------------------------------------------------

-- 1. cut_bundle 扩展：扎的当前流转状态快照
ALTER TABLE `cut_bundle`
  ADD COLUMN `current_step_seq` INT DEFAULT NULL COMMENT '当前工序序号' AFTER `status`,
  ADD COLUMN `current_step_code` VARCHAR(50) DEFAULT NULL COMMENT '当前工序编码' AFTER `current_step_seq`,
  ADD COLUMN `current_step_name` VARCHAR(100) DEFAULT NULL COMMENT '当前工序名称' AFTER `current_step_code`,
  ADD COLUMN `team_id` BIGINT DEFAULT NULL COMMENT '当前所属班组ID' AFTER `current_step_name`,
  ADD COLUMN `team_name` VARCHAR(100) DEFAULT NULL COMMENT '当前班组名称快照' AFTER `team_id`,
  ADD COLUMN `issued_by` VARCHAR(50) DEFAULT NULL COMMENT '发扎人' AFTER `team_name`,
  ADD COLUMN `issued_time` DATETIME DEFAULT NULL COMMENT '发扎时间' AFTER `issued_by`,
  ADD COLUMN `finished_time` DATETIME DEFAULT NULL COMMENT '完工时间' AFTER `issued_time`,
  ADD COLUMN `qr_token` VARCHAR(64) DEFAULT NULL COMMENT '扎包二维码令牌（扎号，预留）' AFTER `finished_time`,
  ADD KEY `idx_bundle_status` (`tenant_id`, `status`),
  ADD KEY `idx_bundle_step` (`tenant_id`, `current_step_code`),
  ADD KEY `idx_bundle_team` (`tenant_id`, `team_id`);

-- 存量扎包状态：NORMAL → WAIT_ISSUE（待发扎），历史语义平滑过渡
UPDATE `cut_bundle` SET `status` = 'WAIT_ISSUE' WHERE `status` = 'NORMAL';

-- 2. 扎单流转流水表（只追加，不可变账本）
CREATE TABLE IF NOT EXISTS `cut_bundle_flow` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `bundle_id` BIGINT NOT NULL COMMENT '关联 cut_bundle.id',
  `bundle_no` VARCHAR(64) NOT NULL COMMENT '扎号快照',
  `action` VARCHAR(20) NOT NULL COMMENT '动作: REPORT-工序报工, QC-质检, VOID-作废',
  `routing_id` BIGINT DEFAULT NULL COMMENT '工艺路线ID',
  `routing_step_id` BIGINT DEFAULT NULL COMMENT '工艺路线工序ID',
  `step_seq` INT DEFAULT NULL COMMENT '工序序号',
  `step_code` VARCHAR(50) DEFAULT NULL COMMENT '工序编码',
  `step_name` VARCHAR(100) DEFAULT NULL COMMENT '工序名称',
  `team_id` BIGINT DEFAULT NULL COMMENT '班组ID',
  `team_name` VARCHAR(100) DEFAULT NULL COMMENT '班组名称快照',
  `qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '本次流转件数',
  `qualified_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '合格数',
  `defect_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '次品数',
  `report_id` BIGINT DEFAULT NULL COMMENT '关联 cut_report.id',
  `operator_id` VARCHAR(64) DEFAULT NULL COMMENT '操作人ID',
  `operator_name` VARCHAR(50) DEFAULT NULL COMMENT '操作人姓名',
  `source` VARCHAR(20) NOT NULL DEFAULT 'PC' COMMENT '来源: PC-电脑扫码枪, QR-扫码',
  `occurred_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_flow_bundle` (`tenant_id`, `bundle_id`),
  KEY `idx_flow_time` (`tenant_id`, `occurred_time`),
  KEY `idx_flow_step` (`tenant_id`, `step_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='扎单流转流水（只追加）';

-- 3. cut_report 扩展：工序报工维度（复用现有报工单，report_type=SEWING）
ALTER TABLE `cut_report`
  ADD COLUMN `bundle_id` BIGINT DEFAULT NULL COMMENT '关联扎包ID（工序报工）' AFTER `report_type`,
  ADD COLUMN `bundle_no` VARCHAR(64) DEFAULT NULL COMMENT '扎号快照' AFTER `bundle_id`,
  ADD COLUMN `routing_id` BIGINT DEFAULT NULL COMMENT '工艺路线ID' AFTER `bundle_no`,
  ADD COLUMN `routing_step_id` BIGINT DEFAULT NULL COMMENT '工艺路线工序ID' AFTER `routing_id`,
  ADD COLUMN `step_code` VARCHAR(50) DEFAULT NULL COMMENT '工序编码' AFTER `routing_step_id`,
  ADD COLUMN `step_name` VARCHAR(100) DEFAULT NULL COMMENT '工序名称' AFTER `step_code`,
  ADD COLUMN `piece_price` DECIMAL(12,4) DEFAULT NULL COMMENT '计件单价' AFTER `step_name`,
  ADD COLUMN `wage_amount` DECIMAL(12,2) DEFAULT NULL COMMENT '计件工资金额' AFTER `piece_price`,
  ADD COLUMN `worker_id` VARCHAR(64) DEFAULT NULL COMMENT '报工人ID' AFTER `wage_amount`,
  ADD KEY `idx_report_bundle` (`tenant_id`, `bundle_id`),
  ADD KEY `idx_report_step` (`tenant_id`, `step_code`);

SELECT '缝制扫码报工与流转结构初始化完成' AS result;
