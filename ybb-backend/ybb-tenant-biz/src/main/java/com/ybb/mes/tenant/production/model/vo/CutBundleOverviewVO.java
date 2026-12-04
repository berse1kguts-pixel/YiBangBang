package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁片分包概览指标
 */
@Data
public class CutBundleOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 全部待分包件数 */
    private BigDecimal pendingQty;

    /** 有待分包裁片的床次数 */
    private Long pendingBedCount;

    /** 今日生成扎包数 */
    private Long todayBundleCount;

    /** 今日生成扎包件数 */
    private BigDecimal todayQty;
}
