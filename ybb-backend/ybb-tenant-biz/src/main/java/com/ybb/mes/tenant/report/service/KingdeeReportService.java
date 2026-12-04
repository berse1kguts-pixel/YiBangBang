package com.ybb.mes.tenant.report.service;

import java.util.Map;

/**
 * 金蝶报表中心：聚合金蝶销售/生产/库存/应收等数据源，供 BI 驾驶舱展示。
 */
public interface KingdeeReportService {

    /** 总览 KPI + 趋势摘要 */
    Map<String, Object> overview(String startDate, String endDate);

    /** 销售订单报表（客户/金额/交期） */
    Map<String, Object> salesReport(String startDate, String endDate, String keyword);

    /** 生产任务报表（计划/完工/入库） */
    Map<String, Object> productionReport(String startDate, String endDate, String keyword);

    /** 库存快照报表 */
    Map<String, Object> inventoryReport(String keyword);

    /** 应收/客户往来报表 */
    Map<String, Object> arReport(String startDate, String endDate);
}
