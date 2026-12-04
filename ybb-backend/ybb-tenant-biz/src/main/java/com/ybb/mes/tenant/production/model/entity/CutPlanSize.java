package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪尺码明细 (cut_plan_size)
 */
@Data
@TableName("cut_plan_size")
public class CutPlanSize implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long cutPlanId;

    /** 关联 cut_plan_bed.id */
    private Long bedId;

    /** 床次序号（按床次汇总配料用，不落库） */
    @TableField(exist = false)
    private Integer bedIndex;

    /** 来源排产明细 ps_schedule_item.id */
    private Long scheduleItemId;

    private String productNumber;

    private String productName;

    /** 颜色编码（任务行仅有文本，落库时与颜色名称一致） */
    private String colorCode;

    private String colorName;

    private String sizeCode;

    /** 来源排产行排产数量快照 */
    private BigDecimal scheduleQty;

    /** 计划裁剪数 */
    private BigDecimal planQty;

    /** 实裁数 */
    private BigDecimal actualQty;
}
