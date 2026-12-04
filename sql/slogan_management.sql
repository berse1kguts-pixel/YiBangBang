-- ------------------------------------------------------------------------------
-- 工位端暖心提示语（标语）管理 —— 平台级全局配置（所有租户共用）
-- 场景：退出/交接班小结弹窗的问候语，平台管理员在【租户管理后台】维护，
--       多条启用随机轮换，避免"看多了麻木"；未配置时使用内置默认文案。
-- 管理入口：平台运营端 -> 提示语管理 (/platform/slogans, /api/admin/slogans)
-- 工位取词：/api/tenant/slogans/random?scene=WORKER_EXIT|QC_EXIT
-- ------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `sys_slogan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '固定 default（平台级全局，所有租户共用）',
  `scene` VARCHAR(32) NOT NULL COMMENT '场景: WORKER_EXIT-工人退出, QC_EXIT-质检退出',
  `content` VARCHAR(255) NOT NULL COMMENT '提示语内容',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1-启用, 0-停用',
  `sort_no` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `created_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_scene_status` (`scene`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工位端暖心提示语（平台级全局，可维护）';

-- 全局默认提示语（工人版/质检版各 3 条，随机轮换）
INSERT INTO `sys_slogan` (tenant_id, scene, content, sort_no)
SELECT 'default', s.scene, s.content, s.sort_no FROM (
  SELECT 'WORKER_EXIT' AS scene, '今天辛苦啦，感谢你用双手赋予每一件衣服温度与品质！' AS content, 1 AS sort_no
  UNION ALL SELECT 'WORKER_EXIT', '一针一线皆是功夫，今天也辛苦啦！', 2
  UNION ALL SELECT 'WORKER_EXIT', '今天的每一件成衣，都藏着你的用心。辛苦啦！', 3
  UNION ALL SELECT 'QC_EXIT', '今天辛苦啦，感谢你把好每一道质量关！', 1
  UNION ALL SELECT 'QC_EXIT', '每一件合格品背后，都有你的认真。辛苦啦！', 2
  UNION ALL SELECT 'QC_EXIT', '严检每一件，是对所有人负责。今天辛苦啦！', 3
) s
WHERE NOT EXISTS (SELECT 1 FROM `sys_slogan` x WHERE x.scene = s.scene AND x.content = s.content);
