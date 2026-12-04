import { useState } from 'react';
import { ChevronRight } from 'lucide-react';
import type {
  KingdeeArResponse,
  KingdeeInventoryResponse,
  KingdeeProductionResponse,
  KingdeeProductionTaskRow,
  KingdeeSalesResponse,
} from '../../types/kingdee';

const BILL_STATUS_LABEL: Record<string, string> = {
  C: '已审核',
  B: '审核中',
  A: '暂存',
};

const TASK_COLORS: Record<string, string> = {
  已完工: '#10B981',
  生产中: '#3B82F6',
  未开工: '#94A3B8',
};

const AGING_META: Array<{
  key: keyof KingdeeArResponse['aging'];
  label: string;
  barClass: string;
  textClass: string;
}> = [
  { key: '0-30天', label: '0–30天', barClass: 'bg-emerald-500', textClass: 'text-emerald-600 dark:text-emerald-400' },
  { key: '31-60天', label: '31–60天', barClass: 'bg-blue-500', textClass: 'text-blue-600 dark:text-blue-400' },
  { key: '61-90天', label: '61–90天', barClass: 'bg-amber-500', textClass: 'text-amber-600 dark:text-amber-400' },
  { key: '90天+', label: '90天+', barClass: 'bg-rose-500', textClass: 'text-rose-600 dark:text-rose-400' },
];

/* ============================================================================
 * 1. 销售订单模块 (趋势图 + 客户排行 + 订单要素明细)
 * ============================================================================ */
