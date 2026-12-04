-- ------------------------------------------------------------------------------
-- 生产任务单材料分录：同步金蝶任务单商品行下的 sub_material_entity
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mo_task_material` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `task_id` BIGINT NOT NULL COMMENT '本地 mo_task.id',
  `task_item_id` BIGINT NOT NULL COMMENT '本地 mo_task_item.id（产品行）',
  `kd_entry_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶材料分录内码ID',
  `parent_entry_id` VARCHAR(64) DEFAULT NULL COMMENT '所属商品分录内码ID',
  `seq` INT DEFAULT NULL COMMENT '材料分录行号',
  `material_id` VARCHAR(64) DEFAULT NULL COMMENT '物料金蝶ID',
  `material_number` VARCHAR(64) DEFAULT NULL COMMENT '物料编码',
  `material_name` VARCHAR(200) DEFAULT NULL COMMENT '物料名称',
  `unit_name` VARCHAR(50) DEFAULT NULL COMMENT '单位',
  `plan_qty` DECIMAL(18,4) DEFAULT 0 COMMENT '计划投料数',
  `numerator` DECIMAL(18,4) DEFAULT NULL COMMENT '材料用量（分子）',
  `denominator` DECIMAL(18,4) DEFAULT NULL COMMENT '产品产量（分母）',
  `loss_rate` DECIMAL(10,4) DEFAULT NULL COMMENT '损耗率(%)',
  `stock_id` VARCHAR(64) DEFAULT NULL COMMENT '仓库ID',
  `stock_name` VARCHAR(100) DEFAULT NULL COMMENT '仓库名称',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '物料行备注',
  `material_custom_field` JSON DEFAULT NULL COMMENT '材料分录自定义字段',
  `sync_time` DATETIME DEFAULT NULL COMMENT '同步时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_item_entry` (`tenant_id`, `task_item_id`, `kd_entry_id`),
  KEY `idx_task_item` (`tenant_id`, `task_item_id`),
  KEY `idx_task` (`tenant_id`, `task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产任务单材料分录';
