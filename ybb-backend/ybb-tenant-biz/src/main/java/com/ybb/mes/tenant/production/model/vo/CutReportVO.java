package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 裁剪报工单
 */
@Data
public class CutReportVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String reportNo;

    /** 报工类型: CUTTING-裁剪报工, SEWING-缝制扫码报工 */
    private String reportType;

    /** 缝制报工：扎号/工序/工价 */
    private String bundleNo;
    private String stepCode;
    private String stepName;
    private BigDecimal piecePrice;
    private BigDecimal wageAmount;
    private String workerId;

    private Long cutPlanId;

    private String cutPlanNo;

    private Long bedId;

    private String bedNo;

    private Long teamId;

    private String teamName;

    private String productNumber;

    private String productName;

    /** 颜色：缝制=该扎颜色；裁剪=本单所有尺码明细颜色去重合并（如 红色/藏青） */
    private String colorName;

    /** 尺码：缝制=该扎尺码；裁剪=本单所有尺码明细尺码去重合并（如 S/M/L） */
    private String sizeCode;

    private BigDecimal totalQty;

    /** PC / QR */
    private String source;

    private String reportUser;

    private LocalDateTime reportTime;

    private String remark;

    private LocalDateTime createdTime;

    private List<CutReportSizeVO> sizes;
}
