-- ------------------------------------------------------------------------------
-- 设备管理：设备台账 + 设备巡检
-- 说明：
--   1. 设备台账复用已有 equipment 表，补充设备类型、品牌、位置、供应商等信息
--   2. 设备巡检新增 equipment_inspection 表，记录巡检结果与异常处理闭环
-- ------------------------------------------------------------------------------

-- 1. 扩展设备台账表
ALTER TABLE `equipment`
  ADD COLUMN `eq_type` VARCHAR(32) NOT NULL DEFAULT 'SEWING' COMMENT '设备类型：SEWING-缝制 CUTTING-裁剪 IRONING-整烫 PACKING-包装 QUALITY-质检 OTHER-其他' AFTER `eq_name`,
  ADD COLUMN `brand` VARCHAR(64) DEFAULT NULL COMMENT '品牌' AFTER `model`,
  ADD COLUMN `location` VARCHAR(128) DEFAULT NULL COMMENT '安装位置' AFTER `workshop`,
  ADD COLUMN `supplier` VARCHAR(128) DEFAULT NULL COMMENT '供应商' AFTER `keeper`,
  ADD COLUMN `purchase_date` DATE DEFAULT NULL COMMENT '采购日期' AFTER `supplier`,
  ADD COLUMN `enabled_date` DATE DEFAULT NULL COMMENT '启用日期' AFTER `purchase_date`,
  ADD COLUMN `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注' AFTER `status`,
  ADD COLUMN `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER `created_time`;

-- 2. 设备巡检记录表
CREATE TABLE IF NOT EXISTS `equipment_inspection` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `inspection_no` VARCHAR(32) NOT NULL COMMENT '巡检单号',
  `equipment_id` BIGINT NOT NULL COMMENT '设备ID',
  `eq_code` VARCHAR(50) NOT NULL COMMENT '设备编码快照',
  `eq_name` VARCHAR(100) NOT NULL COMMENT '设备名称快照',
  `inspect_type` VARCHAR(20) NOT NULL DEFAULT 'DAILY' COMMENT '巡检类型：DAILY-日常 WEEKLY-周检 MONTHLY-月检 SPECIAL-专项',
  `inspector` VARCHAR(50) NOT NULL COMMENT '巡检人',
  `inspect_time` DATETIME NOT NULL COMMENT '巡检时间',
  `result` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '巡检结果：NORMAL-正常 ABNORMAL-异常',
  `problem_desc` VARCHAR(500) DEFAULT NULL COMMENT '异常描述',
  `handle_status` VARCHAR(20) DEFAULT NULL COMMENT '处理状态：PENDING-待处理 DONE-已处理，正常记录为空',
  `handler` VARCHAR(50) DEFAULT NULL COMMENT '处理人',
  `handle_time` DATETIME DEFAULT NULL COMMENT '处理时间',
  `handle_remark` VARCHAR(500) DEFAULT NULL COMMENT '处理说明',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_inspection_no` (`tenant_id`, `inspection_no`),
  KEY `idx_tenant_equipment` (`tenant_id`, `equipment_id`),
  KEY `idx_tenant_inspect_time` (`tenant_id`, `inspect_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备巡检记录';

-- 3. 演示租户设备台账初始化（仅当该租户还没有设备时写入）
INSERT INTO `equipment`
(`tenant_id`, `eq_code`, `eq_name`, `eq_type`, `model`, `brand`, `workshop`, `location`,
 `keeper`, `supplier`, `purchase_date`, `enabled_date`, `status`, `remark`)
SELECT * FROM (
  SELECT '1001' AS tenant_id, 'SEW-001' AS eq_code, '电脑平缝机' AS eq_name, 'SEWING' AS eq_type,
         'DDL-9000C' AS model, 'JUKI' AS brand, '缝制一车间' AS workshop, 'A 区-01' AS location,
         '张伟' AS keeper, '重机（上海）' AS supplier, '2023-03-15' AS purchase_date,
         '2023-03-20' AS enabled_date, 'NORMAL' AS status, '主缝制线平缝工序' AS remark
  UNION ALL
  SELECT '1001', 'SEW-002', '电脑包缝机', 'SEWING', 'C4', '杰克', '缝制一车间', 'A 区-06',
         '李娜', '杰克科技', '2023-05-10', '2023-05-18', 'NORMAL', '包缝工序'
  UNION ALL
  SELECT '1001', 'CUT-001', '自动裁床', 'CUTTING', 'HY-H2007J', '和鹰', '裁剪车间', '裁床区',
         '王强', '和鹰科技', '2022-11-02', '2022-11-10', 'NORMAL', '自动裁床线'
  UNION ALL
  SELECT '1001', 'IRN-001', '蒸汽整烫台', 'IRONING', 'WJ-2000', '威捷', '整烫车间', 'B 区-03',
         '赵敏', '威捷机械', '2021-08-18', '2021-09-01', 'MAINT', '待更换蒸汽阀门'
  UNION ALL
  SELECT '1001', 'QCK-001', '验布机', 'QUALITY', 'YT-1800', '易特', '质检部', '验布区',
         '陈静', '易特机械', '2024-01-12', '2024-01-20', 'NORMAL', '来料验布'
  UNION ALL
  SELECT '1001', 'PCK-001', '自动打包机', 'PACKING', 'YC-600', '永创', '包装车间', '包装线-02',
         '刘洋', '永创智能', '2022-06-25', '2022-07-05', 'FAULT', '传送带异响待维修'
) demo
WHERE NOT EXISTS (SELECT 1 FROM `equipment` WHERE `tenant_id` = '1001');

