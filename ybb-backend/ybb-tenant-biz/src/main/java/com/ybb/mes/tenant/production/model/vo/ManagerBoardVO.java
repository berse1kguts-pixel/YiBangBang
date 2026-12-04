package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 车间主任生产大盘（移动端）：
 * 今天的订单完成度、订单压力、未排产订单、交付风险、各工段在制
 */
@Data
public class ManagerBoardVO {

    /** 订单完成度 %（在制订单按件数加权） */
    private Integer completionRate;

    /** 今日应交订单数 */
    private Long todayDueCount;

    /** 今日已交订单数 */
    private Long todayDoneCount;

    /** 在制订单数 */
    private Long openOrderCount;

    /** 订单压力：在制件数（未完工扎单件数合计） */
    private BigDecimal inProductionQty;

    /** 未来 7 天待交订单数 */
    private Long dueNext7Count;

    /** 未来 7 天需交件数（待交订单剩余未完工件数） */
    private BigDecimal dueNext7Qty;

    /** 未排产订单数 */
    private Long unscheduledCount;

    /** 未排产最近交期（yyyy-MM-dd，无则 null） */
    private String unscheduledNearestDelivery;

    /** 交付风险明细（逾期/紧急/关注，按交期升序） */
    private List<RiskItem> riskList;

    /** 全部在制订单明细（下钻用，按交期升序） */
    private List<RiskItem> orderList;

    /** 各工段在制扎数 */
    private List<StageWip> stageWipList;

    @Data
    public static class RiskItem {
        /** 订单号 */
        private String billNo;
        /** 商品 */
        private String productName;
        /** 交期（yyyy-MM-dd） */
        private String delivery;
        /** 完成度 % */
        private Integer progress;
        /** 风险标签：OVERDUE 逾期 / URGENT 紧急 / WATCH 关注 / NORMAL 正常 */
        private String riskTag;
    }

    @Data
    public static class StageWip {
        /** 工段：CUT 裁床 / SEW 车缝 / PACK 后整 */
        private String stage;
        /** 工段名 */
        private String stageName;
        /** 在制扎数 */
        private Long bundleCount;
    }
}
