-- ------------------------------------------------------------------------------
-- 人员报工与进度：报工类型扩展
-- 说明：
--   1. cut_report 增加 report_type，区分裁剪报工与其他工序报工
--   2. 现有数据全部归为 CUTTING（裁剪报工）
--   3. 后续接入缝制/后道/质检报工时复用同一报工中心，按类型区分
-- ------------------------------------------------------------------------------

ALTER TABLE `cut_report`
  ADD COLUMN `report_type` VARCHAR(20) NOT NULL DEFAULT 'CUTTING' COMMENT '报工类型: CUTTING-裁剪报工' AFTER `report_no`,
  ADD KEY `idx_report_type` (`tenant_id`, `report_type`, `report_time`);

SELECT '报工类型字段添加完成' AS result;