-- 4. 演示巡检记录（按巡检单号幂等写入）
INSERT INTO `equipment_inspection`
(`tenant_id`, `inspection_no`, `equipment_id`, `eq_code`, `eq_name`, `inspect_type`, `inspector`,
 `inspect_time`, `result`, `problem_desc`, `handle_status`, `handler`, `handle_time`, `handle_remark`, `remark`)
SELECT '1001', 'XJ20261113001', e.`id`, e.`eq_code`, e.`eq_name`, 'DAILY', '张伟',
       '2026-11-13 08:30:00', 'NORMAL', NULL, NULL, NULL, NULL, NULL, '班前点检'
FROM `equipment` e
WHERE e.`tenant_id` = '1001' AND e.`eq_code` = 'SEW-001'
  AND NOT EXISTS (SELECT 1 FROM `equipment_inspection` i
                  WHERE i.`tenant_id` = '1001' AND i.`inspection_no` = 'XJ20261113001');

INSERT INTO `equipment_inspection`
(`tenant_id`, `inspection_no`, `equipment_id`, `eq_code`, `eq_name`, `inspect_type`, `inspector`,
 `inspect_time`, `result`, `problem_desc`, `handle_status`, `handler`, `handle_time`, `handle_remark`, `remark`)
SELECT '1001', 'XJ20261113002', e.`id`, e.`eq_code`, e.`eq_name`, 'WEEKLY', '赵敏',
       '2026-11-13 09:10:00', 'ABNORMAL', '蒸汽压力不稳定，接口处存在漏气', 'PENDING', NULL, NULL, NULL, '周检'
FROM `equipment` e
WHERE e.`tenant_id` = '1001' AND e.`eq_code` = 'IRN-001'
  AND NOT EXISTS (SELECT 1 FROM `equipment_inspection` i
                  WHERE i.`tenant_id` = '1001' AND i.`inspection_no` = 'XJ20261113002');

INSERT INTO `equipment_inspection`
(`tenant_id`, `inspection_no`, `equipment_id`, `eq_code`, `eq_name`, `inspect_type`, `inspector`,
 `inspect_time`, `result`, `problem_desc`, `handle_status`, `handler`, `handle_time`, `handle_remark`, `remark`)
SELECT '1001', 'XJ20261112001', e.`id`, e.`eq_code`, e.`eq_name`, 'DAILY', '王强',
       '2026-11-12 08:00:00', 'NORMAL', NULL, NULL, NULL, NULL, NULL, '班前点检'
FROM `equipment` e
WHERE e.`tenant_id` = '1001' AND e.`eq_code` = 'CUT-001'
  AND NOT EXISTS (SELECT 1 FROM `equipment_inspection` i
                  WHERE i.`tenant_id` = '1001' AND i.`inspection_no` = 'XJ20261112001');

INSERT INTO `equipment_inspection`
(`tenant_id`, `inspection_no`, `equipment_id`, `eq_code`, `eq_name`, `inspect_type`, `inspector`,
 `inspect_time`, `result`, `problem_desc`, `handle_status`, `handler`, `handle_time`, `handle_remark`, `remark`)
SELECT '1001', 'XJ20261111002', e.`id`, e.`eq_code`, e.`eq_name`, 'MONTHLY', '刘洋',
       '2026-11-11 14:00:00', 'ABNORMAL', '传送带异响，打包膜跑偏', 'DONE', '刘洋',
       '2026-11-11 16:20:00', '已更换传送带轴承并校准导轨', '月检'
FROM `equipment` e
WHERE e.`tenant_id` = '1001' AND e.`eq_code` = 'PCK-001'
  AND NOT EXISTS (SELECT 1 FROM `equipment_inspection` i
                  WHERE i.`tenant_id` = '1001' AND i.`inspection_no` = 'XJ20261111002');

SELECT '设备管理数据库初始化完成' AS result;
