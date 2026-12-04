-- ------------------------------------------------------------------------------
-- 初始化「生产跟单」角色与默认跟单员账号
-- ------------------------------------------------------------------------------

-- 1. 插入「生产跟单」角色
INSERT INTO `sys_role` (`tenant_id`, `role_code`, `role_name`, `remark`, `status`, `created_time`)
SELECT '1001', 'ROLE_MERCHANDISER', '生产跟单', '负责BOM用料核算、款式跟进与工艺协同', 1, NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_role` WHERE `tenant_id` = '1001' AND `role_code` = 'ROLE_MERCHANDISER'
);

-- 2. 插入默认跟单员用户「陈跟单」(gendan / 123456)
INSERT INTO `sys_user` (`tenant_id`, `username`, `password`, `real_name`, `phone`, `status`, `is_admin`, `mobile_view`, `created_time`)
SELECT '1001', 'gendan', '$2a$10$uS.hpvLVkpqqs.tIQ1z18unM/XRrZ/h7RU10wIY9CUyHv9BL6bkZW', '陈跟单', '13800000099', 1, 0, 'WORKER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_user` WHERE `tenant_id` = '1001' AND `username` = 'gendan'
);

-- 3. 关联跟单员角色
INSERT INTO `sys_user_role` (`tenant_id`, `user_id`, `role_id`)
SELECT '1001', u.`id`, r.`id`
FROM `sys_user` u
JOIN `sys_role` r ON r.`tenant_id` = '1001' AND r.`role_code` = 'ROLE_MERCHANDISER'
WHERE u.`tenant_id` = '1001' AND u.`username` = 'gendan'
  AND NOT EXISTS (
      SELECT 1 FROM `sys_user_role` ur
      WHERE ur.`tenant_id` = '1001' AND ur.`user_id` = u.`id` AND ur.`role_id` = r.`id`
  );

-- 4. 为「生产跟单」角色分配租户的所有菜单权限（全部30个菜单）
INSERT INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT '1001', r.`id`, tm.`menu_id`
FROM `sys_role` r
JOIN `sys_tenant_menu` tm ON tm.`tenant_id` = r.`tenant_id`
JOIN `sys_menu` m ON m.`id` = tm.`menu_id` AND m.`status` = 1
WHERE r.`tenant_id` = '1001' AND r.`role_code` = 'ROLE_MERCHANDISER'
  AND NOT EXISTS (
      SELECT 1 FROM `sys_role_menu` rm
      WHERE rm.`tenant_id` = '1001' AND rm.`role_id` = r.`id` AND rm.`menu_id` = tm.`menu_id`
  );
