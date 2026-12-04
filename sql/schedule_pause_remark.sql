-- ------------------------------------------------------------------------------
-- 生产排产单：暂停/恢复开工 + 追加备注历史
-- 说明：
--   1. ps_schedule.status 增加 PAUSED（已暂停），并记录暂停/恢复的操作人与时间
--   2. 新建 ps_schedule_remark，一张排产单可追加多条备注（只追加不修改）
--   注意：MySQL 8.4 不支持 ADD COLUMN IF EXISTS，重复执行前请确认列是否已存在
-- ------------------------------------------------------------------------------

ALTER TABLE `ps_schedule`
  MODIFY COLUMN `status` varchar(20) NOT NULL DEFAULT 'DRAFT'
    COMMENT '状态: DRAFT-草稿, AUDITED-已审核(排产确认), IN_PROD-生产中, PAUSED-已暂停, FINISHED-已完工, CLOSED-关闭',
  ADD COLUMN `paused_by` varchar(50) DEFAULT NULL COMMENT '暂停操作人' AFTER `started_time`,
  ADD COLUMN `paused_time` datetime DEFAULT NULL COMMENT '暂停时间' AFTER `paused_by`,
  ADD COLUMN `resumed_by` varchar(50) DEFAULT NULL COMMENT '恢复开工操作人' AFTER `paused_time`,
  ADD COLUMN `resumed_time` datetime DEFAULT NULL COMMENT '恢复开工时间' AFTER `resumed_by`;

CREATE TABLE IF NOT EXISTS `ps_schedule_remark` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `schedule_id` bigint NOT NULL COMMENT '关联 ps_schedule.id',
  `schedule_no` varchar(64) DEFAULT NULL COMMENT '排产单号快照',
  `content` varchar(500) NOT NULL COMMENT '备注内容',
  `remark_by` varchar(50) DEFAULT NULL COMMENT '备注人',
  `remark_time` datetime NOT NULL COMMENT '备注时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_schedule_remark` (`tenant_id`, `schedule_id`, `remark_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产排产单追加备注';

SELECT '排产单暂停与备注初始化完成' AS result;
