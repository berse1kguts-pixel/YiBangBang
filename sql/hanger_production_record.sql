-- ------------------------------------------------------------------------------
-- 吊挂系统数采与产量管理 (Hanger Production Data Acquisition)
-- 说明：
--   1. hanger_config: 租户吊挂设备通信与数采配置（圣瑞斯 SRS、杰克 JACK、特高特 TGT、特盛 TESHG）
--   2. hanger_production_record: 统一接收数采工具推送的工位产量作业流水，多厂商统一标准模型，彻底终结动态分表
-- ------------------------------------------------------------------------------

-- 1. 租户吊挂数采配置表
CREATE TABLE IF NOT EXISTS `hanger_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `hanger_brand` VARCHAR(32) NOT NULL COMMENT '吊挂厂商代码: SRS(圣瑞斯), JACK(杰克), TGT(特高特), TESHG(特盛), OTHER(其他)',
  `brand_name` VARCHAR(64) NOT NULL COMMENT '吊挂品牌名称(如: 圣瑞斯智能吊挂, 杰克智缝, 特高特吊挂系统)',
  `line_name` VARCHAR(100) DEFAULT NULL COMMENT '产线/吊挂线别名称(如: 1号吊挂线, 缝制A线)',
  `auth_token` VARCHAR(128) DEFAULT NULL COMMENT '数采推送鉴权Token(用于现场SyncAgent向上推送时验签)',
  `conn_type` VARCHAR(32) NOT NULL DEFAULT 'HTTP_PUSH' COMMENT '对接方式: HTTP_PUSH-数采主动推送, DB_PULL-局域网中间库, API_PULL-局域网API',
  `config_params` JSON DEFAULT NULL COMMENT '扩展连接配置JSON(现场IP/端口/库名/账号等备份信息)',
  `is_enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用: 1-启用 0-停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_line` (`tenant_id`, `line_name`),
  KEY `idx_tenant_brand` (`tenant_id`, `hanger_brand`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户吊挂数采配置表';

-- 2. 统一吊挂工位作业与产量流水表 (多厂商标准归一化，支持日/周/月排行与大数据分析)
CREATE TABLE IF NOT EXISTS `hanger_production_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'MES全局自增主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `hanger_brand` VARCHAR(32) NOT NULL COMMENT '吊挂厂商: SRS / JACK / TGT / TESHG',
  `batch_id` VARCHAR(64) DEFAULT NULL COMMENT '数采批次号(UUID)',
  `source_record_id` VARCHAR(64) NOT NULL COMMENT '源系统记录唯一标识(如SRS的nid, TGT的主键, 杰克的自增ID)',
  `mo_no` VARCHAR(64) DEFAULT NULL COMMENT '制单号/生产任务单号(MONo / zdId)',
  `order_no` VARCHAR(64) DEFAULT NULL COMMENT '销售订单号(OrderNo / orderName)',
  `style_no` VARCHAR(64) DEFAULT NULL COMMENT '款号(StyleNo / styleId)',
  `style_desc` VARCHAR(150) DEFAULT NULL COMMENT '款式描述',
  `color_no` VARCHAR(64) DEFAULT NULL COMMENT '颜色编号',
  `color_name` VARCHAR(64) DEFAULT NULL COMMENT '颜色名称',
  `size_name` VARCHAR(64) DEFAULT NULL COMMENT '尺码名称',
  `work_shop` VARCHAR(64) DEFAULT NULL COMMENT '车间名称',
  `work_line` VARCHAR(64) DEFAULT NULL COMMENT '产线/吊挂线别',
  `station_no` VARCHAR(64) DEFAULT NULL COMMENT '工位号/机台号(StationID)',
  `emp_id` VARCHAR(64) DEFAULT NULL COMMENT '员工工号(EmpID / employeeId)',
  `emp_name` VARCHAR(64) DEFAULT NULL COMMENT '员工姓名(EmpName / employeeName)',
  `operation_code` VARCHAR(64) DEFAULT NULL COMMENT '工序代码(SeqCode / operationCode)',
  `operation_name` VARCHAR(100) DEFAULT NULL COMMENT '工序名称(SeqName / operationDesc)',
  `qty` INT NOT NULL DEFAULT 1 COMMENT '产出合格件数(Qty / quantity)',
  `fail_qty` INT NOT NULL DEFAULT 0 COMMENT '返工/不良件数',
  `pay_rate` DECIMAL(10,4) DEFAULT 0.0000 COMMENT '工价单价(Price / payRate)',
  `total_money` DECIMAL(12,4) DEFAULT 0.0000 COMMENT '计件金额小计',
  `sam` DECIMAL(10,4) DEFAULT 0.0000 COMMENT '标准工时SAM',
  `work_time` DATETIME NOT NULL COMMENT '工位过站打卡时间(dDate / ShtDate / odpDate)',
  `begin_time` DATETIME DEFAULT NULL COMMENT '工序开始作业时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '工序完成作业时间',
  `cycle_time_seconds` INT DEFAULT NULL COMMENT '工时节拍耗时(秒)',
  `rack_card` VARCHAR(64) DEFAULT NULL COMMENT '衣架号/吊挂卡号',
  `raw_data` JSON DEFAULT NULL COMMENT '源系统原始扩展报文快照(保留全部厂商原生特征字段以防遗漏)',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'MES入库时间',
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_brand_source` (`tenant_id`, `hanger_brand`, `source_record_id`),
  KEY `idx_tenant_work_time` (`tenant_id`, `work_time`),
  KEY `idx_tenant_mo_no` (`tenant_id`, `mo_no`),
  KEY `idx_tenant_emp_time` (`tenant_id`, `emp_name`, `work_time`),
  KEY `idx_tenant_station` (`tenant_id`, `station_no`, `work_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='吊挂工位作业与产量流水表';

-- 3. 预置菜单：设备管理 -> 吊挂产量报表
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT m.`id`, '吊挂产量报表', 'equipment_hanger_yield', 'MENU', '/app/equipment/hanger-yield', '📊', 44, 1, 1, '吊挂工位产量明细、人员排行与导出'
FROM `sys_menu` m
WHERE m.`menu_code` = 'equipment'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'equipment_hanger_yield');

INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM (SELECT DISTINCT `tenant_id` FROM `sys_tenant_menu`) t
CROSS JOIN (SELECT `id` FROM `sys_menu` WHERE `menu_code` = 'equipment_hanger_yield' LIMIT 1) m
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_tenant_menu` tm WHERE tm.`tenant_id` = t.`tenant_id` AND tm.`menu_id` = m.`id`
);
