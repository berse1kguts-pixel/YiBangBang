-- ==============================================================
-- 质检方案「检验阶段」值域统一为工艺工段字典（md_process_category.category_code）
--   旧自造枚举：FABRIC / SEWING / PACK / OUTSOURCE
--   新值域：    CUT 裁剪 / SEW 缝制 / PACK 包装 / IRON 整烫 / SAFETY 特检
-- 影响表：md_qc_plan.inspect_stage、qc_record.inspect_type（台账阶段快照）
-- 幂等：只迁移旧值，重复执行无副作用
-- ==============================================================

-- 1. 方案阶段：旧枚举 → 工段编码
UPDATE `md_qc_plan`
SET `inspect_stage` = CASE `inspect_stage`
      WHEN 'FABRIC'    THEN 'CUT'
      WHEN 'SEWING'    THEN 'SEW'
      WHEN 'PACK'      THEN 'PACK'
      WHEN 'OUTSOURCE' THEN 'SAFETY'
      ELSE `inspect_stage` END
WHERE `is_deleted` = 0
  AND `inspect_stage` IN ('FABRIC', 'SEWING', 'PACK', 'OUTSOURCE');

-- 2. 按方案名称修正误配的阶段（安全特检类方案应归 SAFETY，不是 PACK）
UPDATE `md_qc_plan`
SET `inspect_stage` = 'SAFETY'
WHERE `is_deleted` = 0
  AND `inspect_stage` = 'PACK'
  AND (`plan_name` LIKE '%特检%' OR `plan_name` LIKE '%断针%' OR `plan_name` LIKE '%安规%');

-- 3. 台账阶段快照同步迁移
UPDATE `qc_record`
SET `inspect_type` = CASE `inspect_type`
      WHEN 'FABRIC'    THEN 'CUT'
      WHEN 'SEWING'    THEN 'SEW'
      WHEN 'PACK'      THEN 'PACK'
      WHEN 'OUTSOURCE' THEN 'SAFETY'
      ELSE `inspect_type` END
WHERE `is_deleted` = 0
  AND `inspect_type` IN ('FABRIC', 'SEWING', 'PACK', 'OUTSOURCE');

-- 4. 台账阶段与所属方案对齐（方案已修正的，台账跟着改）
UPDATE `qc_record` r
JOIN `md_qc_plan` p ON r.`plan_id` = p.`id`
SET r.`inspect_type` = p.`inspect_stage`
WHERE r.`is_deleted` = 0
  AND p.`is_deleted` = 0
  AND r.`inspect_type` <> p.`inspect_stage`;
