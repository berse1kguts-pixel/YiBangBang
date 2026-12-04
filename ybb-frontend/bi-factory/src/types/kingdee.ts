export type KingdeeSubTab = 'overview' | 'sales' | 'production' | 'inventory' | 'ar';

export type KingdeeDatePreset = 'today' | '7d' | '30d' | 'custom';

export interface KingdeeOverviewKpis {
  salesAmount: number;
  salesOrderCount: number;
  taskCount: number;
  planQty: number;
  completionRate: number;
  stockQty: number;
  stockSkuCount: number;
  arAmount: number;
  arCustomerCount: number;
}

export interface KingdeeSalesTrendPoint {
  date: string; // MM-DD
  fullDate: string; // YYYY-MM-DD
  amount: number;
  qty: number;
}

export interface KingdeeProductionTrendPoint {
  d: string; // YYYY-MM-DD
  taskCount: number;
  planQty: number;
}

export interface KingdeeCustomerRankItem {
  customerName: string;
  amount: number;
  orderCount: number;
}

export interface KingdeeTaskStatusItem {
  name: '已完工' | '生产中' | '未开工';
  value: number;
}

export interface KingdeeStockRow {
  materialNumber: string;
  materialName: string;
  stockName: string;
  qty: number;
  validQty: number;
  batchNo: string;
}

export interface KingdeeArAgingBuckets {
  '0-30天': number;
  '31-60天': number;
  '61-90天': number;
  '90天+': number;
}

export interface KingdeeOverviewResponse {
  startDate: string;
  endDate: string;
  source: string;
  kpis: KingdeeOverviewKpis;
  salesTrend: KingdeeSalesTrendPoint[];
  productionTrend: KingdeeProductionTrendPoint[];
  customerRank: KingdeeCustomerRankItem[];
  taskStatus: KingdeeTaskStatusItem[];
  stockTop: KingdeeStockRow[];
  arAging: KingdeeArAgingBuckets;
}

export interface KingdeeSalesOrderRow {
  billNo: string;
  billDate: string;
  customerName: string;
  productName: string;
  qty: number;
  price: number;
  amount: number;
  deliveryDate: string;
  billStatus: 'C' | 'B' | 'A'; // C=已审核, B=审核中, A=暂存
  settleQty: number;
}

export interface KingdeeSalesResponse {
  summary: {
    orderCount: number;
    totalAmount: number;
    totalQty: number;
    customerCount: number;
    avgAmount: number;
  };
  trend: KingdeeSalesTrendPoint[];
  customerRank: KingdeeCustomerRankItem[];
  rows: KingdeeSalesOrderRow[];
  source: string;
}

export interface KingdeeProductionTaskMaterialItem {
  materialNumber: string;
  materialName: string;
  colorText: string;
  sizeText: string;
  planQty: number;
  doneQty: number;
  stockQty: number;
}

export interface KingdeeProductionTaskRow {
  id: string;
  billNo: string;
  saleOrderNo: string;
  customerName: string;
  productName: string;
  billDate: string;
  planEndDate: string;
  deptName: string;
  plannerName: string;
  billStatus: 'C' | 'B';
  billCloseState: 'C' | 'S' | 'H'; // C=未完, S=已完, H=手动完
  acceptStatus: 'ACCEPTED' | 'PENDING';
  realIoStatus: 'A' | 'Z' | 'C'; // A=未入库, Z=部分, C=完全
  planQty: number;
  itemCount: number;
  doneQty: number;
  statusText: '已完工' | '生产中' | '未开工';
  materials: KingdeeProductionTaskMaterialItem[];
}

export interface KingdeeProductionResponse {
  summary: {
    taskCount: number;
    planQty: number;
    closedCount: number;
    acceptedCount: number;
    inboundDone: number;
    completionRate: number;
  };
  rows: KingdeeProductionTaskRow[];
  trend: KingdeeProductionTrendPoint[];
  statusPie: KingdeeTaskStatusItem[];
  source: string;
}

export interface KingdeeInventoryResponse {
  summary: {
    skuCount: number;
    totalQty: number;
    stockNameCount: number;
  };
  rows: KingdeeStockRow[];
  topItems: KingdeeStockRow[];
  source: string;
}

export interface KingdeeArCustomerRow {
  customerName: string;
  totalAmount: number;
  receivedAmount: number;
  openAmount: number;
  agingDays: number;
  lastReceiptDate: string;
  statusText: '已结清' | '部分回款' | '待回款' | '逾期预警';
}

export interface KingdeeArResponse {
  summary: {
    totalAr: number;
    customerCount: number;
    totalOrderAmount: number;
    receivedRate: number;
  };
  rows: KingdeeArCustomerRow[];
  aging: KingdeeArAgingBuckets;
  source: string;
}
