package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 裁片扎包：颜色 + 尺码 + N 件成衣
 */
@Data
public class CutBundleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String bundleNo;

    private Long cutPlanId;

    private String cutPlanNo;

    private Long bedId;

    private String bedNo;

    private Long cutPlanSizeId;

    private String productNumber;

    private String productName;

    private String colorName;

    private String sizeCode;

    /** 本扎成衣件数 N */
    private BigDecimal qty;

    /** NORMAL / VOID */
    private String status;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;
}
