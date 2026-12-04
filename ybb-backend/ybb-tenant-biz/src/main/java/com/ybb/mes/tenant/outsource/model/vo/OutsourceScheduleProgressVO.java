package com.ybb.mes.tenant.outsource.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 按排产单汇总的委外发出/回收数量
 */
@Data
public class OutsourceScheduleProgressVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String scheduleNo;

    /** 委外发出件数 */
    private BigDecimal dispatchQty;

    /** 已回收件数 */
    private BigDecimal returnedQty;
}
