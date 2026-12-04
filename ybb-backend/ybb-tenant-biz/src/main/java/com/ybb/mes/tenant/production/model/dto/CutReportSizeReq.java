package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 裁剪报工尺码明细参数
 */
@Data
public class CutReportSizeReq {

    @NotNull(message = "缺少尺码明细")
    private Long cutPlanSizeId;

    @NotNull(message = "请填写报工数量")
    private BigDecimal reportQty;
}
