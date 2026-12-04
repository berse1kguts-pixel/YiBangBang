package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 生产排产明细行 (ps_schedule_item)
 */
@Data
@TableName("ps_schedule_item")
public class PsScheduleItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 关联 ps_schedule.id */
    private Long scheduleId;

    /** 关联 mo_task_item.id */
    private Long taskItemId;

    /** 商品编码 */
    private String productNumber;

    /** 商品名称 */
    private String productName;

    /** 颜色编码 */
    private String colorCode;

    /** 颜色名称 */
    private String colorName;

    /** 尺码编码 */
    private String sizeCode;

    /** 排产时锁定的 BOM ID */
    private Long lockedBomId;

    /** 锁定BOM编码快照 */
    private String bomNumber;

    /** 本行排产数量 */
    private BigDecimal scheduleQty;

    /** 已裁剪累计量 */
    private BigDecimal cutQty;

    /** 已完工/报工累计量 */
    private BigDecimal reportedQty;

    /** 已缝制累计量 */
    private BigDecimal sewnQty;

    /** 已包装累计量 */
    private BigDecimal packedQty;

    private String remark;
}
