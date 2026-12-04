-- ------------------------------------------------------------------------------
-- 质量管理模块：质检项字典 (开箱即用通用配置 + 租户自定义)
-- 说明：
--   1. 创建 qc_item 表，用于统一沉淀服装各工段检验标准与缺陷等级
--   2. 初始化演示租户（1001 与 default）的 16 项制衣通用质检项预设
--   3. 配置「质量管理」目录与「质检项管理」菜单及租户授权
-- ------------------------------------------------------------------------------

-- 1. 创建质检项标准字典表
CREATE TABLE IF NOT EXISTS `qc_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `item_code` VARCHAR(50) NOT NULL COMMENT '质检项编码（如 CUT_EDGE, SEW_STITCH）',
  `item_name` VARCHAR(100) NOT NULL COMMENT '质检项名称（如 裁片刀口与层差、跳针断线）',
  `category` VARCHAR(32) NOT NULL COMMENT '所属工段：CUTTING-裁剪, SEWING-缝制, IRONING-整烫, PACKING-包装, SAFETY-安全特检, GENERAL-通用',
  `check_method` VARCHAR(50) NOT NULL DEFAULT 'VISUAL' COMMENT '检验方式：VISUAL-感官目测, RULER-钢尺测量, INSTRUMENT-仪器检针, HAND-手感触摸',
  `standard_desc` VARCHAR(255) DEFAULT NULL COMMENT '检验标准/合格判定要求',
  `defect_grade` VARCHAR(20) NOT NULL DEFAULT 'MINOR' COMMENT '缺陷等级：CRITICAL-致命缺陷(一票否决), MAJOR-严重缺陷, MINOR-轻微缺陷',
  `sort_no` INT NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-启用 0-停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_item_code` (`tenant_id`, `item_code`),
  KEY `idx_tenant_category` (`tenant_id`, `category`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='质检项标准字典';

-- 2. 初始化预设质检项（以租户 1001 为例注入，支持幂等）
INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'CUT_EDGE', '裁片刀口与层差', 'CUTTING', 'RULER', '上下层裁片层差不超过2mm，对位刀口清晰对齐吻合', 'MAJOR', 10, 1, '裁床开裁与验片关键项'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'CUT_EDGE');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'CUT_FLAW', '裁片抽纱/破损/疵点', 'CUTTING', 'VISUAL', '裁片表面无断纱、跳纱、破洞与明显织疵', 'MAJOR', 20, 1, '拉布配料检验'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'CUT_FLAW');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'CUT_COLOR', '同批/同扎色差与顺向', 'CUTTING', 'VISUAL', '同件裁片倒顺毛一致，条格对齐，同扎裁片无阴阳色差', 'MAJOR', 30, 1, '裁床验片项'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'CUT_COLOR');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'CUT_SIZE', '裁片关键部位尺寸', 'CUTTING', 'RULER', '裁片衣长、胸围、领圈与样板吻合，公差<=1.5mm', 'MAJOR', 40, 1, '样板核对项'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'CUT_SIZE');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'SEW_STITCH', '跳针、断线、浮线', 'SEWING', 'VISUAL', '线迹平服紧密，针距均匀(3cm内12-14针)，无跳针、脱线、浮线', 'MAJOR', 50, 1, '流水线缝制首要控制项'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'SEW_STITCH');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'SEW_JOINT', '接线不良与毛头外露', 'SEWING', 'VISUAL', '接线回针倒针牢固，线头隐藏于止口内，止口毛头不外露', 'MINOR', 60, 1, '缝制工艺细节'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'SEW_JOINT');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'SEW_SYMMETRY', '左右对称与领口门襟偏斜', 'SEWING', 'VISUAL', '领头平服圆顺无波浪，左右袖长对称偏差<=3mm，下摆对称平齐', 'MAJOR', 70, 1, '成衣外观对称性'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'SEW_SYMMETRY');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'SEW_SEAM', '止口不匀与走线歪斜', 'SEWING', 'RULER', '止口宽窄一致，明线走线顺直平齐，接缝无起皱扭拧', 'MINOR', 80, 1, '缝纫工艺外观'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'SEW_SEAM');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'SEW_STRETCH', '弹力缝线拉伸牢度', 'SEWING', 'HAND', '领口、下摆及袖口拉伸至极限缝线不断裂，回弹良好', 'MAJOR', 90, 1, '拉伸牢度手感'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'SEW_STRETCH');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'IRON_SHINE', '整烫极光与烫黄烫焦', 'IRONING', 'VISUAL', '面料表面无压光亮痕、无变色泛黄、无灼伤损伤', 'MAJOR', 100, 1, '整烫外观要求'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'IRON_SHINE');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'IRON_CREASE', '死褶与整烫不平整', 'IRONING', 'VISUAL', '成衣整烫平服定型，各接缝骨位烫开，无死褶倒折', 'MINOR', 110, 1, '整烫定型'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'IRON_CREASE');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'IRON_WATER', '水渍与蒸汽喷水痕', 'IRONING', 'VISUAL', '衣身干爽无水迹、水晕印，无蒸汽滴水污斑', 'MINOR', 120, 1, '整烫洁净度'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'IRON_WATER');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'PACK_THREAD', '残留线头修剪', 'PACKING', 'VISUAL', '成衣内外残线彻底修剪净，允许线头长度<=5mm且不超过3处', 'MINOR', 130, 1, '查衫后道线头'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'PACK_THREAD');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'PACK_LABEL', '吊牌/洗水唛/尺码标匹配', 'PACKING', 'VISUAL', '主标、洗水唛、合格证吊牌三标齐全且尺码款号一致，位置端正', 'MAJOR', 140, 1, '辅料与标签核对'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'PACK_LABEL');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'PACK_CLEAN', '成衣油污与粉迹残存', 'PACKING', 'VISUAL', '成衣表面洁净，无裁床划粉、机油印、脏污痕迹', 'MAJOR', 150, 1, '包装入袋前外观'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'PACK_CLEAN');

INSERT INTO `qc_item` 
(`tenant_id`, `item_code`, `item_name`, `category`, `check_method`, `standard_desc`, `defect_grade`, `sort_no`, `status`, `remark`)
SELECT '1001', 'SAFE_NEEDLE', '金属断针与异物检针', 'SAFETY', 'INSTRUMENT', '经检针机全数过机无金属异物报警，严防断针残留，一票否决', 'CRITICAL', 160, 1, '欧美及内外销核心安全红线'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `qc_item` WHERE `tenant_id` = '1001' AND `item_code` = 'SAFE_NEEDLE');

-- 3. 配置菜单体系：创建「质量管理」目录与「质检项管理」菜单
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT 0, '质量管理', 'quality_mgmt', 'DIR', NULL, '🛡️', 35, 1, 1, '质量管理一级目录'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'quality_mgmt');

-- 挂载子菜单：质检项管理
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT m.`id`, '质检项库', 'qc_item_manage', 'MENU', '/app/quality/items', '📋', 10, 1, 1, '服装各工段标准质检项字典'
FROM `sys_menu` m
WHERE m.`menu_code` = 'quality_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'qc_item_manage');

-- 4. 授权兜底：为当前所有租户授予质量管理菜单
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT DISTINCT tm.`tenant_id`, m.`id`
FROM `sys_tenant_menu` tm
JOIN `sys_menu` m ON m.`menu_code` IN ('quality_mgmt', 'qc_item_manage')
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_tenant_menu` x
  WHERE x.`tenant_id` = tm.`tenant_id` AND x.`menu_id` = m.`id`
);

SELECT '质检项数据库与预设初始化完成' AS result;
