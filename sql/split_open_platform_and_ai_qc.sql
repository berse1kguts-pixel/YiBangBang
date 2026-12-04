-- ============================================================
-- 拆分「开放平台」与「AI 质检模型」为系统管理下两个独立菜单
-- ============================================================

-- 1. 将原「数据开放与AI中心」更名为「开放平台」
UPDATE `sys_menu`
SET `menu_name` = '开放平台',
    `icon` = '🌐',
    `remark` = '独立开放平台网关(ybb-open-gateway)：三方API、MCP智能体、吊挂数采接入与授权管理'
WHERE `menu_code` = 'system_open_center';

-- 2. 在系统管理(parent_id=17)下新增独立菜单「AI 质检模型」
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT 17, 'AI 质检模型', 'system_ai_qc_model', 'MENU', '/app/system/ai-qc-model', '🤖', 97, 1, 1, '成衣视觉质检多模态大模型配置与在线联调'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'system_ai_qc_model');

-- 3. 为所有现有租户自动开通「AI 质检模型」菜单权限
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM (SELECT DISTINCT `tenant_id` FROM `sys_tenant_menu`) t
CROSS JOIN (SELECT `id` FROM `sys_menu` WHERE `menu_code` = 'system_ai_qc_model' LIMIT 1) m
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_tenant_menu` tm WHERE tm.`tenant_id` = t.`tenant_id` AND tm.`menu_id` = m.`id`
);
