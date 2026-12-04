-- ------------------------------------------------------------------------------
-- 质量管理模块：质检方案 (QcPlan) 与 质检台账 (QcRecord)
-- 依据：qc_plan_and_record_spec.md 第二章 DDL（字段、索引、注释严格对齐）
--   1. md_qc_plan / md_qc_plan_item 质检方案主表与检测项明细
--   2. qc_record / qc_record_detail 质检台账主表与不良明细凭证
--   3. 注册「质检方案」「质检台账」菜单并为现有租户授权
-- ------------------------------------------------------------------------------

-- ==============================================================
-- 1. 质检方案主表
-- ==============================================================
CREATE TABLE IF NOT EXISTS `md_qc_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '方案主键ID',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  `plan_code` varchar(64) NOT NULL COMMENT '方案编码（如 PLAN202611001）',
  `plan_name` varchar(128) NOT NULL COMMENT '方案名称（如 圆领T恤缝制段综合质检方案）',
  `plan_type` varchar(32) NOT NULL DEFAULT 'CATEGORY' COMMENT '适用类型：CATEGORY(品类通用), STYLE(指定款号), PROCESS(工序专用)',
  `target_id` bigint DEFAULT NULL COMMENT '关联目标ID：品类ID / 款号ID / 工序ID',
  `target_name` varchar(128) DEFAULT '' COMMENT '关联目标名称（冗余存储以便快速检索展示）',
  `inspect_stage` varchar(32) NOT NULL DEFAULT 'SEWING' COMMENT '检验阶段：FABRIC(面料裁片), SEWING(缝制巡检), PACK(成品终检), OUTSOURCE(外协回厂)',
  `sample_type` varchar(32) NOT NULL DEFAULT 'PERCENT' COMMENT '抽检方式：FULL(全检), PERCENT(固定比例), AQL(AQL抽检标准), FIXED_QTY(固定件数)',
  `sample_rate` decimal(5,2) DEFAULT '10.00' COMMENT '抽检比例（%），当 sample_type=PERCENT 时有效',
  `fixed_sample_qty` int DEFAULT '5' COMMENT '固定抽检件数，当 sample_type=FIXED_QTY 时有效',
  `aql_standard` varchar(32) DEFAULT 'AQL_2_5' COMMENT 'AQL判定标准：如 AQL_1_5, AQL_2_5, AQL_4_0',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-启用，0-停用',
  `remark` varchar(500) DEFAULT '' COMMENT '方案说明/适用注意',
  `created_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(64) DEFAULT '' COMMENT '修改人',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_plan_code` (`tenant_id`, `plan_code`, `is_deleted`),
  KEY `idx_tenant_type_target` (`tenant_id`, `plan_type`, `target_id`, `is_deleted`),
  KEY `idx_tenant_stage` (`tenant_id`, `inspect_stage`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质检方案主表';

-- ==============================================================
-- 2. 质检方案检测项明细表
-- ==============================================================
CREATE TABLE IF NOT EXISTS `md_qc_plan_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  `plan_id` bigint NOT NULL COMMENT '所属质检方案ID',
  `qc_item_id` bigint NOT NULL COMMENT '关联基础质检项ID(md_qc_item.id)',
  `item_code` varchar(64) NOT NULL COMMENT '质检项编码（冗余）',
  `item_name` varchar(128) NOT NULL COMMENT '质检项名称（冗余）',
  `grade` varchar(32) NOT NULL DEFAULT 'MAJOR' COMMENT '缺陷等级：CRITICAL(致命), MAJOR(严重), MINOR(轻微)',
  `inspect_method` varchar(64) DEFAULT 'VISUAL' COMMENT '检验方式：VISUAL(目测), MEASURE(尺量), TOUCH(手感), TEST(仪器)',
  `standard_desc` varchar(500) DEFAULT '' COMMENT '判定标准与公差要求（允许在方案级微调）',
  `allow_defect_qty` int NOT NULL DEFAULT '0' COMMENT '最大允许不良件数（超出此数即判定整批不合格）',
  `sort_order` int NOT NULL DEFAULT '10' COMMENT '检验顺序排序',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_plan` (`tenant_id`, `plan_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质检方案检测项明细表';

