package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 扎单流转流水（台账/追溯）
 */
@Data
public class SewFlowVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long bundleId;
    private String bundleNo;
    private String action;
    private String actionLabel;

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
    private String operatorName;
    private String source;
    private LocalDateTime occurredTime;
    private String remark;
}
