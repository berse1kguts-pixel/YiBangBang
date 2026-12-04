package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 人员报工概览（报工中心顶部统计）
 */
@Data
public class ReportSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 今日报工件数 */
    private BigDecimal todayQty;

    /** 本月报工件数 */
    private BigDecimal monthQty;

    /** 今日报工单数 */
    private Long reportCount;

    /** 今日报工人数 */
    private Long userCount;
}
