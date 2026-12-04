package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 排产单备注明细
 */
@Data
public class ScheduleRemarkVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long scheduleId;

    private String scheduleNo;

    /** 备注内容 */
    private String content;

    /** 备注人 */
    private String remarkBy;

    /** 备注时间 */
    private LocalDateTime remarkTime;
}
