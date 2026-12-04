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
 * 生产排产单实体（严格对齐 ps_schedule 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("ps_schedule")
public class PsSchedule implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 排产单ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户ID */
    private String tenantId;

    /** 排产单号 (如 SCH20261110001) */
    private String scheduleNo;

    /** 关联的生产任务单ID */
    private Long taskId;

    /** 关联金蝶任务单号 */
    private String taskBillNo;

    /** 排产开工日期 */
    private LocalDate planStartDate;

    /** 排产完工日期 */
    private LocalDate planEndDate;

    /** 约定交期 */
    private LocalDate deliveryDate;

    /** 状态: DRAFT-草稿, AUDITED-已审核(排产确认), IN_PROD-生产中, PAUSED-已暂停, FINISHED-已完工, CLOSED-关闭 */
    private String status;

    /** 排产总数量 */
    private BigDecimal totalPlanQty;

    /** 审核人 */
    private String auditedBy;

    /** 审核时间 */
    private LocalDateTime auditedTime;

    /** 开工操作人 */
    private String startedBy;

    /** 开工时间 */
    private LocalDateTime startedTime;

    /** 暂停操作人 */
    private String pausedBy;

    /** 暂停时间 */
    private LocalDateTime pausedTime;

    /** 恢复开工操作人 */
    private String resumedBy;

    /** 恢复开工时间 */
    private LocalDateTime resumedTime;

    /** 完工操作人 */
    private String finishedBy;

    /** 完工时间 */
    private LocalDateTime finishedTime;

    /** 关闭操作人 */
    private String closedBy;

    /** 关闭时间 */
    private LocalDateTime closedTime;

    /** 关闭原因 */
    private String closeReason;

    /** 排产备注 */
    private String remark;

    /** 创建人 */
    private String createdBy;

    /** 创建时间 */
    private LocalDateTime createdTime;

    /** 更新时间 */
    private LocalDateTime updatedTime;
}
