import { X } from 'lucide-react';
import type { KingdeeProductionTaskRow, KingdeeSalesOrderRow } from '../../types/kingdee';

interface KingdeeFullListDrawerProps {
  mode: 'sales' | 'production' | null;
  salesRows: KingdeeSalesOrderRow[];
  productionRows: KingdeeProductionTaskRow[];
  onClose: () => void;
  onSelectTask: (task: KingdeeProductionTaskRow) => void;
}

export function KingdeeFullListDrawer({
  mode,
  salesRows,
  productionRows,
  onClose,
  onSelectTask,
}: KingdeeFullListDrawerProps) {
  if (!mode) return null;

  return (
    <div
      className="fixed inset-0 z-40 flex justify-end"
      role="dialog"
      aria-modal="true"
      aria-labelledby="kd-full-list-title"
    >
      <div
        className="fixed inset-0 bg-slate-950/60 backdrop-blur-xs"
        onClick={onClose}
        aria-hidden="true"
      />

      <div className="relative z-10 flex h-full w-full max-w-4xl flex-col border-l border-slate-200 bg-white shadow-2xl dark:border-slate-800 dark:bg-[#0E1420]">
        <div className="flex items-center justify-between gap-4 border-b border-slate-200 px-6 py-4 dark:border-slate-800">
          <div>
            <h2
              id="kd-full-list-title"
              className="text-base font-bold text-slate-900 dark:text-slate-50"
            >
              {mode === 'sales' ? '金蝶销售订单完整台账' : '金蝶生产任务单完整台账'}
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
              {mode === 'sales'
                ? `当前筛选共 ${salesRows.length} 笔销售订单`
                : `当前筛选共 ${productionRows.length} 张生产任务单（点击单行下钻详情）`}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭完整台账抽屉"
            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        <div className="flex-1 overflow-auto p-6">
          {mode === 'sales' ? (
            <table className="w-full min-w-[780px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500 dark:border-slate-800 dark:text-slate-400">
                  <th className="py-2.5 pr-3 font-medium">销售单号</th>
                  <th className="py-2.5 px-3 font-medium">单据日期</th>
                  <th className="py-2.5 px-3 font-medium">客户名称</th>
                  <th className="py-2.5 px-3 font-medium">商品名称</th>
                  <th className="py-2.5 px-3 text-right font-medium">数量</th>
                  <th className="py-2.5 px-3 text-right font-medium">单价</th>
                  <th className="py-2.5 px-3 text-right font-medium">金额</th>
                  <th className="py-2.5 px-3 font-medium">交期</th>
                  <th className="py-2.5 pl-3 text-right font-medium">已发量</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/70">
                {salesRows.map((row) => (
                  <tr key={row.billNo} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                    <td className="py-2 pr-3 font-mono-tabular font-medium text-slate-900 dark:text-slate-100">
                      {row.billNo}
                    </td>
                    <td className="py-2 px-3 font-mono-tabular text-slate-500 dark:text-slate-400">
                      {row.billDate}
                    </td>
                    <td className="py-2 px-3 font-medium text-slate-800 dark:text-slate-200">
                      {row.customerName}
                    </td>
                    <td className="py-2 px-3 text-slate-700 dark:text-slate-300">
                      {row.productName}
                    </td>
                    <td className="py-2 px-3 text-right font-mono-tabular text-slate-800 dark:text-slate-200">
                      {row.qty.toLocaleString('zh-CN')}
                    </td>
                    <td className="py-2 px-3 text-right font-mono-tabular text-slate-600 dark:text-slate-300">
                      ¥{row.price.toFixed(2)}
                    </td>
                    <td className="py-2 px-3 text-right font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                      ¥{row.amount.toLocaleString('zh-CN', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-2 px-3 font-mono-tabular text-slate-500 dark:text-slate-400">
                      {row.deliveryDate}
                    </td>
                    <td className="py-2 pl-3 text-right font-mono-tabular text-slate-600 dark:text-slate-300">
                      {row.settleQty.toLocaleString('zh-CN')}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <table className="w-full min-w-[780px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500 dark:border-slate-800 dark:text-slate-400">
                  <th className="py-2.5 pr-3 font-medium">任务单号</th>
                  <th className="py-2.5 px-3 font-medium">关联销售单</th>
                  <th className="py-2.5 px-3 font-medium">部门 / 计划员</th>
                  <th className="py-2.5 px-3 font-medium">计划完工</th>
                  <th className="py-2.5 px-3 text-right font-medium">计划量</th>
                  <th className="py-2.5 px-3 text-right font-medium">已完工</th>
                  <th className="py-2.5 pl-3 text-right font-medium">状态</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/70">
                {productionRows.map((row) => (
                  <tr
                    key={row.id}
                    onClick={() => onSelectTask(row)}
                    className="cursor-pointer hover:bg-blue-50/50 dark:hover:bg-blue-500/10"
                  >
                    <td className="py-2 pr-3 font-mono-tabular font-semibold text-blue-600 dark:text-blue-400">
                      {row.billNo}
                    </td>
                    <td className="py-2 px-3 font-mono-tabular text-slate-700 dark:text-slate-300">
                      {row.saleOrderNo}
                    </td>
                    <td className="py-2 px-3 text-slate-700 dark:text-slate-300">
                      {row.deptName} · {row.plannerName}
                    </td>
                    <td className="py-2 px-3 font-mono-tabular text-slate-500 dark:text-slate-400">
                      {row.planEndDate}
                    </td>
                    <td className="py-2 px-3 text-right font-mono-tabular text-slate-800 dark:text-slate-200">
                      {row.planQty.toLocaleString('zh-CN')}
                    </td>
                    <td className="py-2 px-3 text-right font-mono-tabular font-semibold text-emerald-600 dark:text-emerald-400">
                      {row.doneQty.toLocaleString('zh-CN')}
                    </td>
                    <td className="py-2 pl-3 text-right">{row.statusText}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
