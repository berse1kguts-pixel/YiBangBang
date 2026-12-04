-- 注册「金蝶报表」菜单，挂到「BI看板」一级分类下。
-- 新租户创建时由 TenantManageServiceImpl 自动授予全部启用菜单。

INSERT INTO `sys_menu`
(`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT b.`id`, CONVERT(0xE98791E89DB6E68AA5E8A1A8 USING utf8mb4),
       'kingdee_report', 'MENU', '/app/reports/kingdee', CONVERT(0xF09F938A USING utf8mb4), 17, 1, 1,
       CONVERT(0xE98791E89DB6E99480E594AEE38081E7949FE4BAA7E4BBBBE58AA1E38081E5BA93E5AD98E4B88EE5BA94E694B6E7BB8FE890A5E68AA5E8A1A8 USING utf8mb4)
FROM `sys_menu` b
WHERE b.`menu_code` = 'bi_dashboard'
  AND NOT EXISTS (
      SELECT 1 FROM `sys_menu` m WHERE m.`menu_code` = 'kingdee_report'
  );

UPDATE `sys_menu` m
JOIN `sys_menu` b ON b.`menu_code` = 'bi_dashboard'
SET m.`parent_id` = b.`id`,
    m.`menu_name` = CONVERT(0xE98791E89DB6E68AA5E8A1A8 USING utf8mb4),
    m.`menu_type` = 'MENU',
    m.`route_path` = '/app/reports/kingdee',
    m.`icon` = CONVERT(0xF09F938A USING utf8mb4),
    m.`sort_no` = 17,
    m.`status` = 1,
    m.`visible` = 1
WHERE m.`menu_code` = 'kingdee_report';

INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'kingdee_report';

INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'kingdee_report';

SELECT '金蝶报表菜单注册完成' AS result;
