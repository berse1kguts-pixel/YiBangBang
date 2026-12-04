/**
 * 金蝶报表真实接口适配层。
 * 后端契约见 docs/BI-金蝶报表接口契约.md（响应结构与 types/kingdee 一致）。
 * 接口无数据或调用失败一律返回空结构，不再回退演示数据。
 */
import type {
  KingdeeArAgingBuckets,
  KingdeeArCustomerRow,
  KingdeeArResponse,
  KingdeeInventoryResponse,
  KingdeeOverviewResponse,
  KingdeeProductionResponse,
  KingdeeProductionTaskRow,
  KingdeeSalesOrderRow,
  KingdeeSalesResponse,
  KingdeeStockRow,
  KingdeeTaskStatusItem,
} from '../types/kingdee'
import { fetchApi } from './api'

export interface KingdeeLiveBundle {
  overview: KingdeeOverviewResponse
  sales: KingdeeSalesResponse
  production: KingdeeProductionResponse
  inventory: KingdeeInventoryResponse
  ar: KingdeeArResponse
  isLive: boolean
  findLinkedOrder: (saleOrderNo: string) => KingdeeSalesOrderRow | null
}

function num(v: unknown): number {
  const n = Number(v)
  return Number.isFinite(n) ? n : 0
}

function str(v: unknown): string {
  return v == null ? '' : String(v)
}

/** 后端 source 缺省或为 NONE 时统一展示为占位符，避免出现裸代码。 */
function srcOf(v: unknown): string {
  const s = str(v)
  return !s || s.toUpperCase() === 'NONE' ? '—' : s
}

function emptyAging(): KingdeeArAgingBuckets {
  return { '0-30天': 0, '31-60天': 0, '61-90天': 0, '90天+': 0 }
}

function emptyTaskStatus(): KingdeeTaskStatusItem[] {
  return [
    { name: '已完工', value: 0 },
    { name: '生产中', value: 0 },
    { name: '未开工', value: 0 },
  ]
}

/** 无数据 / 加载中时的空结构，保证页面渲染零值而非演示数据。 */
export function emptyKingdeeBundle(startDate: string, endDate: string): KingdeeLiveBundle {
  return {
    overview: {
      startDate,
      endDate,
      source: '—',
      kpis: {
        salesAmount: 0,
        salesOrderCount: 0,
        taskCount: 0,
        planQty: 0,
        completionRate: 0,
        stockQty: 0,
        stockSkuCount: 0,
        arAmount: 0,
        arCustomerCount: 0,
      },
      salesTrend: [],
      productionTrend: [],
      customerRank: [],
      taskStatus: emptyTaskStatus(),
      stockTop: [],
      arAging: emptyAging(),
    },
    sales: {
      summary: { orderCount: 0, totalAmount: 0, totalQty: 0, customerCount: 0, avgAmount: 0 },
      trend: [],
      customerRank: [],
      rows: [],
      source: '—',
    },
    production: {
      summary: {
        taskCount: 0,
        planQty: 0,
        closedCount: 0,
        acceptedCount: 0,
        inboundDone: 0,
        completionRate: 0,
      },
      rows: [],
      trend: [],
      statusPie: emptyTaskStatus(),
      source: '—',
    },
    inventory: {
      summary: { skuCount: 0, totalQty: 0, stockNameCount: 0 },
      rows: [],
      topItems: [],
      source: '—',
    },
    ar: {
      summary: { totalAr: 0, customerCount: 0, totalOrderAmount: 0, receivedRate: 0 },
      rows: [],
      aging: emptyAging(),
      source: '—',
    },
    isLive: false,
    findLinkedOrder: () => null,
  }
}

function normSalesRow(r: any): KingdeeSalesOrderRow {
  const billStatus = str(r.billStatus)
  return {
    billNo: str(r.billNo),
    billDate: str(r.billDate),
    customerName: str(r.customerName),
    productName: str(r.productName),
    qty: num(r.qty),
    price: num(r.price),
    amount: num(r.amount),
    deliveryDate: str(r.deliveryDate),
    billStatus: billStatus === 'B' || billStatus === 'A' ? billStatus : 'C',
    settleQty: num(r.settleQty),
  }
}

function normStockRow(r: any): KingdeeStockRow {
  return {
    materialNumber: str(r.materialNumber),
    materialName: str(r.materialName),
    stockName: str(r.stockName),
    qty: num(r.qty),
    validQty: num(r.validQty),
    batchNo: str(r.batchNo),
  }
}

