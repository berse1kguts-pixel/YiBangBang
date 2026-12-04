package com.ybb.mes.tenant.report.service.impl;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.tenant.production.model.vo.MaterialStockVO;
import com.ybb.mes.tenant.report.service.KingdeeReportService;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import com.ybb.mes.tenant.support.kingdee.KingdeeInventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 金蝶报表聚合实现。
 *
 * <p>生产任务取本地 mo_task 快照（金蝶同步落地）；库存走金蝶即时库存接口。
 * 销售订单、应收往来当前无可用数据源，返回空结构；接口无数据时同样返回空，
 * 不再使用演示数据兜底。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KingdeeReportServiceImpl implements KingdeeReportService {

    private static final int DEFAULT_DAYS = 30;
    private static final String SOURCE_NONE = "NONE";
    private static final String SOURCE_KINGDEE = "KINGDEE";
    private static final String SOURCE_LOCAL_MO_TASK = "LOCAL_MO_TASK";

    private static final String AGING_0_30 = "0-30天";
    private static final String AGING_31_60 = "31-60天";
    private static final String AGING_61_90 = "61-90天";
    private static final String AGING_90_PLUS = "90天+";

    private final JdbcTemplate jdbcTemplate;
    private final KdCredentialProvider credentialProvider;
    private final KingdeeInventoryService inventoryService;

    @Override
    public Map<String, Object> overview(String startDate, String endDate) {
        LocalDate end = parseEnd(endDate);
        LocalDate start = parseStart(startDate, end);

        Map<String, Object> production = productionReport(start.toString(), end.toString(), null);
        Map<String, Object> sales = salesReport(start.toString(), end.toString(), null);
        Map<String, Object> inventory = inventoryReport(null);
        Map<String, Object> ar = arReport(start.toString(), end.toString());

        @SuppressWarnings("unchecked")
        Map<String, Object> prodSummary = (Map<String, Object>) production.get("summary");
        @SuppressWarnings("unchecked")
        Map<String, Object> salesSummary = (Map<String, Object>) sales.get("summary");
        @SuppressWarnings("unchecked")
        Map<String, Object> invSummary = (Map<String, Object>) inventory.get("summary");
        @SuppressWarnings("unchecked")
        Map<String, Object> arSummary = (Map<String, Object>) ar.get("summary");

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("salesAmount", salesSummary.get("totalAmount"));
        kpis.put("salesOrderCount", salesSummary.get("orderCount"));
        kpis.put("taskCount", prodSummary.get("taskCount"));
        kpis.put("planQty", prodSummary.get("planQty"));
        kpis.put("completionRate", prodSummary.get("completionRate"));
        kpis.put("stockQty", invSummary.get("totalQty"));
        kpis.put("stockSkuCount", invSummary.get("skuCount"));
        kpis.put("arAmount", arSummary.get("totalAr"));
        kpis.put("arCustomerCount", arSummary.get("customerCount"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("startDate", start.toString());
        result.put("endDate", end.toString());
        result.put("source", buildSourceTag(production, sales, inventory));
        result.put("kpis", kpis);
        result.put("salesTrend", sales.get("trend"));
        result.put("productionTrend", production.get("trend"));
        result.put("customerRank", sales.get("customerRank"));
        result.put("taskStatus", production.get("statusPie"));
        result.put("stockTop", inventory.get("topItems"));
        result.put("arAging", ar.get("aging"));
        return result;
    }

    @Override
    public Map<String, Object> salesReport(String startDate, String endDate, String keyword) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("orderCount", 0);
        summary.put("totalAmount", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        summary.put("totalQty", 0L);
        summary.put("customerCount", 0);
        summary.put("avgAmount", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("trend", List.of());
        result.put("customerRank", List.of());
        result.put("rows", List.of());
        result.put("source", SOURCE_NONE);
        return result;
    }

    @Override
    public Map<String, Object> productionReport(String startDate, String endDate, String keyword) {
        String tenantId = AuthContext.tenantId();
        LocalDate end = parseEnd(endDate);
        LocalDate start = parseStart(startDate, end);

        StringBuilder sql = new StringBuilder(
                "SELECT t.bill_no AS billNo, t.sale_order_no AS saleOrderNo, t.bill_date AS billDate, " +
                "t.plan_end_date AS planEndDate, t.dept_name AS deptName, t.planner_name AS plannerName, " +
                "t.bill_status AS billStatus, t.bill_close_state AS billCloseState, t.accept_status AS acceptStatus, " +
                "t.real_io_status AS realIoStatus, " +
                "COALESCE(SUM(i.plan_qty), 0) AS planQty, COUNT(DISTINCT i.id) AS itemCount " +
                "FROM mo_task t LEFT JOIN mo_task_item i ON i.task_id = t.id AND i.tenant_id = t.tenant_id " +
                "WHERE t.tenant_id = ? AND t.kd_deleted = 0 AND t.bill_date >= ? AND t.bill_date <= ? ");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.add(start);
        args.add(end);
        if (StrUtil.isNotBlank(keyword)) {
            String kw = "%" + keyword.trim() + "%";
            sql.append("AND (t.bill_no LIKE ? OR t.sale_order_no LIKE ? OR t.dept_name LIKE ? OR i.product_name LIKE ?) ");
            args.add(kw);
            args.add(kw);
            args.add(kw);
            args.add(kw);
        }
        sql.append("GROUP BY t.id, t.bill_no, t.sale_order_no, t.bill_date, t.plan_end_date, t.dept_name, " +
                "t.planner_name, t.bill_status, t.bill_close_state, t.accept_status, t.real_io_status " +
                "ORDER BY t.bill_date DESC, t.id DESC LIMIT 200");

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        List<Map<String, Object>> table = new ArrayList<>();
        long planQty = 0L;
        long closedCount = 0L;
        long acceptedCount = 0L;
        long inboundDone = 0L;
        for (Map<String, Object> r : rows) {
            long qty = ((Number) r.get("planQty")).longValue();
            planQty += qty;
            String closeState = str(r.get("billCloseState"));
            boolean closed = "S".equalsIgnoreCase(closeState) || "H".equalsIgnoreCase(closeState);
            if (closed) {
                closedCount++;
            }
            if ("ACCEPTED".equalsIgnoreCase(str(r.get("acceptStatus")))) {
                acceptedCount++;
            }
            if ("C".equalsIgnoreCase(str(r.get("realIoStatus")))) {
                inboundDone++;
            }
            Map<String, Object> row = new LinkedHashMap<>(r);
            // 仅“已关闭”任务可确认全部完成，其余完成量无可靠来源，据实为 0
            row.put("doneQty", closed ? qty : 0L);
            row.put("statusText", closed ? "已完工" : "生产中");
            table.add(row);
        }

        long producingCount = Math.max(0L, rows.size() - closedCount);
        double completionRate = rows.isEmpty() ? 0D : (closedCount * 100.0) / rows.size();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("taskCount", rows.size());
        summary.put("planQty", planQty);
        summary.put("closedCount", closedCount);
        summary.put("acceptedCount", acceptedCount);
        summary.put("inboundDone", inboundDone);
        summary.put("completionRate", round1(completionRate));

        List<Map<String, Object>> trend = buildProductionTrend(start, end);
        List<Map<String, Object>> statusPie = List.of(
                Map.of("name", "已完工", "value", closedCount),
                Map.of("name", "生产中", "value", producingCount),
                Map.of("name", "未开工", "value", 0L)
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("rows", table);
        result.put("trend", trend);
        result.put("statusPie", statusPie);
        result.put("source", SOURCE_LOCAL_MO_TASK);
        return result;
    }

    @Override
    public Map<String, Object> inventoryReport(String keyword) {
        String tenantId = AuthContext.tenantId();
        List<Map<String, Object>> rows = new ArrayList<>();

        try {
            credentialProvider.load(tenantId);
            List<MaterialStockVO> stocks = inventoryService.queryRealtime(
                    tenantId, null, StrUtil.isBlank(keyword) ? null : keyword.trim());
            if (stocks != null) {
                for (MaterialStockVO s : stocks) {
                    long qty = s.getQty() == null ? 0L : s.getQty().longValue();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("materialName", s.getMaterialName());
                    row.put("materialNumber", s.getMaterialNumber());
                    row.put("stockName", s.getStockName());
                    row.put("qty", qty);
                    row.put("validQty", s.getValidQty() == null ? 0L : s.getValidQty().longValue());
                    row.put("batchNo", s.getBatchNo());
                    rows.add(row);
                }
            }
        } catch (Exception ex) {
            log.warn("金蝶库存查询失败: {}", ex.getMessage());
        }

        rows.sort(Comparator.comparingLong(r -> -((Number) r.get("qty")).longValue()));
        long totalQty = rows.stream().mapToLong(r -> ((Number) r.get("qty")).longValue()).sum();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("skuCount", rows.size());
        summary.put("totalQty", totalQty);
        summary.put("stockNameCount", rows.stream().map(r -> str(r.get("stockName"))).distinct().count());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("rows", rows);
        result.put("topItems", rows.stream().limit(8).toList());
        result.put("source", rows.isEmpty() ? SOURCE_NONE : SOURCE_KINGDEE);
        return result;
    }

    @Override
    public Map<String, Object> arReport(String startDate, String endDate) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalAr", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        summary.put("customerCount", 0);
        summary.put("totalOrderAmount", 0L);
        summary.put("receivedRate", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));

        Map<String, Integer> aging = new LinkedHashMap<>();
        aging.put(AGING_0_30, 0);
        aging.put(AGING_31_60, 0);
        aging.put(AGING_61_90, 0);
        aging.put(AGING_90_PLUS, 0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("rows", List.of());
        result.put("aging", aging);
        result.put("source", SOURCE_NONE);
        return result;
    }

    // ======================== 内部查询 ========================

    private List<Map<String, Object>> buildProductionTrend(LocalDate start, LocalDate end) {
        try {
            return jdbcTemplate.queryForList(
                    "SELECT DATE(t.bill_date) AS d, COUNT(DISTINCT t.id) AS taskCount, " +
                            "COALESCE(SUM(i.plan_qty), 0) AS planQty " +
                            "FROM mo_task t LEFT JOIN mo_task_item i ON i.task_id = t.id AND i.tenant_id = t.tenant_id " +
                            "WHERE t.tenant_id = ? AND t.kd_deleted = 0 AND t.bill_date >= ? AND t.bill_date <= ? " +
                            "GROUP BY DATE(t.bill_date) ORDER BY d",
                    AuthContext.tenantId(), start, end);
        } catch (Exception ex) {
            log.warn("生产趋势查询失败: {}", ex.getMessage());
            return List.of();
        }
    }

    // ======================== 工具 ========================

    private String buildSourceTag(Map<String, Object> production, Map<String, Object> sales, Map<String, Object> inventory) {
        return String.format("生产=%s / 销售=%s / 库存=%s",
                production.getOrDefault("source", "-"),
                sales.getOrDefault("source", "-"),
                inventory.getOrDefault("source", "-"));
    }

    private LocalDate parseEnd(String endDate) {
        return StrUtil.isBlank(endDate) ? LocalDate.now() : LocalDate.parse(endDate);
    }

    private LocalDate parseStart(String startDate, LocalDate end) {
        return StrUtil.isBlank(startDate) ? end.minusDays(DEFAULT_DAYS) : LocalDate.parse(startDate);
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static Object round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP);
    }
}
