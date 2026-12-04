INSERT INTO cut_bundle_batch (
    tenant_id, batch_no, cut_plan_id, cut_plan_no, schedule_no, 
    bed_id, bed_no, product_number, product_name, bundle_count, 
    total_qty, status, remark, created_by, created_time, updated_time
) VALUES (
    '1001', 'FB202611200001', 7, 'CUT20261117002', 'SCH20261116001',
    9, '2', 'SP00003', 'T恤（红色）', 1, 
    50.00, 'NORMAL', '2026-11-20 车间现场真实验证批次', '企业管理员', NOW(), NOW()
);

SET @batch_id = LAST_INSERT_ID();

INSERT INTO cut_bundle (
    tenant_id, bundle_no, batch_id, cut_plan_id, cut_plan_no, 
    bed_id, bed_no, cut_plan_size_id, product_number, product_name, 
    color_name, size_code, qty, status, team_id, team_name, 
    issued_by, issued_time, remark, created_by, created_time, updated_time
) VALUES (
    '1001', 'B202611200001', @batch_id, 7, 'CUT20261117002', 
    9, '2', 9, 'SP00003', 'T恤（红色）', 
    '红色', 'L', 50.00, 'ISSUED', 2, '缝制一组', 
    '企业管理员', NOW(), '2026-11-20 车间真实报工待开工新扎', '企业管理员', NOW(), NOW()
);

SELECT id, tenant_id, bundle_no, batch_id, product_number, product_name, color_name, size_code, qty, status 
FROM cut_bundle 
WHERE bundle_no = 'B202611200001';
