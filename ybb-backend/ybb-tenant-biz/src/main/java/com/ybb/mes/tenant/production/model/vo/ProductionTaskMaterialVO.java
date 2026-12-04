package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 生产任务单材料分录
 */
@Data
public class ProductionTaskMaterialVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Integer seq;

    /** 物料金蝶内码ID（用于查询即时库存） */
    private String materialId;

    private String materialNumber;

    private String materialName;

    private String unitName;

    private BigDecimal planQty;

    private BigDecimal numerator;

    private BigDecimal denominator;

    private BigDecimal lossRate;

    private String stockName;

    /** 任务单分录带出的可用库存（金蝶 sub_inv_qty） */
    private BigDecimal kdInvQty;

    /** 即时库存合计（金蝶 inv_inventory_ims.qty） */
    private BigDecimal stockQty;

    /** 可用库存合计（金蝶 inv_inventory_ims.valid_qty） */
    private BigDecimal validStockQty;

    /** 分仓库存明细，供前端悬浮查看 */
    private List<MaterialStockVO> stockRows;

    private String remark;
}
