-- ------------------------------------------------------------------------------
-- 裁片分包：彻底清除「部位」相关结构
-- 说明：成套分包下，一扎 = 颜色 + 尺码 + N 件成衣，部位不再是任何维度。
--   1. 删除部位主数据表 cut_piece_spec、扎内明细表 cut_bundle_piece
--   2. 删除 cut_bundle 上的 part_name（历史部位快照）与 piece_total（裁片总片数）
-- 注意：执行前请确认已不再需要历史部位数据；本脚本不可逆。
-- ------------------------------------------------------------------------------

DROP TABLE IF EXISTS `cut_piece_spec`;
DROP TABLE IF EXISTS `cut_bundle_piece`;

ALTER TABLE `cut_bundle`
  DROP COLUMN `part_name`,
  DROP COLUMN `piece_total`;

SELECT '裁片分包部位结构清除完成' AS result;
