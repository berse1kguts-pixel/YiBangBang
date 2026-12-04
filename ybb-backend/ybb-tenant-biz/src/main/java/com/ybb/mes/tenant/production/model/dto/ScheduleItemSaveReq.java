package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 排产明细保存参数
 */
@Data
public class ScheduleItemSaveReq {

    @NotNull(message = "任务行不能为空")
    private Long taskItemId;

    @NotNull(message = "排产数量不能为空")
    private BigDecimal scheduleQty;

    private String colorName;

    private String sizeCode;

    private String remark;
}
