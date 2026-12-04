package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 裁剪计划主表 (cut_plan)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("cut_plan")
public class CutPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 裁剪单号 (如 CUT20261117001) */
    private String cutPlanNo;

    /** 关联排产单ID */
    private Long scheduleId;

    /** 关联排产单号 */
    private String scheduleNo;

    /** 商品编码 */
    private String productNumber;

    /** 商品名称 */
    private String productName;

    /** 展开配料所用的 BOM ID */
    private Long bomId;

    /** 锁定BOM编码快照 */
    private String bomNumber;

    /** 计划裁剪总件数 */
    private BigDecimal planCutQty;

    /** 实际裁剪完成总件数 */
    private BigDecimal actualCutQty;

    /** 裁剪班组ID */
    private Long teamId;

    /** 裁剪班组名称快照 */
    private String teamName;

    /** 计划裁剪日期 */
    private LocalDate cutDate;

    /** 状态: DRAFT-草稿, CONFIRMED-已下达, CLOSED-已关闭 */
    private String status;

    private String remark;

    private String confirmedBy;

    private LocalDateTime confirmedTime;

    private String closedBy;

    private LocalDateTime closedTime;

    private String closeReason;

    private String updatedBy;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
