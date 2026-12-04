package com.ybb.mes.tenant.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 质检台账/检验记录主表
 */
@Data
@TableName("qc_record")
public class QcRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 检验单号 */
    private String recordNo;

    private Long planId;

    /** 方案名称快照 */
    private String planName;

    private Long taskId;

    /** 工单号 */
    private String taskNo;

    /** 款号 */
    private String productStyleNo;

    /** 款名 */
    private String productName;

    /** 裁床床次号 */
    private String bedNo;

    /** 扎号 */
    private String bundleNo;

    private Long routingStepId;

    private String stepName;

    /** 检验阶段：FABRIC / SEWING / PACK / OUTSOURCE（由方案 inspect_stage 带出） */
    private String inspectType;

    /** 检验类型（时机）快照：由方案 inspect_type 覆盖写入，不接受前端手选 */
    private String planInspectType;

    /** 报检总批次件数 */
    private Integer totalBatchQty;

    /** 实际抽检件数 */
    private Integer sampleQty;

    /** 合格件数 */
    private Integer qualifiedQty;

    /** 不良件数 */
    private Integer defectQty;

    /** 不良率（%） */
    private BigDecimal defectRate;

    /** 检验结果：PASS / REWORK / SCRAP / PENDING */
    private String inspectResult;

    private Long inspectorId;

    private String inspectorName;

    private LocalDateTime inspectTime;

    /** 处理意见/返修要求 */
    private String disposition;

    private String remark;

    /** AI质检状态: NONE / PENDING / PROCESSING / SUCCESS / FAILED */
    private String aiStatus;

    /** AI质检原始结构化结果(JSON) */
    private String aiResultJson;

    /** AI质检重试次数（最多3次） */
    private Integer aiRetryCount;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;

    private Integer isDeleted;
}
