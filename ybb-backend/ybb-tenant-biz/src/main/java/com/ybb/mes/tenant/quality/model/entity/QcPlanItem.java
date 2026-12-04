package com.ybb.mes.tenant.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 质检方案检测项明细表
 */
@Data
@TableName("md_qc_plan_item")
public class QcPlanItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long planId;

    /** 关联基础质检项ID */
    private Long qcItemId;

    private String itemCode;

    private String itemName;

    /** 缺陷等级：CRITICAL / MAJOR / MINOR */
    private String grade;

    /** 检验方式：VISUAL / MEASURE / TOUCH / TEST */
    private String inspectMethod;

    /** 判定标准与公差要求 */
    private String standardDesc;

    /** 最大允许不良件数（Ac） */
    private Integer allowDefectQty;

    private Integer sortOrder;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;

    private Integer isDeleted;
}
