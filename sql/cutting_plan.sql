-- ------------------------------------------------------------------------------
-- 裁剪计划与配料（计划层）
-- 说明：
--   1. 裁剪计划只承载「计划裁剪数 + 床次 + BOM 配料」，不记录实裁数量、缸号匹号与扎包
--   2. 实裁数量、缸号/匹号由后续「裁剪报工」记录，扎包由「裁片分包与流转」生成
--   3. cut_plan 补充 BOM 快照、下达/关闭与备注字段，移除表头床号/层数（改为床次维护）
--   4. 新增 cut_plan_bed 裁剪床次表：一张裁剪计划可包含多个床次
--   5. cut_plan_size 尺码明细补充床次、来源排产明细与排产数量快照
--   6. cut_plan_item 配料明细补充行号
--   7. 菜单 production_cut_plan 已存在（/app/production/cut-plan），此处只做授权兜底
-- ------------------------------------------------------------------------------

-- 1. 裁剪计划主表
ALTER TABLE `cut_plan`
  MODIFY COLUMN `bom_id` BIGINT DEFAULT NULL COMMENT '展开配料所用的 BOM ID（无 BOM 时为空）',
  ADD COLUMN `bom_number` VARCHAR(64) DEFAULT NULL COMMENT '展开配料所用的 BOM 编码快照' AFTER `bom_id`,
  ADD COLUMN `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注' AFTER `status`,
  ADD COLUMN `confirmed_by` VARCHAR(50) DEFAULT NULL COMMENT '下达人' AFTER `remark`,
  ADD COLUMN `confirmed_time` DATETIME DEFAULT NULL COMMENT '下达时间' AFTER `confirmed_by`,
  ADD COLUMN `closed_by` VARCHAR(50) DEFAULT NULL COMMENT '关闭人' AFTER `confirmed_time`,
  ADD COLUMN `closed_time` DATETIME DEFAULT NULL COMMENT '关闭时间' AFTER `closed_by`,
  ADD COLUMN `close_reason` VARCHAR(255) DEFAULT NULL COMMENT '关闭原因' AFTER `closed_time`,
  ADD COLUMN `updated_by` VARCHAR(50) DEFAULT NULL COMMENT '最后修改人' AFTER `close_reason`,
  DROP COLUMN `bed_no`,
  DROP COLUMN `layer_count`;

-- 2. 裁剪床次：一张裁剪计划可拆多床，一床可分配多个颜色/尺码
CREATE TABLE IF NOT EXISTS `cut_plan_bed` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `cut_plan_id` BIGINT NOT NULL COMMENT '关联 cut_plan.id',
  `bed_no` VARCHAR(50) NOT NULL COMMENT '床号（如 1、2、A床）',
  `layer_count` INT NOT NULL DEFAULT '1' COMMENT '拉布层数',
  `plan_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '本床计划裁剪件数',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_plan_bed_no` (`cut_plan_id`, `bed_no`),
  KEY `idx_cut_plan_id` (`cut_plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁剪床次';

-- 3. 尺码明细：补充床次、来源排产明细与排产数量快照
ALTER TABLE `cut_plan_size`
  ADD COLUMN `bed_id` BIGINT DEFAULT NULL COMMENT '关联 cut_plan_bed.id' AFTER `cut_plan_id`,
  ADD COLUMN `schedule_item_id` BIGINT DEFAULT NULL COMMENT '来源排产明细 ps_schedule_item.id' AFTER `bed_id`,
  ADD COLUMN `product_number` VARCHAR(64) DEFAULT NULL COMMENT '商品编码' AFTER `schedule_item_id`,
  ADD COLUMN `product_name` VARCHAR(150) DEFAULT NULL COMMENT '商品名称' AFTER `product_number`,
  ADD COLUMN `schedule_qty` DECIMAL(12,2) NOT NULL DEFAULT '0.00' COMMENT '来源排产行排产数量快照' AFTER `size_code`,
  ADD KEY `idx_bed_id` (`bed_id`),
  ADD KEY `idx_schedule_item` (`tenant_id`, `schedule_item_id`);

-- 4. 配料明细：补充行号，保证展示顺序稳定
ALTER TABLE `cut_plan_item`
  ADD COLUMN `seq` INT NOT NULL DEFAULT '1' COMMENT '行号' AFTER `cut_plan_id`;

-- 5. 菜单授权兜底：确保存量租户都能看到「裁剪计划与配料」
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT DISTINCT tm.`tenant_id`, m.`id`
FROM `sys_tenant_menu` tm
JOIN `sys_menu` m ON m.`menu_code` = 'production_cut_plan'
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_tenant_menu` x
  WHERE x.`tenant_id` = tm.`tenant_id` AND x.`menu_id` = m.`id`
);

SELECT '裁剪计划与配料数据库初始化完成' AS result;
