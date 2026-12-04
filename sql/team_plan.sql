-- 班组计划（按排产明细行 × 班组 × 日期 × 工序 分配）
-- 复用既有 manpower_assign 表，扩展颜色尺码等快照字段

ALTER TABLE `manpower_assign`
  ADD COLUMN `schedule_item_id` BIGINT DEFAULT NULL COMMENT '排产明细行ID' AFTER `schedule_id`,
  ADD COLUMN `team_name` VARCHAR(64) DEFAULT NULL COMMENT '班组名称快照' AFTER `team_id`,
  ADD COLUMN `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码快照' AFTER `schedule_item_id`,
  ADD COLUMN `color_name` VARCHAR(64) DEFAULT NULL COMMENT '颜色快照' AFTER `product_number`,
  ADD COLUMN `size_code` VARCHAR(64) DEFAULT NULL COMMENT '尺码快照' AFTER `color_name`,
  ADD COLUMN `step_name` VARCHAR(64) DEFAULT NULL COMMENT '工序名称快照' AFTER `step_code`,
  ADD COLUMN `assigned_by` VARCHAR(64) DEFAULT NULL COMMENT '分配人' AFTER `assigned_qty`,
  ADD COLUMN `assigned_time` DATETIME DEFAULT NULL COMMENT '分配时间' AFTER `assigned_by`,
  MODIFY COLUMN `worker_name` VARCHAR(50) DEFAULT NULL COMMENT '人员姓名（班组计划时留空）',
  ADD UNIQUE KEY `uk_tenant_assign` (`tenant_id`, `schedule_item_id`, `team_id`, `work_date`, `step_code`);

-- ------------------------------------------------------------------------------
-- 注册「班组计划」菜单（生产管理目录下）并授权
-- ------------------------------------------------------------------------------
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '班组计划', 'production_team_plan', 'MENU', '/app/production/team-plan', '📅', 15, 1, 1,
       '按班组与日期分配排产明细（颜色/尺码，工序选填）'
FROM `sys_menu` m
WHERE m.`menu_code` = 'production'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` x WHERE x.`menu_code` = 'production_team_plan');

INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'production_team_plan';

INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE r.`role_code` IN ('admin', 'TENANT_ADMIN')
  AND m.`menu_code` = 'production_team_plan';

SELECT '班组计划菜单初始化完成' AS result;
