export type WorkshopId = 'all' | 'w1' | 'w2' | 'w3';

export type TimePeriod = 'today' | '7d' | '30d';

export type DashboardView = 'bi' | 'kingdee' | 'reports';

export type ProcessStage = 'cutting' | 'sewing' | 'finishing';

export type OrderRiskLevel = 'completed' | 'urgent' | 'overdue' | 'normal';

export interface SizeColorLine {
  color: string;
  size: 'S' | 'M' | 'L' | 'XL';
  target: number;
  cut: number;
  sew: number;
  finish: number;
}

export interface StyleWorkOrder {
  id: string;
  styleNo: string;
  styleName: string;
  category: string;
  customer: string;
  workshopId: Exclude<WorkshopId, 'all'>;
  samMinutes: number;
  targetQty: number;
  cutQty: number;
  hangerQty: number;
  sewQty: number;
  finishQty: number;
  reworkQty: number;
  todayCut: number;
  todaySew: number;
  todayFinish: number;
  weekCut: number;
  weekSew: number;
  weekFinish: number;
  dueDate: string;
  daysLeft: number;
  unitPieceRate: number;
  bottleneckNote: string;
  sizeBreakdown: SizeColorLine[];
}

export interface TeamPerformance {
  id: string;
  name: string;
  workshopId: Exclude<WorkshopId, 'all'>;
  leader: string;
  headcount: number;
  stage: ProcessStage;
  todayOutput: number;
  weekOutput: number;
  monthOutput: number;
  monthTarget: number;
  samEfficiency: number;
  hangerCoverage: number;
}

export interface PieceworkWorker {
  id: string;
  name: string;
  teamId: string;
  teamName: string;
  workshopId: Exclude<WorkshopId, 'all'>;
  operation: string;
  todayPieces: number;
  weekPieces: number;
  monthPieces: number;
  unitPrice: number;
  reworkCount: number;
  samEfficiency: number;
}

export interface DefectCategory {
  id: string;
  name: string;
  workshopId: Exclude<WorkshopId, 'all'>;
  todayCount: number;
  weekCount: number;
  monthCount: number;
  causeNote: string;
}

export interface TrendPoint {
  label: string;
  cutting: number;
  sewing: number;
  finishing: number;
}

export interface ProductionReportInput {
  orderId: string;
  stage: ProcessStage;
  quantity: number;
  reworkCount?: number;
  operatorNote?: string;
}

export interface DashboardSummary {
  cutTotal: number;
  sewTotal: number;
  hangerTotal: number;
  finishTotal: number;
  targetTotal: number;
  reworkTotal: number;
  wipCuttingToSewing: number;
  wipSewingToFinishing: number;
  hangerCoverageRate: number;
  planCompletionRate: number;
  firstPassYieldRate: number;
  reworkRate: number;
  avgSamEfficiency: number;
  totalPieceworkPay: number;
  activeWorkerCount: number;
  avgPayPerWorker: number;
  activeOrderCount: number;
  urgentOrOverdueCount: number;
}

export interface CategoryBreakdownItem {
  category: string;
  orderCount: number;
  targetQty: number;
  sewQty: number;
  finishQty: number;
  reworkQty: number;
  estimatedPayroll: number;
  sharePct: number;
  completionRate: number;
  color: string;
}

export interface WorkshopMatrixItem {
  workshopId: Exclude<WorkshopId, 'all'>;
  label: string;
  shortLabel: string;
  activeOrders: number;
  urgentCount: number;
  targetQty: number;
  cutQty: number;
  sewQty: number;
  finishQty: number;
  wipTotal: number;
  completionRate: number;
  avgSamEfficiency: number;
  firstPassYieldRate: number;
}

export interface FunnelStageItem {
  id: string;
  label: string;
  quantity: number;
  conversionPct: number;
  dropOffQty: number;
  color: string;
}

export interface ParetoDefectItem extends DefectCategory {
  periodCount: number;
  sharePct: number;
  cumulativePct: number;
}

export type ReportTabId = 'orders' | 'payroll' | 'quality';

export type OrderSortField =
  | 'targetQty'
  | 'sewQty'
  | 'finishQty'
  | 'completionRate'
  | 'samMinutes'
  | 'daysLeft'
  | 'estimatedPayroll';

export type PayrollSortField =
  | 'periodPieces'
  | 'unitPrice'
  | 'periodWage'
  | 'samEfficiency'
  | 'reworkCount';

export type SortDirection = 'asc' | 'desc';


