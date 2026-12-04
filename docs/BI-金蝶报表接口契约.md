# BI / 金蝶报表 · 可实现接口契约

> 给页面设计用的**后端可提供的接口清单与响应结构**。  
> 鉴权：除登录外，所有接口走 `Authorization: Bearer <token>`。  
> 统一响应：`{ "code": 200, "msg": "ok", "data": <业务体> }`，前端 `request()` 已剥离包装，拿到的直接是 `data`。

---

## 0. 时间与筛选约定

| 参数 | 说明 |
|---|---|
| `startDate` / `endDate` | `YYYY-MM-DD`，报表默认近 30 天 |
| `periodType` | `WEEK` \| `MONTH`（产量趋势） |
| `keyword` | 模糊搜单号/客户/商品 |
| `teamName` / `workshop` | 班组 / 车间（本地生产域） |

时间维度快捷：`today` / `7d` / `30d` 前端折成 `startDate+endDate` 传入即可。

---

## 1. 金蝶报表中心（已实现 · 新增）

前缀：`/api/tenant/reports/kingdee`  
页面：`/app/reports/kingdee`（金蝶报表）  
说明：生产取本地 `mo_task` 金蝶快照；销售/库存/应收优先调金蝶，失败回退**确定性演示数据**（字段结构不变）。

### 1.1 总览

```
GET /api/tenant/reports/kingdee/overview?startDate=&endDate=
```

```json
{
  "startDate": "2026-11-02",
  "endDate": "2026-12-02",
  "source": "生产=LOCAL_MO_TASK / 销售=DEMO / 库存=KINGDEE",
  "kpis": {
    "salesAmount": 1286500.00,
    "salesOrderCount": 62,
    "taskCount": 28,
    "planQty": 24600,
    "completionRate": 46.4,
    "stockQty": 18420,
    "stockSkuCount": 8,
    "arAmount": 426800.00,
    "arCustomerCount": 6
  },
  "salesTrend": [{ "date": "11-02", "amount": 82000.00, "qty": 1200 }],
  "productionTrend": [{ "d": "2026-11-02", "taskCount": 2, "planQty": 800 }],
  "customerRank": [{ "customerName": "华东服饰", "amount": 320000.00 }],
  "taskStatus": [{ "name": "已完工", "value": 12 }, { "name": "生产中", "value": 9 }, { "name": "未开工", "value": 7 }],
  "stockTop": [{ "materialNumber": "FT-1001", "materialName": "精梳棉布 32S", "stockName": "面料仓", "qty": 2400, "validQty": 2300 }],
  "arAging": { "0-30天": 2, "31-60天": 2, "61-90天": 1, "90天+": 1 }
}
```

### 1.2 销售订单报表

```
GET /api/tenant/reports/kingdee/sales?startDate=&endDate=&keyword=
```

```json
{
  "summary": {
    "orderCount": 62,
    "totalAmount": 1286500.00,
    "totalQty": 48200,
    "customerCount": 6,
    "avgAmount": 20750.00
  },
  "trend": [{ "date": "11-02", "amount": 82000.00, "qty": 1200 }],
  "customerRank": [{ "customerName": "华东服饰", "amount": 320000.00 }],
  "rows": [{
    "billNo": "XS20261102001",
    "billDate": "2026-11-02",
    "customerName": "华东服饰",
    "productName": "针织卫衣",
    "qty": 1200,
    "price": 68.50,
    "amount": 82200.00,
    "deliveryDate": "2026-11-20",
    "billStatus": "C",
    "settleQty": 800
  }],
  "source": "DEMO"
}
```

字段映射金蝶销售订单：`customer_name` / `total_amount` / 明细 `qty` / `tax_price` / `all_amount` / `delivery_date` / `out_qty`。

### 1.3 生产任务报表（金蝶任务单快照）

```
GET /api/tenant/reports/kingdee/production?startDate=&endDate=&keyword=
```

```json
{
  "summary": {
    "taskCount": 28,
    "planQty": 24600,
    "closedCount": 12,
    "acceptedCount": 20,
    "inboundDone": 8,
    "completionRate": 42.9
  },
  "rows": [{
    "billNo": "MO20261102001",
    "saleOrderNo": "XS20261102001",
    "billDate": "2026-11-02",
    "planEndDate": "2026-11-28",
    "deptName": "一车间",
    "plannerName": "王计划",
    "billStatus": "C",
    "billCloseState": "C",
    "acceptStatus": "ACCEPTED",
    "realIoStatus": "A",
    "planQty": 2400,
    "itemCount": 4,
    "doneQty": 1320,
    "statusText": "生产中"
  }],
  "trend": [{ "d": "2026-11-02", "taskCount": 2, "planQty": 800 }],
  "statusPie": [{ "name": "已完工", "value": 12 }, { "name": "生产中", "value": 9 }, { "name": "未开工", "value": 7 }],
  "source": "LOCAL_MO_TASK"
}
```

