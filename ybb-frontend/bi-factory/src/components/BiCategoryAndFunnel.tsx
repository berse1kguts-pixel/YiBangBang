import type { CategoryBreakdownItem, FunnelStageItem } from '../types/factory';

export function BiCategoryCard({
  categories,
  className = '',
}: {
  categories: CategoryBreakdownItem[];
  className?: string;
}) {
  const totalSew = categories.reduce((s, c) => s + c.sewQty, 0);

  const radius = 64;
  const circumference = 2 * Math.PI * radius;
  let cumulativeRatio = 0;

  const segments = categories.map((cat) => {
    const ratio = totalSew > 0 ? cat.sewQty / totalSew : 0;
    const strokeDasharray = `${ratio * circumference} ${circumference}`;
    const strokeDashoffset = -cumulativeRatio * circumference;
    cumulativeRatio += ratio;
    return {
      ...cat,
      strokeDasharray,
      strokeDashoffset,
    };
  });

  return (
    <div
      className={`flex h-full flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] ${className}`}
    >
      <div>
        <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
          全厂品类产值与产出结构
        </h2>
        <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
          按服装大类统计全厂车缝产出占比、计件产值与齐套率
        </p>
      </div>

      <div className="mt-4 grid grid-cols-1 items-center gap-5 sm:grid-cols-12">
        {/* Donut Ring */}
        <div className="relative mx-auto flex h-44 w-44 items-center justify-center sm:col-span-5">
          <svg
            viewBox="0 0 160 160"
            className="h-44 w-44 -rotate-90"
            role="img"
            aria-label="全厂品类产出占比环形图"
          >
            <circle
              cx="80"
              cy="80"
              r={radius}
              fill="none"
              className="stroke-slate-100 dark:stroke-slate-800"
              strokeWidth="18"
            />
            {segments.map((seg) => (
              <circle
                key={seg.category}
                cx="80"
                cy="80"
                r={radius}
                fill="none"
                stroke={seg.color}
                strokeWidth="18"
                strokeDasharray={seg.strokeDasharray}
                strokeDashoffset={seg.strokeDashoffset}
                strokeOpacity={0.95}
              />
            ))}
          </svg>
          <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
            <span className="text-[11px] text-slate-500 dark:text-slate-400">全厂车缝产出</span>
            <span className="font-mono-tabular mt-0.5 text-xl font-bold text-slate-900 dark:text-slate-50">
              {totalSew.toLocaleString()}
            </span>
            <span className="text-[11px] text-slate-400 dark:text-slate-500">件</span>
          </div>
        </div>

        {/* Category Breakdown List */}
        <div className="divide-y divide-slate-100 dark:divide-slate-800/80 sm:col-span-7">
          {categories.map((cat) => (
            <div
              key={cat.category}
              className="flex w-full items-center justify-between gap-3 py-2 text-left first:pt-0 last:pb-0"
            >
              <div className="min-w-0">
                <div className="flex items-center gap-2 text-xs">
                  <span
                    className="h-2.5 w-2.5 shrink-0 rounded-xs"
                    style={{ backgroundColor: cat.color }}
                    aria-hidden="true"
                  />
                  <span className="truncate font-semibold text-slate-900 dark:text-slate-100">
                    {cat.category}
                  </span>
                  <span className="text-slate-400 dark:text-slate-600" aria-hidden="true">·</span>
                  <span className="text-slate-500 dark:text-slate-400 tabular-nums shrink-0">
                    {cat.orderCount} 款
                  </span>
                </div>
                <p className="mt-0.5 pl-4.5 text-[11px] text-slate-500 dark:text-slate-400 tabular-nums">
                  产值 ¥{cat.estimatedPayroll.toLocaleString()} · 齐套 {cat.completionRate}%
                </p>
              </div>

              <div className="text-right shrink-0">
                <div className="font-mono-tabular text-xs font-semibold text-slate-900 dark:text-slate-100">
                  {cat.sewQty.toLocaleString()} 件
                </div>
                <div className="font-mono-tabular text-[11px] text-slate-500 dark:text-slate-400">
                  {cat.sharePct}%
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

export function BiProcessFunnelCard({
  funnel,
  className = '',
}: {
  funnel: FunnelStageItem[];
  className?: string;
}) {
  const maxFunnelQty = Math.max(1, ...funnel.map((f) => f.quantity));

  return (
    <div
      className={`flex h-full flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827] ${className}`}
    >
      <div>
        <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
          全工序流转漏斗与在制留存
        </h2>
        <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
          追踪全厂排产至成品入库转化率与待流转 WIP
        </p>
      </div>

      <div className="mt-4 space-y-3">
        {funnel.map((stage, idx) => {
          const widthPct = Math.max(12, Math.round((stage.quantity / maxFunnelQty) * 100));
          return (
            <div key={stage.id}>
              <div className="flex items-baseline justify-between gap-2 text-xs">
                <div className="flex min-w-0 items-center gap-2">
                  <span className="font-mono-tabular text-[11px] font-semibold text-slate-400 dark:text-slate-500 shrink-0">
                    0{idx + 1}
                  </span>
                  <span className="truncate font-medium text-slate-800 dark:text-slate-200">
                    {stage.label}
                  </span>
                  {stage.dropOffQty > 0 && (
                    <span className="hidden sm:inline text-[11px] text-slate-500 dark:text-slate-400 tabular-nums shrink-0">
                      · 差 {stage.dropOffQty.toLocaleString()}
                    </span>
                  )}
                </div>
                <div className="flex items-baseline gap-2 shrink-0 tabular-nums">
                  <span className="font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                    {stage.quantity.toLocaleString()}
                  </span>
                  <span className="font-mono-tabular w-11 text-right text-[11px] text-slate-500 dark:text-slate-400">
                    {stage.conversionPct.toFixed(1)}%
                  </span>
                </div>
              </div>

              <div className="mt-1.5 h-2.5 w-full overflow-hidden rounded-md bg-slate-100 dark:bg-slate-800/80">
                <div
                  className="h-full rounded-md transition-all duration-300"
                  style={{
                    width: `${widthPct}%`,
                    backgroundColor: stage.color,
                  }}
                />
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
