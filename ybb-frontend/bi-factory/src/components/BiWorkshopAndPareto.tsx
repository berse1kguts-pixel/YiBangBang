import { useEffect, useState } from 'react';
import type { ParetoDefectItem, StyleWorkOrder } from '../types/factory';
import { classifyOrderRisk } from '../utils/factoryMetrics';

export function BiRollingOrdersCard({
  orders,
  className = '',
}: {
  orders: StyleWorkOrder[];
  className?: string;
}) {
  const sortedOrders = [...orders].sort((a, b) => a.dueDate.localeCompare(b.dueDate));

  const needsScroll = sortedOrders.length > 4;
  const rollingRows = needsScroll ? [...sortedOrders, ...sortedOrders] : sortedOrders;

  return (
    <div
      className={`flex h-full flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] ${className}`}
    >
      <div className="flex items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
            全厂重点款号排产进度滚动播报
          </h2>
          <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
            实时滚动展示在产款号齐套率与交期风险（悬停可暂停）
          </p>
        </div>
        <span className="text-xs font-medium text-slate-500 dark:text-slate-400 tabular-nums whitespace-nowrap shrink-0">
          {sortedOrders.length} 款在产
        </span>
      </div>

      {/* Column Headers */}
      <div className="mt-3 grid grid-cols-12 border-b border-slate-100 pb-2 text-[11px] font-semibold text-slate-500 dark:border-slate-800 dark:text-slate-400">
        <div className="col-span-5">款号 / 款式与客户</div>
        <div className="col-span-4">车缝与齐套进度</div>
        <div className="col-span-3 text-right">交期与状态</div>
      </div>

      {/* Fixed-height smooth auto-scrolling viewport */}
      <div
        className="bi-marquee-container relative mt-1 h-[212px] overflow-hidden"
        aria-label="全厂在产款号进度滚动列表"
      >
        <div className={needsScroll ? 'animate-bi-marquee divide-y divide-slate-100 dark:divide-slate-800/80' : 'divide-y divide-slate-100 dark:divide-slate-800/80'}>
          {rollingRows.map((order, idx) => {
            const risk = classifyOrderRisk(order);
            const completionPct =
              order.targetQty > 0
                ? Math.min(100, Math.round((order.finishQty / order.targetQty) * 1000) / 10)
                : 0;
            const riskColor =
              risk.level === 'overdue'
                ? 'text-rose-600 dark:text-rose-400 font-semibold'
                : risk.level === 'urgent'
                  ? 'text-amber-600 dark:text-amber-400 font-semibold'
                  : risk.level === 'completed'
                    ? 'text-emerald-600 dark:text-emerald-400 font-medium'
                    : 'text-slate-500 dark:text-slate-400';
            const barColor =
              risk.level === 'overdue'
                ? 'bg-rose-500'
                : risk.level === 'urgent'
                  ? 'bg-amber-500'
                  : 'bg-blue-500';

            return (
              <div
                key={`${order.id}-${idx}`}
                className="grid grid-cols-12 items-center gap-2 py-2.5 text-xs"
              >
                <div className="col-span-5 min-w-0">
                  <div className="flex items-center gap-1.5">
                    <span className="font-mono-tabular font-semibold text-slate-900 dark:text-slate-100 shrink-0">
                      {order.styleNo}
                    </span>
                    <span className="truncate font-medium text-slate-800 dark:text-slate-200">
                      {order.styleName}
                    </span>
                  </div>
                  <div className="mt-0.5 truncate text-[11px] text-slate-500 dark:text-slate-400">
                    {order.customer} · {order.category}
                  </div>
                </div>

                <div className="col-span-4 pr-2">
                  <div className="flex items-center justify-between gap-1 text-[11px] tabular-nums">
                    <span className="font-mono-tabular text-slate-700 dark:text-slate-300">
                      {order.finishQty.toLocaleString()} / {order.targetQty.toLocaleString()}
                    </span>
                    <span className="font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                      {completionPct.toFixed(1)}%
                    </span>
                  </div>
                  <div className="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                    <div
                      className={`h-full rounded-full ${barColor}`}
                      style={{ width: `${completionPct}%` }}
                    />
                  </div>
                </div>

                <div className="col-span-3 text-right">
                  <div className="font-mono-tabular text-[11px] text-slate-600 dark:text-slate-300">
                    {order.dueDate}
                  </div>
                  <div className={`text-[11px] ${riskColor}`}>{risk.label}</div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}

export function BiParetoCard({
  paretoDefects,
  className = '',
}: {
  paretoDefects: ParetoDefectItem[];
  className?: string;
}) {
  const [autoIdx, setAutoIdx] = useState(0);
  const [hoverIdx, setHoverIdx] = useState<number | null>(null);
  const maxDefectCount = Math.max(1, ...paretoDefects.map((d) => d.periodCount));

  useEffect(() => {
    if (paretoDefects.length <= 1 || hoverIdx !== null) return;
    const timer = window.setInterval(() => {
      setAutoIdx((prev) => (prev + 1) % paretoDefects.length);
    }, 4000);
    return () => window.clearInterval(timer);
  }, [paretoDefects.length, hoverIdx]);

  const focusedIdx =
    hoverIdx !== null ? hoverIdx : paretoDefects.length > 0 ? autoIdx % paretoDefects.length : 0;

  const w = 520;
  const h = 195;
  const padL = 36;
  const padR = 40;
  const padT = 18;
  const padB = 34;
  const chartW = w - padL - padR;
  const chartH = h - padT - padB;
  const slotW = chartW / Math.max(1, paretoDefects.length);

  const linePoints = paretoDefects
    .map((d, idx) => {
      const x = padL + slotW * idx + slotW / 2;
      const y = padT + chartH - (d.cumulativePct / 100) * chartH;
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(' ');

  const activeDefect = paretoDefects[focusedIdx] ?? paretoDefects[0] ?? null;

  return (
    <div
      className={`flex h-full flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] ${className}`}
    >
      <div>
        <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
          全厂品质不良帕累托 (80/20)
        </h2>
        <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
          自动轮播高频不良工艺归因与 80/20 累计占比
        </p>
      </div>

      {activeDefect && (
        <div className="mt-3 rounded-lg border border-slate-100 bg-slate-50/90 px-3 py-2 text-xs dark:border-slate-800 dark:bg-slate-900/60">
          <div className="flex items-center justify-between gap-2">
            <span className="truncate font-semibold text-slate-900 dark:text-slate-100">
              {activeDefect.name}
            </span>
            <span className="font-mono-tabular text-amber-600 dark:text-amber-400 shrink-0">
              {activeDefect.periodCount} 件 · 累计 {activeDefect.cumulativePct.toFixed(1)}%
            </span>
          </div>
          <p className="mt-0.5 truncate text-[11px] text-slate-500 dark:text-slate-400">
            {activeDefect.causeNote}
          </p>
        </div>
      )}

      <div className="mt-2 w-full overflow-hidden">
        <svg
          viewBox={`0 0 ${w} ${h}`}
          className="h-44 w-full select-none"
          role="img"
          aria-label="全厂品质不良帕累托分析图"
          onMouseLeave={() => setHoverIdx(null)}
        >
          <line
            x1={padL}
            y1={padT + chartH * 0.2}
            x2={w - padR}
            y2={padT + chartH * 0.2}
            stroke="#F59E0B"
            strokeDasharray="4 4"
            strokeOpacity={0.65}
            strokeWidth={1}
          />
          <text
            x={w - padR + 4}
            y={padT + chartH * 0.2 + 4}
            className="fill-amber-500 text-[10px] font-mono-tabular"
          >
            80%
          </text>

          <line
            x1={padL}
            y1={padT + chartH}
            x2={w - padR}
            y2={padT + chartH}
            className="stroke-slate-200 dark:stroke-slate-800"
            strokeWidth={1}
          />

          {paretoDefects.map((d, idx) => {
            const barW = Math.min(36, slotW * 0.52);
            const barH = Math.max(4, (d.periodCount / maxDefectCount) * chartH);
            const x = padL + slotW * idx + (slotW - barW) / 2;
            const y = padT + chartH - barH;
            const isFocused = focusedIdx === idx;
            return (
              <g
                key={d.id}
                role="button"
                tabIndex={0}
                aria-label={`${d.name}，${d.periodCount} 件，累计 ${d.cumulativePct.toFixed(1)}%`}
                className="cursor-pointer focus:outline-none"
                onMouseEnter={() => setHoverIdx(idx)}
                onClick={() => setHoverIdx(idx)}
                onFocus={() => setHoverIdx(idx)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    setHoverIdx(idx);
                  }
                }}
              >
                <rect
                  x={padL + slotW * idx}
                  y={padT}
                  width={slotW}
                  height={chartH + 26}
                  fill="transparent"
                  pointerEvents="all"
                />
                <rect
                  x={x}
                  y={y}
                  width={barW}
                  height={barH}
                  rx={3}
                  fill="#3B82F6"
                  fillOpacity={isFocused ? 0.95 : 0.38}
                />
                <text
                  x={x + barW / 2}
                  y={y - 5}
                  textAnchor="middle"
                  className={`text-[10px] font-mono-tabular ${
                    isFocused
                      ? 'fill-slate-900 dark:fill-slate-50 font-semibold'
                      : 'fill-slate-600 dark:fill-slate-300'
                  }`}
                >
                  {d.periodCount}
                </text>
                <text
                  x={x + barW / 2}
                  y={h - 10}
                  textAnchor="middle"
                  className={`text-[10px] ${
                    isFocused
                      ? 'fill-slate-900 dark:fill-slate-100 font-semibold'
                      : 'fill-slate-500 dark:fill-slate-400'
                  }`}
                >
                  {d.name.split(' / ')[0].slice(0, 4)}
                </text>
              </g>
            );
          })}

          {paretoDefects.length > 1 && (
            <polyline
              fill="none"
              stroke="#F59E0B"
              strokeWidth={2}
              strokeLinecap="round"
              strokeLinejoin="round"
              points={linePoints}
            />
          )}
          {paretoDefects.map((d, idx) => {
            const cx = padL + slotW * idx + slotW / 2;
            const cy = padT + chartH - (d.cumulativePct / 100) * chartH;
            const isFocused = focusedIdx === idx;
            return (
              <circle
                key={`dot-${d.id}`}
                cx={cx}
                cy={cy}
                r={isFocused ? 5 : 3.5}
                className="fill-white dark:fill-[#111827] pointer-events-none"
                stroke="#F59E0B"
                strokeWidth={2}
              />
            );
          })}
        </svg>
      </div>
    </div>
  );
}
