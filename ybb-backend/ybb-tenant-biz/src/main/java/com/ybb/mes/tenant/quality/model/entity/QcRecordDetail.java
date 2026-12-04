package com.ybb.mes.tenant.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 质检检验不良明细与凭证表
 */
@Data
@TableName("qc_record_detail")
public class QcRecordDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long recordId;

    private Long qcItemId;

    private String itemCode;

    private String itemName;

    /** 缺陷等级 */
    private String grade;

    /** 该缺陷发生件数/频次 */
    private Integer defectQty;

    /** 不良原因分析 */
    private String defectReason;

    /** 现场照片URL列表（JSON数组） */
    private String photoUrls;

    /** 返工状态：NONE / PENDING / RESOLVED */
    private String reworkStatus;

    private LocalDateTime createdTime;

    private Integer isDeleted;
}
