-- ------------------------------------------------------------------------------
-- 生产任务单：补充金蝶入库状态（realiostatus）
-- ------------------------------------------------------------------------------
ALTER TABLE `mo_task`
  ADD COLUMN `real_io_status` VARCHAR(16) DEFAULT NULL COMMENT '金蝶入库状态：A-未入库 Z-部分入库 C-完全入库' AFTER `io_status`;

SELECT '生产任务单入库状态字段初始化完成' AS result;
