package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 排产明细行
 */
@Data
public class ScheduleItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long taskItemId;

    private String productNumber;

    private String productName;

    private String colorName;

    private String sizeCode;

    private String bomNumber;

    private BigDecimal scheduleQty;

    private BigDecimal cutQty;

    private BigDecimal reportedQty;

    /** 已缝制累计量 */
    private BigDecimal sewnQty;

    /** 已包装累计量 */
    private BigDecimal packedQty;

    /** 本明细行成品完成件数（该行下 FINISHED 扎包 qty 之和，实时计算） */
    private BigDecimal finishedQty;

    private String remark;

    /** 任务行计划数量（展示用） */
    private BigDecimal taskPlanQty;

    /** 任务行已排数量（含本单） */
    private BigDecimal taskScheduledQty;

    /** 任务行可排数量 */
    private BigDecimal taskRemainingQty;
}
