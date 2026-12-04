-- ==============================================================================
-- 委外发出：补充「这次发出的是什么委外」的表头字段（已上线库执行）
-- 说明：MySQL 不支持 ADD COLUMN IF NOT EXISTS，脚本用 information_schema 判断后动态执行，
--       可直接整文件交给 mysql 客户端重复运行；全新库执行 outsourcing.sql 即可。
-- ==============================================================================

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'batch_no') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '同一次发出的批次号（多扎共用，等于首行委外单号）' AFTER `factory_name`",
    'SELECT 1')
);
PREPARE s1 FROM @ddl; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'outsource_type') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `outsource_type` VARCHAR(32) DEFAULT NULL COMMENT '委外类型：SEWING/PRINTING/EMBROIDERY/WASHING/PLEATING/BEADING/OTHER' AFTER `batch_no`",
    'SELECT 1')
);
PREPARE s2 FROM @ddl; EXECUTE s2; DEALLOCATE PREPARE s2;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'process_name') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `process_name` VARCHAR(128) DEFAULT NULL COMMENT '外协加工工序/工艺' AFTER `outsource_type`",
    'SELECT 1')
);
PREPARE s3 FROM @ddl; EXECUTE s3; DEALLOCATE PREPARE s3;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'process_require') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `process_require` VARCHAR(500) DEFAULT NULL COMMENT '工艺要求/加工说明' AFTER `process_name`",
    'SELECT 1')
);
PREPARE s4 FROM @ddl; EXECUTE s4; DEALLOCATE PREPARE s4;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'contact_person') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `contact_person` VARCHAR(64) DEFAULT NULL COMMENT '工厂联系人快照' AFTER `process_require`",
    'SELECT 1')
);
PREPARE s5 FROM @ddl; EXECUTE s5; DEALLOCATE PREPARE s5;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'contact_phone') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '工厂联系电话快照' AFTER `contact_person`",
    'SELECT 1')
);
PREPARE s6 FROM @ddl; EXECUTE s6; DEALLOCATE PREPARE s6;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND COLUMN_NAME = 'priority') = 0,
    "ALTER TABLE `os_bundle_dispatch` ADD COLUMN `priority` VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT '优先级：NORMAL-普通 URGENT-加急' AFTER `contact_phone`",
    'SELECT 1')
);
PREPARE s7 FROM @ddl; EXECUTE s7; DEALLOCATE PREPARE s7;

SET @ddl = (
  SELECT IF((SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'os_bundle_dispatch' AND INDEX_NAME = 'idx_tenant_batch') = 0,
    'ALTER TABLE `os_bundle_dispatch` ADD KEY `idx_tenant_batch` (`tenant_id`, `batch_no`)',
    'SELECT 1')
);
PREPARE s8 FROM @ddl; EXECUTE s8; DEALLOCATE PREPARE s8;

-- 存量数据：旧记录没有批次号，按自身单号回填，保证每条记录都可被批次检索
UPDATE `os_bundle_dispatch`
SET `batch_no` = `dispatch_no`
WHERE `batch_no` IS NULL OR `batch_no` = '';
