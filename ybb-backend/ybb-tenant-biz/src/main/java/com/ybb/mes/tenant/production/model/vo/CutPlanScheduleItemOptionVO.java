package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 可创建裁剪计划的排产明细（含已排/剩余数量）
 */
@Data
public class CutPlanScheduleItemOptionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 排产明细ID */
    private Long id;

    private String productNumber;

    private String productName;

    private String colorName;

    private String sizeCode;

    /** 排产数量 */
    private BigDecimal scheduleQty;

    /** 已排入裁剪计划数量（不含当前编辑计划） */
    private BigDecimal plannedQty;

    /** 剩余可排数量 */
    private BigDecimal remainingQty;

    /** 已裁剪报工数量 */
    private BigDecimal cutQty;

    private String bomNumber;
}