export function SalesDomainPanel({
  data,
  onFilterCustomer,
  onOpenAll,
}: {
  data: KingdeeSalesResponse;
  onFilterCustomer: (customerName: string) => void;
  onOpenAll: () => void;
}) {
  const [hoverIdx, setHoverIdx] = useState<number | null>(null);
  const { summary, trend, customerRank, rows } = data;

  const formatMoney = (v: number) =>
    `¥${v.toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 0 })}`;

  const focusedIdx =
    hoverIdx !== null ? Math.min(hoverIdx, Math.max(0, trend.length - 1)) : Math.max(0, trend.length - 1);
  const activePt = trend[focusedIdx];

  const svgW = 460;
  const svgH = 148;
  const padL = 42;
  const padR = 14;
  const padT = 14;
  const padB = 22;
  const plotW = svgW - padL - padR;
  const plotH = svgH - padT - padB;
  const maxAmt = Math.max(20000, ...trend.map((t) => t.amount));
  const yMax = Math.ceil((maxAmt * 1.12) / 10000) * 10000;

  const getX = (i: number) =>
    trend.length <= 1 ? padL + plotW / 2 : padL + (i / (trend.length - 1)) * plotW;
  const getY = (v: number) => padT + plotH - (v / yMax) * plotH;

  const polyline = trend.map((t, i) => `${getX(i)},${getY(t.amount)}`).join(' ');
  const area =
    trend.length > 0
      ? `M ${getX(0)},${padT + plotH} L ${trend
          .map((t, i) => `${getX(i)},${getY(t.amount)}`)
          .join(' L ')} L ${getX(trend.length - 1)},${padT + plotH} Z`
      : '';

  const maxCust = Math.max(1, ...customerRank.map((c) => c.amount));
  const totalCust = Math.max(1, customerRank.reduce((s, c) => s + c.amount, 0));

  return (
    <section
      aria-label="销售订单 BI 模块"
      className="flex flex-col rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] xl:col-span-6"
    >
      <div>
        {/* Module Header */}
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              01. 销售订单与客户贡献
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
              {summary.orderCount} 笔订单 · {summary.totalQty.toLocaleString('zh-CN')} 件 · 客单均{' '}
              {formatMoney(summary.avgAmount)}
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenAll}
            className="inline-flex items-center gap-0.5 text-xs font-medium text-blue-600 hover:underline dark:text-blue-400 whitespace-nowrap shrink-0"
          >
            <span>全部 {rows.length} 笔</span>
            <ChevronRight className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </div>

        {/* Visual Split: Trend Line + Customer Rank */}
        <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-12">
          <div className="md:col-span-7">
            <div className="mb-1.5 flex items-center justify-between text-xs tabular-nums">
              <span className="text-slate-500 dark:text-slate-400">
                {activePt ? `${activePt.fullDate} 销售额` : '销售趋势'}
              </span>
              <span className="font-mono-tabular font-semibold text-blue-600 dark:text-blue-400">
                {activePt ? `${formatMoney(activePt.amount)} (${activePt.qty} 件)` : '—'}
              </span>
            </div>
            {trend.length === 0 ? (
              <div className="flex h-36 items-center justify-center rounded-lg bg-slate-50 text-xs text-slate-400 dark:bg-slate-900/50">
                暂无销售趋势数据
              </div>
            ) : (
              <svg
                viewBox={`0 0 ${svgW} ${svgH}`}
                className="h-36 w-full select-none"
                role="img"
                aria-label="金蝶销售订单金额走势图"
                onMouseLeave={() => setHoverIdx(null)}
              >
                <defs>
                  <linearGradient id="kdPanelSalesGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="#3B82F6" stopOpacity="0.26" />
                    <stop offset="100%" stopColor="#3B82F6" stopOpacity="0.02" />
                  </linearGradient>
                </defs>
                {[0, 0.5, 1].map((r) => {
                  const y = padT + plotH - r * plotH;
                  return (
                    <g key={r}>
                      <line
                        x1={padL}
                        y1={y}
                        x2={svgW - padR}
                        y2={y}
                        className="stroke-slate-200 dark:stroke-slate-800"
                        strokeDasharray={r === 0 ? undefined : '3 3'}
                        strokeWidth={1}
                      />
                      <text
                        x={padL - 6}
                        y={y + 3}
                        textAnchor="end"
                        className="fill-slate-400 dark:fill-slate-500 text-[10px] font-mono-tabular"
                      >
                        {Math.round((yMax * r) / 1000)}k
                      </text>
                    </g>
                  );
                })}
                <path d={area} fill="url(#kdPanelSalesGrad)" />
                <polyline
                  fill="none"
                  stroke="#3B82F6"
                  strokeWidth={2}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  points={polyline}
                />
                {trend.map((pt, idx) => {
                  const x = getX(idx);
                  const colW = trend.length > 1 ? plotW / (trend.length - 1) : plotW;
                  const showX = trend.length <= 6 || idx % 3 === 0 || idx === trend.length - 1;
                  return (
                    <g key={pt.fullDate}>
                      <circle
                        cx={x}
                        cy={getY(pt.amount)}
                        r={focusedIdx === idx ? 4 : 2.2}
                        className="fill-white dark:fill-[#111827]"
                        stroke="#3B82F6"
                        strokeWidth={2}
                      />
                      {showX && (
                        <text
                          x={x}
                          y={svgH - 5}
                          textAnchor="middle"
                          className="fill-slate-400 dark:fill-slate-500 text-[9px] font-mono-tabular"
                        >
                          {pt.date}
                        </text>
                      )}
                      <rect
                        x={x - colW / 2}
                        y={padT}
                        width={colW}
                        height={plotH + 16}
                        fill="transparent"
                        pointerEvents="all"
                        onMouseEnter={() => setHoverIdx(idx)}
                      />
                    </g>
                  );
                })}
              </svg>
            )}
          </div>

          <div className="space-y-2 md:col-span-5">
            <div className="text-xs text-slate-500 dark:text-slate-400">客户贡献 Top 6（点击筛选）</div>
            {customerRank.slice(0, 6).map((c) => {
              const barPct = Math.max(10, Math.round((c.amount / maxCust) * 100));
              const share = ((c.amount / totalCust) * 100).toFixed(0);
              return (
                <button
                  key={c.customerName}
                  type="button"
                  onClick={() => onFilterCustomer(c.customerName)}
                  className="block w-full text-left transition-opacity hover:opacity-80"
                >
                  <div className="flex items-center justify-between gap-2 text-[11px] tabular-nums">
                    <span className="truncate font-medium text-slate-800 dark:text-slate-200">
                      {c.customerName}
                    </span>
                    <span className="font-mono-tabular text-slate-600 dark:text-slate-300 shrink-0">
                      {formatMoney(c.amount)} · {share}%
                    </span>
                  </div>
                  <div className="mt-1 h-1 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                    <div className="h-full rounded-full bg-blue-500" style={{ width: `${barPct}%` }} />
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Compact Live Sales Order Rows */}
      <div className="mt-4 border-t border-slate-100 pt-3 dark:border-slate-800">
        <div className="mb-2 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
          <span>最近销售订单</span>
          <span className="tabular-nums">数据源 {data.source}</span>
        </div>
        {rows.length === 0 ? (
          <div className="py-6 text-center text-xs text-slate-400">暂无匹配销售订单</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[520px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-100 text-slate-400 dark:border-slate-800/80 dark:text-slate-500">
                  <th className="py-1.5 pr-2 font-medium">单号</th>
                  <th className="py-1.5 px-2 font-medium">客户 / 商品</th>
                  <th className="py-1.5 px-2 text-right font-medium">数量</th>
                  <th className="py-1.5 px-2 text-right font-medium">金额</th>
                  <th className="py-1.5 px-2 font-medium">交期</th>
                  <th className="py-1.5 pl-2 text-right font-medium">状态</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60">
                {rows.slice(0, 5).map((r) => (
                  <tr key={r.billNo} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30">
                    <td className="py-2 pr-2 font-mono-tabular font-medium text-slate-800 dark:text-slate-200">
                      {r.billNo}
                    </td>
                    <td className="py-2 px-2 text-slate-700 dark:text-slate-300">
                      <span className="font-medium text-slate-900 dark:text-slate-100">
                        {r.customerName}
                      </span>
                      <span className="mx-1 text-slate-400">·</span>
                      <span>{r.productName}</span>
                    </td>
                    <td className="py-2 px-2 text-right font-mono-tabular text-slate-600 dark:text-slate-300">
                      {r.qty.toLocaleString('zh-CN')}
                    </td>
                    <td className="py-2 px-2 text-right font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                      {formatMoney(r.amount)}
                    </td>
                    <td className="py-2 px-2 font-mono-tabular text-slate-500 dark:text-slate-400">
                      {r.deliveryDate.slice(5)}
                    </td>
                    <td className="py-2 pl-2 text-right">
                      <span
                        className={
                          r.billStatus === 'C'
                            ? 'text-emerald-600 dark:text-emerald-400'
                            : r.billStatus === 'B'
                              ? 'text-amber-600 dark:text-amber-400'
                              : 'text-slate-400'
                        }
                      >
                        {BILL_STATUS_LABEL[r.billStatus] ?? r.billStatus}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}

/* ============================================================================
 * 2. 生产任务模块 (排产柱图 + 任务状态环 + 任务单下钻表)
 * ============================================================================ */
export function ProductionDomainPanel({
  data,
  onSelectTask,
  onOpenAll,
}: {
  data: KingdeeProductionResponse;
  onSelectTask: (task: KingdeeProductionTaskRow) => void;
  onOpenAll: () => void;
}) {
  const { summary, trend, statusPie, rows } = data;
  const totalTasks = statusPie.reduce((s, item) => s + item.value, 0);
  const donutR = 38;
  const donutC = 2 * Math.PI * donutR;

  const maxPlan = Math.max(400, ...trend.map((t) => t.planQty));

  return (
    <section
      aria-label="生产任务 BI 模块"
      className="flex flex-col rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] xl:col-span-6"
    >
      <div>
        {/* Module Header */}
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              02. 生产任务与履约闭环
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
              已结案 {summary.closedCount} / 接单 {summary.acceptedCount} / 完全入库{' '}
              {summary.inboundDone} · 完结率 {summary.completionRate.toFixed(1)}%
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenAll}
            className="inline-flex items-center gap-0.5 text-xs font-medium text-blue-600 hover:underline dark:text-blue-400 whitespace-nowrap shrink-0"
          >
            <span>全部 {rows.length} 单</span>
            <ChevronRight className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </div>

        {/* Visual Split: Production Plan Bars + Task Status Donut */}
        <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-12">
          <div className="md:col-span-7">
            <div className="mb-1.5 flex items-center justify-between text-xs tabular-nums">
              <span className="text-slate-500 dark:text-slate-400">每日计划下达量</span>
              <span className="font-mono-tabular font-semibold text-emerald-600 dark:text-emerald-400">
                总计 {summary.planQty.toLocaleString('zh-CN')} 件
              </span>
            </div>
            {trend.length === 0 ? (
              <div className="flex h-36 items-center justify-center rounded-lg bg-slate-50 text-xs text-slate-400 dark:bg-slate-900/50">
                暂无排产计划趋势
              </div>
            ) : (
              <div className="flex h-36 items-end gap-1.5 rounded-lg bg-slate-50/70 px-3 pt-4 pb-2 dark:bg-slate-900/40">
                {trend.slice(-12).map((pt) => {
                  const hPct = Math.max(12, Math.round((pt.planQty / maxPlan) * 100));
                  return (
                    <div
                      key={pt.d}
                      title={`${pt.d}: ${pt.planQty} 件 (${pt.taskCount} 单)`}
                      className="flex h-full flex-1 flex-col items-center justify-end gap-1"
                    >
                      <div className="flex w-full flex-1 items-end">
                        <div
                          className="w-full rounded-t-xs bg-emerald-500/80 transition-all hover:bg-emerald-500"
                          style={{ height: `${hPct}%` }}
                        />
                      </div>
                      <span className="font-mono-tabular text-[9px] text-slate-400 dark:text-slate-500">
                        {pt.d.slice(8)}
                      </span>
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          <div className="flex items-center gap-4 md:col-span-5">
            <div className="relative h-24 w-24 shrink-0">
              <svg viewBox="0 0 100 100" className="h-full w-full -rotate-90" aria-hidden="true">
                <circle
                  cx="50"
                  cy="50"
                  r={donutR}
                  fill="none"
                  className="stroke-slate-100 dark:stroke-slate-800"
                  strokeWidth="12"
                />
                {(() => {
                  let acc = 0;
                  return statusPie.map((item) => {
                    const ratio = totalTasks > 0 ? item.value / totalTasks : 0;
                    const dash = ratio * donutC;
                    const offset = -acc;
                    acc += dash;
                    return (
                      <circle
                        key={item.name}
                        cx="50"
                        cy="50"
                        r={donutR}
                        fill="none"
                        stroke={TASK_COLORS[item.name] ?? '#64748B'}
                        strokeWidth="12"
                        strokeDasharray={`${dash} ${donutC}`}
                        strokeDashoffset={offset}
                      />
                    );
                  });
                })()}
              </svg>
              <div className="absolute inset-0 flex flex-col items-center justify-center">
                <span className="font-mono-tabular text-base font-bold text-slate-900 dark:text-slate-50">
                  {totalTasks}
                </span>
                <span className="text-[10px] text-slate-400">任务</span>
              </div>
            </div>

            <div className="flex-1 space-y-2 text-xs">
              {statusPie.map((item) => {
                const pct = totalTasks > 0 ? ((item.value / totalTasks) * 100).toFixed(0) : '0';
                return (
                  <div key={item.name} className="flex items-center justify-between gap-2 tabular-nums">
                    <div className="flex items-center gap-1.5">
                      <span
                        className="h-2 w-2 rounded-xs shrink-0"
                        style={{ backgroundColor: TASK_COLORS[item.name] ?? '#64748B' }}
                        aria-hidden="true"
                      />
                      <span className="text-slate-700 dark:text-slate-300">{item.name}</span>
                    </div>
                    <span className="font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                      {item.value} ({pct}%)
                    </span>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      </div>

      {/* Compact Live Production Task Table */}
      <div className="mt-4 border-t border-slate-100 pt-3 dark:border-slate-800">
        <div className="mb-2 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
          <span>生产任务跟踪（点击单行下钻销售订单与主料配比）</span>
          <span className="tabular-nums">数据源 {data.source}</span>
        </div>
        {rows.length === 0 ? (
          <div className="py-6 text-center text-xs text-slate-400">暂无匹配生产任务单</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[540px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-100 text-slate-400 dark:border-slate-800/80 dark:text-slate-500">
                  <th className="py-1.5 pr-2 font-medium">任务单号</th>
                  <th className="py-1.5 px-2 font-medium">部门 / 关联单</th>
                  <th className="py-1.5 px-2 text-right font-medium">计划量</th>
                  <th className="py-1.5 px-2 text-right font-medium">已完工</th>
                  <th className="py-1.5 px-2 font-medium">交期</th>
                  <th className="py-1.5 pl-2 text-right font-medium">状态</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60">
                {rows.slice(0, 5).map((t) => {
                  const pct = t.planQty > 0 ? Math.round((t.doneQty / t.planQty) * 100) : 0;
                  return (
                    <tr
                      key={t.id}
                      onClick={() => onSelectTask(t)}
                      className="cursor-pointer transition-colors hover:bg-blue-50/50 dark:hover:bg-blue-500/10"
                    >
                      <td className="py-2 pr-2 font-mono-tabular font-semibold text-blue-600 dark:text-blue-400">
                        {t.billNo}
                      </td>
                      <td className="py-2 px-2 text-slate-700 dark:text-slate-300">
                        <span>{t.deptName}</span>
                        <span className="mx-1 text-slate-400">·</span>
                        <span className="font-mono-tabular text-slate-500 dark:text-slate-400">
                          {t.saleOrderNo}
                        </span>
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular text-slate-700 dark:text-slate-300">
                        {t.planQty.toLocaleString('zh-CN')}
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular text-slate-900 dark:text-slate-100">
                        {t.doneQty.toLocaleString('zh-CN')}{' '}
                        <span className="text-slate-400">({pct}%)</span>
                      </td>
                      <td className="py-2 px-2 font-mono-tabular text-slate-500 dark:text-slate-400">
                        {t.planEndDate.slice(5)}
                      </td>
                      <td className="py-2 pl-2 text-right">
                        <span
                          className={
                            t.statusText === '已完工'
                              ? 'font-medium text-emerald-600 dark:text-emerald-400'
                              : t.statusText === '生产中'
                                ? 'font-medium text-blue-600 dark:text-blue-400'
                                : 'text-slate-400'
                          }
                        >
                          {t.statusText}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}

/* ============================================================================
 * 3. 即时库存模块 (仓库切换 + 库存水位分布 + SKU 明细表)
 * ============================================================================ */
export function InventoryDomainPanel({ data }: { data: KingdeeInventoryResponse }) {
  const [selectedWarehouse, setSelectedWarehouse] = useState<string>('全部仓库');
  const warehouses = ['全部仓库', ...Array.from(new Set(data.rows.map((r) => r.stockName)))];
  const visibleRows =
    selectedWarehouse === '全部仓库'
      ? data.rows
      : data.rows.filter((r) => r.stockName === selectedWarehouse);

  const totalValid = data.rows.reduce((s, r) => s + r.validQty, 0);
  const warehouseTotals = Array.from(
    data.rows.reduce((map, row) => {
      const prev = map.get(row.stockName) ?? { qty: 0, validQty: 0 };
      prev.qty += row.qty;
      prev.validQty += row.validQty;
      map.set(row.stockName, prev);
      return map;
    }, new Map<string, { qty: number; validQty: number }>()),
  );
  const maxWhQty = Math.max(1, ...warehouseTotals.map(([, v]) => v.qty));

  return (
    <section
      aria-label="即时库存 BI 模块"
      className="flex flex-col rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] xl:col-span-6"
    >
      <div>
        {/* Module Header + Warehouse Segmented Filter */}
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              03. 即时库存与仓库可用水位
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
              {data.summary.skuCount} 个 SKU · 现存 {data.summary.totalQty.toLocaleString('zh-CN')} · 可用{' '}
              {totalValid.toLocaleString('zh-CN')} · {data.source}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-1 rounded-lg bg-slate-100 p-0.5 dark:bg-slate-900">
            {warehouses.map((w) => (
              <button
                key={w}
                type="button"
                onClick={() => setSelectedWarehouse(w)}
                className={`rounded-md px-2 py-1 text-[11px] font-medium transition-colors whitespace-nowrap shrink-0 ${
                  selectedWarehouse === w
                    ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-800 dark:text-slate-100'
                    : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
                }`}
              >
                {w}
              </button>
            ))}
          </div>
        </div>

        {/* Warehouse Breakdown Strip */}
        <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
          {warehouseTotals.map(([name, val]) => {
            const pct = Math.round((val.qty / maxWhQty) * 100);
            return (
              <div key={name} className="rounded-lg bg-slate-50/90 px-3 py-2.5 dark:bg-slate-900/50">
                <div className="flex items-center justify-between text-xs tabular-nums">
                  <span className="font-medium text-slate-700 dark:text-slate-300">{name}</span>
                  <span className="font-mono-tabular font-semibold text-amber-600 dark:text-amber-400">
                    {val.qty.toLocaleString('zh-CN')}
                  </span>
                </div>
                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-200/80 dark:bg-slate-800">
                  <div className="h-full rounded-full bg-amber-500" style={{ width: `${pct}%` }} />
                </div>
                <div className="mt-1 text-[11px] text-slate-400 tabular-nums">
                  可用 {val.validQty.toLocaleString('zh-CN')}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Live Inventory SKU Table */}
      <div className="mt-4 border-t border-slate-100 pt-3 dark:border-slate-800">
        {visibleRows.length === 0 ? (
          <div className="py-6 text-center text-xs text-slate-400">暂无匹配物料库存</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[540px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-100 text-slate-400 dark:border-slate-800/80 dark:text-slate-500">
                  <th className="py-1.5 pr-2 font-medium">物料编码</th>
                  <th className="py-1.5 px-2 font-medium">物料名称</th>
                  <th className="py-1.5 px-2 font-medium">仓库 / 批次</th>
                  <th className="py-1.5 px-2 text-right font-medium">现存量</th>
                  <th className="py-1.5 px-2 text-right font-medium">可用量</th>
                  <th className="py-1.5 pl-2 text-right font-medium">占用</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60">
                {visibleRows.map((row) => {
                  const locked = Math.max(0, row.qty - row.validQty);
                  return (
                    <tr
                      key={`${row.materialNumber}-${row.batchNo}`}
                      className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30"
                    >
                      <td className="py-2 pr-2 font-mono-tabular font-medium text-slate-800 dark:text-slate-200">
                        {row.materialNumber}
                      </td>
                      <td className="py-2 px-2 font-medium text-slate-900 dark:text-slate-100">
                        {row.materialName}
                      </td>
                      <td className="py-2 px-2 text-slate-500 dark:text-slate-400">
                        {row.stockName} · <span className="font-mono-tabular">{row.batchNo}</span>
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular text-slate-700 dark:text-slate-300">
                        {row.qty.toLocaleString('zh-CN')}
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular font-semibold text-emerald-600 dark:text-emerald-400">
                        {row.validQty.toLocaleString('zh-CN')}
                      </td>
                      <td className="py-2 pl-2 text-right font-mono-tabular text-amber-600 dark:text-amber-400">
                        {locked.toLocaleString('zh-CN')}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}

/* ============================================================================
 * 4. 财务应收模块 (账龄结构条 + 客户往来回款明细表)
 * ============================================================================ */
export function FinanceArDomainPanel({ data }: { data: KingdeeArResponse }) {
  const { summary, rows, aging } = data;
  const formatMoney = (v: number) =>
    `¥${v.toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 0 })}`;

  return (
    <section
      aria-label="财务应收 BI 模块"
      className="flex flex-col rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] xl:col-span-6"
    >
      <div>
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              04. 财务应收往来与账龄分析
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
              对账总额 {formatMoney(summary.totalOrderAmount)} · 未核销{' '}
              {formatMoney(summary.totalAr)} · 综合回款率 {summary.receivedRate.toFixed(1)}%
            </p>
          </div>
          <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
            {summary.customerCount} 家客户 · {data.source}
          </span>
        </div>

        {/* 4-Bucket AR Aging Visual */}
        <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
          {AGING_META.map((bucket) => {
            const count = aging[bucket.key];
            const share = rows.length > 0 ? Math.round((count / rows.length) * 100) : 0;
            return (
              <div
                key={bucket.key}
                className="rounded-lg bg-slate-50/90 px-3 py-2.5 dark:bg-slate-900/50"
              >
                <div className="flex items-center justify-between text-xs">
                  <span className="text-slate-500 dark:text-slate-400">{bucket.label}</span>
                  <span className={`font-mono-tabular font-semibold ${bucket.textClass}`}>
                    {count} 户
                  </span>
                </div>
                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-200/80 dark:bg-slate-800">
                  <div
                    className={`h-full rounded-full ${bucket.barClass}`}
                    style={{ width: `${share}%` }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Live AR Customer Ledger */}
      <div className="mt-4 border-t border-slate-100 pt-3 dark:border-slate-800">
        {rows.length === 0 ? (
          <div className="py-6 text-center text-xs text-slate-400">暂无匹配客户应收往来记录</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[560px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-100 text-slate-400 dark:border-slate-800/80 dark:text-slate-500">
                  <th className="py-1.5 pr-2 font-medium">客户名称</th>
                  <th className="py-1.5 px-2 text-right font-medium">应收总额</th>
                  <th className="py-1.5 px-2 text-right font-medium">未核销余额</th>
                  <th className="py-1.5 px-2 font-medium">回款率</th>
                  <th className="py-1.5 px-2 text-right font-medium">账龄</th>
                  <th className="py-1.5 pl-2 text-right font-medium">状态</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60">
                {rows.map((r) => {
                  const pct =
                    r.totalAmount > 0 ? Math.round((r.receivedAmount / r.totalAmount) * 100) : 0;
                  return (
                    <tr key={r.customerName} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30">
                      <td className="py-2 pr-2 font-medium text-slate-900 dark:text-slate-100">
                        {r.customerName}
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular text-slate-600 dark:text-slate-300">
                        {formatMoney(r.totalAmount)}
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                        {formatMoney(r.openAmount)}
                      </td>
                      <td className="py-2 px-2">
                        <div className="flex items-center gap-2">
                          <div className="h-1.5 w-14 overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                            <div
                              className="h-full rounded-full bg-emerald-500"
                              style={{ width: `${pct}%` }}
                            />
                          </div>
                          <span className="font-mono-tabular text-slate-500 dark:text-slate-400">
                            {pct}%
                          </span>
                        </div>
                      </td>
                      <td className="py-2 px-2 text-right font-mono-tabular">
                        <span
                          className={
                            r.agingDays > 90
                              ? 'font-semibold text-rose-600 dark:text-rose-400'
                              : r.agingDays > 60
                                ? 'font-medium text-amber-600 dark:text-amber-400'
                                : 'text-slate-600 dark:text-slate-300'
                          }
                        >
                          {r.agingDays} 天
                        </span>
                      </td>
                      <td className="py-2 pl-2 text-right">
                        <span
                          className={
                            r.statusText === '逾期预警'
                              ? 'font-medium text-rose-600 dark:text-rose-400'
                              : r.statusText === '待回款'
                                ? 'font-medium text-amber-600 dark:text-amber-400'
                                : 'font-medium text-emerald-600 dark:text-emerald-400'
                          }
                        >
                          {r.statusText}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}
