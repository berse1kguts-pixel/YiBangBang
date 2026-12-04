-- ------------------------------------------------------------------------------
-- 产线管理：测试真实数据（租户 1001，120 条）
-- 说明：
--   1. 编码 PL-003 ~ PL-122，不与已有 PL-01 / PL-02 冲突
--   2. 按产线编码幂等，重复执行不会产生重复数据
--   3. 品牌/车间/负责人/协议/地址按工厂常见配置组合，状态含少量停用
-- ------------------------------------------------------------------------------

INSERT INTO `production_line`
(`tenant_id`, `line_code`, `line_name`, `hanger_brand`, `workshop`, `line_leader`,
 `protocol`, `ip_address`, `port`, `status`, `remark`)
WITH RECURSIVE seq AS (
  SELECT 1 AS n
  UNION ALL
  SELECT n + 1 FROM seq WHERE n < 120
)
SELECT
  '1001' AS tenant_id,
  CONCAT('PL-', LPAD(s.n + 2, 3, '0')) AS line_code,
  CASE
    WHEN s.n <= 60 THEN CONCAT('缝制', s.n + 2, '线')
    WHEN s.n <= 80 THEN CONCAT('裁剪', s.n - 60, '线')
    WHEN s.n <= 95 THEN CONCAT('整烫', s.n - 80, '线')
    WHEN s.n <= 110 THEN CONCAT('包装', s.n - 95, '线')
    ELSE CONCAT('质检', s.n - 110, '线')
  END AS line_name,
  CASE WHEN MOD(s.n, 13) = 0 THEN 'OTHER'
       ELSE ELT(MOD(s.n - 1, 4) + 1, 'INB', 'SRJ', 'TGT', 'JACK') END AS hanger_brand,
  CASE
    WHEN s.n <= 60 THEN ELT(MOD(s.n - 1, 3) + 1, '缝制一车间', '缝制二车间', '缝制三车间')
    WHEN s.n <= 80 THEN '裁剪车间'
    WHEN s.n <= 95 THEN '整烫车间'
    WHEN s.n <= 110 THEN '包装车间'
    ELSE '质检部'
  END AS workshop,
  ELT(MOD(s.n - 1, 10) + 1, '张伟', '李娜', '王强', '赵敏', '陈静', '刘洋', '周涛', '吴芳', '徐鹏', '孙丽') AS line_leader,
  CASE WHEN MOD(s.n, 10) = 0 THEN 'SERIAL'
       WHEN MOD(s.n, 3) = 0 THEN 'HTTP'
       ELSE 'TCP' END AS protocol,
  CONCAT('192.168.', 10 + FLOOR((s.n - 1) / 40), '.', 101 + MOD(s.n - 1, 140)) AS ip_address,
  9000 + s.n AS port,
  CASE WHEN MOD(s.n, 9) = 0 THEN 'DISABLED' ELSE 'ENABLED' END AS status,
  CONCAT(
    ELT(CASE WHEN MOD(s.n, 13) = 0 THEN 5 ELSE MOD(s.n - 1, 4) + 1 END,
        '衣拿', '圣瑞思', '特高特', '杰克', '其他'),
    '吊挂产线'
  ) AS remark
FROM seq s
WHERE NOT EXISTS (
  SELECT 1 FROM `production_line` p
  WHERE p.`tenant_id` = '1001'
    AND p.`line_code` = CONCAT('PL-', LPAD(s.n + 2, 3, '0'))
);

SELECT COUNT(*) AS total_lines FROM `production_line` WHERE `tenant_id` = '1001';
