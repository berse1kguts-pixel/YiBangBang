-- ============================================================
-- 租户 AI 视觉质检大模型配置表
-- ============================================================

CREATE TABLE IF NOT EXISTS `qc_ai_config` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `tenant_id` VARCHAR(32) NOT NULL COMMENT '租户ID',
    `provider` VARCHAR(32) NOT NULL DEFAULT 'openai-compatible' COMMENT 'Provider类型: openai-compatible / mock',
    `endpoint` VARCHAR(255) NOT NULL DEFAULT 'https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions' COMMENT 'API端点',
    `api_key` VARCHAR(255) NULL COMMENT 'API Key (AES加密存储)',
    `model_name` VARCHAR(64) NOT NULL DEFAULT 'qwen-vl-plus' COMMENT '模型名称 (如 qwen-vl-plus, qwen-vl-max, gpt-4o)',
    `prompt_template` TEXT NULL COMMENT '质检提示词模板',
    `is_enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用AI质检模型: 1-启用 0-停用',
    `timeout_ms` INT NOT NULL DEFAULT 25000 COMMENT '调用超时时间(ms)',
    `remark` VARCHAR(255) NULL COMMENT '备注',
    `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_qc_ai_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户AI视觉质检模型配置';

-- ============================================================
-- qc_record 增加 AI 异步质检状态与结构化结果字段
-- ============================================================
ALTER TABLE `qc_record` 
ADD COLUMN IF NOT EXISTS `ai_status` VARCHAR(24) NOT NULL DEFAULT 'NONE' COMMENT 'AI质检状态: NONE/PENDING/PROCESSING/SUCCESS/FAILED' AFTER `remark`,
ADD COLUMN IF NOT EXISTS `ai_result_json` TEXT NULL COMMENT 'AI质检结构化结果' AFTER `ai_status`;
