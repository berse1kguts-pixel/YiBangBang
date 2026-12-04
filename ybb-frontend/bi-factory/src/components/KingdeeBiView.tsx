import { useEffect, useMemo, useState } from 'react';
import { Boxes, ClipboardCheck, Download, Search, TrendingUp, Wallet, X } from 'lucide-react';
import { emptyKingdeeBundle, loadKingdeeData, type KingdeeLiveBundle } from '../data/kingdeeLive';
import type {
  KingdeeDatePreset,
  KingdeeProductionTaskRow,
} from '../types/kingdee';
import {
  formatKingdeeCsv,
  resolveKingdeeDatePreset,
} from '../utils/kingdeeAnalytics';
import {
  FinanceArDomainPanel,
  InventoryDomainPanel,
  ProductionDomainPanel,
  SalesDomainPanel,
} from './kingdee/KingdeeDomainPanels';
import { KingdeeFullListDrawer } from './kingdee/KingdeeFullListDrawer';
import { KingdeeTaskDrawer } from './kingdee/KingdeeTaskDrawer';

const DATE_PRESETS: Array<{ id: Exclude<KingdeeDatePreset, 'custom'>; label: string }> = [
  { id: 'today', label: '今日' },
  { id: '7d', label: '近7天' },
  { id: '30d', label: '近30天' },
];

