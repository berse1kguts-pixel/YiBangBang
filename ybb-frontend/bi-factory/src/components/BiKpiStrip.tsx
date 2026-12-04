import { Activity, ClipboardCheck, Layers, Wallet } from 'lucide-react';
import type { DashboardSummary } from '../types/factory';

interface BiKpiStripProps {
  summary: DashboardSummary;
}

export function BiKpiStrip({ summary }: BiKpiStripProps) {
  const formatNum = (n: number) => n.toLocaleString('zh-CN');

  return (
    <section aria-label="全厂核心经营指标" className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {/* 1. 车缝下线总产量 */}
      <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827]">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-blue-50 text-blue-600 dark:bg-blue-500/10 dark:text-blue-400">
              <Layers className="h-3.5 w-3.5" aria-hidden="true" />
            </span>
            <span className="text-sm font-medium text-slate-600 dark:text-slate-300">全厂车缝下线产量</span>
          </div>
          <span className="text-xs text-slate-400 dark:text-slate-500">全厂总计</span>
        </div>

        <div className="mt-3.5 flex items-end justify-between gap-2">
          <div className="flex items-baseline gap-1.5">
            <span className="font-mono-tabular text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50">
              {formatNum(summary.sewTotal)}
            </span>
            <span className="text-xs font-medium text-slate-500 dark:text-slate-400">件</span>
          </div>
        </div>

        <p className="mt-3 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
          <span>实裁 {formatNum(summary.cutTotal)} 件</span>
          <span className="mx-1.5 text-slate-300 dark:text-slate-700" aria-hidden="true">·</span>
          <span>待缝 WIP {formatNum(summary.wipCuttingToSewing)} 件</span>
        </p>
      </div>

      {/* 2. 流水线 SAM 人效 */}
      <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827]">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-emerald-50 text-emerald-600 dark:bg-emerald-500/10 dark:text-emerald-400">
              <Activity className="h-3.5 w-3.5" aria-hidden="true" />
            </span>
            <span className="text-sm font-medium text-slate-600 dark:text-slate-300">全厂平均 SAM 人效</span>
          </div>
          <span className="text-xs font-medium text-emerald-600 dark:text-emerald-400 tabular-nums">
            FPY {summary.firstPassYieldRate.toFixed(1)}%
          </span>
        </div>

        <div className="mt-3.5 flex items-end gap-2">
          <div className="flex items-baseline gap-1">
            <span className="font-mono-tabular text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50">
              {summary.avgSamEfficiency.toFixed(1)}
            </span>
            <span className="text-xs font-medium text-slate-500 dark:text-slate-400">%</span>
          </div>
        </div>

        <p className="mt-3 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
          <span>吊挂过站 {formatNum(summary.hangerTotal)} 件</span>
          <span className="mx-1.5 text-slate-300 dark:text-slate-700" aria-hidden="true">·</span>
          <span>采集率 {summary.hangerCoverageRate}%</span>
        </p>
      </div>

      {/* 3. 排产目标达成率 */}
      <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827]">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-amber-50 text-amber-600 dark:bg-amber-500/10 dark:text-amber-400">
              <ClipboardCheck className="h-3.5 w-3.5" aria-hidden="true" />
            </span>
            <span className="text-sm font-medium text-slate-600 dark:text-slate-300">
              排产目标总体达成率
            </span>
          </div>
          <span className="text-xs text-slate-400 dark:text-slate-500 tabular-nums">
            {summary.activeOrderCount} 款在产
          </span>
        </div>

        <div className="mt-3.5 flex items-end gap-2">
          <div className="flex items-baseline gap-1">
            <span className="font-mono-tabular text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50">
              {summary.planCompletionRate.toFixed(1)}
            </span>
            <span className="text-xs font-medium text-slate-500 dark:text-slate-400">%</span>
          </div>
        </div>

        <p className="mt-3 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
          <span>入库成品 {formatNum(summary.finishTotal)} 件</span>
          <span className="mx-1.5 text-slate-300 dark:text-slate-700" aria-hidden="true">·</span>
          <span
            className={
              summary.urgentOrOverdueCount > 0
                ? 'font-medium text-rose-600 dark:text-rose-400'
                : 'text-emerald-600 dark:text-emerald-400'
            }
          >
            {summary.urgentOrOverdueCount > 0
              ? `${summary.urgentOrOverdueCount} 单交期预警`
              : '全部按期推进'}
          </span>
        </p>
      </div>

      {/* 4. 计件薪酬核算额 */}
      <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-[#111827]">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-cyan-50 text-cyan-700 dark:bg-cyan-500/10 dark:text-cyan-400">
              <Wallet className="h-3.5 w-3.5" aria-hidden="true" />
            </span>
            <span className="text-sm font-medium text-slate-600 dark:text-slate-300">
              计件薪酬总核算额
            </span>
          </div>
          <span className="text-xs text-slate-400 dark:text-slate-500 tabular-nums">
            {summary.activeWorkerCount} 人在岗
          </span>
        </div>

        <div className="mt-3.5 flex items-end gap-2">
          <div className="flex items-baseline gap-1">
            <span className="text-base font-semibold text-slate-500 dark:text-slate-400">¥</span>
            <span className="font-mono-tabular text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50">
              {formatNum(summary.totalPieceworkPay)}
            </span>
          </div>
        </div>

        <p className="mt-3 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
          <span>全厂人均产值薪酬</span>
          <span className="mx-1.5 text-slate-300 dark:text-slate-700" aria-hidden="true">·</span>
          <span>¥{formatNum(summary.avgPayPerWorker)} / 人</span>
        </p>
      </div>
    </section>
  );
}
