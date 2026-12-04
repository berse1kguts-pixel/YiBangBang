-- ------------------------------------------------------------------------------
-- 生产排产：排产明细增加缝制、包装进度字段
--   1. 已缝制数量、已包装数量由后续工序报工回写，默认 0
-- ------------------------------------------------------------------------------

ALTER TABLE `ps_schedule_item`
  ADD COLUMN `sewn_qty` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已缝制累计量' AFTER `reported_qty`,
  ADD COLUMN `packed_qty` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已包装累计量' AFTER `sewn_qty`;

SELECT '排产明细进度字段初始化完成' AS result;
