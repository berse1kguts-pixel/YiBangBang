package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 工位工作台今日工况统计（按当前登录人）
 *
 * <p>计件口径：报工金额 = 报工数量 × 工序金额；
 * 仅当所在工段的最后一道工序带质检点时，需质检合格后才计入「可结算」，
 * 否则报工即计入「可结算」，未过质检的金额进入「待质检」。</p>
 */
@Data
public class TodayWorkStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 待加工任务扎数（待发扎/已发扎/在制） */
    private Long taskBundleCount;

    /** 待加工任务件数 */
    private BigDecimal taskPieceCount;

    /** 今日订单（任务池按订单聚合：有哪些订单 · 各多少数量） */
    private List<OrderItem> orderList;

    /** 今日报工扎数（当前登录人） */
    private Long reportBundleCount;

    /** 今日报工件数（当前登录人） */
    private BigDecimal reportQty;

    /** 今日计件金额 - 质检合格可结算 */
    private BigDecimal wageQualified;

    /** 今日计件金额 - 待质检（合格后计入可结算） */
    private BigDecimal wagePending;

    /** 今日计件明细（按报工单） */
    private List<WageItem> wageItems;

    /** 今日质检批次（当前登录人作为检验员） */
    private Long inspectionCount;

    /** 今日质检件数 */
    private Integer inspectionPieces;

    @Data
    public static class WageItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private String bundleNo;

        private String stepName;

        private BigDecimal qty;

        private BigDecimal piecePrice;

        private BigDecimal amount;

        /** 是否已计入可结算（无需质检或已质检合格） */
        private Boolean qualified;
    }

    @Data
    public static class OrderItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private String cutPlanNo;

        private String productNumber;

        private String productName;

        /** 订单总扎数 */
        private Long bundleCount;

        /** 需要多少（订单总件数） */
        private BigDecimal needQty;

        /** 已制多少（全工序完工件数） */
        private BigDecimal doneQty;

        /** 我今日报了多少（本人今日报工件次） */
        private BigDecimal myTodayQty;
    }
}
