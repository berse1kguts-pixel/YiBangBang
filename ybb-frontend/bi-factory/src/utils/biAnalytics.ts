import { WORKSHOPS } from '../data/workshops';
import type {
  CategoryBreakdownItem,
  DashboardSummary,
  DefectCategory,
  FunnelStageItem,
  OrderSortField,
  ParetoDefectItem,
  PayrollSortField,
  PieceworkWorker,
  ReportTabId,
  SortDirection,
  StyleWorkOrder,
  TeamPerformance,
  TimePeriod,
  WorkshopId,
  WorkshopMatrixItem,
} from '../types/factory';
import {
  classifyOrderRisk,
  computeDashboardSummary,
  getRankedWorkers,
  getScopedDefects,
} from './factoryMetrics';

const CATEGORY_COLORS = [
  '#3B82F6', // Cobalt Blue
  '#10B981', // Emerald
  '#F59E0B', // Amber
  '#06B6D4', // Cyan
  '#8B5CF6', // Indigo-Violet
];

export function getOrderPeriodQty(
  order: StyleWorkOrder,
  period: TimePeriod,
  stage: 'cut' | 'sew' | 'finish',
): number {
  if (period === 'today') {
    return stage === 'cut' ? order.todayCut : stage === 'sew' ? order.todaySew : order.todayFinish;
  }
  if (period === '7d') {
    return stage === 'cut' ? order.weekCut : stage === 'sew' ? order.weekSew : order.weekFinish;
  }
  return stage === 'cut' ? order.cutQty : stage === 'sew' ? order.sewQty : order.finishQty;
}

export function computeScopedBiSummary(
  orders: StyleWorkOrder[],
  teams: TeamPerformance[],
  workers: PieceworkWorker[],
  period: TimePeriod,
  workshopId: WorkshopId,
  selectedCategory: string | null,
): DashboardSummary {
  const filteredOrders = selectedCategory
    ? orders.filter((o) => o.category === selectedCategory)
    : orders;
  return computeDashboardSummary(filteredOrders, teams, workers, period, workshopId);
}

export function computeCategoryBreakdown(
  orders: StyleWorkOrder[],
  period: TimePeriod,
  workshopId: WorkshopId,
): CategoryBreakdownItem[] {
  const scoped =
    workshopId === 'all' ? orders : orders.filter((o) => o.workshopId === workshopId);

  const grouped = new Map<
    string,
    {
      orderCount: number;
      targetQty: number;
      sewQty: number;
      finishQty: number;
      reworkQty: number;
      estimatedPayroll: number;
    }
  >();

  for (const order of scoped) {
    const sew = getOrderPeriodQty(order, period, 'sew');
    const finish = getOrderPeriodQty(order, period, 'finish');
    const prev = grouped.get(order.category) ?? {
      orderCount: 0,
      targetQty: 0,
      sewQty: 0,
      finishQty: 0,
      reworkQty: 0,
      estimatedPayroll: 0,
    };
    grouped.set(order.category, {
      orderCount: prev.orderCount + 1,
      targetQty: prev.targetQty + order.targetQty,
      sewQty: prev.sewQty + sew,
      finishQty: prev.finishQty + finish,
      reworkQty: prev.reworkQty + order.reworkQty,
      estimatedPayroll: prev.estimatedPayroll + Math.round(sew * order.unitPieceRate),
    });
  }

  const totalSew = Array.from(grouped.values()).reduce((sum, g) => sum + g.sewQty, 0);

  return Array.from(grouped.entries())
    .map(([category, stats], idx) => {
      const sharePct = totalSew > 0 ? Number(((stats.sewQty / totalSew) * 100).toFixed(1)) : 0;
      const completionRate =
        stats.targetQty > 0
          ? Math.min(100, Number(((stats.finishQty / stats.targetQty) * 100).toFixed(1)))
          : 0;
      return {
        category,
        ...stats,
        sharePct,
        completionRate,
        color: CATEGORY_COLORS[idx % CATEGORY_COLORS.length],
      };
    })
    .sort((a, b) => b.sewQty - a.sewQty);
}

