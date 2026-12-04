import { X } from 'lucide-react';
import type { StyleWorkOrder } from '../types/factory';
import { WORKSHOPS } from '../data/workshops';
import { classifyOrderRisk } from '../utils/factoryMetrics';

interface OrderDetailDrawerProps {
  order: StyleWorkOrder | null;
  onClose: () => void;
  onOpenReportModal: (orderId: string) => void;
}

export function OrderDetailDrawer({
  order,
  onClose,
  onOpenReportModal,
}: OrderDetailDrawerProps) {
  if (!order) return null;

  const workshopLabel =
    WORKSHOPS.find((w) => w.id === order.workshopId)?.label ?? order.workshopId;
  const risk = classifyOrderRisk(order);
  const finishPct =
    order.targetQty > 0 ? Math.min(100, Math.round((order.finishQty / order.targetQty) * 100)) : 0;

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end bg-slate-950/60 backdrop-blur-xs"
      role="dialog"
      aria-modal="true"
      aria-labelledby="drawer-order-title"
    >
      <div className="flex h-full w-full max-w-xl flex-col border-l border-slate-200 bg-white dark:border-slate-800 dark:bg-[#0F172A]">
        {/* Header */}
        <div className="flex items-start justify-between gap-4 border-b border-slate-200 px-6 py-5 dark:border-slate-800">
          <div>
            <div className="flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
              <span className="font-mono-tabular font-semibold text-blue-600 dark:text-blue-400">
                {order.styleNo}
              </span>
              <span aria-hidden="true">·</span>
              <span className="font-mono-tabular">{order.id}</span>
              <span aria-hidden="true">·</span>
              <span>{workshopLabel}</span>
            </div>
            <h2
              id="drawer-order-title"
              className="mt-1 text-lg font-bold text-slate-900 dark:text-slate-50"
            >
              {order.styleName}
            </h2>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="关闭工单详情抽屉"
            className="rounded-lg p-2 text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        {/* Body */}
        <div className="flex-1 overflow-y-auto px-6 py-5 space-y-6">
          {/* Summary Grid */}
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <div className="rounded-lg border border-slate-200 bg-slate-50/80 p-3 dark:border-slate-800 dark:bg-slate-900/60">
              <div className="text-[11px] text-slate-500 dark:text-slate-400">订单计划</div>
              <div className="font-mono-tabular mt-1 text-base font-bold text-slate-900 dark:text-slate-50">
                {order.targetQty.toLocaleString()}
              </div>
            </div>
            <div className="rounded-lg border border-slate-200 bg-slate-50/80 p-3 dark:border-slate-800 dark:bg-slate-900/60">
              <div className="text-[11px] text-slate-500 dark:text-slate-400">车缝下线</div>
              <div className="font-mono-tabular mt-1 text-base font-bold text-blue-600 dark:text-blue-400">
                {order.sewQty.toLocaleString()}
              </div>
            </div>
            <div className="rounded-lg border border-slate-200 bg-slate-50/80 p-3 dark:border-slate-800 dark:bg-slate-900/60">
              <div className="text-[11px] text-slate-500 dark:text-slate-400">后整入库</div>
              <div className="font-mono-tabular mt-1 text-base font-bold text-emerald-600 dark:text-emerald-400">
                {order.finishQty.toLocaleString()}
              </div>
            </div>
            <div className="rounded-lg border border-slate-200 bg-slate-50/80 p-3 dark:border-slate-800 dark:bg-slate-900/60">
              <div className="text-[11px] text-slate-500 dark:text-slate-400">齐套率</div>
              <div className="font-mono-tabular mt-1 text-base font-bold text-slate-900 dark:text-slate-50">
                {finishPct}%
              </div>
            </div>
          </div>

          {/* Meta & Bottleneck */}
          <div className="space-y-2 rounded-lg border border-slate-200 bg-slate-50/50 p-4 text-xs dark:border-slate-800 dark:bg-slate-900/40">
            <div className="flex flex-wrap justify-between gap-2">
              <span className="text-slate-500 dark:text-slate-400">
                客户与品类：<strong className="text-slate-800 dark:text-slate-200">{order.customer} · {order.category}</strong>
              </span>
              <span className="text-slate-500 dark:text-slate-400">
                交期：<strong className="font-mono-tabular text-slate-800 dark:text-slate-200">{order.dueDate} ({risk.label})</strong>
              </span>
            </div>
            <p className="text-slate-600 dark:text-slate-300">
              产线节拍备注：{order.bottleneckNote}
            </p>
          </div>

          {/* Size & Color Matrix */}
          <div>
            <h3 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              花色与尺码工序进度矩阵
            </h3>
            <div className="mt-3 overflow-x-auto rounded-lg border border-slate-200 dark:border-slate-800">
              <table className="w-full border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-semibold text-slate-500 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-400">
                    <th className="py-2.5 pr-3 pl-4">花色</th>
                    <th className="px-3 py-2.5">尺码</th>
                    <th className="px-3 py-2.5 text-right">计划</th>
                    <th className="px-3 py-2.5 text-right">实裁</th>
                    <th className="px-3 py-2.5 text-right">车缝</th>
                    <th className="py-2.5 pr-4 pl-3 text-right">后整</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {order.sizeBreakdown.map((line) => (
                    <tr key={`${line.color}-${line.size}`}>
                      <td className="py-2.5 pr-3 pl-4 font-medium text-slate-800 dark:text-slate-200">
                        {line.color}
                      </td>
                      <td className="px-3 py-2.5 font-mono-tabular text-slate-600 dark:text-slate-300">
                        {line.size}
                      </td>
                      <td className="px-3 py-2.5 text-right font-mono-tabular text-slate-900 dark:text-slate-100">
                        {line.target}
                      </td>
                      <td className="px-3 py-2.5 text-right font-mono-tabular text-amber-600 dark:text-amber-400">
                        {line.cut}
                      </td>
                      <td className="px-3 py-2.5 text-right font-mono-tabular text-blue-600 dark:text-blue-400">
                        {line.sew}
                      </td>
                      <td className="py-2.5 pr-4 pl-3 text-right font-mono-tabular font-semibold text-emerald-600 dark:text-emerald-400">
                        {line.finish}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        {/* Footer Actions */}
        <div className="flex items-center justify-end gap-3 border-t border-slate-200 px-6 py-4 dark:border-slate-800">
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-slate-200 px-4 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
          >
            关闭
          </button>
          <button
            type="button"
            onClick={() => {
              onClose();
              onOpenReportModal(order.id);
            }}
            className="rounded-lg bg-blue-600 px-4 py-2 text-xs font-medium text-white hover:bg-blue-700"
          >
            录入该款报工
          </button>
        </div>
      </div>
    </div>
  );
}
