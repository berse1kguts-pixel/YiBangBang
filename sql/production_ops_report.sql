-- 注册「生产经营报表」菜单，挂到「数据分析」一级分类下（与生产数据分析、金蝶数据分析并列）。
-- 新租户创建时由 TenantManageServiceImpl 自动授予全部启用菜单。

INSERT INTO `sys_menu`
(`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT b.`id`, CONVERT(0xE7949FE4BAA7E7BB8FE890A5E68AA5E8A1A8 USING utf8mb4),
       'production_ops_report', 'MENU', '/app/reports/ops', CONVERT(0xF09F9782EFB88F USING utf8mb4), 18, 1, 1,
       CONVERT(0xE7949FE4BAA7E7BB8FE890A5E68AA5E8A1A8EFBC9AE6ACBEE58FB7E68E92E4BAA7E4BAA4E69C9FE38081E6A0B8E896AAE6A0B8E7AE97E38081E59381E68EA7E4B88DE889AFE6988EE7BB86 USING utf8mb4)
FROM `sys_menu` b
WHERE b.`menu_code` = 'bi_dashboard'
  AND NOT EXISTS (
      SELECT 1 FROM `sys_menu` m WHERE m.`menu_code` = 'production_ops_report'
  );

UPDATE `sys_menu` m
JOIN `sys_menu` b ON b.`menu_code` = 'bi_dashboard'
SET m.`parent_id` = b.`id`,
    m.`menu_name` = CONVERT(0xE7949FE4BAA7E7BB8FE890A5E68AA5E8A1A8 USING utf8mb4),
    m.`menu_type` = 'MENU',
    m.`route_path` = '/app/reports/ops',
    m.`icon` = CONVERT(0xF09F9782EFB88F USING utf8mb4),
    m.`sort_no` = 18,
    m.`status` = 1,
    m.`visible` = 1
WHERE m.`menu_code` = 'production_ops_report';

INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'production_ops_report';

INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'production_ops_report';

SELECT '生产经营报表菜单注册完成' AS result;