-- ==============================================================
-- 3. 质检台账/检验记录主表
-- ==============================================================
CREATE TABLE IF NOT EXISTS `qc_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '台账主键ID',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  `record_no` varchar(64) NOT NULL COMMENT '检验单号（如 QC20261117001）',
  `plan_id` bigint DEFAULT NULL COMMENT '关联质检方案ID',
  `plan_name` varchar(128) DEFAULT '' COMMENT '方案名称快照',
  `task_id` bigint DEFAULT NULL COMMENT '关联工单ID(schedule_task.id)',
  `task_no` varchar(64) DEFAULT '' COMMENT '工单号',
  `product_style_no` varchar(64) DEFAULT '' COMMENT '款号',
  `product_name` varchar(128) DEFAULT '' COMMENT '款名',
  `bed_no` varchar(64) DEFAULT '' COMMENT '裁床床次号（可选）',
  `bundle_no` varchar(64) DEFAULT '' COMMENT '扎号（可选，精准追溯）',
  `routing_step_id` bigint DEFAULT NULL COMMENT '工序ID',
  `step_name` varchar(128) DEFAULT '' COMMENT '工序名称',
  `inspect_type` varchar(32) NOT NULL DEFAULT 'FIRST' COMMENT '检验类型：FIRST(首检), ROUTINE(巡检), FINAL(成品完工检), INCOMING(进料检)',
  `total_batch_qty` int NOT NULL DEFAULT '0' COMMENT '报检总批次件数',
  `sample_qty` int NOT NULL DEFAULT '0' COMMENT '实际抽检件数',
  `qualified_qty` int NOT NULL DEFAULT '0' COMMENT '合格件数',
  `defect_qty` int NOT NULL DEFAULT '0' COMMENT '不良件数',
  `defect_rate` decimal(5,2) NOT NULL DEFAULT '0.00' COMMENT '不良率(%)',
  `inspect_result` varchar(32) NOT NULL DEFAULT 'PASS' COMMENT '检验结果：PASS(合格放行), REWORK(返修返工), SCRAP(报废), PENDING(待复检)',
  `inspector_id` bigint DEFAULT NULL COMMENT '检验员用户ID',
  `inspector_name` varchar(64) NOT NULL DEFAULT '' COMMENT '检验员姓名',
  `inspect_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '检验时间',
  `disposition` varchar(500) DEFAULT '' COMMENT '处理意见/返修要求',
  `remark` varchar(500) DEFAULT '' COMMENT '备注说明',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_record_no` (`tenant_id`, `record_no`, `is_deleted`),
  KEY `idx_tenant_task` (`tenant_id`, `task_no`, `is_deleted`),
  KEY `idx_tenant_time` (`tenant_id`, `inspect_time`),
  KEY `idx_tenant_result` (`tenant_id`, `inspect_result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质检台账/检验记录主表';

-- ==============================================================
-- 4. 质检检验不良明细与凭证表
-- ==============================================================
CREATE TABLE IF NOT EXISTS `qc_record_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '明细主键ID',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  `record_id` bigint NOT NULL COMMENT '质检台账主表ID',
  `qc_item_id` bigint DEFAULT NULL COMMENT '质检项ID',
  `item_code` varchar(64) DEFAULT '' COMMENT '质检项编码',
  `item_name` varchar(128) NOT NULL COMMENT '缺陷项名称',
  `grade` varchar(32) NOT NULL DEFAULT 'MAJOR' COMMENT '缺陷等级',
  `defect_qty` int NOT NULL DEFAULT '1' COMMENT '该缺陷发生件数/频次',
  `defect_reason` varchar(255) DEFAULT '' COMMENT '不良原因分析（如 车线跳针、熨烫水渍、对称偏差）',
  `photo_urls` text COMMENT '现场照片URL列表（JSON数组存储）',
  `rework_status` varchar(32) DEFAULT 'NONE' COMMENT '返工状态：NONE(无需返修), PENDING(待返修), RESOLVED(已返修解决)',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_record` (`tenant_id`, `record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质检检验不良明细与凭证表';

-- ------------------------------------------------------------------------------
-- 5. 菜单注册：在「质量管理」目录下追加质检方案、质检台账
-- ------------------------------------------------------------------------------
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT m.`id`, '质检方案', 'qc_plan_manage', 'MENU', '/app/quality/plans', '📐', 20, 1, 1, '按品类/款号/工序组合质检项与抽样标准'
FROM `sys_menu` m
WHERE m.`menu_code` = 'quality_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'qc_plan_manage');

INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT m.`id`, '质检台账', 'qc_record_manage', 'MENU', '/app/quality/records', '📒', 30, 1, 1, '车间检验流水、不良凭证与返修处置'
FROM `sys_menu` m
WHERE m.`menu_code` = 'quality_mgmt'
  AND NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'qc_record_manage');

-- 授权兜底：为当前所有已授权质量管理模块的租户授予新增菜单
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT DISTINCT tm.`tenant_id`, m.`id`
FROM `sys_tenant_menu` tm
JOIN `sys_menu` m ON m.`menu_code` IN ('qc_plan_manage', 'qc_record_manage')
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_tenant_menu` x
  WHERE x.`tenant_id` = tm.`tenant_id` AND x.`menu_id` = m.`id`
);

SELECT '质检方案与质检台账脚本执行完成' AS result;
