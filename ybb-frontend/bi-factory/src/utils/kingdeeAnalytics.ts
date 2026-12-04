import type { KingdeeDatePreset } from '../types/kingdee';

function todayIso(): string {
  const d = new Date();
  const p = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}

/** 解析金蝶业财 BI 日期预设，默认以今日为锚点（不再锚定演示日期）。 */
export function resolveKingdeeDatePreset(
  preset: Exclude<KingdeeDatePreset, 'custom'>,
  anchorEndDate = todayIso(),
): { startDate: string; endDate: string } {
  const end = new Date(`${anchorEndDate}T00:00:00Z`);
  const start = new Date(end);
  if (preset === 'today') {
    return { startDate: anchorEndDate, endDate: anchorEndDate };
  }
  if (preset === '7d') {
    start.setUTCDate(start.getUTCDate() - 6);
  } else {
    start.setUTCDate(start.getUTCDate() - 29);
  }
  return { startDate: start.toISOString().slice(0, 10), endDate: anchorEndDate };
}

export function formatKingdeeCsv(headers: string[], rows: Array<Array<string | number>>): string {
  const escape = (val: string | number) => {
    const s = String(val ?? '');
    if (s.includes(',') || s.includes('"') || s.includes('\n')) {
      return `"${s.replaceAll('"', '""')}"`;
    }
    return s;
  };
  const body = [headers.map(escape).join(','), ...rows.map((r) => r.map(escape).join(','))].join(
    '\r\n',
  );
  return `\uFEFF${body}`;
}