字段来自金蝶生产任务：`bill_close_state`（C未完/S已完/H手动完）、`real_io_status`（A未入库/Z部分/C完全）、`plan_qty`、`customer_name`（分录）、`plan_end_date`。

### 1.4 库存快照

```
GET /api/tenant/reports/kingdee/inventory?keyword=
```

```json
{
  "summary": { "skuCount": 8, "totalQty": 18420, "stockNameCount": 3 },
  "rows": [{
    "materialNumber": "FT-1001",
    "materialName": "精梳棉布 32S",
    "stockName": "面料仓",
    "qty": 2400,
    "validQty": 2300,
    "batchNo": "B1234"
  }],
  "topItems": ["同 rows 前 8 条"],
  "source": "KINGDEE"
}
```

金蝶源：`/jdy/v2/inv/inv_inventory_ims`（`qty` / `valid_qty`）。

### 1.5 应收往来

```
GET /api/tenant/reports/kingdee/ar?startDate=&endDate=
```

```json
{
  "summary": {
    "totalAr": 426800.00,
    "customerCount": 6,
    "totalOrderAmount": 980000,
    "receivedRate": 56.4
  },
  "rows": [{
    "customerName": "华东服饰",
    "totalAmount": 220000.00,
    "receivedAmount": 120000.00,
    "openAmount": 100000.00,
    "agingDays": 42,
    "statusText": "部分回款"
  }],
  "aging": { "0-30天": 2, "31-60天": 2, "61-90天": 1, "90天+": 1 },
  "source": "DEMO"
}
```

金蝶可替换源：`/jdy/arap/ar_report`（应收统计表）、收款单列表。

---

## 2. 生产与薪酬报表中心（已有 · 轻 BI）

前缀：`/api/tenant/reports`  
页面：`/app/reports/center`

| 接口 | 用途 | data 要点 |
|---|---|---|
| `GET /worker-wage?startDate&endDate&teamName&keyword` | 计件工资 | `summary{workerCount,totalQty,totalWage}` + `rows[{workerName,teamName,stepName,reportCount,totalQty,avgPrice,totalWage}]` |
| `GET /yield-trend?startDate&endDate&periodType&teamName` | 产量趋势 | `summary{totalCutQty,totalSewQty,totalHangerQty}` + 裁剪/缝制/吊挂时间序列 |
| `GET /schedule-completion?startDate&endDate&keyword` | 排产完成度 | `summary{scheduleCount,totalPlanQty,totalSewQty,avgCompletionRate}` + 单据行 |

> 口径提醒：吊挂产量请用 `work_time`（`end_time` 目前全空）；`ps_schedule_item.sewn_qty/packed_qty` 为死字段，完成度以裁剪/吊挂事实为准。

---

## 3. 生产大盘 / 驾驶舱（已有）

前缀：`/api/tenant/board`

| 接口 | 场景 | data 要点 |
|---|---|---|
| `GET /manager` | 车间主任 | 订单完成度、产线压力、未排产、交付风险、工段在制 |
| `GET /boss` | 老板经营 | 准时交付率、在手订单、产出、合格率、延误风险 |
| `GET /leader` | 组长工段 | 按工段/班组过滤的任务完成 |

---

## 4. 金蝶业务明细（已有 · 可下钻）

前缀：`/api/tenant/production-tasks`

| 接口 | 说明 |
|---|---|
| `GET /?page&size&keyword&acceptStatus&billStatus` | 金蝶生产任务分页（本地快照） |
| `GET /{id}` | 任务详情 |
| `GET /{id}/kingdee-detail` | 金蝶实时商品/材料分录 |
| `GET /{id}/sale-order` | 关联金蝶销售订单（客户/金额/交期） |
| `POST /{id}/accept\|reject\|close` | 任务接受/拒绝/关闭 |
| `POST /sync` / `GET /sync-status` | 手动同步金蝶任务 |

商品/BOM/即时库存（支撑层已有，可按需再暴露）：

| 能力 | 金蝶路径 | 关键字段 |
|---|---|---|
| 销售订单 | `/jdy/v2/scm/sal_order` + `_detail` | 客户、金额、交期、已发数量 |
| 生产任务 | `/jdy/v2/pm/mo_taskbill` + `_detail` | 计划/完工/入库/领料状态、颜色尺码 |
| 即时库存 | `/jdy/v2/inv/inv_inventory_ims` | qty / valid_qty |
| 商品价格 | `/jdy/v2/bd/material_detail` | 最近销售价/参考成本/价格等级 |
| BOM | `/jdy/v2/bd/bom_detail` | 子件用量、损耗率 |
| 辅助属性 | `/jdy/v2/bd/aux_attribute` | 颜色/尺码 |
| 应收统计表 | `/jdy/arap/ar_report`（文档已确认） | 客户应收、余额 |
| 科目余额表 | `/jdy/gl/acctbalance_report` | 科目余额（财务） |
| 销售出库列表 | `/jdy/sal/sal_outbound_list` | 出库明细（发货） |
| 收发存明细 | `/jdy/scm/inv_detail`（文档有、适配器待补） | 入/出/结存数量与成本 |

