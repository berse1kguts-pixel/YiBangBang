/**
 * 将 MES / 金蝶报表接口映射为 BI 驾驶舱模型（types/factory）。
 * 接口无数据即返回空集合，不再回退演示种子，也不派生伪造数值。
 */
import type {
  DefectCategory,
  PieceworkWorker,
  StyleWorkOrder,
  TeamPerformance,
  TrendPoint,
  WorkshopId
} from '../types/factory'
import { fetchApi } from './api'

export interface FactoryDataBundle {
  orders: StyleWorkOrder[]
  teams: TeamPerformance[]
  workers: PieceworkWorker[]
  defects: DefectCategory[]
  trend: Record<'today' | '7d' | '30d', Record<WorkshopId, TrendPoint[]>>
  source: string
  /** true 表示本次请求已连通后端（数据可能为空，但非演示） */
  isLive: boolean
}

function mapWorkshop(dept?: string): Exclude<WorkshopId, 'all'> {
  const s = String(dept || '')
  if (s.includes('二') || s.includes('快反') || s.includes('小单')) return 'w2'
  if (s.includes('三') || s.includes('针') || s.includes('特种')) return 'w3'
  return 'w1'
}

function daysBetween(dateStr?: string): number {
  if (!dateStr) return Number.NaN
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return Number.NaN
  return Math.ceil((d.getTime() - Date.now()) / 86400000)
}

function toWorkOrders(rows: any[]): StyleWorkOrder[] {
  return rows.map((r) => {
    const target = Number(r.targetQty ?? r.planQty ?? 0)
    const finish = Number(r.finishQty ?? r.doneQty ?? 0)
    const dueDate = String(r.dueDate || r.planEndDate || '')
    return {
      id: String(r.id || r.billNo || r.saleOrderNo || '—'),
      styleNo: String(r.styleNo || r.billNo || r.saleOrderNo || '—'),
      styleName: String(r.styleName || r.productName || '—'),
      category: String(r.category || r.deptName || '—'),
      customer: String(r.customer || r.saleOrderNo || '—'),
      workshopId: mapWorkshop(r.workshopId || r.deptName),
      samMinutes: Number(r.samMinutes ?? 0),
      targetQty: target,
      cutQty: Number(r.cutQty ?? 0),
      hangerQty: Number(r.hangerQty ?? 0),
      sewQty: Number(r.sewQty ?? 0),
      finishQty: finish,
      reworkQty: Number(r.reworkQty ?? 0),
      todayCut: Number(r.todayCut ?? 0),
      todaySew: Number(r.todaySew ?? 0),
      todayFinish: Number(r.todayFinish ?? 0),
      weekCut: Number(r.weekCut ?? 0),
      weekSew: Number(r.weekSew ?? 0),
      weekFinish: Number(r.weekFinish ?? 0),
      dueDate,
      daysLeft: dueDate ? daysBetween(dueDate) : Number.NaN,
      unitPieceRate: Number(r.unitPieceRate ?? 0),
      bottleneckNote: String(r.bottleneckNote ?? ''),
      sizeBreakdown: r.sizeBreakdown || []
    } as StyleWorkOrder
  })
}

function toWorkers(rows: any[]): PieceworkWorker[] {
  return rows.map((r) => {
    const pieces = Number(r.totalQty ?? r.periodPieces ?? 0)
    const unit = Number(r.avgPrice ?? r.unitPrice ?? 0)
    return {
      id: String(r.id || `${r.workerName || r.name || 'emp'}-${r.stepName || r.operation || ''}`),
      name: String(r.workerName || r.name || '—'),
      teamId: String(r.teamName || '—'),
      teamName: String(r.teamName || '未分配班组'),
      workshopId: mapWorkshop(r.teamName || r.workshopId),
      operation: String(r.stepName || r.operation || '—'),
      todayPieces: Number(r.todayPieces ?? 0),
      weekPieces: Number(r.weekPieces ?? 0),
      monthPieces: pieces,
      unitPrice: unit,
      reworkCount: Number(r.reworkCount ?? 0),
      samEfficiency: Number(r.samEfficiency ?? 0)
    } as PieceworkWorker
  })
}

function toTeams(workers: PieceworkWorker[]): TeamPerformance[] {
  const map = new Map<string, TeamPerformance>()
  workers.forEach((w) => {
    const key = w.teamName
    let t = map.get(key)
    if (!t) {
      t = {
        id: key,
        name: key,
        workshopId: w.workshopId,
        leader: '—',
        headcount: 0,
        stage: 'sewing',
        todayOutput: 0,
        weekOutput: 0,
        monthOutput: 0,
        monthTarget: 0,
        samEfficiency: 0,
        hangerCoverage: 0
      }
      map.set(key, t)
    }
    t.headcount += 1
    t.todayOutput += w.todayPieces
    t.weekOutput += w.weekPieces
    t.monthOutput += w.monthPieces
    t.samEfficiency = (t.samEfficiency * (t.headcount - 1) + w.samEfficiency) / t.headcount
  })
  return Array.from(map.values())
}

