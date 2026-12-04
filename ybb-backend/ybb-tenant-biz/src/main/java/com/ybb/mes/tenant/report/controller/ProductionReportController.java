package com.ybb.mes.tenant.report.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.report.service.ProductionReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "生产与薪酬报表中心")
@RestController
@RequestMapping("/api/tenant/reports")
@RequiredArgsConstructor
public class ProductionReportController {

    private final ProductionReportService productionReportService;

    @Operation(summary = "员工计件工资报表")
    @GetMapping("/worker-wage")
    public R<Map<String, Object>> workerWageReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String teamName,
            @RequestParam(required = false) String keyword) {
        return R.ok(productionReportService.workerWageReport(startDate, endDate, teamName, keyword));
    }

    @Operation(summary = "产量周度/月度报表")
    @GetMapping("/yield-trend")
    public R<Map<String, Object>> yieldTrendReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "WEEK") String periodType,
            @RequestParam(required = false) String teamName) {
        return R.ok(productionReportService.yieldTrendReport(startDate, endDate, periodType, teamName));
    }

    @Operation(summary = "生产完成度报表")
    @GetMapping("/schedule-completion")
    public R<Map<String, Object>> scheduleCompletionReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        return R.ok(productionReportService.scheduleCompletionReport(startDate, endDate, keyword));
    }
}