function normTaskRow(r: any): KingdeeProductionTaskRow {
  const closeState = str(r.billCloseState)
  const accept = str(r.acceptStatus)
  const io = str(r.realIoStatus)
  const statusText = str(r.statusText)
  return {
    id: str(r.id || r.billNo),
    billNo: str(r.billNo),
    saleOrderNo: str(r.saleOrderNo),
    customerName: str(r.customerName) || '—',
    productName: str(r.productName) || '—',
    billDate: str(r.billDate),
    planEndDate: str(r.planEndDate),
    deptName: str(r.deptName),
    plannerName: str(r.plannerName),
    billStatus: str(r.billStatus) === 'B' ? 'B' : 'C',
    billCloseState: closeState === 'S' || closeState === 'H' ? closeState : 'C',
    acceptStatus: accept === 'ACCEPTED' ? 'ACCEPTED' : 'PENDING',
    realIoStatus: io === 'Z' || io === 'C' ? io : 'A',
    planQty: num(r.planQty),
    itemCount: num(r.itemCount),
    doneQty: num(r.doneQty),
    statusText:
      statusText === '已完工' || statusText === '生产中' ? statusText : '未开工',
    materials: Array.isArray(r.materials)
      ? r.materials.map((m: any) => ({
          materialNumber: str(m.materialNumber),
          materialName: str(m.materialName),
          colorText: str(m.colorText),
          sizeText: str(m.sizeText),
          planQty: num(m.planQty),
          doneQty: num(m.doneQty),
          stockQty: num(m.stockQty),
        }))
      : [],
  }
}

function normArRow(r: any): KingdeeArCustomerRow {
  const statusText = str(r.statusText)
  return {
    customerName: str(r.customerName),
    totalAmount: num(r.totalAmount),
    receivedAmount: num(r.receivedAmount),
    openAmount: num(r.openAmount),
    agingDays: num(r.agingDays),
    lastReceiptDate: str(r.lastReceiptDate),
    statusText:
      statusText === '已结清' || statusText === '部分回款' || statusText === '待回款'
        ? statusText
        : statusText === '逾期预警'
          ? '逾期预警'
          : '待回款',
  }
}

function normAging(a: any): KingdeeOverviewResponse['arAging'] {
  return {
    '0-30天': num(a?.['0-30天']),
    '31-60天': num(a?.['31-60天']),
    '61-90天': num(a?.['61-90天']),
    '90天+': num(a?.['90天+']),
  }
}

function normSales(raw: any): KingdeeSalesResponse {
  const rows: KingdeeSalesOrderRow[] = Array.isArray(raw?.rows) ? raw.rows.map(normSalesRow) : []
  return {
    summary: {
      orderCount: num(raw?.summary?.orderCount),
      totalAmount: num(raw?.summary?.totalAmount),
      totalQty: num(raw?.summary?.totalQty),
      customerCount: num(raw?.summary?.customerCount),
      avgAmount: num(raw?.summary?.avgAmount),
    },
    trend: (Array.isArray(raw?.trend) ? raw.trend : []).map((t: any) => ({
      date: str(t.date),
      fullDate: str(t.fullDate || t.date),
      amount: num(t.amount),
      qty: num(t.qty),
    })),
    customerRank: (Array.isArray(raw?.customerRank) ? raw.customerRank : []).map((c: any) => ({
      customerName: str(c.customerName),
      amount: num(c.amount),
      orderCount: num(c.orderCount),
    })),
    rows,
    source: srcOf(raw?.source),
  }
}

function normProduction(raw: any): KingdeeProductionResponse {
  const closeCount = (name: string) =>
    (Array.isArray(raw?.statusPie) ? raw.statusPie : []).find((s: any) => str(s.name) === name)
      ?.value
  return {
    summary: {
      taskCount: num(raw?.summary?.taskCount),
      planQty: num(raw?.summary?.planQty),
      closedCount: num(raw?.summary?.closedCount),
      acceptedCount: num(raw?.summary?.acceptedCount),
      inboundDone: num(raw?.summary?.inboundDone),
      completionRate: num(raw?.summary?.completionRate),
    },
    rows: Array.isArray(raw?.rows) ? raw.rows.map(normTaskRow) : [],
    trend: (Array.isArray(raw?.trend) ? raw.trend : []).map((t: any) => ({
      d: str(t.d || t.date),
      taskCount: num(t.taskCount),
      planQty: num(t.planQty),
    })),
    statusPie: [
      { name: '已完工', value: num(closeCount('已完工')) },
      { name: '生产中', value: num(closeCount('生产中')) },
      { name: '未开工', value: num(closeCount('未开工')) },
    ],
    source: srcOf(raw?.source),
  }
}

