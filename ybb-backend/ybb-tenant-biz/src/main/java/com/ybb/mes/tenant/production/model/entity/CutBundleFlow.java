package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 扎单流转流水 (cut_bundle_flow)，只追加不可变
 */
@Data
@TableName("cut_bundle_flow")
public class CutBundleFlow implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long bundleId;

    private String bundleNo;

    /** REPORT-工序报工, QC-质检, VOID-作废 */
    private String action;

    private Long routingId;

    private Long routingStepId;

    private Integer stepSeq;

    private String stepCode;

    private String stepName;

    private Long teamId;

    private String teamName;

    private BigDecimal qty;

    private BigDecimal qualifiedQty;

    private BigDecimal defectQty;

    private Long reportId;

    private String operatorId;

    private String operatorName;

    /** PC-电脑扫码枪, QR-扫码 */
    private String source;

    private LocalDateTime occurredTime;

    private String remark;
}
