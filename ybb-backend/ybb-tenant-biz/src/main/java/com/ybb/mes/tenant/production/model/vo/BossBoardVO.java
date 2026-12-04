package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 老板经营概览（移动端）：只看结果不看过程
 */
@Data
public class BossBoardVO {

    /** 本月准时交付率 % */
    private Integer onTimeRate;

    /** 本月应交订单数 */
    private Long monthDueCount;

    /** 本月已交订单数 */
    private Long monthDoneCount;

    /** 延误订单数（已过交期未完工） */
    private Long delayedCount;

    /** 在手订单数（未完工） */
    private Long openOrderCount;

    /** 今日产出件数 */
    private BigDecimal todayOutputQty;

    /** 质量合格率 %（质检记录 PASS 占比） */
    private Integer qualityRate;

    /** 延误风险单数（3 天内到期未完工） */
    private Long riskCount;

    /** 风险订单明细（下钻） */
    private List<RiskItem> riskList;

    @Data
    public static class RiskItem {
        private String billNo;
        private String productName;
        private String delivery;
        private Integer progress;
        private String riskTag;
    }
}
