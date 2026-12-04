-- ============================================================
-- 数据开放中心与 MCP (OAuth 2.0 Client Credentials) 表结构
-- ============================================================

CREATE TABLE IF NOT EXISTS `open_app` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
    `app_name` VARCHAR(64) NOT NULL DEFAULT '本厂数据开放与AI应用' COMMENT '应用名称',
    `app_type` VARCHAR(32) NOT NULL DEFAULT 'API' COMMENT '应用类型: API-三方接口, MCP-智能体, HANGER-吊挂数采',
    `client_id` VARCHAR(64) NOT NULL COMMENT 'OAuth2 Client ID',
    `client_secret` VARCHAR(128) NOT NULL COMMENT 'OAuth2 Client Secret (AES加密存储)',
    `scopes` VARCHAR(512) NOT NULL DEFAULT 'mes:board:read,mes:order:read,mes:product:read,mes:inventory:read,mes:qc:read' COMMENT '授权Scope列表(逗号分隔)',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1-启用 0-停用',
    `last_used_time` DATETIME NULL COMMENT '最近调用时间',
    `remark` VARCHAR(255) NULL COMMENT '备注',
    `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_open_app_client_id` (`client_id`),
    KEY `idx_open_app_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户数据开放与MCP应用凭证';

CREATE TABLE IF NOT EXISTS `open_audit_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
    `client_id` VARCHAR(64) NOT NULL COMMENT '调用方 Client ID',
    `channel` VARCHAR(16) NOT NULL COMMENT '通道: MCP / OPENAPI / OAUTH',
    `action_name` VARCHAR(128) NOT NULL COMMENT 'MCP Tool名或OpenAPI路径',
    `scope` VARCHAR(64) NULL COMMENT '校验的Scope',
    `params_summary` VARCHAR(512) NULL COMMENT '请求参数摘要',
    `success` TINYINT NOT NULL DEFAULT 1 COMMENT '是否成功: 1-成功 0-失败',
    `duration_ms` INT NOT NULL DEFAULT 0 COMMENT '耗时(ms)',
    `error_msg` VARCHAR(512) NULL COMMENT '错误信息',
    `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '调用时间',
    PRIMARY KEY (`id`),
    KEY `idx_open_audit_tenant_time` (`tenant_id`, `created_time`),
    KEY `idx_open_audit_client` (`client_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据开放中心与MCP调用审计日志';

-- 预置菜单：系统管理 -> 数据开放与AI中心
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_code`, `menu_type`, `route_path`, `icon`, `sort_no`, `visible`, `status`, `remark`)
SELECT 17, '数据开放与AI中心', 'system_open_center', 'MENU', '/app/system/open-center', '🤖', 96, 1, 1, 'OAuth2.0三方开放接口与MCP智能体接入管理'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_code` = 'system_open_center');

-- 为所有现有租户自动开通该菜单
INSERT INTO `sys_tenant_menu` (`tenant_id`, `menu_id`)
SELECT t.`tenant_id`, m.`id`
FROM (SELECT DISTINCT `tenant_id` FROM `sys_tenant_menu`) t
CROSS JOIN (SELECT `id` FROM `sys_menu` WHERE `menu_code` = 'system_open_center' LIMIT 1) m
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_tenant_menu` tm WHERE tm.`tenant_id` = t.`tenant_id` AND tm.`menu_id` = m.`id`
);