---

## 5. 对照 `bi-2026-12-2-14-47-06` 设计稿：数据怎么接

设计稿四大视图：**BI 驾驶舱 / 经营报表中心 / 报表编排器 / 排产工单台账**。

| 设计稿模块 | 设计类型字段 | 可用接口 | 真实度 |
|---|---|---|---|
| KPI 条（产量/完成率/一次通过率/工资/在岗） | `DashboardSummary` | `reports/kingdee/overview` + `reports/worker-wage` + `reports/yield-trend` + `board/boss` | 金蝶+本地，部分演示 |
| 产量趋势组合图 | `TrendPoint{cutting,sewing,finishing}` | `reports/yield-trend` | 本地真实（吊挂需改 `work_time`） |
| 品类结构 | `CategoryBreakdownItem` | `reports/kingdee/sales`（客户/商品）+ `md_product.parent_name` | 可聚合 |
| 制程漏斗（裁→缝→后整） | `FunnelStageItem` | `reports/yield-trend` + `board/manager` 工段在制 | 本地 |
| 车间矩阵 | `WorkshopMatrixItem` | `board/manager` / `board/leader` | 本地 |
| 帕累托不良 | `ParetoDefectItem` | 质检台账 `quality/records`（需再聚合） | 薄，可造数 |
| 滚动订单/工单台账 | `StyleWorkOrder` | `reports/kingdee/production` + `production-tasks` + `/{id}/sale-order` | **金蝶强项**：客户、交期、数量、完工状态 |
| 尺码花色明细 | `SizeColorLine` | `mo_task_item.color_text/size_text` + 金蝶辅助属性 | 金蝶有 |
| 核薪/计件 | `PieceworkWorker` | `reports/worker-wage` | 本地 `cut_report`（员工名待清洗） |
| 报表编排器 | `BuilderWidgetConfig` | 纯前端配置 + 上表任意指标 | 不依赖新后端 |

### 设计稿字段 → 金蝶/本地来源

| 设计字段 | 来源 |
|---|---|
| `customer` | 金蝶 `sal_order.customer_name` / `mo_task` 分录 `customer_name` |
| `dueDate` / `daysLeft` | `sal_order` 明细 `delivery_date`、`mo_task.plan_end_date` |
| `targetQty` | `mo_task_item.plan_qty` |
| `sewQty` / `finishQty` | 本地吊挂/后整事实（或演示） |
| `unitPieceRate` / `estimatedPayroll` | 工序单价表 + 报工（本地） |
| `stockQty` / 成本 | 金蝶即时库存；金额待 `inv_detail` |
| 应收/回款 | 金蝶 `ar_report` / 收款单 |

---

## 6. 建议前端对接方式

1. **总览一屏**：只打 `GET /reports/kingdee/overview` + `GET /reports/yield-trend` 即可铺满驾驶舱。  
2. **工单/订单页**：`GET /reports/kingdee/production` + `GET /reports/kingdee/sales`。  
3. **下钻抽屉**：`GET /production-tasks/{id}/sale-order`、`/{id}/kingdee-detail`。  
4. **筛选**：统一 `startDate/endDate/keyword`；车间/班组后续可加 `workshopId` 参数。  
5. **演示模式**：响应里 `source: "DEMO"|"KINGDEE"|"LOCAL_MO_TASK"`，页面角标展示即可。

---

## 7. 暂缺（设计稿可先造数 / 后续补）

| 缺口 | 建议 |
|---|---|
| 在岗人数 / 出勤 | 无金蝶考勤，先演示或接打卡 |
| 一次通过率 / 不良帕累托 | 质检事实薄，演示或补 `qc_record` 聚合接口 |
| 库存金额 / 收发存成本 | 适配器补 `/jdy/scm/inv_detail` |
| 齐套率 | 现有 BOM 用量 × 任务量 vs 即时库存可推算，未出接口 |
| SAM / 标准工时 | 本地工序库，未进报表 API |

---

## 8. 路由与菜单

| 菜单 | route_path | 后端 |
|---|---|---|
| BI看板（一级） | — | — |
| 生产与薪酬报表 | `/app/reports/center` | `/api/tenant/reports/*` |
| 金蝶报表 | `/app/reports/kingdee` | `/api/tenant/reports/kingdee/*` |

菜单 SQL：`sql/production_report_center.sql`、`sql/kingdee_report.sql`（已在库执行）。
