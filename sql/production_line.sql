-- ------------------------------------------------------------------------------
-- 产线（吊挂系统配置）
-- 说明：
--   1. 一条产线 = 服装厂一条吊挂线，配置品牌、服务器地址、端口等
--   2. 菜单位置：设备管理（menu_code=equipment） -> 产线
--   3. 品牌：INB-衣拿 SRJ-圣瑞思 TGT-特高特 JACK-杰克 OTHER-其他
-- ------------------------------------------------------------------------------

-- 1. 产线表
CREATE TABLE IF NOT EXISTS `production_line` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `line_code` VARCHAR(50) NOT NULL COMMENT '产线编码，如 PL-01',
  `line_name` VARCHAR(100) NOT NULL COMMENT '产线名称，如 缝制一线',
  `hanger_brand` VARCHAR(32) NOT NULL COMMENT '吊挂品牌：INB-衣拿 SRJ-圣瑞思 TGT-特高特 JACK-杰克 OTHER-其他',
  `workshop` VARCHAR(64) DEFAULT NULL COMMENT '所属车间',
  `line_leader` VARCHAR(50) DEFAULT NULL COMMENT '产线负责人',
  `protocol` VARCHAR(16) NOT NULL DEFAULT 'TCP' COMMENT '通信协议：TCP-私有协议 HTTP-接口 SERIAL-串口',
  `ip_address` VARCHAR(64) DEFAULT NULL COMMENT '服务器地址（IP 或域名）',
  `port` INT DEFAULT NULL COMMENT '端口',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-启用 DISABLED-停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_line_code` (`tenant_id`, `line_code`),
  KEY `idx_tenant_brand` (`tenant_id`, `hanger_brand`),
  KEY `idx_tenant_status` (`tenant_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='产线（吊挂系统配置）';

-- 2. 注册菜单：设备管理 -> 产线
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `status`, `visible`, `remark`)
SELECT m.`id`, '产线管理', 'equipment_production_line', 'MENU', '/app/equipment/production-line', '🧶', 43, 1, 1, '吊挂系统产线配置（品牌/IP/端口）'
FROM `sys_menu` m
WHERE m.`menu_code` = 'equipment'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'equipment_production_line');

-- 3. 授权给所有现有租户（新建租户由 TenantManageServiceImpl.create 自动授予全部启用菜单）
INSERT IGNORE INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM `sys_tenant` t
CROSS JOIN `sys_menu` m
WHERE m.`menu_code` = 'equipment_production_line';

-- 4. 授权给管理员角色
INSERT IGNORE INTO `sys_role_menu` (`tenant_id`, `role_id`, `menu_id`)
SELECT r.`tenant_id`, r.`id`, m.`id`
FROM `sys_role` r
CROSS JOIN `sys_menu` m
WHERE r.`role_code` IN ('admin', 'TENANT_ADMIN')
  AND m.`menu_code` = 'equipment_production_line';

-- 5. 演示产线（仅当租户 1001 还没有产线时写入）
INSERT INTO `production_line`
(`tenant_id`, `line_code`, `line_name`, `hanger_brand`, `workshop`, `line_leader`,
 `protocol`, `ip_address`, `port`, `status`, `remark`)
SELECT * FROM (
  SELECT '1001' AS tenant_id, 'PL-01' AS line_code, '缝制一线' AS line_name, 'INB' AS hanger_brand,
         '缝制一车间' AS workshop, '张伟' AS line_leader,
         'TCP' AS protocol, '192.168.1.101' AS ip_address, 9001 AS port,
         'ENABLED' AS status, '衣拿吊挂主产线' AS remark
  UNION ALL
  SELECT '1001', 'PL-02', '缝制二线', 'SRJ', '缝制二车间', '李娜',
         'HTTP', '192.168.1.102', 8080, 'ENABLED', '圣瑞思吊挂产线'
) demo
WHERE NOT EXISTS (SELECT 1 FROM `production_line` WHERE `tenant_id` = '1001');

SELECT '产线数据库初始化完成' AS result;
