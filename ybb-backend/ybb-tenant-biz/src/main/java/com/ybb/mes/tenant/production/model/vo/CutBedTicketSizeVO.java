package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 床次工票尺码明细
 */
@Data
public class CutBedTicketSizeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long cutPlanSizeId;

    private String colorName;

    private String sizeCode;

    private BigDecimal planQty;

    private BigDecimal actualQty;

    /** 剩余可报工数量 */
    private BigDecimal remainQty;
}
