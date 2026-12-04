-- ------------------------------------------------------------------------------
-- 生产班组：班组主表 + 班组成员明细
-- 菜单挂在「基础数据」下，名称为「生产班组」
-- ------------------------------------------------------------------------------

-- 1. 班组主表
CREATE TABLE IF NOT EXISTS `production_team` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `team_code` VARCHAR(50) NOT NULL COMMENT '班组编码',
  `team_name` VARCHAR(100) NOT NULL COMMENT '班组名称',
  `workshop` VARCHAR(64) DEFAULT NULL COMMENT '所属车间',
  `process_codes` VARCHAR(200) NOT NULL COMMENT '班组职责编码，逗号分隔：CUTTING/SEWING/IRONING/PACKING/QUALITY/WAREHOUSE/OTHER',
  `leader_id` BIGINT DEFAULT NULL COMMENT '班组长用户ID',
  `leader_name` VARCHAR(50) DEFAULT NULL COMMENT '班组长姓名快照',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-启用 DISABLED-停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_team_code` (`tenant_id`, `team_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生产班组';

-- 2. 班组成员明细
CREATE TABLE IF NOT EXISTS `production_team_member` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `team_id` BIGINT NOT NULL COMMENT '班组ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `user_name` VARCHAR(50) NOT NULL COMMENT '成员姓名快照',
  `username` VARCHAR(50) DEFAULT NULL COMMENT '账号快照',
  `dept_name` VARCHAR(64) DEFAULT NULL COMMENT '部门快照',
  `phone` VARCHAR(32) DEFAULT NULL COMMENT '手机号快照',
  `is_leader` TINYINT NOT NULL DEFAULT 0 COMMENT '是否班组长：1-是 0-否',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_team_user` (`tenant_id`, `team_id`, `user_id`),
  KEY `idx_tenant_team` (`tenant_id`, `team_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班组成员';

-- 已存在班组成员表时补充账号、部门、手机号快照字段
ALTER TABLE `production_team_member`
  ADD COLUMN `username` VARCHAR(50) DEFAULT NULL COMMENT '账号快照' AFTER `user_name`,
  ADD COLUMN `dept_name` VARCHAR(64) DEFAULT NULL COMMENT '部门快照' AFTER `username`,
  ADD COLUMN `phone` VARCHAR(32) DEFAULT NULL COMMENT '手机号快照' AFTER `dept_name`;

-- 3. 新增菜单：基础数据 / 生产班组
INSERT INTO `sys_menu`
(`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT p.`id`, '生产班组', 'master_team', 'MENU', '/app/master/team', '👷', 24, 1, 1, '班组职责与成员管理'
FROM `sys_menu` p
WHERE p.`menu_code` = 'master_data'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'master_team');

-- 4. 将新菜单授权给所有已有菜单的租户
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT DISTINCT tm.`tenant_id`, m.`id`
FROM `sys_tenant_menu` tm
JOIN `sys_menu` m ON m.`menu_code` = 'master_team'
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_tenant_menu` x
  WHERE x.`tenant_id` = tm.`tenant_id` AND x.`menu_id` = m.`id`
);

-- 5. 演示租户班组数据（按班组编码幂等写入）
INSERT INTO `production_team`
(`tenant_id`, `team_code`, `team_name`, `workshop`, `process_codes`, `leader_id`, `leader_name`, `status`, `remark`)
SELECT '1001', 'CUT-01', '裁剪一组', '裁剪车间', 'CUTTING', 2, '张三', 'ENABLED', '负责裁床与裁片分包'
WHERE NOT EXISTS (SELECT 1 FROM `production_team` WHERE `tenant_id` = '1001' AND `team_code` = 'CUT-01');

INSERT INTO `production_team`
(`tenant_id`, `team_code`, `team_name`, `workshop`, `process_codes`, `leader_id`, `leader_name`, `status`, `remark`)
SELECT '1001', 'SEW-01', '缝制一组', '缝制一车间', 'SEWING', 1, '企业管理员', 'ENABLED', '负责缝制线生产'
WHERE NOT EXISTS (SELECT 1 FROM `production_team` WHERE `tenant_id` = '1001' AND `team_code` = 'SEW-01');

-- 6. 演示班组成员
INSERT INTO `production_team_member` (`tenant_id`, `team_id`, `user_id`, `user_name`, `is_leader`)
SELECT '1001', t.`id`, 2, '张三', 1 FROM `production_team` t
WHERE t.`tenant_id` = '1001' AND t.`team_code` = 'CUT-01'
  AND NOT EXISTS (SELECT 1 FROM `production_team_member` m
                  WHERE m.`tenant_id` = '1001' AND m.`team_id` = t.`id` AND m.`user_id` = 2);

INSERT INTO `production_team_member` (`tenant_id`, `team_id`, `user_id`, `user_name`, `is_leader`)
SELECT '1001', t.`id`, 1, '企业管理员', 0 FROM `production_team` t
WHERE t.`tenant_id` = '1001' AND t.`team_code` = 'CUT-01'
  AND NOT EXISTS (SELECT 1 FROM `production_team_member` m
                  WHERE m.`tenant_id` = '1001' AND m.`team_id` = t.`id` AND m.`user_id` = 1);

INSERT INTO `production_team_member` (`tenant_id`, `team_id`, `user_id`, `user_name`, `is_leader`)
SELECT '1001', t.`id`, 1, '企业管理员', 1 FROM `production_team` t
WHERE t.`tenant_id` = '1001' AND t.`team_code` = 'SEW-01'
  AND NOT EXISTS (SELECT 1 FROM `production_team_member` m
                  WHERE m.`tenant_id` = '1001' AND m.`team_id` = t.`id` AND m.`user_id` = 1);

INSERT INTO `production_team_member` (`tenant_id`, `team_id`, `user_id`, `user_name`, `is_leader`)
SELECT '1001', t.`id`, 2, '张三', 0 FROM `production_team` t
WHERE t.`tenant_id` = '1001' AND t.`team_code` = 'SEW-01'
  AND NOT EXISTS (SELECT 1 FROM `production_team_member` m
                  WHERE m.`tenant_id` = '1001' AND m.`team_id` = t.`id` AND m.`user_id` = 2);

-- 7. 回填班组成员的账号、部门、手机号快照
UPDATE `production_team_member` m
JOIN `sys_user` u ON u.`id` = m.`user_id` AND u.`tenant_id` = m.`tenant_id`
LEFT JOIN `sys_dept` d ON d.`id` = u.`dept_id` AND d.`tenant_id` = m.`tenant_id`
SET m.`username` = u.`username`,
    m.`dept_name` = d.`dept_name`,
    m.`phone` = u.`phone`
WHERE m.`username` IS NULL;

SELECT '生产班组数据库初始化完成' AS result;