export function computeWorkshopMatrix(
  orders: StyleWorkOrder[],
  teams: TeamPerformance[],
  period: TimePeriod,
  selectedCategory: string | null,
): WorkshopMatrixItem[] {
  const activeWorkshops = WORKSHOPS.filter(
    (w): w is { id: Exclude<WorkshopId, 'all'>; label: string; shortLabel: string } =>
      w.id !== 'all',
  );

  return activeWorkshops.map((ws) => {
    const wsOrders = orders.filter(
      (o) => o.workshopId === ws.id && (!selectedCategory || o.category === selectedCategory),
    );
    const wsTeams = teams.filter((t) => t.workshopId === ws.id);

    const targetQty = wsOrders.reduce((s, o) => s + o.targetQty, 0);
    const cutQty = wsOrders.reduce((s, o) => s + getOrderPeriodQty(o, period, 'cut'), 0);
    const sewQty = wsOrders.reduce((s, o) => s + getOrderPeriodQty(o, period, 'sew'), 0);
    const finishQty = wsOrders.reduce((s, o) => s + getOrderPeriodQty(o, period, 'finish'), 0);
    const reworkTotal = period === '30d' ? wsOrders.reduce((s, o) => s + o.reworkQty, 0) : 0;

    const cumulativeCut = wsOrders.reduce((s, o) => s + o.cutQty, 0);
    const cumulativeFinish = wsOrders.reduce((s, o) => s + o.finishQty, 0);
    const wipTotal = Math.max(0, cumulativeCut - cumulativeFinish);

    const periodTarget = targetQty;

    const completionRate =
      periodTarget > 0 ? Math.min(100, Number(((sewQty / periodTarget) * 100).toFixed(1))) : 0;

    const avgSamEfficiency =
      wsTeams.length > 0
        ? Number((wsTeams.reduce((s, t) => s + t.samEfficiency, 0) / wsTeams.length).toFixed(1))
        : 0;

    const firstPassYieldRate =
      sewQty > 0 ? Math.max(0, Number((((sewQty - reworkTotal) / sewQty) * 100).toFixed(1))) : 0;

    const urgentCount = wsOrders.filter((o) => {
      const level = classifyOrderRisk(o).level;
      return level === 'overdue' || level === 'urgent';
    }).length;

    return {
      workshopId: ws.id,
      label: ws.label,
      shortLabel: ws.shortLabel,
      activeOrders: wsOrders.length,
      urgentCount,
      targetQty,
      cutQty,
      sewQty,
      finishQty,
      wipTotal,
      completionRate,
      avgSamEfficiency,
      firstPassYieldRate,
    };
  });
}

export function computeProcessFunnel(summary: DashboardSummary): FunnelStageItem[] {
  const stages = [
    { id: 'target', label: '排产计划数', quantity: summary.targetTotal, color: '#64748B' },
    { id: 'cut', label: '裁剪实裁数', quantity: summary.cutTotal, color: '#F59E0B' },
    { id: 'sew', label: '车缝下线数', quantity: summary.sewTotal, color: '#3B82F6' },
    { id: 'hanger', label: '吊挂采集过站', quantity: summary.hangerTotal, color: '#06B6D4' },
    { id: 'finish', label: '后整齐套入库', quantity: summary.finishTotal, color: '#10B981' },
  ];

  const base = Math.max(1, stages[0].quantity);

  return stages.map((stage, idx) => {
    const prevQty = idx === 0 ? stage.quantity : stages[idx - 1].quantity;
    const conversionPct = Number(((stage.quantity / base) * 100).toFixed(1));
    const dropOffQty = idx === 0 ? 0 : Math.max(0, prevQty - stage.quantity);
    return {
      ...stage,
      conversionPct: Math.min(100, conversionPct),
      dropOffQty,
    };
  });
}

export function computeParetoDefects(
  defects: DefectCategory[],
  period: TimePeriod,
  workshopId: WorkshopId,
): ParetoDefectItem[] {
  const scoped = getScopedDefects(defects, period, workshopId);
  let runningPct = 0;
  return scoped.map((item, idx) => {
    runningPct =
      idx === scoped.length - 1
        ? 100
        : Math.min(100, Number((runningPct + item.sharePct).toFixed(1)));
    return {
      ...item,
      cumulativePct: runningPct,
    };
  });
}

export interface OrderReportRow extends StyleWorkOrder {
  workshopName: string;
  completionRate: number;
  wipTotal: number;
  estimatedPayroll: number;
  riskLevel: ReturnType<typeof classifyOrderRisk>['level'];
  riskLabel: string;
}

