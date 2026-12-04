package com.ybb.mes.tenant.report.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.report.service.KingdeeReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "金蝶报表中心")
@RestController
@RequestMapping("/api/tenant/reports/kingdee")
@RequiredArgsConstructor
public class KingdeeReportController {

    private final KingdeeReportService kingdeeReportService;

    @Operation(summary = "金蝶报表总览")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return R.ok(kingdeeReportService.overview(startDate, endDate));
    }

    @Operation(summary = "销售订单报表")
    @GetMapping("/sales")
    public R<Map<String, Object>> sales(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        return R.ok(kingdeeReportService.salesReport(startDate, endDate, keyword));
    }

    @Operation(summary = "生产任务报表")
    @GetMapping("/production")
    public R<Map<String, Object>> production(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        return R.ok(kingdeeReportService.productionReport(startDate, endDate, keyword));
    }

    @Operation(summary = "库存快照报表")
    @GetMapping("/inventory")
    public R<Map<String, Object>> inventory(
            @RequestParam(required = false) String keyword) {
        return R.ok(kingdeeReportService.inventoryReport(keyword));
    }

    @Operation(summary = "应收往来报表")
    @GetMapping("/ar")
    public R<Map<String, Object>> ar(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return R.ok(kingdeeReportService.arReport(startDate, endDate));
    }
}
