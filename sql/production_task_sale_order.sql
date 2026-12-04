-- ------------------------------------------------------------------------------
-- 生产任务单：补充关联金蝶销售订单字段
-- 用于任务列表展示销售订单号，并据此查询金蝶销售订单明细
-- ------------------------------------------------------------------------------
ALTER TABLE `mo_task`
  ADD COLUMN `sale_order_no` VARCHAR(64) DEFAULT NULL COMMENT '关联金蝶销售订单号' AFTER `bill_no`,
  ADD COLUMN `sale_order_kd_id` VARCHAR(64) DEFAULT NULL COMMENT '关联金蝶销售订单内码ID' AFTER `sale_order_no`;

-- 材料分录快照：金蝶 sub_inv_qty（可用库存）
ALTER TABLE `mo_task_material`
  ADD COLUMN `inv_qty` DECIMAL(18,4) DEFAULT NULL COMMENT '金蝶任务单分录带出的材料可用库存' AFTER `loss_rate`;

SELECT '生产任务单销售订单与库存字段初始化完成' AS result;