export function KingdeeBiView() {
  const [datePreset, setDatePreset] = useState<KingdeeDatePreset>('30d');
  const [startDate, setStartDate] = useState<string>(() => resolveKingdeeDatePreset('30d').startDate);
  const [endDate, setEndDate] = useState<string>(() => resolveKingdeeDatePreset('30d').endDate);
  const [keyword, setKeyword] = useState<string>('');
  const [selectedTask, setSelectedTask] = useState<KingdeeProductionTaskRow | null>(null);
  const [fullListMode, setFullListMode] = useState<'sales' | 'production' | null>(null);
  const [live, setLive] = useState<KingdeeLiveBundle | null>(null);

  useEffect(() => {
    let cancelled = false;
    const timer = window.setTimeout(() => {
      loadKingdeeData(startDate, endDate, keyword)
        .then((bundle) => {
          if (!cancelled) setLive(bundle);
        })
        .catch(() => {
          if (!cancelled) setLive(null);
        });
    }, 300);
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [startDate, endDate, keyword]);

  // 仅展示真实接口数据；无数据时为零值空结构，不再回退演示种子
  const bundle = live ?? emptyKingdeeBundle(startDate, endDate);
  const overview = bundle.overview;
  const salesData = bundle.sales;
  const productionData = bundle.production;
  const inventoryData = bundle.inventory;
  const arData = bundle.ar;

  const linkedOrder = useMemo(
    () => (selectedTask ? bundle.findLinkedOrder(selectedTask.saleOrderNo) : null),
    [selectedTask, bundle],
  );

  const handleSelectPreset = (preset: Exclude<KingdeeDatePreset, 'custom'>) => {
    const resolved = resolveKingdeeDatePreset(preset);
    setDatePreset(preset);
    setStartDate(resolved.startDate);
    setEndDate(resolved.endDate);
  };

  const handleExportSummaryCsv = () => {
    const headers = ['业务域', '核心指标', '数值', '辅助说明'];
    const rows: Array<Array<string | number>> = [
      ['销售订单', '销售总额', overview.kpis.salesAmount, `${overview.kpis.salesOrderCount} 笔订单`],
      ['生产任务', '计划总产量', overview.kpis.planQty, `${overview.kpis.taskCount} 张任务 · 完工率 ${overview.kpis.completionRate}%`],
      ['即时库存', '库存总量', overview.kpis.stockQty, `${overview.kpis.stockSkuCount} 个 SKU`],
      ['财务应收', '应收余额', overview.kpis.arAmount, `${overview.kpis.arCustomerCount} 家客户 · 回款率 ${arData.summary.receivedRate}%`],
    ];
    const csvContent = formatKingdeeCsv(headers, rows);
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `kingdee-unified-bi-${endDate}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const formatMoney = (val: number) =>
    `¥${val.toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 0 })}`;

  return (
    <div className="space-y-4">
      {/* Compact Unified Filter & Source Bar */}
      <section
        aria-label="金蝶业财 BI 全局筛选栏"
        className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 dark:border-slate-800 dark:bg-[#111827]"
      >
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="flex items-center gap-1 rounded-lg bg-slate-100 p-1 dark:bg-slate-900">
            {DATE_PRESETS.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => handleSelectPreset(p.id)}
                className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  datePreset === p.id
                    ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-800 dark:text-slate-100'
                    : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>

          <div className="flex items-center gap-1.5 text-xs">
            <label htmlFor="kd-start-date" className="sr-only">
              开始日期
            </label>
            <input
              id="kd-start-date"
              type="date"
              value={startDate}
              onChange={(e) => {
                setDatePreset('custom');
                setStartDate(e.target.value);
              }}
              className="h-8 rounded-lg border border-slate-200 bg-white px-2.5 font-mono-tabular text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
            />
            <span className="text-slate-400">至</span>
            <label htmlFor="kd-end-date" className="sr-only">
              结束日期
            </label>
            <input
              id="kd-end-date"
              type="date"
              value={endDate}
              onChange={(e) => {
                setDatePreset('custom');
                setEndDate(e.target.value);
              }}
              className="h-8 rounded-lg border border-slate-200 bg-white px-2.5 font-mono-tabular text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
            />
          </div>

          <div className="relative flex w-56 items-center sm:w-64">
            <Search
              className="pointer-events-none absolute left-2.5 h-3.5 w-3.5 text-slate-400"
              aria-hidden="true"
            />
            <label htmlFor="kd-keyword-search" className="sr-only">
              搜索单号、客户、商品或物料
            </label>
            <input
              id="kd-keyword-search"
              type="text"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="搜单号 / 客户 / 商品 / 物料..."
              className="h-8 w-full rounded-lg border border-slate-200 bg-white pl-8 pr-7 text-xs text-slate-800 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:placeholder:text-slate-500"
            />
            {keyword && (
              <button
                type="button"
                onClick={() => setKeyword('')}
                aria-label="清空搜索关键词"
                className="absolute right-2 rounded p-0.5 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200"
              >
                <X className="h-3.5 w-3.5" aria-hidden="true" />
              </button>
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <span className="text-xs text-slate-500 dark:text-slate-400">
            来源：{overview.source}
          </span>
          <button
            type="button"
            onClick={handleExportSummaryCsv}
            className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 text-xs font-medium text-slate-700 transition-colors hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800 whitespace-nowrap shrink-0"
          >
            <Download className="h-3.5 w-3.5" aria-hidden="true" />
            <span>导出 CSV</span>
          </button>
        </div>
      </section>

      {/* 4-Domain Top KPI Strip */}
      <section aria-label="产销库存财务四维指标" className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <div className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-[#111827]">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5 font-medium text-slate-600 dark:text-slate-300">
              <TrendingUp className="h-3.5 w-3.5 text-blue-500" aria-hidden="true" />
              销售订单总额
            </span>
            <span className="tabular-nums">{overview.kpis.salesOrderCount} 笔订单</span>
          </div>
          <div className="mt-2 font-mono-tabular text-2xl font-bold text-slate-900 dark:text-slate-50">
            {formatMoney(overview.kpis.salesAmount)}
          </div>
          <div className="mt-1 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
            单均 {formatMoney(salesData.summary.avgAmount)} · {salesData.summary.customerCount} 家客户
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-[#111827]">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5 font-medium text-slate-600 dark:text-slate-300">
              <ClipboardCheck className="h-3.5 w-3.5 text-emerald-500" aria-hidden="true" />
              生产计划总量
            </span>
            <span className="tabular-nums">{overview.kpis.taskCount} 张任务</span>
          </div>
          <div className="mt-2 font-mono-tabular text-2xl font-bold text-slate-900 dark:text-slate-50">
            {overview.kpis.planQty.toLocaleString('zh-CN')}{' '}
            <span className="text-xs font-normal text-slate-400">件</span>
          </div>
          <div className="mt-1 text-xs text-emerald-600 dark:text-emerald-400 tabular-nums">
            产量完工率 {overview.kpis.completionRate.toFixed(1)}% · 已结案 {productionData.summary.closedCount} 单
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-[#111827]">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5 font-medium text-slate-600 dark:text-slate-300">
              <Boxes className="h-3.5 w-3.5 text-amber-500" aria-hidden="true" />
              金蝶即时库存
            </span>
            <span className="tabular-nums">{overview.kpis.stockSkuCount} 个 SKU</span>
          </div>
          <div className="mt-2 font-mono-tabular text-2xl font-bold text-slate-900 dark:text-slate-50">
            {overview.kpis.stockQty.toLocaleString('zh-CN')}{' '}
            <span className="text-xs font-normal text-slate-400">件/米</span>
          </div>
          <div className="mt-1 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
            {inventoryData.summary.stockNameCount} 个仓库协同 · 实时锁库占用跟踪
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-[#111827]">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5 font-medium text-slate-600 dark:text-slate-300">
              <Wallet className="h-3.5 w-3.5 text-cyan-500" aria-hidden="true" />
              财务应收余额
            </span>
            <span className="tabular-nums">{overview.kpis.arCustomerCount} 家客户</span>
          </div>
          <div className="mt-2 font-mono-tabular text-2xl font-bold text-slate-900 dark:text-slate-50">
            {formatMoney(overview.kpis.arAmount)}
          </div>
          <div className="mt-1 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
            回款率 {arData.summary.receivedRate.toFixed(1)}% ·{' '}
            <span className="text-rose-600 dark:text-rose-400">
              {overview.arAging['90天+']} 户超90天
            </span>
          </div>
        </div>
      </section>

      {/* Unified 2x2 Four-Domain BI Grid on ONE Page: 销售订单 / 生产任务 / 即时库存 / 财务应收 */}
      <div className="grid grid-cols-1 gap-4 xl:grid-cols-12 items-stretch">
        <SalesDomainPanel
          data={salesData}
          onFilterCustomer={(customerName) => setKeyword(customerName)}
          onOpenAll={() => setFullListMode('sales')}
        />
        <ProductionDomainPanel
          data={productionData}
          onSelectTask={setSelectedTask}
          onOpenAll={() => setFullListMode('production')}
        />
        <InventoryDomainPanel data={inventoryData} />
        <FinanceArDomainPanel data={arData} />
      </div>

      {/* Slide-over Full List Ledger & Task Drill-down Drawers */}
      <KingdeeFullListDrawer
        mode={fullListMode}
        salesRows={salesData.rows}
        productionRows={productionData.rows}
        onClose={() => setFullListMode(null)}
        onSelectTask={(task) => {
          setFullListMode(null);
          setSelectedTask(task);
        }}
      />

      <KingdeeTaskDrawer
        task={selectedTask}
        linkedOrder={linkedOrder}
        onClose={() => setSelectedTask(null)}
      />
    </div>
  );
}
