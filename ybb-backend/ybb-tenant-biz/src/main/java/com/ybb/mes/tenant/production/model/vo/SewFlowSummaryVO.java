package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 流转台账按扎聚合：一个扎号一条，展示最新动作与最新工序
 */
@Data
public class SewFlowSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long bundleId;
    private String bundleNo;
    private String productName;
    private String colorName;
    private String sizeCode;
    private BigDecimal qty;

    /** 最新一条流水的动作与文案 */
    private String lastAction;
    private String lastActionLabel;
    /** 最新一条流水的工序 */
    private String lastStepName;
    private String lastStepCode;
    private String lastOperatorName;
    private LocalDateTime lastOccurredTime;

    /** 该扎流转流水总条数 */
    private Integer flowCount;

    /** 扎当前状态 */
    private String status;
}
