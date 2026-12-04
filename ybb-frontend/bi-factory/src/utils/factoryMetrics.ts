import type {
  DashboardSummary,
  DefectCategory,
  OrderRiskLevel,
  PieceworkWorker,
  ProductionReportInput,
  StyleWorkOrder,
  TeamPerformance,
  TimePeriod,
  WorkshopId,
} from '../types/factory';

export function filterOrdersByWorkshop(
  orders: StyleWorkOrder[],
  workshopId: WorkshopId,
): StyleWorkOrder[] {
  if (workshopId === 'all') return orders;
  return orders.filter((order) => order.workshopId === workshopId);
}

export function classifyOrderRisk(order: StyleWorkOrder): {
  level: OrderRiskLevel;
  label: string;
} {
  if (order.finishQty >= order.targetQty) {
    return { level: 'completed', label: '已齐套' };
  }
  if (order.daysLeft < 0) {
    return { level: 'overdue', label: `逾期 ${Math.abs(order.daysLeft)} 天` };
  }
  if (order.daysLeft <= 2) {
    return { level: 'urgent', label: `剩 ${order.daysLeft} 天预警` };
  }
  return { level: 'normal', label: '正常推进' };
}

export function computeDashboardSummary(
  orders: StyleWorkOrder[],
  teams: TeamPerformance[],
  workers: PieceworkWorker[],
  period: TimePeriod,
  workshopId: WorkshopId,
): DashboardSummary {
  const scopedOrders = filterOrdersByWorkshop(orders, workshopId);
  const scopedTeams =
    workshopId === 'all' ? teams : teams.filter((t) => t.workshopId === workshopId);
  const scopedWorkers =
    workshopId === 'all' ? workers : workers.filter((w) => w.workshopId === workshopId);

  let cutTotal = 0;
  let sewTotal = 0;
  let hangerTotal = 0;
  let finishTotal = 0;
  let targetTotal = 0;
  let reworkTotal = 0;
  let urgentOrOverdueCount = 0;

  for (const order of scopedOrders) {
    targetTotal += order.targetQty;

    if (period === 'today') {
      cutTotal += order.todayCut;
      sewTotal += order.todaySew;
      finishTotal += order.todayFinish;
    } else if (period === '7d') {
      cutTotal += order.weekCut;
      sewTotal += order.weekSew;
      finishTotal += order.weekFinish;
    } else {
      cutTotal += order.cutQty;
      sewTotal += order.sewQty;
      hangerTotal += order.hangerQty;
      finishTotal += order.finishQty;
      reworkTotal += order.reworkQty;
    }

    const risk = classifyOrderRisk(order).level;
    if (risk === 'urgent' || risk === 'overdue') {
      urgentOrOverdueCount += 1;
    }
  }

  // WIP balances are always derived from cumulative physical order pipeline (cut - sew, sew - finish)
  const cumulativeCut = scopedOrders.reduce((acc, o) => acc + o.cutQty, 0);
  const cumulativeSew = scopedOrders.reduce((acc, o) => acc + o.sewQty, 0);
  const cumulativeFinish = scopedOrders.reduce((acc, o) => acc + o.finishQty, 0);

  const wipCuttingToSewing = Math.max(0, cumulativeCut - cumulativeSew);
  const wipSewingToFinishing = Math.max(0, cumulativeSew - cumulativeFinish);

  // 计划达成率 = 车缝产出 / 排产计划总量（期间内真实累计值，不做日历折算）
  const periodTarget = targetTotal;

  const planCompletionRate =
    periodTarget > 0 ? Math.min(100, Number(((sewTotal / periodTarget) * 100).toFixed(1))) : 0;

  const hangerCoverageRate =
    sewTotal > 0 ? Math.min(100, Number(((hangerTotal / sewTotal) * 100).toFixed(1))) : 0;

  const firstPassYieldRate =
    sewTotal > 0
      ? Math.max(0, Number((((sewTotal - reworkTotal) / sewTotal) * 100).toFixed(1)))
      : 0;

  const reworkRate =
    sewTotal > 0 ? Number(((reworkTotal / sewTotal) * 100).toFixed(1)) : 0;

  const avgSamEfficiency =
    scopedTeams.length > 0
      ? Number(
          (
            scopedTeams.reduce((acc, t) => acc + t.samEfficiency, 0) / scopedTeams.length
          ).toFixed(1),
        )
      : 0;

  const totalPieceworkPay = scopedWorkers.reduce((acc, w) => {
    const qty =
      period === 'today'
        ? w.todayPieces
        : period === '7d'
          ? w.weekPieces
          : w.monthPieces;
    return acc + qty * w.unitPrice;
  }, 0);

  const activeWorkerCount = scopedTeams.reduce((acc, t) => acc + t.headcount, 0);
  // Scale sample workers' pay proportionally to represent full team headcount when calculating workshop total
  const headcountScale =
    scopedWorkers.length > 0 && activeWorkerCount > scopedWorkers.length
      ? activeWorkerCount / scopedWorkers.length
      : 1;
  const scaledPayroll = Math.round(totalPieceworkPay * headcountScale);
  const avgPayPerWorker =
    activeWorkerCount > 0 ? Math.round(scaledPayroll / activeWorkerCount) : 0;

  return {
    cutTotal,
    sewTotal,
    hangerTotal,
    finishTotal,
    targetTotal: periodTarget,
    reworkTotal,
    wipCuttingToSewing,
    wipSewingToFinishing,
    hangerCoverageRate,
    planCompletionRate,
    firstPassYieldRate,
    reworkRate,
    avgSamEfficiency,
    totalPieceworkPay: scaledPayroll,
    activeWorkerCount,
    avgPayPerWorker,
    activeOrderCount: scopedOrders.length,
    urgentOrOverdueCount,
  };
}

