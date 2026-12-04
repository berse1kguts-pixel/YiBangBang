package com.ybb.mes.tenant.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 质检方案主表
 */
@Data
@TableName("md_qc_plan")
public class QcPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 方案编码（如 PLAN202611001） */
    private String planCode;

    /** 方案名称 */
    private String planName;

    /** 适用类型：CATEGORY / STYLE / PROCESS */
    private String planType;

    /** 关联目标ID：品类ID / 款号ID / 工序ID */
    private Long targetId;

    /** 关联目标名称（冗余存储以便快速检索展示） */
    private String targetName;

    /** 检验阶段：FABRIC / SEWING / PACK / OUTSOURCE（在哪个环节检） */
    private String inspectStage;

    /** 检验类型（时机）：FIRST_ARTICLE / PATROL / FINAL / INCOMING（首件/巡回/末件/进料） */
    private String inspectType;

    /** 抽检方式：FULL / PERCENT / AQL / FIXED_QTY */
    private String sampleType;

    /** 抽检比例（%） */
    private BigDecimal sampleRate;

    /** 固定抽检件数 */
    private Integer fixedSampleQty;

    /** AQL 判定标准：AQL_1_5 / AQL_2_5 / AQL_4_0 */
    private String aqlStandard;

    /** 状态：1-启用 0-停用 */
    private Integer status;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private String updatedBy;

    private LocalDateTime updatedTime;

    private Integer isDeleted;
}
