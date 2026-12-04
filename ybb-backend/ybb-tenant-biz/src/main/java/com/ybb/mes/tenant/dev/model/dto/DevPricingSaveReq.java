package com.ybb.mes.tenant.dev.model.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 成本核价单保存入参
 *
 * <p>面料 / 辅料成本小计由后端依据明细逐行计算，不信任前端传来的汇总值。
 */
@Data
public class DevPricingSaveReq {

    private Long projectId;

    /** 面料 BOM 明细 */
    private List<BomItem> fabricBom;

    /** 辅料 BOM 明细 */
    private List<BomItem> accessoryBom;

    /** 款式颜色列表 */
    private List<String> styleColors;

    /** 款式尺码列表 */
    private List<String> styleSizes;

    private BigDecimal processingFee;

    private BigDecimal patternFee;

    private BigDecimal logisticsFee;

    private BigDecimal otherFee;

    /** 建议出厂 / 销售价 */
    private BigDecimal suggestSellingPrice;

    /** DRAFT / CONFIRMED */
    private String status;

    @Data
    public static class BomItem {
        /** 物料编码 */
        private String materialCode;
        /** 物料名称 */
        private String materialName;
        /** 单价 */
        private BigDecimal unitPrice;
        /** 单件用量 */
        private BigDecimal usageQty;
        /** 小计 = 单价 × 用量（后端计算并回写） */
        private BigDecimal subtotal;
    }
}
