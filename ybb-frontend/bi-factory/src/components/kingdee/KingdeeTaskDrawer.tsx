import { X } from 'lucide-react';
import type { KingdeeProductionTaskRow, KingdeeSalesOrderRow } from '../../types/kingdee';

interface KingdeeTaskDrawerProps {
  task: KingdeeProductionTaskRow | null;
  linkedOrder: KingdeeSalesOrderRow | null;
  onClose: () => void;
}

export function KingdeeTaskDrawer({ task, linkedOrder, onClose }: KingdeeTaskDrawerProps) {
  if (!task) return null;

  const progressPct =
    task.planQty > 0 ? Math.min(100, Math.round((task.doneQty / task.planQty) * 100)) : 0;

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end"
      role="dialog"
      aria-modal="true"
      aria-labelledby="kingdee-task-drawer-title"
    >
      <div
        className="fixed inset-0 bg-slate-950/60 backdrop-blur-xs"
        onClick={onClose}
        aria-hidden="true"
      />

      <div className="relative z-10 flex h-full w-full max-w-2xl flex-col border-l border-slate-200 bg-white shadow-2xl dark:border-slate-800 dark:bg-[#0E1420]">
        <div className="flex items-start justify-between gap-4 border-b border-slate-200 px-6 py-4 dark:border-slate-800">
          <div>
            <h2
              id="kingdee-task-drawer-title"
              className="text-base font-bold text-slate-900 dark:text-slate-50 font-mono-tabular"
            >
              {task.billNo} · {task.productName}
            </h2>
            <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
              {task.deptName} · 计划员 {task.plannerName} · 下达日期 {task.billDate} · 计划完工{' '}
              {task.planEndDate}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭任务单下钻抽屉"
            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        <div className="flex-1 space-y-6 overflow-y-auto p-6">
          {/* Task Summary Band */}
          <section className="grid grid-cols-3 gap-4 rounded-xl bg-slate-50 p-4 dark:bg-slate-900/70">
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">计划生产量</div>
              <div className="mt-1 font-mono-tabular text-xl font-bold text-slate-900 dark:text-slate-50">
                {task.planQty.toLocaleString('zh-CN')} 件
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">已完工入库</div>
              <div className="mt-1 font-mono-tabular text-xl font-bold text-emerald-600 dark:text-emerald-400">
                {task.doneQty.toLocaleString('zh-CN')} 件
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">进度 / 状态</div>
              <div className="mt-1 font-mono-tabular text-xl font-bold text-blue-600 dark:text-blue-400">
                {progressPct}% · {task.statusText}
              </div>
            </div>
          </section>

          {/* Linked Kingdee Sales Order */}
          <section>
            <h3 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              关联金蝶销售订单
            </h3>
            {linkedOrder ? (
              <div className="mt-3 grid grid-cols-2 gap-x-6 gap-y-3 rounded-xl border border-slate-200 p-4 text-xs dark:border-slate-800 sm:grid-cols-3">
                <div>
                  <span className="text-slate-500 dark:text-slate-400">销售单号</span>
                  <div className="mt-0.5 font-mono-tabular font-semibold text-slate-900 dark:text-slate-100">
                    {linkedOrder.billNo}
                  </div>
                </div>
                <div>
                  <span className="text-slate-500 dark:text-slate-400">客户名称</span>
                  <div className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                    {linkedOrder.customerName}
                  </div>
                </div>
                <div>
                  <span className="text-slate-500 dark:text-slate-400">合同金额</span>
                  <div className="mt-0.5 font-mono-tabular font-semibold text-blue-600 dark:text-blue-400">
                    ¥{linkedOrder.amount.toLocaleString('zh-CN', { minimumFractionDigits: 2 })}
                  </div>
                </div>
                <div>
                  <span className="text-slate-500 dark:text-slate-400">销售订购量</span>
                  <div className="mt-0.5 font-mono-tabular text-slate-800 dark:text-slate-200">
                    {linkedOrder.qty.toLocaleString('zh-CN')} 件
                  </div>
                </div>
                <div>
                  <span className="text-slate-500 dark:text-slate-400">已发结算量</span>
                  <div className="mt-0.5 font-mono-tabular text-slate-800 dark:text-slate-200">
                    {linkedOrder.settleQty.toLocaleString('zh-CN')} 件
                  </div>
                </div>
                <div>
                  <span className="text-slate-500 dark:text-slate-400">合同交期</span>
                  <div className="mt-0.5 font-mono-tabular text-slate-800 dark:text-slate-200">
                    {linkedOrder.deliveryDate}
                  </div>
                </div>
              </div>
            ) : (
              <div className="mt-3 rounded-xl border border-slate-200 p-4 text-xs text-slate-500 dark:border-slate-800 dark:text-slate-400">
                关联单号 {task.saleOrderNo} · 客户 {task.customerName}
              </div>
            )}
          </section>

          {/* Kingdee Material & Color/Size Breakdown */}
          <section>
            <h3 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              尺码花色与主料配比明细
            </h3>
            <div className="mt-3 overflow-x-auto rounded-xl border border-slate-200 dark:border-slate-800">
              <table className="w-full border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50/80 text-slate-500 dark:border-slate-800 dark:bg-slate-900/60 dark:text-slate-400">
                    <th className="px-3.5 py-2.5 font-medium">颜色</th>
                    <th className="px-3.5 py-2.5 font-medium">尺码</th>
                    <th className="px-3.5 py-2.5 font-medium">关联主料</th>
                    <th className="px-3.5 py-2.5 text-right font-medium">计划量</th>
                    <th className="px-3.5 py-2.5 text-right font-medium">已完工</th>
                    <th className="px-3.5 py-2.5 text-right font-medium">主料可用库存</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800/70">
                  {task.materials.map((line, idx) => (
                    <tr key={`${line.colorText}-${line.sizeText}-${idx}`}>
                      <td className="px-3.5 py-2 font-medium text-slate-800 dark:text-slate-200">
                        {line.colorText}
                      </td>
                      <td className="px-3.5 py-2 font-mono-tabular text-slate-700 dark:text-slate-300">
                        {line.sizeText}
                      </td>
                      <td className="px-3.5 py-2 text-slate-600 dark:text-slate-300">
                        <span className="font-mono-tabular text-slate-400 dark:text-slate-500 mr-1.5">
                          {line.materialNumber}
                        </span>
                        {line.materialName}
                      </td>
                      <td className="px-3.5 py-2 text-right font-mono-tabular text-slate-800 dark:text-slate-200">
                        {line.planQty.toLocaleString('zh-CN')}
                      </td>
                      <td className="px-3.5 py-2 text-right font-mono-tabular font-semibold text-emerald-600 dark:text-emerald-400">
                        {line.doneQty.toLocaleString('zh-CN')}
                      </td>
                      <td className="px-3.5 py-2 text-right font-mono-tabular text-slate-600 dark:text-slate-300">
                        {line.stockQty.toLocaleString('zh-CN')}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
