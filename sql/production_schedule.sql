-- ------------------------------------------------------------------------------
-- 生产排产：金蝶生产任务单同步、任务接受、排产单管理
-- 说明：
--   1. mo_task / mo_task_item 为金蝶生产任务单快照，本次补充「接受状态」等字段
--   2. ps_schedule / ps_schedule_item 为 MES 排产单，本次补充 BOM 快照字段
--   3. 生产排产菜单（production_schedule）已存在，此处只做租户授权兜底
-- ------------------------------------------------------------------------------

-- 1. 生产任务单快照：接受状态、生产车间、计划员、完工/领料/入库状态
ALTER TABLE `mo_task`
  ADD COLUMN `bill_close_state` VARCHAR(10) DEFAULT 'C' COMMENT '完工状态：C-未完工 S-已完工 H-手动完工' AFTER `bill_status`,
  ADD COLUMN `dept_id` VARCHAR(64) DEFAULT NULL COMMENT '生产车间ID' AFTER `bill_close_state`,
  ADD COLUMN `dept_name` VARCHAR(100) DEFAULT NULL COMMENT '生产车间名称' AFTER `dept_id`,
  ADD COLUMN `planner_id` VARCHAR(64) DEFAULT NULL COMMENT '计划员ID' AFTER `dept_name`,
  ADD COLUMN `planner_name` VARCHAR(50) DEFAULT NULL COMMENT '计划员名称' AFTER `planner_id`,
  ADD COLUMN `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间' AFTER `planner_name`,
  ADD COLUMN `auditor_name` VARCHAR(50) DEFAULT NULL COMMENT '审核人名称' AFTER `audit_time`,
  ADD COLUMN `pick_status` VARCHAR(10) DEFAULT NULL COMMENT '领料状态：1-未领料 2-部分领料 3-完全领料 4-超额领料' AFTER `auditor_name`,
  ADD COLUMN `io_status` VARCHAR(10) DEFAULT NULL COMMENT '入库执行状态：A-未执行 Z-部分执行 C-完全执行' AFTER `pick_status`,
  ADD COLUMN `accept_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '接受状态：PENDING-待接受 ACCEPTED-已接受 REJECTED-已拒绝' AFTER `io_status`,
  ADD COLUMN `accepted_by` VARCHAR(50) DEFAULT NULL COMMENT '接受人' AFTER `accept_status`,
  ADD COLUMN `accepted_time` DATETIME DEFAULT NULL COMMENT '接受时间' AFTER `accepted_by`,
  ADD COLUMN `reject_reason` VARCHAR(255) DEFAULT NULL COMMENT '拒绝原因' AFTER `accepted_time`,
  ADD COLUMN `kd_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '金蝶是否已删除：1-已删除 0-正常' AFTER `sync_time`,
  ADD KEY `idx_accept_status` (`tenant_id`, `accept_status`);

-- 2. 生产任务单商品行：BOM 与行级计划日期、辅助属性文本
ALTER TABLE `mo_task_item`
  ADD COLUMN `plan_start_date` DATE DEFAULT NULL COMMENT '行计划开工日期' AFTER `plan_qty`,
  ADD COLUMN `plan_end_date` DATE DEFAULT NULL COMMENT '行计划完工日期' AFTER `plan_start_date`,
  ADD COLUMN `bom_kd_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶BOM内码ID' AFTER `size_text`,
  ADD COLUMN `bom_number` VARCHAR(64) DEFAULT NULL COMMENT '金蝶BOM编码' AFTER `bom_kd_id`;

-- 3. 排产明细：补充 BOM 编码快照，兼容无 BOM 场景
ALTER TABLE `ps_schedule_item`
  MODIFY COLUMN `locked_bom_id` BIGINT DEFAULT NULL COMMENT '排产时锁定的 BOM ID (防后续版本漂移，无 BOM 时为空)',
  ADD COLUMN `bom_number` VARCHAR(64) DEFAULT NULL COMMENT '锁定BOM编码快照' AFTER `locked_bom_id`;

-- 4. 生产排产菜单授权兜底：确保存量租户都能看到该菜单
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT DISTINCT tm.`tenant_id`, m.`id`
FROM `sys_tenant_menu` tm
JOIN `sys_menu` m ON m.`menu_code` = 'production_schedule'
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_tenant_menu` x
  WHERE x.`tenant_id` = tm.`tenant_id` AND x.`menu_id` = m.`id`
);

-- 5. 修正菜单路由（若历史数据被改错）
UPDATE `sys_menu`
SET `route_path` = '/app/production/schedule'
WHERE `menu_code` = 'production_schedule'
  AND (`route_path` IS NULL OR `route_path` <> '/app/production/schedule');

SELECT '生产排产数据库初始化完成' AS result;
