package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 生产任务单商品行
 */
@Data
public class ProductionTaskItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Integer seq;

    private String productId;

    private String productNumber;

    private String productName;

    private String unitName;

    private BigDecimal planQty;

    private BigDecimal scheduledQty;

    /** 可排数量 = 计划数量 - 已排数量 */
    private BigDecimal remainingQty;

    private String colorText;

    private String sizeText;

    private LocalDate planStartDate;

    private LocalDate planEndDate;

    private String bomNumber;

    private String remark;

    /** 材料分录数量 */
    private Integer materialCount;

    /** 材料分录明细 */
    private List<ProductionTaskMaterialVO> materials;
}
