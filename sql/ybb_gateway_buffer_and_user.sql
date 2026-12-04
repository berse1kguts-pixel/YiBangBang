-- ==============================================================================
-- 开放网关收件箱缓冲表与受限专有用户隔离脚本 (ybb_gateway_buffer_and_user.sql)
-- 适用库: ybb_mes
-- ==============================================================================

-- 1. 吊挂数采原始收件缓冲表 (网关只写此表，剥夺直接读写 hanger_production_record 的权限)
CREATE TABLE IF NOT EXISTS `hanger_raw_buffer` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
  `hanger_brand` VARCHAR(32) NOT NULL COMMENT '吊挂厂商代码(SRS, JACK, TGT, TESHG)',
  `batch_id` VARCHAR(64) DEFAULT NULL COMMENT '推送批次号',
  `source_record_id` VARCHAR(64) NOT NULL COMMENT '源系统记录唯一标识',
  `mo_no` VARCHAR(64) DEFAULT NULL COMMENT '制单号',
  `order_no` VARCHAR(64) DEFAULT NULL COMMENT '订单号',
  `style_no` VARCHAR(64) DEFAULT NULL COMMENT '款号',
  `style_desc` VARCHAR(150) DEFAULT NULL COMMENT '款式描述',
  `color_no` VARCHAR(64) DEFAULT NULL COMMENT '颜色编号',
  `color_name` VARCHAR(64) DEFAULT NULL COMMENT '颜色名称',
  `size_name` VARCHAR(64) DEFAULT NULL COMMENT '尺码名称',
  `work_shop` VARCHAR(64) DEFAULT NULL COMMENT '车间名称',
  `work_line` VARCHAR(64) DEFAULT NULL COMMENT '产线/吊挂线别',
  `station_no` VARCHAR(64) DEFAULT NULL COMMENT '工位号/机台号',
  `emp_id` VARCHAR(64) DEFAULT NULL COMMENT '员工工号',
  `emp_name` VARCHAR(64) DEFAULT NULL COMMENT '员工姓名',
  `operation_code` VARCHAR(64) DEFAULT NULL COMMENT '工序代码',
  `operation_name` VARCHAR(100) DEFAULT NULL COMMENT '工序名称',
  `qty` INT NOT NULL DEFAULT 1 COMMENT '产出合格件数',
  `fail_qty` INT NOT NULL DEFAULT 0 COMMENT '返工/不良件数',
  `work_time` DATETIME NOT NULL COMMENT '过站打卡时间',
  `begin_time` DATETIME DEFAULT NULL COMMENT '开始作业时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束作业时间',
  `cycle_time_seconds` INT DEFAULT NULL COMMENT '节拍耗时(秒)',
  `rack_card` VARCHAR(64) DEFAULT NULL COMMENT '衣架号/吊挂卡号',
  `raw_data` JSON DEFAULT NULL COMMENT '原始报文快照',
  `consume_status` TINYINT NOT NULL DEFAULT 0 COMMENT '消费状态: 0-待消费, 1-已入库结算, 2-消费失败',
  `consume_time` DATETIME DEFAULT NULL COMMENT '消费处理时间',
  `error_msg` VARCHAR(500) DEFAULT NULL COMMENT '消费失败原因',
  `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '网关写入时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_source` (`tenant_id`, `source_record_id`),
  KEY `idx_consume_status_id` (`consume_status`, `id`),
  KEY `idx_tenant_created` (`tenant_id`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='吊挂数采原始收件缓冲表';

-- 2. 金蝶 Webhook 原始事件收件箱表 (网关只写此表，主服务内网消费)
CREATE TABLE IF NOT EXISTS `kingdee_webhook_buffer` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `msg_id` VARCHAR(64) NOT NULL COMMENT '金蝶推送消息ID(全局唯一)',
  `account_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶账套ID',
  `client_id` VARCHAR(64) DEFAULT NULL COMMENT '金蝶应用ID',
  `biz_type` VARCHAR(64) NOT NULL COMMENT '业务类型(bd_material, eng_bom等)',
  `operation` VARCHAR(32) DEFAULT NULL COMMENT '操作类型(insert, update, delete)',
  `payload` JSON NOT NULL COMMENT '原始事件JSON报文',
  `signature` VARCHAR(256) DEFAULT NULL COMMENT '请求签名Header',
  `timestamp` VARCHAR(32) DEFAULT NULL COMMENT '时间戳Header',
  `nonce` VARCHAR(32) DEFAULT NULL COMMENT '随机数Header',
  `consume_status` TINYINT NOT NULL DEFAULT 0 COMMENT '消费状态: 0-待消费, 1-已同步, 2-消费失败',
  `consume_time` DATETIME DEFAULT NULL COMMENT '消费处理时间',
  `error_msg` VARCHAR(500) DEFAULT NULL COMMENT '消费失败原因',
  `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '网关收件时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_msg_id` (`msg_id`),
  KEY `idx_consume_status_id` (`consume_status`, `id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶Webhook原始事件收件缓冲表';

-- 3. 创建开放网关专有受限数据库用户并授权 (只允许访问必要凭证表与缓冲表，严禁访问核心业务表)
-- 执行前把 CHANGE_ME 替换为真实口令（与 ybb-open-gateway 的 .env.prod 中 MYSQL_PWD 一致）
CREATE USER IF NOT EXISTS 'ybb_gateway_user'@'%' IDENTIFIED BY 'CHANGE_ME';
ALTER USER 'ybb_gateway_user'@'%' IDENTIFIED BY 'CHANGE_ME';

-- 收回该账号在 ybb_mes 的所有多余权限
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'ybb_gateway_user'@'%';

-- 仅授予极简最小权限：
-- (1) open_app: 只允许 SELECT (读凭证校验)，以及 UPDATE (仅更新 last_used_time)
GRANT SELECT, UPDATE (last_used_time) ON `ybb_mes`.`open_app` TO 'ybb_gateway_user'@'%';

-- (2) open_audit_log: 允许 INSERT, SELECT (写审计日志)
GRANT SELECT, INSERT ON `ybb_mes`.`open_audit_log` TO 'ybb_gateway_user'@'%';

-- (3) hanger_raw_buffer: 允许 SELECT, INSERT, UPDATE (写吊挂缓冲)
GRANT SELECT, INSERT, UPDATE ON `ybb_mes`.`hanger_raw_buffer` TO 'ybb_gateway_user'@'%';

-- (4) kingdee_webhook_buffer: 允许 SELECT, INSERT, UPDATE (写金蝶收件箱缓冲)
GRANT SELECT, INSERT, UPDATE ON `ybb_mes`.`kingdee_webhook_buffer` TO 'ybb_gateway_user'@'%';

FLUSH PRIVILEGES;
