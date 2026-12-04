import { useState, type FormEvent } from 'react';
import { X } from 'lucide-react';
import type { ProcessStage, ProductionReportInput, StyleWorkOrder } from '../types/factory';

interface ProductionReportModalProps {
  isOpen: boolean;
  orders: StyleWorkOrder[];
  initialOrderId?: string;
  onClose: () => void;
  onSubmit: (input: ProductionReportInput) => void;
}

export function ProductionReportModal({
  isOpen,
  orders,
  initialOrderId,
  onClose,
  onSubmit,
}: ProductionReportModalProps) {
  const [orderId, setOrderId] = useState(initialOrderId ?? orders[0]?.id ?? '');
  const [stage, setStage] = useState<ProcessStage>('sewing');
  const [quantity, setQuantity] = useState('120');
  const [reworkCount, setReworkCount] = useState('2');
  const [errorMsg, setErrorMsg] = useState('');

  if (!isOpen) return null;

  const activeOrderId = orders.some((o) => o.id === orderId) ? orderId : orders[0]?.id ?? '';

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    const parsedQty = Number(quantity);
    const parsedRework = Number(reworkCount || 0);

    if (!activeOrderId) {
      setErrorMsg('请选择有效款号工单');
      return;
    }
    if (!Number.isFinite(parsedQty) || parsedQty <= 0) {
      setErrorMsg('报工合格件数必须大于 0');
      return;
    }
    if (!Number.isFinite(parsedRework) || parsedRework < 0) {
      setErrorMsg('返修件数不能为负数');
      return;
    }

    setErrorMsg('');
    onSubmit({
      orderId: activeOrderId,
      stage,
      quantity: Math.floor(parsedQty),
      reworkCount: Math.floor(parsedRework),
    });
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs"
      role="dialog"
      aria-modal="true"
      aria-labelledby="report-modal-title"
    >
      <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-[#111827]">
        <div className="flex items-center justify-between gap-3">
          <div>
            <h2
              id="report-modal-title"
              className="text-base font-semibold text-slate-900 dark:text-slate-50"
            >
              录入车间实时报工
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
              提交后将实时更新生产运营 BI、工序漏斗与生产经营报表数据
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭报工弹窗"
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4 text-xs">
          <div>
            <label htmlFor="report-order-select" className="block font-medium text-slate-700 dark:text-slate-300">
              款号工单
            </label>
            <select
              id="report-order-select"
              value={activeOrderId}
              onChange={(e) => setOrderId(e.target.value)}
              className="mt-1.5 h-9 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-slate-900 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
            >
              {orders.map((o) => (
                <option key={o.id} value={o.id}>
                  {o.styleNo} · {o.styleName} ({o.id})
                </option>
              ))}
            </select>
          </div>

          <div>
            <span className="block font-medium text-slate-700 dark:text-slate-300">报工工段</span>
            <div className="mt-1.5 grid grid-cols-3 gap-2">
              {(
                [
                  { id: 'cutting', label: '裁床实裁' },
                  { id: 'sewing', label: '车缝下线' },
                  { id: 'finishing', label: '后整入库' },
                ] as const
              ).map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setStage(item.id)}
                  className={`rounded-lg border py-2 font-medium transition-colors ${
                    stage === item.id
                      ? 'border-blue-500 bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-400'
                      : 'border-slate-200 text-slate-600 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="report-qty-input" className="block font-medium text-slate-700 dark:text-slate-300">
                合格数量 (件)
              </label>
              <input
                id="report-qty-input"
                type="number"
                min={1}
                value={quantity}
                onChange={(e) => setQuantity(e.target.value)}
                className="font-mono-tabular mt-1.5 h-9 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-slate-900 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
              />
            </div>
            <div>
              <label htmlFor="report-rework-input" className="block font-medium text-slate-700 dark:text-slate-300">
                返修数量 (件)
              </label>
              <input
                id="report-rework-input"
                type="number"
                min={0}
                value={reworkCount}
                onChange={(e) => setReworkCount(e.target.value)}
                className="font-mono-tabular mt-1.5 h-9 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-slate-900 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
              />
            </div>
          </div>

          {errorMsg && (
            <p role="alert" className="text-xs font-medium text-rose-600 dark:text-rose-400">
              {errorMsg}
            </p>
          )}

          <div className="flex items-center justify-end gap-2.5 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg border border-slate-200 px-4 py-2 font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              取消
            </button>
            <button
              type="submit"
              className="rounded-lg bg-blue-600 px-4 py-2 font-medium text-white hover:bg-blue-700"
            >
              提交报工数据
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
