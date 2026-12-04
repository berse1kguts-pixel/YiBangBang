-- 移动端工位视角：挂在 sys_user 上的用户级固定属性
-- WORKER 加工工人 / QC 质检工人 / LEADER 组长 / MANAGER 车间主任 / BOSS 老板
ALTER TABLE sys_user ADD COLUMN mobile_view varchar(20) DEFAULT NULL COMMENT '移动端工位视角：WORKER/QC/LEADER/MANAGER/BOSS' AFTER dept_id;

-- 种子数据（租户 1001 测试账号）
UPDATE sys_user SET mobile_view = 'MANAGER'  WHERE tenant_id = '1001' AND username = 'admin';
UPDATE sys_user SET mobile_view = 'WORKER'   WHERE tenant_id = '1001' AND username = 'chenxiuying';
UPDATE sys_user SET mobile_view = 'WORKER'   WHERE tenant_id = '1001' AND username = 'zhaomin';
UPDATE sys_user SET mobile_view = 'QC'       WHERE tenant_id = '1001' AND username = 'liwei';
UPDATE sys_user SET mobile_view = 'QC'       WHERE tenant_id = '1001' AND username = 'xuting';