export function getRankedTeams(
  teams: TeamPerformance[],
  period: TimePeriod,
  workshopId: WorkshopId,
): Array<TeamPerformance & { periodOutput: number; periodTarget: number; rate: number }> {
  const scoped =
    workshopId === 'all' ? teams : teams.filter((t) => t.workshopId === workshopId);

  return scoped
    .map((team) => {
      const periodOutput =
        period === 'today'
          ? team.todayOutput
          : period === '7d'
            ? team.weekOutput
            : team.monthOutput;
      const periodTarget = team.monthTarget;
      const rate =
        periodTarget > 0 ? Math.min(100, Math.round((periodOutput / periodTarget) * 100)) : 0;
      return {
        ...team,
        periodOutput,
        periodTarget,
        rate,
      };
    })
    .sort((a, b) => b.periodOutput - a.periodOutput);
}

export function getRankedWorkers(
  workers: PieceworkWorker[],
  period: TimePeriod,
  workshopId: WorkshopId,
): Array<PieceworkWorker & { periodPieces: number; periodWage: number }> {
  const scoped =
    workshopId === 'all' ? workers : workers.filter((w) => w.workshopId === workshopId);

  return scoped
    .map((worker) => {
      const periodPieces =
        period === 'today'
          ? worker.todayPieces
          : period === '7d'
            ? worker.weekPieces
            : worker.monthPieces;
      const periodWage = Number((periodPieces * worker.unitPrice).toFixed(2));
      return {
        ...worker,
        periodPieces,
        periodWage,
      };
    })
    .sort((a, b) => b.periodWage - a.periodWage);
}

export function getScopedDefects(
  defects: DefectCategory[],
  period: TimePeriod,
  workshopId: WorkshopId,
): Array<DefectCategory & { periodCount: number; sharePct: number }> {
  const scoped =
    workshopId === 'all' ? defects : defects.filter((d) => d.workshopId === workshopId);

  const mapped = scoped.map((defect) => ({
    ...defect,
    periodCount:
      period === 'today'
        ? defect.todayCount
        : period === '7d'
          ? defect.weekCount
          : defect.monthCount,
  }));

  const total = mapped.reduce((acc, item) => acc + item.periodCount, 0);

  return mapped
    .map((item) => ({
      ...item,
      sharePct: total > 0 ? Number(((item.periodCount / total) * 100).toFixed(1)) : 0,
    }))
    .sort((a, b) => b.periodCount - a.periodCount);
}

export function applyProductionReport(
  orders: StyleWorkOrder[],
  input: ProductionReportInput,
): StyleWorkOrder[] {
  const qty = Math.max(0, Math.floor(input.quantity));
  const rework = Math.max(0, Math.floor(input.reworkCount ?? 0));
  if (qty <= 0 && rework <= 0) return orders;

  return orders.map((order) => {
    if (order.id !== input.orderId) return order;

    if (input.stage === 'cutting') {
      return {
        ...order,
        cutQty: order.cutQty + qty,
        todayCut: order.todayCut + qty,
        weekCut: order.weekCut + qty,
      };
    }

    if (input.stage === 'sewing') {
      // 报工只登记车缝下线与返修；挂装数量不在此推导，避免伪造数据
      return {
        ...order,
        sewQty: order.sewQty + qty,
        todaySew: order.todaySew + qty,
        weekSew: order.weekSew + qty,
        reworkQty: order.reworkQty + rework,
      };
    }

    return {
      ...order,
      finishQty: order.finishQty + qty,
      todayFinish: order.todayFinish + qty,
      weekFinish: order.weekFinish + qty,
      reworkQty: order.reworkQty + rework,
    };
  });
}

function escapeCsvCell(value: string | number): string {
  const str = String(value);
  if (str.includes(',') || str.includes('"') || str.includes('\n')) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function formatPieceworkCsv(
  workers: Array<PieceworkWorker & { periodPieces: number; periodWage: number }>,
): string {
  const header = ['工号', '姓名', '班组', '主要工序', '计件数量(件)', '单价(元)', '应发计件工资(元)', '返修数', 'SAM效率(%)'];
  const rows = workers.map((w) => [
    w.id,
    w.name,
    w.teamName,
    w.operation,
    w.periodPieces,
    w.unitPrice.toFixed(2),
    w.periodWage.toFixed(2),
    w.reworkCount,
    w.samEfficiency.toFixed(1),
  ]);

  const lines = [header, ...rows].map((row) => row.map(escapeCsvCell).join(','));
  return `\uFEFF${lines.join('\n')}`;
}
