package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪尺码明细
 */
@Data
public class CutPlanSizeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long bedId;

    private Long scheduleItemId;

    private String productNumber;

    private String productName;

    private String colorCode;

    private String colorName;

    private String sizeCode;

    private BigDecimal scheduleQty;

    private BigDecimal planQty;

    /** 累计报工件数 */
    private BigDecimal actualQty;
}
