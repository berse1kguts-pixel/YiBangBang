package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪床次
 */
@Data
public class CutPlanBedVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String bedNo;

    private Integer layerCount;

    private BigDecimal planQty;

    /** 本床累计报工件数 */
    private BigDecimal actualQty;

    /** 工票二维码令牌 */
    private String qrToken;
}
