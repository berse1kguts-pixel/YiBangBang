package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 床次分包参考：已报工、已分包、待分包（按颜色尺码统计）
 */
@Data
public class CutBundleSizeSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long cutPlanSizeId;

    private String colorName;

    private String sizeCode;

    /** 已报工件数（成衣件数） */
    private BigDecimal reportedQty;

    /** 已分包件数（成衣件数） */
    private BigDecimal bundledQty;

    /** 待分包件数（成衣件数） */
    private BigDecimal remainingQty;
}
