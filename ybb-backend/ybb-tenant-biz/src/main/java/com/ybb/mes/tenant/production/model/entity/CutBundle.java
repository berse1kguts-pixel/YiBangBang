package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 裁片扎包 (cut_bundle)
 */
@Data
@TableName("cut_bundle")
public class CutBundle implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 扎包号 */
    private String bundleNo;

    private Long cutPlanId;

    private String cutPlanNo;

    /** 所属分包批次 cut_bundle_batch.id */
    private Long batchId;

    private Long bedId;

    private String bedNo;

    private Long cutPlanSizeId;

    private String productNumber;

    private String productName;

    private String colorName;

    private String sizeCode;

    /** 本扎成衣件数 N */
    private BigDecimal qty;

    /** WAIT_ISSUE-待发扎, ISSUED-已发扎, IN_PROGRESS-在制, FINISHED-已完工, VOID-已作废 */
    private String status;

    /** 当前工序快照 */
    private Integer currentStepSeq;
    private String currentStepCode;
    private String currentStepName;

    /** 当前班组快照 */
    private Long teamId;
    private String teamName;

    private String issuedBy;
    private java.time.LocalDateTime issuedTime;
    private java.time.LocalDateTime finishedTime;
    private String qrToken;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
