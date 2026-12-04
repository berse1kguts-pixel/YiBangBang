package com.ybb.mes.tenant.report.service;

import java.util.Map;

public interface ProductionReportService {

    /**
     * 员工计件工资报表（按员工/班组/工序汇总）
     */
    Map<String, Object> workerWageReport(String startDate, String endDate, String teamName, String keyword);

    /**
     * 产量周度/月度统计报表（裁剪/缝制/吊挂）
     */
    Map<String, Object> yieldTrendReport(String startDate, String endDate, String periodType, String teamName);

    /**
     * 生产完成度周度/月度报表（排产计划 vs 裁剪 vs 缝制）
     */
    Map<String, Object> scheduleCompletionReport(String startDate, String endDate, String keyword);
}
