package com.ybb.mes.tenant.basicdata.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 生产任务单材料分录 (mo_task_material)
 */
@Data
@TableName("mo_task_material")
public class MoTaskMaterial implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 本地 mo_task.id */
    private Long taskId;

    /** 本地 mo_task_item.id（产品行） */
    private Long taskItemId;

    /** 金蝶材料分录内码ID */
    private String kdEntryId;

    /** 所属商品分录内码ID */
    private String parentEntryId;

    private Integer seq;

    private String materialId;

    private String materialNumber;

    private String materialName;

    private String unitName;

    /** 计划投料数 */
    private BigDecimal planQty;

    /** 材料用量（分子） */
    private BigDecimal numerator;

    /** 产品产量（分母） */
    private BigDecimal denominator;

    /** 损耗率(%) */
    private BigDecimal lossRate;

    /** 金蝶任务单分录带出的材料可用库存（sub_inv_qty） */
    private BigDecimal invQty;

    private String stockId;

    private String stockName;

    private String remark;

    private String materialCustomField;

    private LocalDateTime syncTime;
}
