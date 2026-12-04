-- ------------------------------------------------------------------------------
-- 工艺路线挂载质检方案：md_routing_step 轻量扩展
-- 依据：qc_routing_and_plan_refactor_spec.md 第二章 DDL
--   1. 增加 qc_plan_id / qc_plan_name 两个字段（关联质检方案）
--   2. 增加 (tenant_id, qc_plan_id) 索引，便于按方案反查引用工序
--   3. 幂等：重复执行不会报错
-- ------------------------------------------------------------------------------

SET @dbname = DATABASE();
SET @tablename = 'md_routing_step';

-- 1. qc_plan_id
SET @columnname = 'qc_plan_id';
SET @preparedStatement = (SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
    'SELECT 1',
    'ALTER TABLE `md_routing_step` ADD COLUMN `qc_plan_id` bigint DEFAULT NULL COMMENT ''关联质检方案ID(md_qc_plan.id)'' AFTER `qc_item_codes`'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. qc_plan_name（方案名称快照，避免联表展示）
SET @columnname = 'qc_plan_name';
SET @preparedStatement = (SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
    'SELECT 1',
    'ALTER TABLE `md_routing_step` ADD COLUMN `qc_plan_name` varchar(128) DEFAULT '''' COMMENT ''关联质检方案名称快照'' AFTER `qc_plan_id`'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 3. 索引 idx_routing_step_qc_plan
SET @indexname = 'idx_routing_step_qc_plan';
SET @preparedStatement = (SELECT IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND INDEX_NAME = @indexname) > 0,
    'SELECT 1',
    'CREATE INDEX `idx_routing_step_qc_plan` ON `md_routing_step` (`tenant_id`, `qc_plan_id`)'
));
PREPARE createIndexIfNotExists FROM @preparedStatement;
EXECUTE createIndexIfNotExists;
DEALLOCATE PREPARE createIndexIfNotExists;

SELECT '工艺路线挂载质检方案字段扩展完成' AS result;
