package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 排产成品数聚合结果（按排产单号 / 排产明细行）
 */
@Data
public class ScheduleFinishedQtyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String scheduleNo;
    private Long scheduleItemId;
    private BigDecimal finishedQty;
}
