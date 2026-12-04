-- ==============================================================================
-- 工厂档案：测试数据（租户 1001）
-- 说明：
--   1. 编码 FAC_002 ~ FAC_008，不与已有 FAC_001 冲突
--   2. 按 factory_code 幂等，重复执行不会产生重复数据
--   3. 结算方式默认按件，状态默认启用
-- ==============================================================================

INSERT INTO `md_factory`
(`tenant_id`, `factory_code`, `factory_name`, `contact_person`, `contact_phone`, `address`, `settle_type`, `status`, `remark`, `is_deleted`)
SELECT '1001', t.`factory_code`, t.`factory_name`, t.`contact_person`, t.`contact_phone`, t.`address`, 'PIECE', 'ENABLED', t.`remark`, 0
FROM (
  SELECT 'FAC_002' AS factory_code, '南昌恒达服饰加工厂' AS factory_name, '李建国' AS contact_person, '13870001234' AS contact_phone, '江西省南昌市青山湖区昌东工业园A区12栋' AS address, '外协半成品缝纫加工' AS remark
  UNION ALL SELECT 'FAC_003', '赣州锦华制衣厂', '王丽', '13970112345', '江西省赣州市章贡区经济技术开发区金岭路18号', '女装成衣整件加工'
  UNION ALL SELECT 'FAC_004', '九江鑫源服装加工厂', '张强', '13770223456', '江西省九江市濂溪区工业园B区6号', '裤装、外套加工'
  UNION ALL SELECT 'FAC_005', '上饶佳美服饰有限公司', '陈敏', '13870334567', '江西省上饶市广信区茶亭工业园8号', '针织类成衣加工'
  UNION ALL SELECT 'FAC_006', '宜春华鑫制衣厂', '刘洋', '13670445678', '江西省宜春市袁州区经济开发区春台路22号', '童装、家居服加工'
  UNION ALL SELECT 'FAC_007', '抚州盛达服装加工厂', '赵芳', '13570556789', '江西省抚州市临川区抚北工业园3号', '梭织类服装加工'
  UNION ALL SELECT 'FAC_008', '吉安永利服饰加工厂', '周涛', '13470667890', '江西省吉安市吉州区工业园兴桥路9号', '衬衫、裙装加工'
) t
WHERE NOT EXISTS (
  SELECT 1 FROM `md_factory` f
  WHERE f.`tenant_id` = '1001'
    AND f.`factory_code` = t.`factory_code`
);

SELECT `id`, `factory_code`, `factory_name`, `contact_person`, `contact_phone`, `status`
FROM `md_factory`
WHERE `tenant_id` = '1001'
ORDER BY `factory_code`;
