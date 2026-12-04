package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 可分配的排产明细行（跨生产单，可搜索），按班组计算余量
 */
@Data
public class TeamPlanScheduleItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long scheduleId;
    private String scheduleNo;
    private Long scheduleItemId;
    private String productNumber;
    private String productName;
    private String colorName;
    private String sizeCode;
    /** 排产数量（每个班组各自独立按此上限分配） */
    private BigDecimal scheduleQty;
    /** 该班组已分配数量（未传班组时为全部班组合计） */
    private BigDecimal assignedQty;
    /** 该班组可分配余量 */
    private BigDecimal availableQty;
    /** 生产单交期 */
    private LocalDate deliveryDate;
}
