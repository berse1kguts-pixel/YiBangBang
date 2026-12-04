package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 裁剪床次 (cut_plan_bed)
 */
@Data
@TableName("cut_plan_bed")
public class CutPlanBed implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 关联 cut_plan.id */
    private Long cutPlanId;

    /** 床号 */
    private String bedNo;

    /** 拉布层数 */
    private Integer layerCount;

    /** 本床计划裁剪件数 */
    private BigDecimal planQty;

    /** 本床累计报工件数 */
    private BigDecimal actualQty;

    private String remark;

    /** 床次工票二维码令牌 */
    private String qrToken;

    private LocalDateTime createdTime;
}
