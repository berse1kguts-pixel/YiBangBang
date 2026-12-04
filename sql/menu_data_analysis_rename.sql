-- ==============================================================================
-- 数据分析类菜单改名 + 图标去重
-- ==============================================================================

UPDATE `sys_menu`
SET `menu_name` = '数据分析', `icon` = '📌'
WHERE `menu_code` = 'bi_dashboard';

UPDATE `sys_menu`
SET `menu_name` = '生产数据分析', `icon` = '🧾'
WHERE `menu_code` = 'production_report_center';

UPDATE `sys_menu`
SET `menu_name` = '金蝶数据分析', `icon` = '💼'
WHERE `menu_code` = 'kingdee_report';

SELECT `id`, `menu_name`, `menu_code`, `icon`
FROM `sys_menu`
WHERE `menu_code` IN ('bi_dashboard', 'production_report_center', 'kingdee_report')
ORDER BY `id`;