function toTrend(rows: any[]): TrendPoint[] {
  return rows.map((r) => ({
    label: String(r.label || r.period || r.d || '').replace(/^\d{4}-?/, ''),
    cutting: Number(r.cutting ?? r.cutQty ?? 0),
    sewing: Number(r.sewing ?? r.sewQty ?? 0),
    finishing: Number(r.finishing ?? r.hangerQty ?? 0)
  }))
}

function emptyTrend(): FactoryDataBundle['trend'] {
  return {
    today: { all: [], w1: [], w2: [], w3: [] },
    '7d': { all: [], w1: [], w2: [], w3: [] },
    '30d': { all: [], w1: [], w2: [], w3: [] }
  }
}

export async function loadFactoryData(): Promise<FactoryDataBundle> {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - 29)
  const fmt = (d: Date) => {
    const p = (n: number) => String(n).padStart(2, '0')
    return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
  }
  const startDate = fmt(start)
  const endDate = fmt(end)

  const settle = async <T,>(p: Promise<T>): Promise<T | null> => {
    try {
      return await p
    } catch {
      return null
    }
  }

  // 各报表独立容错：单个接口失败不影响其余真实数据展示
  const [wage, yieldTrend, schedule, kdProd, kdSales] = await Promise.all([
    settle(fetchApi<any>('/tenant/reports/worker-wage', { startDate, endDate })),
    settle(fetchApi<any>('/tenant/reports/yield-trend', { startDate, endDate, periodType: 'MONTH' })),
    settle(fetchApi<any>('/tenant/reports/schedule-completion', { startDate, endDate })),
    settle(fetchApi<any>('/tenant/reports/kingdee/production', { startDate, endDate })),
    settle(fetchApi<any>('/tenant/reports/kingdee/sales', { startDate, endDate }))
  ])

  try {
    const prodRows: any[] = kdProd?.rows || []
    const schedRows: any[] = schedule?.rows || []
    const salesRows: any[] = kdSales?.rows || []
    const wageRows: any[] = wage?.rows || []

    // 金蝶生产任务 → 工单；无则用排产
    let orders = toWorkOrders(
      prodRows.length
        ? prodRows
        : schedRows.map((r) => ({
            id: r.id,
            billNo: r.billNo || r.scheduleNo,
            styleName: r.productName || r.remark,
            customer: r.saleOrderNo || r.customerName || '—',
            deptName: r.deptName || r.teamName,
            planQty: r.totalPlanQty || r.planQty,
            doneQty: r.totalSewQty || r.sewQty,
            planEndDate: r.planEndDate || r.endDate
          }))
    )

    // 用销售订单补客户名（仅当销售接口确有数据时）
    const salesByNo = new Map(salesRows.map((r) => [String(r.billNo || r.saleOrderNo || ''), r]))
    orders = orders.map((o) => {
      const hit = salesByNo.get(o.customer) || salesByNo.get(o.styleNo)
      if (hit) {
        return {
          ...o,
          customer: String(hit.customerName || o.customer),
          styleName: String(hit.productName || o.styleName)
        }
      }
      return o
    })

    const workers = toWorkers(wageRows)
    const teams = toTeams(workers)
    const trendPts = toTrend(yieldTrend?.rows || [])
    const trend = emptyTrend()

    if (trendPts.length) {
      const last6 = trendPts.slice(-6)
      const last7 = trendPts.slice(-7)
      trend.today = { all: last6, w1: last6, w2: last6, w3: last6 }
      trend['7d'] = { all: last7, w1: last7, w2: last7, w3: last7 }
      trend['30d'] = { all: trendPts, w1: trendPts, w2: trendPts, w3: trendPts }
    }

    const sourceParts = [
      `任务=${prodRows.length ? '金蝶' : schedRows.length ? '排产' : '—'}`,
      `工资=${wageRows.length ? '报工' : '—'}`,
      `销售=${salesRows.length ? '金蝶' : '—'}`,
      `趋势=${trendPts.length ? '产量' : '—'}`
    ]

    return {
      orders,
      teams,
      workers,
      defects: [],
      trend,
      source: sourceParts.join(' / '),
      isLive: Boolean(wage || yieldTrend || schedule || kdProd || kdSales)
    }
  } catch (e) {
    console.warn('[bi-factory] 报表接口加载失败，返回空数据', e)
    return {
      orders: [],
      teams: [],
      workers: [],
      defects: [],
      trend: emptyTrend(),
      source: '接口不可用',
      isLive: false
    }
  }
}
