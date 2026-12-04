package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 裁剪尺码明细保存参数
 */
@Data
public class CutPlanSizeSaveReq {

    /** 来源排产明细行 */
    @NotNull(message = "请选择来源排产明细")
    private Long scheduleItemId;

    @NotNull(message = "请填写计划裁剪数")
    private BigDecimal planQty;
}
