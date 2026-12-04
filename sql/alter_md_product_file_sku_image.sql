-- ============================================================
-- 商品图片支持 SKU(辅助属性)级别
-- 金蝶 aux_entity[].picture_url -> 本地 md_product_file 记录为 SKU_IMAGE
-- 商品级图片(file_type=IMAGE)的 sku 相关字段保持为空
-- 可重复执行（MySQL 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断）
-- ============================================================

SET @db := DATABASE();

-- sku_id: 金蝶 SKU 分录 ID
SET @c1 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA=@db AND TABLE_NAME='md_product_file' AND COLUMN_NAME='sku_id');
SET @s1 := IF(@c1=0,
    'ALTER TABLE `md_product_file` ADD COLUMN `sku_id` varchar(64) DEFAULT NULL COMMENT ''金蝶SKU分录ID'' AFTER `file_type`',
    'SELECT 1');
PREPARE st FROM @s1; EXECUTE st; DEALLOCATE PREPARE st;

-- sku_number: SKU 编码
SET @c2 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA=@db AND TABLE_NAME='md_product_file' AND COLUMN_NAME='sku_number');
SET @s2 := IF(@c2=0,
    'ALTER TABLE `md_product_file` ADD COLUMN `sku_number` varchar(64) DEFAULT NULL COMMENT ''SKU编码'' AFTER `sku_id`',
    'SELECT 1');
PREPARE st FROM @s2; EXECUTE st; DEALLOCATE PREPARE st;

-- aux1_value_id: 第一个属性位（服装=颜色）的属性值金蝶ID
SET @c3 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA=@db AND TABLE_NAME='md_product_file' AND COLUMN_NAME='aux1_value_id');
SET @s3 := IF(@c3=0,
    'ALTER TABLE `md_product_file` ADD COLUMN `aux1_value_id` varchar(64) DEFAULT NULL COMMENT ''颜色属性值金蝶ID(aux_id1)'' AFTER `sku_number`',
    'SELECT 1');
PREPARE st FROM @s3; EXECUTE st; DEALLOCATE PREPARE st;

-- aux1_value_name: 颜色名（红色/黑色），前端按此分组展示
SET @c4 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA=@db AND TABLE_NAME='md_product_file' AND COLUMN_NAME='aux1_value_name');
SET @s4 := IF(@c4=0,
    'ALTER TABLE `md_product_file` ADD COLUMN `aux1_value_name` varchar(100) DEFAULT NULL COMMENT ''颜色名(aux1_name)'' AFTER `aux1_value_id`',
    'SELECT 1');
PREPARE st FROM @s4; EXECUTE st; DEALLOCATE PREPARE st;

-- 索引：按商品+类型查图片列表
SET @c5 := (SELECT COUNT(*) FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA=@db AND TABLE_NAME='md_product_file' AND INDEX_NAME='idx_tenant_product_sku');
SET @s5 := IF(@c5=0,
    'ALTER TABLE `md_product_file` ADD INDEX `idx_tenant_product_sku` (`tenant_id`,`product_kd_id`,`file_type`,`sku_id`)',
    'SELECT 1');
PREPARE st FROM @s5; EXECUTE st; DEALLOCATE PREPARE st;

SELECT 'md_product_file SKU image columns ready' AS result;
