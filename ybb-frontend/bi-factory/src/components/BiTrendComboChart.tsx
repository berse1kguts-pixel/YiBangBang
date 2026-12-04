import { useEffect, useState } from 'react';
import type { TrendPoint } from '../types/factory';

interface BiTrendComboChartProps {
  data: TrendPoint[];
}

type SeriesKey = 'cutting' | 'sewing' | 'finishing';

const SERIES_META: Record<
  SeriesKey,
  { label: string; color: string; bgDot: string }
> = {
  cutting: {
    label: '裁剪实裁',
    color: '#F59E0B',
    bgDot: 'bg-amber-500',
  },
  sewing: {
    label: '车缝下线',
    color: '#3B82F6',
    bgDot: 'bg-blue-500',
  },
  finishing: {
    label: '后整入库',
    color: '#10B981',
    bgDot: 'bg-emerald-500',
  },
};

export function BiTrendComboChart({ data }: BiTrendComboChartProps) {
  const [autoIdx, setAutoIdx] = useState<number>(() => Math.max(0, data.length - 1));
  const [hoverIdx, setHoverIdx] = useState<number | null>(null);

  useEffect(() => {
    if (data.length <= 1 || hoverIdx !== null) return;
    const timer = window.setInterval(() => {
      setAutoIdx((prev) => (prev + 1) % data.length);
    }, 4500);
    return () => window.clearInterval(timer);
  }, [data.length, hoverIdx]);

  const focusedIdx = hoverIdx !== null ? hoverIdx : Math.min(autoIdx, Math.max(0, data.length - 1));
  const activePoint = data[focusedIdx] ?? data[data.length - 1];

  const width = 820;
  const height = 270;
  const padLeft = 56;
  const padRight = 24;
  const padTop = 20;
  const padBottom = 34;
  const chartW = width - padLeft - padRight;
  const chartH = height - padTop - padBottom;

  const activeValues: number[] = [];
  for (const pt of data) {
    activeValues.push(pt.cutting, pt.sewing, pt.finishing);
  }
  const rawMax = Math.max(100, ...activeValues);
  const yMax = Math.ceil((rawMax * 1.14) / 100) * 100;
  const yTicks = [0, 0.25, 0.5, 0.75, 1].map((r) => Math.round(yMax * r));

  const getX = (index: number) => {
    if (data.length <= 1) return padLeft + chartW / 2;
    return padLeft + (index / (data.length - 1)) * chartW;
  };

  const getY = (value: number) => padTop + chartH - (value / yMax) * chartH;

  const buildPolyline = (key: SeriesKey) =>
    data.map((pt, idx) => `${getX(idx)},${getY(pt[key])}`).join(' ');

  const buildArea = (key: SeriesKey) => {
    if (data.length === 0) return '';
    const linePts = data.map((pt, idx) => `${getX(idx)},${getY(pt[key])}`).join(' L ');
    const lastX = getX(data.length - 1);
    const firstX = getX(0);
    const baseY = padTop + chartH;
    return `M ${firstX},${baseY} L ${linePts} L ${lastX},${baseY} Z`;
  };

  const flowConversion =
    activePoint && activePoint.cutting > 0
      ? Math.min(130, Math.round((activePoint.sewing / activePoint.cutting) * 100))
      : 100;

  return (
    <section className="flex h-full flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827]">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
            全厂全工序产出趋势与节拍总览
          </h2>
          <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
            按生产周汇总全厂裁剪、车缝下线与后整入库产能爬坡走势
          </p>
        </div>

        {/* Pure static legend for passive big-screen reading */}
        <div className="flex flex-wrap items-center gap-4 text-xs text-slate-600 dark:text-slate-300">
          {(['cutting', 'sewing', 'finishing'] as SeriesKey[]).map((key) => {
            const meta = SERIES_META[key];
            return (
              <div key={key} className="inline-flex items-center gap-1.5 whitespace-nowrap">
                <span className={`h-2 w-2 rounded-full ${meta.bgDot}`} aria-hidden="true" />
                <span>{meta.label}</span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Auto-rolling summary strip */}
      {activePoint && (
        <div className="mt-3.5 flex flex-wrap items-center justify-between gap-3 rounded-lg border border-slate-100 bg-slate-50/90 px-4 py-2.5 text-xs dark:border-slate-800/80 dark:bg-slate-900/60">
          <div className="flex items-center gap-3">
            <span className="text-slate-500 dark:text-slate-400">
              {hoverIdx !== null ? '当前查看' : '轮播周期'}
            </span>
            <span className="font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
              {activePoint.label}
            </span>
            <span className="text-slate-300 dark:text-slate-700" aria-hidden="true">|</span>
            <span className="text-slate-500 dark:text-slate-400 tabular-nums">
              缝/裁转化比{' '}
              <strong className="font-mono-tabular text-slate-900 dark:text-slate-100">
                {flowConversion}%
              </strong>
            </span>
          </div>

          <div className="flex flex-wrap items-center gap-5 tabular-nums">
            <span className="text-slate-600 dark:text-slate-400">
              裁剪{' '}
              <strong className="font-mono-tabular text-amber-600 dark:text-amber-400">
                {activePoint.cutting.toLocaleString()} 件
              </strong>
            </span>
            <span className="text-slate-600 dark:text-slate-400">
              车缝{' '}
              <strong className="font-mono-tabular text-blue-600 dark:text-blue-400">
                {activePoint.sewing.toLocaleString()} 件
              </strong>
            </span>
            <span className="text-slate-600 dark:text-slate-400">
              后整{' '}
              <strong className="font-mono-tabular text-emerald-600 dark:text-emerald-400">
                {activePoint.finishing.toLocaleString()} 件
              </strong>
            </span>
          </div>
        </div>
      )}

      {/* SVG Canvas */}
      <div className="mt-3 w-full overflow-hidden">
        <svg
          viewBox={`0 0 ${width} ${height}`}
          className="h-60 w-full select-none"
          role="img"
          aria-label="全厂服装生产各工序产出趋势图"
          onMouseLeave={() => setHoverIdx(null)}
        >
          <defs>
            {(['cutting', 'sewing', 'finishing'] as SeriesKey[]).map((key) => (
              <linearGradient key={key} id={`grad-${key}`} x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor={SERIES_META[key].color} stopOpacity="0.26" />
                <stop offset="100%" stopColor={SERIES_META[key].color} stopOpacity="0.01" />
              </linearGradient>
            ))}
          </defs>

          {/* Grid lines & Y-axis labels */}
          {yTicks.map((tick) => {
            const y = getY(tick);
            return (
              <g key={tick}>
                <line
                  x1={padLeft}
                  y1={y}
                  x2={width - padRight}
                  y2={y}
                  className="stroke-slate-200 dark:stroke-slate-800"
                  strokeDasharray={tick === 0 ? undefined : '3 3'}
                  strokeWidth={1}
                />
                <text
                  x={padLeft - 10}
                  y={y + 4}
                  textAnchor="end"
                  className="fill-slate-400 dark:fill-slate-500 text-[11px] font-mono-tabular"
                >
                  {tick.toLocaleString()}
                </text>
              </g>
            );
          })}

          {/* Focused vertical guide */}
          {data[focusedIdx] && (
            <line
              x1={getX(focusedIdx)}
              y1={padTop}
              x2={getX(focusedIdx)}
              y2={padTop + chartH}
              className="stroke-slate-400 dark:stroke-slate-600"
              strokeDasharray="3 3"
              strokeWidth={1}
            />
          )}

          {(['cutting', 'sewing', 'finishing'] as SeriesKey[]).map((key) => {
            const meta = SERIES_META[key];
            return (
              <g key={key}>
                <path d={buildArea(key)} fill={`url(#grad-${key})`} />
                <polyline
                  fill="none"
                  stroke={meta.color}
                  strokeWidth={2.5}
                  strokeLinejoin="round"
                  strokeLinecap="round"
                  points={buildPolyline(key)}
                />
                {data.map((pt, idx) => {
                  const isFocused = focusedIdx === idx;
                  return (
                    <circle
                      key={`${key}-${pt.label}`}
                      cx={getX(idx)}
                      cy={getY(pt[key])}
                      r={isFocused ? 5 : 3}
                      className="fill-white dark:fill-[#111827]"
                      stroke={meta.color}
                      strokeWidth={isFocused ? 2.5 : 2}
                    />
                  );
                })}
              </g>
            );
          })}

          {/* X-axis labels & hover zones */}
          {data.map((pt, idx) => {
            const x = getX(idx);
            const colW = data.length > 1 ? chartW / (data.length - 1) : chartW;
            return (
              <g key={pt.label}>
                <text
                  x={x}
                  y={height - 10}
                  textAnchor="middle"
                  className={`text-[11px] ${
                    focusedIdx === idx
                      ? 'fill-slate-900 dark:fill-slate-100 font-semibold'
                      : 'fill-slate-500 dark:fill-slate-400'
                  }`}
                >
                  {pt.label}
                </text>
                <rect
                  x={x - colW / 2}
                  y={padTop}
                  width={colW}
                  height={chartH + 22}
                  fill="transparent"
                  pointerEvents="all"
                  onMouseEnter={() => setHoverIdx(idx)}
                />
              </g>
            );
          })}
        </svg>
      </div>
    </section>
  );
}
