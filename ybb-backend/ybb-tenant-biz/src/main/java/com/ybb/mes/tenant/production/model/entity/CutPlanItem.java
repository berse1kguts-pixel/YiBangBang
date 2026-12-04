package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪配料展开明细 (cut_plan_item)
 */
@Data
@TableName("cut_plan_item")
public class CutPlanItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long cutPlanId;

    /** 床次序号 */
    private Integer bedIndex;

    /** 行号 */
    private Integer seq;

    private String materialNumber;

    private String materialName;

    /** 金蝶物料内码（仅用于实时库存查询，不落库） */
    @TableField(exist = false)
    private String materialId;

    /** 规格型号（仅用于齐套检查展示，不落库） */
    @TableField(exist = false)
    private String model;

    private String unitName;

    /** 用料部位 */
    private String machinepos;

    /** 单件定额用量 */
    private BigDecimal unitDosage;

    /** 计划需求总量 */
    private BigDecimal reqQty;

    /** 实领/实裁用料量 */
    private BigDecimal actualQty;

    private String remark;
}
