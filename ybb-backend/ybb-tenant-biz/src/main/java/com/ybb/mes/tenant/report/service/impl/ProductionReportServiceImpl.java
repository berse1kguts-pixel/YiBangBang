package com.ybb.mes.tenant.report.service.impl;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.tenant.report.service.ProductionReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProductionReportServiceImpl implements ProductionReportService {

    private static final String PERIOD_MONTH = "MONTH";
    private static final String PERIOD_WEEK = "WEEK";
    private static final int DEFAULT_WAGE_DAYS = 30;
    private static final int DEFAULT_TREND_DAYS = 90;
    private static final int PERCENT_SCALE = 1;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> workerWageReport(String startDate, String endDate, String teamName, String keyword) {
        String tenantId = AuthContext.tenantId();
        LocalDate end = StrUtil.isNotBlank(endDate) ? LocalDate.parse(endDate) : LocalDate.now();
        LocalDate start = StrUtil.isNotBlank(startDate) ? LocalDate.parse(startDate) : end.minusDays(DEFAULT_WAGE_DAYS);
        String startTs = start + " 00:00:00";
        String endTs = end + " 23:59:59";

        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(NULLIF(report_user, ''), CONCAT('员工#', COALESCE(worker_id, 0))) AS workerName, " +
                "COALESCE(NULLIF(team_name, ''), '未分配班组') AS teamName, " +
                "COALESCE(NULLIF(step_name, ''), '裁剪/通用工序') AS stepName, " +
                "COUNT(*) AS reportCount, " +
                "COALESCE(SUM(total_qty), 0) AS totalQty, " +
                "COALESCE(AVG(piece_price), 0) AS avgPrice, " +
                "COALESCE(SUM(wage_amount), 0) AS totalWage " +
                "FROM cut_report " +
                "WHERE tenant_id = ? AND report_time >= ? AND report_time <= ? "
        );
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.add(startTs);
        params.add(endTs);

        if (StrUtil.isNotBlank(teamName)) {
            sql.append("AND team_name LIKE ? ");
            params.add("%" + teamName.trim() + "%");
        }
        if (StrUtil.isNotBlank(keyword)) {
            sql.append("AND (report_user LIKE ? OR step_name LIKE ? OR product_name LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        sql.append("GROUP BY workerName, teamName, stepName ORDER BY totalWage DESC, totalQty DESC");

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());

        long sumQty = 0L;
        BigDecimal sumWage = BigDecimal.ZERO;
        Set<String> workers = new HashSet<>();
        for (Map<String, Object> r : rows) {
            sumQty += ((Number) r.get("totalQty")).longValue();
            sumWage = sumWage.add(new BigDecimal(String.valueOf(r.get("totalWage"))));
            workers.add(String.valueOf(r.get("workerName")));
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("workerCount", workers.size());
        summary.put("totalQty", sumQty);
        summary.put("totalWage", sumWage.setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("rows", rows);
        return result;
    }

    @Override
    public Map<String, Object> yieldTrendReport(String startDate, String endDate, String periodType, String teamName) {
        String tenantId = AuthContext.tenantId();
        LocalDate end = StrUtil.isNotBlank(endDate) ? LocalDate.parse(endDate) : LocalDate.now();
        LocalDate start = StrUtil.isNotBlank(startDate) ? LocalDate.parse(startDate) : end.minusDays(DEFAULT_TREND_DAYS);
        String startTs = start + " 00:00:00";
        String endTs = end + " 23:59:59";
        boolean isMonth = PERIOD_MONTH.equalsIgnoreCase(periodType);

        String cutPeriodExpr = isMonth ? "DATE_FORMAT(report_time, '%Y-%m')" : "DATE_FORMAT(report_time, '%x-W%v')";
        String flowPeriodExpr = isMonth ? "DATE_FORMAT(occurred_time, '%Y-%m')" : "DATE_FORMAT(occurred_time, '%x-W%v')";
        String hangerPeriodExpr = isMonth ? "DATE_FORMAT(work_time, '%Y-%m')" : "DATE_FORMAT(work_time, '%x-W%v')";

        StringBuilder cutSql = new StringBuilder(
                "SELECT " + cutPeriodExpr + " AS period, COALESCE(SUM(total_qty), 0) AS qty " +
                "FROM cut_report WHERE tenant_id = ? AND report_time >= ? AND report_time <= ? "
        );
        List<Object> cutParams = new ArrayList<>(List.of(tenantId, startTs, endTs));
        if (StrUtil.isNotBlank(teamName)) {
            cutSql.append("AND team_name LIKE ? ");
            cutParams.add("%" + teamName.trim() + "%");
        }
        cutSql.append("GROUP BY period ORDER BY period ASC");

        StringBuilder flowSql = new StringBuilder(
                "SELECT " + flowPeriodExpr + " AS period, COALESCE(SUM(qty), 0) AS qty " +
                "FROM cut_bundle_flow WHERE tenant_id = ? AND occurred_time >= ? AND occurred_time <= ? "
        );
        List<Object> flowParams = new ArrayList<>(List.of(tenantId, startTs, endTs));
        if (StrUtil.isNotBlank(teamName)) {
            flowSql.append("AND team_name LIKE ? ");
            flowParams.add("%" + teamName.trim() + "%");
        }
        flowSql.append("GROUP BY period ORDER BY period ASC");

        String hangerSql = "SELECT " + hangerPeriodExpr + " AS period, COALESCE(SUM(qty), 0) AS qty " +
                "FROM hanger_production_record WHERE tenant_id = ? AND work_time >= ? AND work_time <= ? " +
                "GROUP BY period ORDER BY period ASC";

        Map<String, Long> cutMap = toPeriodMap(jdbcTemplate.queryForList(cutSql.toString(), cutParams.toArray()));
        Map<String, Long> sewMap = toPeriodMap(jdbcTemplate.queryForList(flowSql.toString(), flowParams.toArray()));
        Map<String, Long> hangerMap = toPeriodMap(jdbcTemplate.queryForList(hangerSql, tenantId, startTs, endTs));

        TreeSet<String> allPeriods = new TreeSet<>();
        allPeriods.addAll(cutMap.keySet());
        allPeriods.addAll(sewMap.keySet());
        allPeriods.addAll(hangerMap.keySet());

        List<Map<String, Object>> rows = new ArrayList<>();
        long totalCut = 0L;
        long totalSew = 0L;
        long totalHanger = 0L;
        for (String p : allPeriods) {
            long cQty = cutMap.getOrDefault(p, 0L);
            long sQty = sewMap.getOrDefault(p, 0L);
            long hQty = hangerMap.getOrDefault(p, 0L);
            totalCut += cQty;
            totalSew += sQty;
            totalHanger += hQty;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("period", p);
            row.put("cutQty", cQty);
            row.put("sewQty", sQty);
            row.put("hangerQty", hQty);
            rows.add(row);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("periodType", isMonth ? PERIOD_MONTH : PERIOD_WEEK);
        summary.put("totalCutQty", totalCut);
        summary.put("totalSewQty", totalSew);
        summary.put("totalHangerQty", totalHanger);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("rows", rows);
        return result;
    }

    @Override
    public Map<String, Object> scheduleCompletionReport(String startDate, String endDate, String keyword) {
        String tenantId = AuthContext.tenantId();
        StringBuilder sql = new StringBuilder(
                "SELECT s.schedule_no AS scheduleNo, s.task_bill_no AS taskBillNo, " +
                "s.plan_start_date AS planStartDate, s.plan_end_date AS planEndDate, s.delivery_date AS deliveryDate, " +
                "s.status AS status, COALESCE(s.total_plan_qty, 0) AS planQty, " +
                "COALESCE((SELECT SUM(cp.actual_cut_qty) FROM cut_plan cp WHERE cp.tenant_id = s.tenant_id AND cp.schedule_id = s.id), 0) AS cutQty, " +
                "COALESCE((SELECT SUM(f.qty) FROM cut_bundle_flow f INNER JOIN cut_bundle b ON f.bundle_id = b.id " +
                "   INNER JOIN cut_plan cp2 ON b.cut_plan_id = cp2.id WHERE cp2.tenant_id = s.tenant_id AND cp2.schedule_id = s.id), 0) AS sewQty " +
                "FROM ps_schedule s WHERE s.tenant_id = ? "
        );
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        if (StrUtil.isNotBlank(startDate)) {
            sql.append("AND s.plan_start_date >= ? ");
            params.add(startDate);
        }
        if (StrUtil.isNotBlank(endDate)) {
            sql.append("AND s.plan_end_date <= ? ");
            params.add(endDate);
        }
        if (StrUtil.isNotBlank(keyword)) {
            sql.append("AND (s.schedule_no LIKE ? OR s.task_bill_no LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        sql.append("ORDER BY s.id DESC LIMIT 200");

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        long sumPlan = 0L;
        long sumCut = 0L;
        long sumSew = 0L;
        for (Map<String, Object> r : rows) {
            long p = ((Number) r.get("planQty")).longValue();
            long c = ((Number) r.get("cutQty")).longValue();
            long s = ((Number) r.get("sewQty")).longValue();
            sumPlan += p;
            sumCut += c;
            sumSew += s;
            BigDecimal rate = p > 0
                    ? BigDecimal.valueOf(s).multiply(HUNDRED).divide(BigDecimal.valueOf(p), PERCENT_SCALE, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            r.put("completionRate", rate);
        }

        BigDecimal avgRate = sumPlan > 0
                ? BigDecimal.valueOf(sumSew).multiply(HUNDRED).divide(BigDecimal.valueOf(sumPlan), PERCENT_SCALE, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("scheduleCount", rows.size());
        summary.put("totalPlanQty", sumPlan);
        summary.put("totalCutQty", sumCut);
        summary.put("totalSewQty", sumSew);
        summary.put("avgCompletionRate", avgRate);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("rows", rows);
        return result;
    }

    private Map<String, Long> toPeriodMap(List<Map<String, Object>> list) {
        Map<String, Long> map = new HashMap<>();
        for (Map<String, Object> r : list) {
            Object p = r.get("period");
            if (p != null) {
                map.put(String.valueOf(p), ((Number) r.get("qty")).longValue());
            }
        }
        return map;
    }
}
