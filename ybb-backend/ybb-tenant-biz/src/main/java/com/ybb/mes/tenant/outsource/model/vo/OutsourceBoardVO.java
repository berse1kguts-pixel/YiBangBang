package com.ybb.mes.tenant.outsource.model.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 委外在途看板汇总行（按工厂 + 商品）。
 *
 * <p>口径说明：{@code bundleCount} 与 {@code qty} 只统计「已发出未回厂」的扎（SENT），
 * 两者恒为同一批数据；待检（RETURNED）与返工（REWORK）各自单独计数，不混入在途。</p>
 */
@Data
public class OutsourceBoardVO {

    private Long factoryId;

    private String factoryName;

    private String productNumber;

    private String productName;

    /** 在途扎数（外协中 + 已回厂待检 + 返工） */
    private Integer bundleCount;

    /** 在途件数（与在途扎数同口径） */
    private BigDecimal qty;

    /** 已回厂待检扎数 */
    private Integer returnedCount;

    /** 返工扎数 */
    private Integer reworkCount;

    /** 逾期未回扎数（外协中且预计回厂日期早于今天） */
    private Integer overdueCount;
}
