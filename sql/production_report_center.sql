-- 注册「BI看板」一级菜单分类，并把「生产与薪酬报表」挂到该分类下。
-- 历史重复入口 report_production_wage 与 production_report_center 指向同一路由，这里停用旧的。
-- 新租户创建时由 TenantManageServiceImpl 自动授予全部启用菜单。

INSERT INTO `sys_menu`
(`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT 0, CONVERT(0x4249E79C8BE69DBF USING utf8mb4),
       'bi_dashboard', 'DIR', NULL, CONVERT(0xF09F938A USING utf8mb4), 15, 1, 1,
       CONVERT(0x424920E79C8BE69DBFE4B880E7BAA7E58886E7B1BBEFBC8CE689BFE8BDBDE7949FE4BAa7E4B88EE896AAE985ACE68AA5E8A1A8E7AD89E7BB8FE890A5E58886E69E90E585A5E58FA3 USING utf8mb4)
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_menu` m WHERE m.`menu_code` = 'bi_dashboard'
);

INSERT INTO `sys_menu`
(`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT b.`id`, CONVERT(0xE7949FE4BAA7E4B88EE896AAE985ACE68AA5E8A1A8 USING utf8mb4),
       'production_report_center', 'MENU', '/app/reports/center', CONVERT(0xF09F938A USING utf8mb4), 16, 1, 1,
       CONVERT(0xE59198E5B7A5E8AEA1E4BBB6E5B7A5E8B584E38081E4BAA7E9878FE591A82FE69C88E5BAA6E8B68BE58ABFE38081E68E92E4BAA7E5AE8CE68890E5BAA6E68AA5E8A1A8 USING utf8mb4)
FROM `sys_menu` b
WHERE b.`menu_code` = 'bi_dashboard'
  AND NOT EXISTS (
      SELECT 1 FROM `sys_menu` m WHERE m.`menu_code` = 'production_report_center'
  );

UPDATE `sys_menu` m
JOIN `sys_menu` b ON b.`menu_code` = 'bi_dashboard'
SET m.`parent_id` = b.`id`,
    m.`menu_name` = CONVERT(0xE7949FE4BAA7E4B88EE896AAE985ACE68AA5E8A1A8 USING utf8mb4),
    m.`menu_type` = 'MENU',
    m.`route_path` = '/app/reports/center',
    m.`icon` = CONVERT(0xF09F938A USING utf8mb4),
    m.`sort_no` = 16,
    m.`status` = 1,
    m.`visible` = 1
WHERE m.`menu_code` = 'production_report_center';

UPDATE `sys_menu` m
SET m.`status` = 0
WHERE m.`menu_code` = 'report_production_wage';

INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` IN ('bi_dashboard', 'production_report_center');

INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` IN ('bi_dashboard', 'production_report_center');

SELECT 'BI看板菜单注册完成' AS result;
