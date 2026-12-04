package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪报工尺码明细 (cut_report_size)
 */
@Data
@TableName("cut_report_size")
public class CutReportSize implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long reportId;

    /** 关联 cut_plan_size.id */
    private Long cutPlanSizeId;

    private String colorName;

    private String sizeCode;

    /** 本次报工件数 */
    private BigDecimal reportQty;
}
