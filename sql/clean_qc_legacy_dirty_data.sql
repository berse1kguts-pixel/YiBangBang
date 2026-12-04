-- ==============================================================
-- 质检模块数据规范化与历史脏数据清理脚本
-- 业务规范：质检方案与检验项完全按【工段（CUT/SEW/PACK/IRON/SAFETY/ALL）】解耦定义，
--           不绑定具体款式款号与特定工序，全厂同工段工艺路线直接复用。
-- ==============================================================

-- 1. 清理误加到【安全特检方案 (id=4)】里的缝制段质检项（id 26, 27）
DELETE FROM `md_qc_plan_item` WHERE `id` IN (26, 27);

-- 2. 停用演示废弃方案（id=5，原停用-旧版缝制巡检方案）执行逻辑删除
UPDATE `md_qc_plan` SET `is_deleted` = 1 WHERE `id` = 5;
UPDATE `md_qc_plan_item` SET `is_deleted` = 1 WHERE `plan_id` = 5;

-- 3. 质检方案名称与目标字段全面解耦（消除绑死单一物料/工序的痕迹）
UPDATE `md_qc_plan`
SET `plan_name` = '缝制工段综合质检方案',
    `target_id` = NULL,
    `target_name` = '',
    `plan_type` = 'CATEGORY',
    `remark` = '适用于服装缝制流水线巡检与首件，重点控制跳针、断线、对称与线迹平整'
WHERE `id` = 1;

UPDATE `md_qc_plan`
SET `target_id` = NULL,
    `target_name` = '',
    `plan_type` = 'CATEGORY'
WHERE `id` IN (2, 3, 4);

-- 4. 工艺路线各工序质检点自动对齐工段质检方案
-- 4.1 裁剪工序对齐方案2（裁片面料通用抽检方案）
UPDATE `md_routing_step`
SET `qc_plan_id` = 2,
    `qc_plan_name` = '裁片面料通用抽检方案',
    `qc_item_codes` = ''
WHERE `category_name` LIKE '%裁%' AND `is_qc_point` = 1;

-- 4.2 包装工序对齐方案3（成品终检AQL标准方案）
UPDATE `md_routing_step`
SET `qc_plan_id` = 3,
    `qc_plan_name` = '成品终检AQL标准方案',
    `qc_item_codes` = ''
WHERE `category_name` LIKE '%包%' AND `is_qc_point` = 1;

-- 4.3 检针/特检工序如果有质检点，对齐方案4
UPDATE `md_routing_step`
SET `qc_plan_id` = 4,
    `qc_plan_name` = '金属断针安全特检方案',
    `qc_item_codes` = ''
WHERE (`step_name` LIKE '%检针%' OR `category_name` LIKE '%特检%') AND `is_qc_point` = 1;

-- 5. 台账方案名称快照同步修正
UPDATE `qc_record`
SET `plan_name` = '缝制工段综合质检方案'
WHERE `plan_id` = 1;
