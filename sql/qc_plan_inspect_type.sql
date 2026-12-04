-- ==============================================================
-- 质检方案 / 台账：补回「检验类型（检验时机）」维度
--   inspect_stage  = 在哪个环节检（面料裁片/缝制/成品/外协）
--   inspect_type   = 什么时机检（首件/巡回/末件/进料），两者正交
-- 说明：MySQL 不支持 ADD COLUMN IF NOT EXISTS，脚本用 information_schema
--       判断后动态执行；可直接整文件交给 mysql 客户端重复运行。
-- ==============================================================

SET @ddl_plan = (
  SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'md_qc_plan' AND COLUMN_NAME = 'inspect_type') = 0,
    "ALTER TABLE `md_qc_plan` ADD COLUMN `inspect_type` varchar(24) NOT NULL DEFAULT 'PATROL' COMMENT '检验类型(时机): FIRST_ARTICLE-首件检验 PATROL-巡回检验 FINAL-末件检验 INCOMING-进料检验' AFTER `inspect_stage`",
    'SELECT 1'
  )
);
PREPARE s1 FROM @ddl_plan; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @ddl_rec = (
  SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'qc_record' AND COLUMN_NAME = 'plan_inspect_type') = 0,
    "ALTER TABLE `qc_record` ADD COLUMN `plan_inspect_type` varchar(24) DEFAULT NULL COMMENT '方案检验类型快照(由方案 inspect_type 覆盖写入)' AFTER `inspect_type`",
    'SELECT 1'
  )
);
PREPARE s2 FROM @ddl_rec; EXECUTE s2; DEALLOCATE PREPARE s2;

-- 存量方案按检验阶段推定默认。注意：加列带 DEFAULT 'PATROL'，MySQL 会直接填满，
-- 所以这里覆盖"仍是默认值"的行（否则条件永远匹配不到），且不会覆盖人工改过的方案。
UPDATE `md_qc_plan`
SET `inspect_type` = CASE
      WHEN `inspect_stage` = 'FABRIC'     THEN 'INCOMING'
      WHEN `inspect_stage` = 'SEWING'    THEN 'PATROL'
      WHEN `inspect_stage` = 'PACK'      THEN 'FINAL'
      WHEN `inspect_stage` = 'OUTSOURCE' THEN 'INCOMING'
      ELSE 'PATROL' END
WHERE `is_deleted` = 0
  AND (`inspect_type` IS NULL OR `inspect_type` = '' OR `inspect_type` = 'PATROL');

-- 存量台账按关联方案刷出检验类型快照（同样覆盖默认填充值）
UPDATE `qc_record` r
JOIN `md_qc_plan` p ON r.`plan_id` = p.`id`
SET r.`plan_inspect_type` = p.`inspect_type`
WHERE r.`is_deleted` = 0
  AND (r.`plan_inspect_type` IS NULL OR r.`plan_inspect_type` = '' OR r.`plan_inspect_type` = 'PATROL');
