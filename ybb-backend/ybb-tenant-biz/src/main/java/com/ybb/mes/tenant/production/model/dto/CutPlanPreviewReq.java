package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 裁剪计划配料分析参数：按床次中的颜色/尺码分别取锁定的 BOM 展开
 */
@Data
public class CutPlanPreviewReq implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择排产单")
    private Long scheduleId;

    @NotNull(message = "请选择商品")
    private String productNumber;

    /** 床次中已填写裁剪数的颜色/尺码明细 */
    private List<SizeQty> sizes;

    @Data
    public static class SizeQty implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 床次序号（从 1 开始） */
        private Integer bedIndex;

        /** 来源排产明细行，用于取该颜色/尺码锁定的 BOM */
        private Long scheduleItemId;

        private String colorName;

        private String sizeCode;

        private BigDecimal qty;
    }
}
