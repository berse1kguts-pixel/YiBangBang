-- 租户金蝶配置表升级：支持同步策略模式（AUTO智能混合 / POLLING_ONLY纯定时轮询）与Webhook心跳时间
ALTER TABLE `kd_config` 
ADD COLUMN `sync_mode` VARCHAR(20) NOT NULL DEFAULT 'AUTO' COMMENT '同步策略模式: AUTO-智能混合(Webhook优先+定时兜底) POLLING_ONLY-纯定时轮询(无公网本地部署)' AFTER `auto_sync_auth`,
ADD COLUMN `last_webhook_time` DATETIME DEFAULT NULL COMMENT '最近一次收到Webhook事件的心跳时间' AFTER `sync_mode`;
