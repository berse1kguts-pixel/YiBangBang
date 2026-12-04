package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 扫码报工可选的工序（带逐工序报工进度）
 */
@Data
public class SewStepVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long stepId;
    private Integer stepSeq;
    private String stepCode;
    private String stepName;
    private String categoryName;

    /** 计件单价 */
    private BigDecimal piecePrice;

    /** 是否质检控制点 */
    private Integer isQcPoint;

    /** 并行组：相同非空值的工序属于同一报工单元，必须整组一起报 */
    private String parallelGroup;

    /** 报工单元下标（0,1,2...），同组并行工序下标相同 */
    private Integer unitIndex;

    /** 该工序已报件数 */
    private BigDecimal reportedQty;

    /** 该工序剩余可报件数 = 本扎件数 - 已报 */
    private BigDecimal remainQty;

    /** DONE-已报满, READY-当前可报, LOCKED-前序未完成暂不可报 */
    private String status;
}
