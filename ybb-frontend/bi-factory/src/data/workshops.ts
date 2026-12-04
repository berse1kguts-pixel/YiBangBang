import type { WorkshopId } from '../types/factory';

/** 车间元数据（用于列头 / 过滤 / 名称映射），非业务演示数据。 */
export const WORKSHOPS: Array<{ id: WorkshopId; label: string; shortLabel: string }> = [
  { id: 'all', label: '全部车间', shortLabel: '全部' },
  { id: 'w1', label: '一车间 · 梭织大货线', shortLabel: '一车间' },
  { id: 'w2', label: '二车间 · 快反小单线', shortLabel: '二车间' },
  { id: 'w3', label: '三车间 · 针织特种线', shortLabel: '三车间' },
];
