-- ------------------------------------------------------------------------------
-- 生产排产闭环：状态流转（开工 / 完工 / 关闭）与任务单关闭
-- 说明：
--   1. ps_schedule 补齐开工、完工、关闭的操作人与时间，关闭原因单独留存
--   2. mo_task 接受状态新增 CLOSED（已关闭），并记录关闭信息
--   3. 增加 (tenant_id, status, created_time) 索引，支撑状态筛选与超期草稿回收
-- ------------------------------------------------------------------------------

-- 1. 排产单：状态流转留痕
ALTER TABLE `ps_schedule`
  ADD COLUMN `started_by` VARCHAR(50) DEFAULT NULL COMMENT '开工操作人' AFTER `audited_time`,
  ADD COLUMN `started_time` DATETIME DEFAULT NULL COMMENT '开工时间' AFTER `started_by`,
  ADD COLUMN `finished_by` VARCHAR(50) DEFAULT NULL COMMENT '完工操作人' AFTER `started_time`,
  ADD COLUMN `finished_time` DATETIME DEFAULT NULL COMMENT '完工时间' AFTER `finished_by`,
  ADD COLUMN `closed_by` VARCHAR(50) DEFAULT NULL COMMENT '关闭操作人' AFTER `finished_time`,
  ADD COLUMN `closed_time` DATETIME DEFAULT NULL COMMENT '关闭时间' AFTER `closed_by`,
  ADD COLUMN `close_reason` VARCHAR(255) DEFAULT NULL COMMENT '关闭原因' AFTER `closed_time`,
  ADD KEY `idx_status_created` (`tenant_id`, `status`, `created_time`);

-- 2. 生产任务单：关闭状态与留痕
ALTER TABLE `mo_task`
  MODIFY COLUMN `accept_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING'
    COMMENT '接受状态：PENDING-待接受 ACCEPTED-已接受 REJECTED-已拒绝 CLOSED-已关闭',
  ADD COLUMN `closed_by` VARCHAR(50) DEFAULT NULL COMMENT '关闭操作人' AFTER `reject_reason`,
  ADD COLUMN `closed_time` DATETIME DEFAULT NULL COMMENT '关闭时间' AFTER `closed_by`,
  ADD COLUMN `close_reason` VARCHAR(255) DEFAULT NULL COMMENT '关闭原因' AFTER `closed_time`;

SELECT '生产排产闭环初始化完成' AS result;
