package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 床次工票（二维码扫描后展示的裁剪任务）
 */
@Data
public class CutBedTicketVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long cutPlanId;

    private String cutPlanNo;

    private String scheduleNo;

    private String productNumber;

    private String productName;

    private String teamName;

    private LocalDate cutDate;

    /** DRAFT / CONFIRMED / CLOSED */
    private String status;

    /** 是否可报工：仅已下达且未报满 */
    private boolean reportable;

    private Long bedId;

    private String bedNo;

    private Integer layerCount;

    private BigDecimal planQty;

    private BigDecimal actualQty;

    /** 床次工票二维码令牌 */
    private String qrToken;

    private List<CutBedTicketSizeVO> sizes;
}