export interface OrderReportResult {
  rows: OrderReportRow[];
  totals: {
    targetQty: number;
    cutQty: number;
    sewQty: number;
    finishQty: number;
    wipTotal: number;
    reworkQty: number;
    avgCompletionRate: number;
    estimatedPayroll: number;
  };
}

export function buildOrderReport(
  orders: StyleWorkOrder[],
  options: {
    workshopId: WorkshopId;
    searchQuery: string;
    riskFilter: 'all' | 'attention' | 'normal' | 'completed';
    sortField: OrderSortField;
    sortDir: SortDirection;
  },
): OrderReportResult {
  const q = options.searchQuery.trim().toLowerCase();
  const workshopMap = new Map(WORKSHOPS.map((w) => [w.id, w.shortLabel]));

  const mapped: OrderReportRow[] = orders
    .filter((o) => options.workshopId === 'all' || o.workshopId === options.workshopId)
    .filter((o) => {
      if (!q) return true;
      return (
        o.styleNo.toLowerCase().includes(q) ||
        o.styleName.toLowerCase().includes(q) ||
        o.customer.toLowerCase().includes(q) ||
        o.category.toLowerCase().includes(q) ||
        o.id.toLowerCase().includes(q) ||
        (workshopMap.get(o.workshopId) ?? '').toLowerCase().includes(q)
      );
    })
    .map((o) => {
      const risk = classifyOrderRisk(o);
      const completionRate =
        o.targetQty > 0 ? Math.min(100, Number(((o.finishQty / o.targetQty) * 100).toFixed(1))) : 0;
      const wipTotal = Math.max(0, o.cutQty - o.finishQty);
      const estimatedPayroll = Math.round(o.sewQty * o.unitPieceRate);
      return {
        ...o,
        workshopName: workshopMap.get(o.workshopId) ?? o.workshopId,
        completionRate,
        wipTotal,
        estimatedPayroll,
        riskLevel: risk.level,
        riskLabel: risk.label,
      };
    })
    .filter((row) => {
      if (options.riskFilter === 'attention') {
        return row.riskLevel === 'overdue' || row.riskLevel === 'urgent';
      }
      if (options.riskFilter === 'normal') {
        return row.riskLevel === 'normal';
      }
      if (options.riskFilter === 'completed') {
        return row.riskLevel === 'completed';
      }
      return true;
    })
    .sort((a, b) => {
      const valA = a[options.sortField];
      const valB = b[options.sortField];
      const diff = Number(valA) - Number(valB);
      return options.sortDir === 'asc' ? diff : -diff;
    });

  const targetQty = mapped.reduce((s, r) => s + r.targetQty, 0);
  const cutQty = mapped.reduce((s, r) => s + r.cutQty, 0);
  const sewQty = mapped.reduce((s, r) => s + r.sewQty, 0);
  const finishQty = mapped.reduce((s, r) => s + r.finishQty, 0);
  const wipTotal = mapped.reduce((s, r) => s + r.wipTotal, 0);
  const reworkQty = mapped.reduce((s, r) => s + r.reworkQty, 0);
  const estimatedPayroll = mapped.reduce((s, r) => s + r.estimatedPayroll, 0);
  const avgCompletionRate =
    targetQty > 0 ? Math.min(100, Number(((finishQty / targetQty) * 100).toFixed(1))) : 0;

  return {
    rows: mapped,
    totals: {
      targetQty,
      cutQty,
      sewQty,
      finishQty,
      wipTotal,
      reworkQty,
      avgCompletionRate,
      estimatedPayroll,
    },
  };
}

export interface PayrollReportRow extends PieceworkWorker {
  workshopName: string;
  periodPieces: number;
  periodWage: number;
}

export interface PayrollReportResult {
  rows: PayrollReportRow[];
  totals: {
    workerCount: number;
    totalPieces: number;
    totalWage: number;
    totalRework: number;
    avgSamEfficiency: number;
  };
}

