-- ==============================================================================
-- 委外加工状态机补全（已上线库执行；全新库直接执行 outsourcing.sql 即可）
-- 变更：状态新增 SCRAPPED（报废）、CLOSED（已结束），RETURNED（已回厂待检）正式启用
-- 幂等：仅修改列注释与修复历史卡死数据，可重复执行
-- ==============================================================================

-- 1. 同步状态列注释
ALTER TABLE `os_bundle_dispatch`
  MODIFY COLUMN `status` VARCHAR(32) NOT NULL DEFAULT 'OUTSOURCING'
  COMMENT '状态：OUTSOURCING-外协中 RETURNED-已回厂待检 INSPECTED-已检合格 REWORK-返工 SCRAPPED-报废 CLOSED-已结束 CANCELLED-已取消';

-- 2. 历史报废数据归类：旧版本把 SCRAP 一律写成 REWORK
UPDATE `os_bundle_dispatch`
SET `status` = 'SCRAPPED'
WHERE `status` = 'REWORK'
  AND `qc_result` = 'SCRAP';

-- 3. 报废记录的扎包作废（与新版逻辑一致：报废是终态，扎包不能继续流转）
UPDATE `cut_bundle` b
JOIN `os_bundle_dispatch` d
  ON d.`bundle_id` = b.`id`
 AND d.`tenant_id` = b.`tenant_id`
SET b.`status` = 'VOID'
WHERE b.`status` = 'OUTSOURCE'
  AND d.`status` = 'SCRAPPED';

-- 4. 其余历史卡死扎包修复：委外记录已闭环（合格/取消/结束），但扎包仍停在外协中
--    按记录上的 prev_status 恢复，避免扎包永久无法报工、无法再次外协
UPDATE `cut_bundle` b
JOIN `os_bundle_dispatch` d
  ON d.`bundle_id` = b.`id`
 AND d.`tenant_id` = b.`tenant_id`
SET b.`status` = d.`prev_status`
WHERE b.`status` = 'OUTSOURCE'
  AND d.`status` IN ('INSPECTED', 'CANCELLED', 'CLOSED')
  AND d.`prev_status` IS NOT NULL
  AND d.`prev_status` <> '';

-- 5. 诊断：仍卡在外协中、但已没有在途委外记录的扎包（人工确认后处理）
-- SELECT b.`id`, b.`tenant_id`, b.`bundle_no`, b.`status`
-- FROM `cut_bundle` b
-- WHERE b.`status` = 'OUTSOURCE'
--   AND NOT EXISTS (
--     SELECT 1 FROM `os_bundle_dispatch` d
--     WHERE d.`bundle_id` = b.`id` AND d.`tenant_id` = b.`tenant_id` AND d.`status` = 'OUTSOURCING'
--   );
