import { useMemo, useState } from 'react';
import { ArrowDown, ArrowUp, ArrowUpDown, Download, Printer, Search } from 'lucide-react';
import type {
  DefectCategory,
  OrderSortField,
  PayrollSortField,
  PieceworkWorker,
  ReportTabId,
  SortDirection,
  StyleWorkOrder,
  TeamPerformance,
  TimePeriod,
  WorkshopId,
} from '../types/factory';
import {
  buildOrderReport,
  buildPayrollReport,
  computeParetoDefects,
  formatReportCsv,
} from '../utils/biAnalytics';
import { WORKSHOPS } from '../data/workshops';
import { getFactoryName } from '../config/brand';

interface ReportCenterViewProps {
  orders: StyleWorkOrder[];
  workers: PieceworkWorker[];
  teams: TeamPerformance[];
  defects: DefectCategory[];
  period: TimePeriod;
  workshopId: WorkshopId;
  activeTab: ReportTabId;
  onChangeTab: (tab: ReportTabId) => void;
  onSelectOrder: (order: StyleWorkOrder) => void;
}

export function ReportCenterView({
  orders,
  workers,
  teams,
  defects,
  period,
  workshopId,
  activeTab,
  onChangeTab,
  onSelectOrder,
}: ReportCenterViewProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [riskFilter, setRiskFilter] = useState<'all' | 'attention' | 'normal' | 'completed'>('all');
  const [teamFilter, setTeamFilter] = useState<string>('all');
  const [dense, setDense] = useState(false);

  const [orderSortField, setOrderSortField] = useState<OrderSortField>('daysLeft');
  const [orderSortDir, setOrderSortDir] = useState<SortDirection>('asc');

  const [payrollSortField, setPayrollSortField] = useState<PayrollSortField>('periodWage');
  const [payrollSortDir, setPayrollSortDir] = useState<SortDirection>('desc');

  const orderReport = useMemo(
    () =>
      buildOrderReport(orders, {
        workshopId,
        searchQuery,
        riskFilter,
        sortField: orderSortField,
        sortDir: orderSortDir,
      }),
    [orders, workshopId, searchQuery, riskFilter, orderSortField, orderSortDir],
  );

  const payrollReport = useMemo(
    () =>
      buildPayrollReport(workers, {
        period,
        workshopId,
        teamId: teamFilter,
        searchQuery,
        sortField: payrollSortField,
        sortDir: payrollSortDir,
      }),
    [workers, period, workshopId, teamFilter, searchQuery, payrollSortField, payrollSortDir],
  );

  const defectReport = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = computeParetoDefects(defects, period, workshopId);
    if (!q) return list;
    return list.filter(
      (d) => d.name.toLowerCase().includes(q) || d.causeNote.toLowerCase().includes(q),
    );
  }, [defects, period, workshopId, searchQuery]);

  const defectTotalCount = useMemo(
    () => defectReport.reduce((s, d) => s + d.periodCount, 0),
    [defectReport],
  );

  const toggleOrderSort = (field: OrderSortField) => {
    if (orderSortField === field) {
      setOrderSortDir((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      setOrderSortField(field);
      setOrderSortDir('desc');
    }
  };

  const togglePayrollSort = (field: PayrollSortField) => {
    if (payrollSortField === field) {
      setPayrollSortDir((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      setPayrollSortField(field);
      setPayrollSortDir('desc');
    }
  };

  const handleExportCsv = () => {
    const csv = formatReportCsv(activeTab, {
      orderRows: orderReport.rows,
      payrollRows: payrollReport.rows,
      defectRows: defectReport,
    });
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    const tabName =
      activeTab === 'orders'
        ? '款号产销与交期总表'
        : activeTab === 'payroll'
          ? '班组计件薪酬核算表'
          : '品控不良帕累托报表';
    link.href = url;
    link.download = `${getFactoryName()}_${tabName}_${period}.csv`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  };

  const workshopMap = new Map(WORKSHOPS.map((w) => [w.id, w.shortLabel]));
  const cellPad = dense ? 'py-2' : 'py-3';

  const renderSortIcon = (active: boolean, dir: SortDirection) => {
    if (!active) return <ArrowUpDown className="h-3 w-3 opacity-40" aria-hidden="true" />;
    return dir === 'asc' ? (
      <ArrowUp className="h-3 w-3 text-blue-500" aria-hidden="true" />
    ) : (
      <ArrowDown className="h-3 w-3 text-blue-500" aria-hidden="true" />
    );
  };

  const resetFilters = () => {
    setSearchQuery('');
    setRiskFilter('all');
    setTeamFilter('all');
  };

  const scopedTeams =
    workshopId === 'all' ? teams : teams.filter((t) => t.workshopId === workshopId);

  return (
    <section className="rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-[#111827]">
      {/* Report Header & Template Tabs */}
      <div className="border-b border-slate-200 px-5 pt-5 pb-4 dark:border-slate-800">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              生产经营综合报表
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
              整合排产工单与尺码花色明细（点击款号行下钻）、计件核薪、品控分析与 CSV 导出
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2 no-print">
            <button
              type="button"
              onClick={() => setDense((v) => !v)}
              className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 whitespace-nowrap shrink-0"
            >
              {dense ? '切换标准行高' : '切换紧凑模式'}
            </button>
            <button
              type="button"
              onClick={() => window.print()}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 whitespace-nowrap shrink-0"
            >
              <Printer className="h-3.5 w-3.5" aria-hidden="true" />
              <span>打印报表</span>
            </button>
            <button
              type="button"
              onClick={handleExportCsv}
              className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-blue-700 whitespace-nowrap shrink-0"
            >
              <Download className="h-3.5 w-3.5" aria-hidden="true" />
              <span>导出 CSV</span>
            </button>
          </div>
        </div>

        {/* Summary Strip for Active Report */}
        <div className="mt-4 grid grid-cols-2 gap-3 rounded-lg border border-slate-100 bg-slate-50/80 p-3.5 dark:border-slate-800/80 dark:bg-slate-900/50 sm:grid-cols-4">
          {activeTab === 'orders' && (
            <>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">在筛款号总数</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-slate-900 dark:text-slate-100">
                  {orderReport.rows.length} 款
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">计划排产 / 车缝</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-blue-600 dark:text-blue-400">
                  {orderReport.totals.sewQty.toLocaleString()} / {orderReport.totals.targetQty.toLocaleString()}
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">整件入库齐套率</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-emerald-600 dark:text-emerald-400">
                  {orderReport.totals.avgCompletionRate.toFixed(1)}%
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">预估计件产值合计</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-slate-900 dark:text-slate-100">
                  ¥{orderReport.totals.estimatedPayroll.toLocaleString()}
                </div>
              </div>
            </>
          )}

          {activeTab === 'payroll' && (
            <>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">核薪样本人数</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-slate-900 dark:text-slate-100">
                  {payrollReport.totals.workerCount} 人
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">累计计件件数</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-blue-600 dark:text-blue-400">
                  {payrollReport.totals.totalPieces.toLocaleString()} 件
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">平均 SAM 人效</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-emerald-600 dark:text-emerald-400">
                  {payrollReport.totals.avgSamEfficiency.toFixed(1)}%
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">应发薪酬合计</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-slate-900 dark:text-slate-100">
                  ¥{payrollReport.totals.totalWage.toLocaleString('zh-CN', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </>
          )}

          {activeTab === 'quality' && (
            <>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">不良归因大类</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-slate-900 dark:text-slate-100">
                  {defectReport.length} 项
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">周期累计返修</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-rose-600 dark:text-rose-400">
                  {defectTotalCount.toLocaleString()} 件
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">首要缺陷类型</div>
                <div className="mt-0.5 truncate text-sm font-bold text-slate-900 dark:text-slate-100">
                  {defectReport[0]?.name.split(' / ')[0] ?? '-'}
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400">TOP 2 累计占比</div>
                <div className="font-mono-tabular mt-0.5 text-base font-bold text-amber-600 dark:text-amber-400">
                  {(defectReport[1]?.cumulativePct ?? defectReport[0]?.cumulativePct ?? 0).toFixed(1)}%
                </div>
              </div>
            </>
          )}
        </div>

        {/* Report Switcher & Search Toolbar */}
        <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
          <div
            className="flex flex-wrap items-center gap-1 rounded-lg bg-slate-100 p-1 dark:bg-slate-900"
            role="tablist"
            aria-label="选择报表模板"
          >
            {(
              [
                { id: 'orders', label: '款号排产与交期总表' },
                { id: 'payroll', label: '班组计件薪酬核算表' },
                { id: 'quality', label: '品控不良帕累托报表' },
              ] as Array<{ id: ReportTabId; label: string }>
            ).map((tab) => (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={activeTab === tab.id}
                onClick={() => onChangeTab(tab.id)}
                className={`rounded-md px-3 py-1.5 text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                  activeTab === tab.id
                    ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-800 dark:text-slate-100'
                    : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-2.5 no-print">
            {activeTab === 'orders' && (
              <div
                className="flex items-center gap-1 rounded-lg bg-slate-100 p-1 dark:bg-slate-900"
                role="group"
                aria-label="按交期风险筛选"
              >
                {(
                  [
                    { id: 'all', label: '全部' },
                    { id: 'attention', label: '预警/逾期' },
                    { id: 'normal', label: '正常推进' },
                  ] as const
                ).map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setRiskFilter(item.id)}
                    className={`rounded-md px-2.5 py-1 text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                      riskFilter === item.id
                        ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-800 dark:text-slate-100'
                        : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
                    }`}
                  >
                    {item.label}
                  </button>
                ))}
              </div>
            )}

            {activeTab === 'payroll' && (
              <div>
                <label htmlFor="payroll-team-filter" className="sr-only">
                  按班组筛选
                </label>
                <select
                  id="payroll-team-filter"
                  value={teamFilter}
                  onChange={(e) => setTeamFilter(e.target.value)}
                  className="h-8.5 rounded-lg border border-slate-200 bg-slate-50 px-2.5 text-xs text-slate-900 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
                >
                  <option value="all">全部生产班组</option>
                  {scopedTeams.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.name}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="relative">
              <Search
                className="pointer-events-none absolute top-1/2 left-3 h-3.5 w-3.5 -translate-y-1/2 text-slate-400"
                aria-hidden="true"
              />
              <label htmlFor="report-search" className="sr-only">
                搜索报表数据
              </label>
              <input
                id="report-search"
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={
                  activeTab === 'orders'
                    ? '搜索款号 / 客户 / 车间'
                    : activeTab === 'payroll'
                      ? '搜索姓名 / 班组 / 工序'
                      : '搜索不良类型或工艺归因'
                }
                className="h-8.5 w-56 rounded-lg border border-slate-200 bg-slate-50 pr-3 pl-8 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:bg-slate-900"
              />
            </div>
          </div>
        </div>
      </div>

      {/* Report Tab 1: 款号产销与交期总表 */}
      {activeTab === 'orders' && (
        <>
          {orderReport.rows.length === 0 ? (
            <div className="flex flex-col items-center justify-center px-6 py-16 text-center">
              <p className="text-sm font-medium text-slate-700 dark:text-slate-200">
                未找到匹配的款号报表记录
              </p>
              <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                请尝试更换关键词或清除状态筛选条件
              </p>
              <button
                type="button"
                onClick={resetFilters}
                className="mt-4 rounded-lg border border-slate-200 px-3.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
              >
                重置筛选条件
              </button>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[980px] border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-semibold text-slate-500 dark:border-slate-800 dark:bg-slate-900/60 dark:text-slate-400">
                    <th className="py-3 pr-3 pl-5">款号 / 工单</th>
                    <th className="px-3 py-3">款式名称与客户</th>
                    <th className="px-3 py-3">车间</th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('samMinutes')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>SAM</span>
                        {renderSortIcon(orderSortField === 'samMinutes', orderSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('targetQty')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>计划数</span>
                        {renderSortIcon(orderSortField === 'targetQty', orderSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">实裁数</th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('sewQty')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>车缝下线</span>
                        {renderSortIcon(orderSortField === 'sewQty', orderSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('finishQty')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>后整入库</span>
                        {renderSortIcon(orderSortField === 'finishQty', orderSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('completionRate')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>入库达成率</span>
                        {renderSortIcon(orderSortField === 'completionRate', orderSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('estimatedPayroll')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>预估计件产值</span>
                        {renderSortIcon(orderSortField === 'estimatedPayroll', orderSortDir)}
                      </button>
                    </th>
                    <th className="py-3 pr-5 pl-3 text-right">
                      <button
                        type="button"
                        onClick={() => toggleOrderSort('daysLeft')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>交期状态</span>
                        {renderSortIcon(orderSortField === 'daysLeft', orderSortDir)}
                      </button>
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                  {orderReport.rows.map((row) => {
                    const riskColor =
                      row.riskLevel === 'overdue'
                        ? 'text-rose-600 dark:text-rose-400 font-semibold'
                        : row.riskLevel === 'urgent'
                          ? 'text-amber-600 dark:text-amber-400 font-semibold'
                          : row.riskLevel === 'completed'
                            ? 'text-emerald-600 dark:text-emerald-400 font-medium'
                            : 'text-slate-600 dark:text-slate-400';

                    return (
                      <tr
                        key={row.id}
                        className="transition-colors hover:bg-slate-50/80 dark:hover:bg-slate-800/40"
                      >
                        <td className={`${cellPad} pr-3 pl-5`}>
                          <button
                            type="button"
                            onClick={() => onSelectOrder(row)}
                            className="text-left hover:text-blue-600 dark:hover:text-blue-400"
                          >
                            <div className="font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                              {row.styleNo}
                            </div>
                            <div className="font-mono-tabular text-[11px] text-slate-400 dark:text-slate-500">
                              {row.id}
                            </div>
                          </button>
                        </td>
                        <td className={`px-3 ${cellPad}`}>
                          <button
                            type="button"
                            onClick={() => onSelectOrder(row)}
                            className="text-left hover:text-blue-600 dark:hover:text-blue-400"
                          >
                            <div className="font-medium text-slate-900 dark:text-slate-100">
                              {row.styleName}
                            </div>
                            <div className="text-[11px] text-slate-500 dark:text-slate-400">
                              {row.customer} · {row.category}
                            </div>
                          </button>
                        </td>
                        <td className={`px-3 ${cellPad} text-slate-600 dark:text-slate-300`}>
                          {row.workshopName}
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular text-slate-700 dark:text-slate-300`}>
                          {row.samMinutes.toFixed(1)}
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular font-medium text-slate-900 dark:text-slate-100`}>
                          {row.targetQty.toLocaleString()}
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular text-amber-600 dark:text-amber-400`}>
                          {row.cutQty.toLocaleString()}
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular text-blue-600 dark:text-blue-400`}>
                          {row.sewQty.toLocaleString()}
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular font-semibold text-emerald-600 dark:text-emerald-400`}>
                          {row.finishQty.toLocaleString()}
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular text-slate-800 dark:text-slate-200`}>
                          {row.completionRate.toFixed(1)}%
                        </td>
                        <td className={`px-3 ${cellPad} text-right font-mono-tabular font-medium text-slate-900 dark:text-slate-100`}>
                          ¥{row.estimatedPayroll.toLocaleString()}
                        </td>
                        <td className={`${cellPad} pr-5 pl-3 text-right`}>
                          <div className="font-mono-tabular text-slate-700 dark:text-slate-300">
                            {row.dueDate}
                          </div>
                          <div className={`text-[11px] ${riskColor}`}>{row.riskLabel}</div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
                <tfoot>
                  <tr className="border-t-2 border-slate-200 bg-slate-50/90 font-semibold text-slate-900 dark:border-slate-700 dark:bg-slate-900/80 dark:text-slate-100">
                    <td className="py-3 pr-3 pl-5" colSpan={4}>
                      报表合计（共 {orderReport.rows.length} 张工单）
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular">
                      {orderReport.totals.targetQty.toLocaleString()}
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular text-amber-600 dark:text-amber-400">
                      {orderReport.totals.cutQty.toLocaleString()}
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular text-blue-600 dark:text-blue-400">
                      {orderReport.totals.sewQty.toLocaleString()}
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular text-emerald-600 dark:text-emerald-400">
                      {orderReport.totals.finishQty.toLocaleString()}
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular">
                      {orderReport.totals.avgCompletionRate.toFixed(1)}%
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular">
                      ¥{orderReport.totals.estimatedPayroll.toLocaleString()}
                    </td>
                    <td className="py-3 pr-5 pl-3 text-right font-mono-tabular text-slate-500 dark:text-slate-400">
                      WIP {orderReport.totals.wipTotal.toLocaleString()}
                    </td>
                  </tr>
                </tfoot>
              </table>
            </div>
          )}
        </>
      )}

      {/* Report Tab 2: 班组计件薪酬核算表 */}
      {activeTab === 'payroll' && (
        <>
          {payrollReport.rows.length === 0 ? (
            <div className="flex flex-col items-center justify-center px-6 py-16 text-center">
              <p className="text-sm font-medium text-slate-700 dark:text-slate-200">
                暂无匹配的员工薪酬记录
              </p>
              <button
                type="button"
                onClick={resetFilters}
                className="mt-4 rounded-lg border border-slate-200 px-3.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
              >
                重置筛选条件
              </button>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[860px] border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-semibold text-slate-500 dark:border-slate-800 dark:bg-slate-900/60 dark:text-slate-400">
                    <th className="py-3 pr-3 pl-5">工号 / 姓名</th>
                    <th className="px-3 py-3">所属车间与班组</th>
                    <th className="px-3 py-3">主责工序</th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => togglePayrollSort('periodPieces')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>计件数量</span>
                        {renderSortIcon(payrollSortField === 'periodPieces', payrollSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => togglePayrollSort('unitPrice')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>工序单价</span>
                        {renderSortIcon(payrollSortField === 'unitPrice', payrollSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => togglePayrollSort('reworkCount')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>返修件数</span>
                        {renderSortIcon(payrollSortField === 'reworkCount', payrollSortDir)}
                      </button>
                    </th>
                    <th className="px-3 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => togglePayrollSort('samEfficiency')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>SAM 人效</span>
                        {renderSortIcon(payrollSortField === 'samEfficiency', payrollSortDir)}
                      </button>
                    </th>
                    <th className="py-3 pr-5 pl-3 text-right">
                      <button
                        type="button"
                        onClick={() => togglePayrollSort('periodWage')}
                        className="inline-flex items-center gap-1 hover:text-slate-900 dark:hover:text-slate-200"
                      >
                        <span>应发计件薪酬</span>
                        {renderSortIcon(payrollSortField === 'periodWage', payrollSortDir)}
                      </button>
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                  {payrollReport.rows.map((w) => (
                    <tr
                      key={w.id}
                      className="transition-colors hover:bg-slate-50/80 dark:hover:bg-slate-800/40"
                    >
                      <td className={`${cellPad} pr-3 pl-5`}>
                        <div className="font-semibold text-slate-900 dark:text-slate-100">{w.name}</div>
                        <div className="font-mono-tabular text-[11px] text-slate-400 dark:text-slate-500">
                          {w.id}
                        </div>
                      </td>
                      <td className={`px-3 ${cellPad}`}>
                        <div className="text-slate-800 dark:text-slate-200">{w.teamName}</div>
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">
                          {w.workshopName}
                        </div>
                      </td>
                      <td className={`px-3 ${cellPad} text-slate-600 dark:text-slate-300`}>
                        {w.operation}
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular text-slate-900 dark:text-slate-100`}>
                        {w.periodPieces.toLocaleString()} 件
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular text-slate-600 dark:text-slate-300`}>
                        ¥{w.unitPrice.toFixed(2)}
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular ${
                        w.reworkCount >= 5
                          ? 'text-amber-600 dark:text-amber-400 font-semibold'
                          : 'text-slate-600 dark:text-slate-300'
                      }`}>
                        {w.reworkCount}
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular font-medium text-emerald-600 dark:text-emerald-400`}>
                        {w.samEfficiency.toFixed(1)}%
                      </td>
                      <td className={`${cellPad} pr-5 pl-3 text-right font-mono-tabular font-semibold text-slate-900 dark:text-slate-100`}>
                        ¥{w.periodWage.toLocaleString('zh-CN', { minimumFractionDigits: 2 })}
                      </td>
                    </tr>
                  ))}
                </tbody>
                <tfoot>
                  <tr className="border-t-2 border-slate-200 bg-slate-50/90 font-semibold text-slate-900 dark:border-slate-700 dark:bg-slate-900/80 dark:text-slate-100">
                    <td className="py-3 pr-3 pl-5" colSpan={3}>
                      核薪样本合计（{payrollReport.totals.workerCount} 位骨干车工）
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular">
                      {payrollReport.totals.totalPieces.toLocaleString()} 件
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular text-slate-400">-</td>
                    <td className="px-3 py-3 text-right font-mono-tabular">
                      {payrollReport.totals.totalRework}
                    </td>
                    <td className="px-3 py-3 text-right font-mono-tabular text-emerald-600 dark:text-emerald-400">
                      均值 {payrollReport.totals.avgSamEfficiency.toFixed(1)}%
                    </td>
                    <td className="py-3 pr-5 pl-3 text-right font-mono-tabular">
                      ¥{payrollReport.totals.totalWage.toLocaleString('zh-CN', { minimumFractionDigits: 2 })}
                    </td>
                  </tr>
                </tfoot>
              </table>
            </div>
          )}
        </>
      )}

      {/* Report Tab 3: 品控不良帕累托报表 */}
      {activeTab === 'quality' && (
        <>
          {defectReport.length === 0 ? (
            <div className="flex flex-col items-center justify-center px-6 py-16 text-center">
              <p className="text-sm font-medium text-slate-700 dark:text-slate-200">
                暂无匹配的品控缺陷记录
              </p>
              <button
                type="button"
                onClick={resetFilters}
                className="mt-4 rounded-lg border border-slate-200 px-3.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
              >
                重置筛选条件
              </button>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[800px] border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-semibold text-slate-500 dark:border-slate-800 dark:bg-slate-900/60 dark:text-slate-400">
                    <th className="py-3 pr-3 pl-5">排名 / 缺陷类型</th>
                    <th className="px-3 py-3">主要发生车间</th>
                    <th className="px-3 py-3 text-right">不良件数</th>
                    <th className="px-3 py-3 text-right">单类占比</th>
                    <th className="px-3 py-3 text-right">累计占比 (Pareto)</th>
                    <th className="py-3 pr-5 pl-3">工艺归因与改善措施</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                  {defectReport.map((d, idx) => (
                    <tr
                      key={d.id}
                      className="transition-colors hover:bg-slate-50/80 dark:hover:bg-slate-800/40"
                    >
                      <td className={`${cellPad} pr-3 pl-5`}>
                        <div className="flex items-center gap-2">
                          <span className="font-mono-tabular text-slate-400 dark:text-slate-500">
                            0{idx + 1}
                          </span>
                          <span className="font-semibold text-slate-900 dark:text-slate-100">
                            {d.name}
                          </span>
                        </div>
                      </td>
                      <td className={`px-3 ${cellPad} text-slate-700 dark:text-slate-300`}>
                        {workshopMap.get(d.workshopId) ?? d.workshopId}
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular font-semibold text-rose-600 dark:text-rose-400`}>
                        {d.periodCount.toLocaleString()} 件
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular text-slate-700 dark:text-slate-300`}>
                        {d.sharePct.toFixed(1)}%
                      </td>
                      <td className={`px-3 ${cellPad} text-right font-mono-tabular font-semibold ${
                        d.cumulativePct <= 80
                          ? 'text-amber-600 dark:text-amber-400'
                          : 'text-slate-500 dark:text-slate-400'
                      }`}>
                        {d.cumulativePct.toFixed(1)}%
                      </td>
                      <td className={`${cellPad} pr-5 pl-3 text-slate-600 dark:text-slate-300`}>
                        {d.causeNote}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </section>
  );
}