export function buildPayrollReport(
  workers: PieceworkWorker[],
  options: {
    period: TimePeriod;
    workshopId: WorkshopId;
    teamId?: string;
    searchQuery: string;
    sortField: PayrollSortField;
    sortDir: SortDirection;
  },
): PayrollReportResult {
  const q = options.searchQuery.trim().toLowerCase();
  const workshopMap = new Map(WORKSHOPS.map((w) => [w.id, w.shortLabel]));
  const ranked = getRankedWorkers(workers, options.period, options.workshopId);

  const rows: PayrollReportRow[] = ranked
    .filter((w) => !options.teamId || options.teamId === 'all' || w.teamId === options.teamId)
    .filter((w) => {
      if (!q) return true;
      return (
        w.name.toLowerCase().includes(q) ||
        w.teamName.toLowerCase().includes(q) ||
        w.operation.toLowerCase().includes(q) ||
        w.id.toLowerCase().includes(q)
      );
    })
    .map((w) => ({
      ...w,
      workshopName: workshopMap.get(w.workshopId) ?? w.workshopId,
    }))
    .sort((a, b) => {
      const diff = Number(a[options.sortField]) - Number(b[options.sortField]);
      return options.sortDir === 'asc' ? diff : -diff;
    });

  const totalPieces = rows.reduce((s, r) => s + r.periodPieces, 0);
  const totalWage = Number(rows.reduce((s, r) => s + r.periodWage, 0).toFixed(2));
  const totalRework = rows.reduce((s, r) => s + r.reworkCount, 0);
  const avgSamEfficiency =
    rows.length > 0
      ? Number((rows.reduce((s, r) => s + r.samEfficiency, 0) / rows.length).toFixed(1))
      : 0;

  return {
    rows,
    totals: {
      workerCount: rows.length,
      totalPieces,
      totalWage,
      totalRework,
      avgSamEfficiency,
    },
  };
}

function escapeCsvCell(value: string | number): string {
  const str = String(value);
  if (str.includes(',') || str.includes('"') || str.includes('\n')) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function formatReportCsv(
  tab: ReportTabId,
  data: {
    orderRows?: OrderReportRow[];
    payrollRows?: PayrollReportRow[];
    defectRows?: ParetoDefectItem[];
  },
): string {
  if (tab === 'orders') {
    const header = [
      '工单号',
      '款号',
      '款式名称',
      '品类',
      '客户',
      '所属车间',
      '计划数',
      '实裁数',
      '车缝下线',
      '后整入库',
      '在制品WIP',
      '入库完成率(%)',
      '预估计件产值(元)',
      '交期状态',
    ];
    const rows = (data.orderRows ?? []).map((r) => [
      r.id,
      r.styleNo,
      r.styleName,
      r.category,
      r.customer,
      r.workshopName,
      r.targetQty,
      r.cutQty,
      r.sewQty,
      r.finishQty,
      r.wipTotal,
      r.completionRate.toFixed(1),
      r.estimatedPayroll,
      r.riskLabel,
    ]);
    return `\uFEFF${[header, ...rows].map((row) => row.map(escapeCsvCell).join(',')).join('\n')}`;
  }

  if (tab === 'payroll') {
    const header = [
      '工号',
      '姓名',
      '所属车间',
      '班组',
      '主责工序',
      '计件数量(件)',
      '工价(元)',
      '应发计件薪酬(元)',
      '返修件数',
      'SAM效率(%)',
    ];
    const rows = (data.payrollRows ?? []).map((r) => [
      r.id,
      r.name,
      r.workshopName,
      r.teamName,
      r.operation,
      r.periodPieces,
      r.unitPrice.toFixed(2),
      r.periodWage.toFixed(2),
      r.reworkCount,
      r.samEfficiency.toFixed(1),
    ]);
    return `\uFEFF${[header, ...rows].map((row) => row.map(escapeCsvCell).join(',')).join('\n')}`;
  }

  const header = ['缺陷编号', '不良类型', '所属车间', '不良件数', '占比(%)', '累计占比(%)', '工艺归因与对策'];
  const workshopMap = new Map(WORKSHOPS.map((w) => [w.id, w.shortLabel]));
  const rows = (data.defectRows ?? []).map((d) => [
    d.id,
    d.name,
    workshopMap.get(d.workshopId) ?? d.workshopId,
    d.periodCount,
    d.sharePct.toFixed(1),
    d.cumulativePct.toFixed(1),
    d.causeNote,
  ]);
  return `\uFEFF${[header, ...rows].map((row) => row.map(escapeCsvCell).join(',')).join('\n')}`;
}

