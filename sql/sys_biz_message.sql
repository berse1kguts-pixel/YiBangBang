-- ------------------------------------------------------------------------------
-- 业务消息流转与通知中心：消息主表 + 用户查收明细表
-- ------------------------------------------------------------------------------

-- 1. 业务消息主表
CREATE TABLE IF NOT EXISTS `sys_biz_message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `biz_type` VARCHAR(32) NOT NULL COMMENT '业务类型标识 (如: TEAM_PLAN, DEV_DESIGN, QC_RECORD)',
  `biz_id` VARCHAR(64) DEFAULT NULL COMMENT '关联业务单据ID或业务号',
  `title` VARCHAR(120) NOT NULL COMMENT '消息标题',
  `content` VARCHAR(500) NOT NULL COMMENT '固定流转消息内容',
  `target_type` VARCHAR(20) NOT NULL COMMENT '目标类型: TEAM-班组 USER-个人',
  `target_id` BIGINT NOT NULL COMMENT '目标对象ID (班组ID / 用户ID)',
  `target_name` VARCHAR(100) DEFAULT NULL COMMENT '目标对象名称快照',
  `route_path` VARCHAR(255) DEFAULT NULL COMMENT '前端跳转路由路径 (带参数)',
  `sender_id` BIGINT DEFAULT NULL COMMENT '发送人ID (0为系统自动)',
  `sender_name` VARCHAR(50) DEFAULT NULL COMMENT '发送人姓名快照',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_biz` (`tenant_id`, `biz_type`, `biz_id`),
  KEY `idx_tenant_created` (`tenant_id`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务流转消息主表';

-- 2. 用户查收明细表（个人已读/未读状态与直达）
CREATE TABLE IF NOT EXISTS `sys_biz_message_recipient` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `message_id` BIGINT NOT NULL COMMENT '关联 sys_biz_message.id',
  `user_id` BIGINT NOT NULL COMMENT '查收用户ID (sys_user.id)',
  `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读: 0-未读 1-已读',
  `read_time` DATETIME DEFAULT NULL COMMENT '阅读时间',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投递时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_msg_user` (`tenant_id`, `message_id`, `user_id`),
  KEY `idx_tenant_user_read` (`tenant_id`, `user_id`, `is_read`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户消息查收明细';
