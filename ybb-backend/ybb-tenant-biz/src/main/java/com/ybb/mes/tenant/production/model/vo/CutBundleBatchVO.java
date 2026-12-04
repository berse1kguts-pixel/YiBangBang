package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 分包批次（一次分包 = 一条主记录 + 若干扎包明细）
 */
@Data
public class CutBundleBatchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String batchNo;

    private Long cutPlanId;

    private String cutPlanNo;

    private String scheduleNo;

    private Long bedId;

    private String bedNo;

    private String productNumber;

    private String productName;

    /** 批次扎数 */
    private Integer bundleCount;

    /** 批次总件数 */
    private BigDecimal totalQty;

    /** NORMAL / VOID */
    private String status;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    /** 扎包明细，仅明细接口与新建返回时填充 */
    private List<CutBundleVO> details;
}
