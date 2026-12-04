package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪报工尺码明细
 */
@Data
public class CutReportSizeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long cutPlanSizeId;

    private String colorName;

    private String sizeCode;

    private BigDecimal reportQty;
}