function normInventory(raw: any): KingdeeInventoryResponse {
  const rows: KingdeeStockRow[] = Array.isArray(raw?.rows) ? raw.rows.map(normStockRow) : []
  const top = Array.isArray(raw?.topItems) ? raw.topItems.map(normStockRow) : []
  return {
    summary: {
      skuCount: num(raw?.summary?.skuCount),
      totalQty: num(raw?.summary?.totalQty),
      stockNameCount: num(raw?.summary?.stockNameCount),
    },
    rows,
    topItems: top.length ? top : rows.slice(0, 8),
    source: srcOf(raw?.source),
  }
}

function normAr(raw: any): KingdeeArResponse {
  return {
    summary: {
      totalAr: num(raw?.summary?.totalAr),
      customerCount: num(raw?.summary?.customerCount),
      totalOrderAmount: num(raw?.summary?.totalOrderAmount),
      receivedRate: num(raw?.summary?.receivedRate),
    },
    rows: Array.isArray(raw?.rows) ? raw.rows.map(normArRow) : [],
    aging: normAging(raw?.aging),
    source: srcOf(raw?.source),
  }
}

function normOverview(raw: any): KingdeeOverviewResponse {
  return {
    startDate: str(raw?.startDate),
    endDate: str(raw?.endDate),
    source: srcOf(raw?.source),
    kpis: {
      salesAmount: num(raw?.kpis?.salesAmount),
      salesOrderCount: num(raw?.kpis?.salesOrderCount),
      taskCount: num(raw?.kpis?.taskCount),
      planQty: num(raw?.kpis?.planQty),
      completionRate: num(raw?.kpis?.completionRate),
      stockQty: num(raw?.kpis?.stockQty),
      stockSkuCount: num(raw?.kpis?.stockSkuCount),
      arAmount: num(raw?.kpis?.arAmount),
      arCustomerCount: num(raw?.kpis?.arCustomerCount),
    },
    salesTrend: (Array.isArray(raw?.salesTrend) ? raw.salesTrend : []).map((t: any) => ({
      date: str(t.date),
      fullDate: str(t.fullDate || t.date),
      amount: num(t.amount),
      qty: num(t.qty),
    })),
    productionTrend: (Array.isArray(raw?.productionTrend) ? raw.productionTrend : []).map(
      (t: any) => ({
        d: str(t.d || t.date),
        taskCount: num(t.taskCount),
        planQty: num(t.planQty),
      }),
    ),
    customerRank: (Array.isArray(raw?.customerRank) ? raw.customerRank : []).map((c: any) => ({
      customerName: str(c.customerName),
      amount: num(c.amount),
      orderCount: num(c.orderCount),
    })),
    taskStatus: [
      { name: '已完工', value: num(raw?.taskStatus?.find?.((s: any) => str(s.name) === '已完工')?.value) },
      { name: '生产中', value: num(raw?.taskStatus?.find?.((s: any) => str(s.name) === '生产中')?.value) },
      { name: '未开工', value: num(raw?.taskStatus?.find?.((s: any) => str(s.name) === '未开工')?.value) },
    ],
    stockTop: (Array.isArray(raw?.stockTop) ? raw.stockTop : []).map(normStockRow),
    arAging: normAging(raw?.arAging),
  }
}

export async function loadKingdeeData(
  startDate: string,
  endDate: string,
  keyword: string,
): Promise<KingdeeLiveBundle> {
  const kw = keyword?.trim() || undefined
  const settle = async <T,>(p: Promise<T>): Promise<T | null> => {
    try {
      return await p
    } catch {
      return null
    }
  }

  const [ovRaw, salesRaw, prodRaw, invRaw, arRaw] = await Promise.all([
    settle(fetchApi<any>('/tenant/reports/kingdee/overview', { startDate, endDate })),
    settle(fetchApi<any>('/tenant/reports/kingdee/sales', { startDate, endDate, keyword: kw })),
    settle(fetchApi<any>('/tenant/reports/kingdee/production', { startDate, endDate, keyword: kw })),
    settle(fetchApi<any>('/tenant/reports/kingdee/inventory', { keyword: kw })),
    settle(fetchApi<any>('/tenant/reports/kingdee/ar', { startDate, endDate })),
  ])

  const empty = emptyKingdeeBundle(startDate, endDate)
  const sales = salesRaw ? normSales(salesRaw) : empty.sales
  const production = prodRaw ? normProduction(prodRaw) : empty.production
  const inventory = invRaw ? normInventory(invRaw) : empty.inventory
  const ar = arRaw ? normAr(arRaw) : empty.ar
  const overview = ovRaw ? normOverview(ovRaw) : empty.overview

  return {
    overview,
    sales,
    production,
    inventory,
    ar,
    isLive: Boolean(ovRaw || salesRaw || prodRaw || invRaw || arRaw),
    findLinkedOrder: (saleOrderNo: string) =>
      sales.rows.find((o) => o.billNo === saleOrderNo) ?? null,
  }
}
