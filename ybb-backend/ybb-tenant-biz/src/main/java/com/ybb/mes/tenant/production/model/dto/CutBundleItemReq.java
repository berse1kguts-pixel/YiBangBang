package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 扎包明细参数（成套分包）：一个颜色 + 一个尺码 + N 件成衣
 *
 * <p>部位不再是分包维度，由商品裁片主数据展开为每扎的扎内清单。
 */
@Data
public class CutBundleItemReq {

    @NotNull(message = "请选择颜色尺码")
    private Long cutPlanSizeId;

    /** 本次分包件数（成衣件数，系统按每扎件数自动拆扎） */
    @NotNull(message = "请填写分包件数")
    @DecimalMin(value = "0.01", message = "分包件数必须大于 0")
    private BigDecimal qty;
}
