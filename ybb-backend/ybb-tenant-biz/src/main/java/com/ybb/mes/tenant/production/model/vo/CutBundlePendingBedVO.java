package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 待分包床次：已报工但仍有裁片未分包的裁剪床次
 */
@Data
public class CutBundlePendingBedVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long bedId;

    private Long cutPlanId;

    private String cutPlanNo;

    private String scheduleNo;

    private String productNumber;

    private String productName;

    private String teamName;

    private LocalDate cutDate;

    private String bedNo;

    private Integer layerCount;

    /** 本床计划裁剪件数 */
    private BigDecimal planQty;

    /** 本床累计报工件数 */
    private BigDecimal reportedQty;

    /** 本床已分包件数 */
    private BigDecimal bundledQty;

    /** 本床待分包件数 */
    private BigDecimal remainingQty;

    /** 本床已生成扎包数 */
    private Integer bundleCount;
}
