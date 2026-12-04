-- ============================================================
-- 移动端「我的质检进度」按质检员 + 时间倒序查询，补一条联合索引
-- 说明：查询条件为 tenant_id + inspector_id + inspect_time 范围，命中顺序与索引一致
-- ============================================================

ALTER TABLE `qc_record`
  ADD INDEX `idx_tenant_inspector_time` (`tenant_id`, `inspector_id`, `inspect_time`);
