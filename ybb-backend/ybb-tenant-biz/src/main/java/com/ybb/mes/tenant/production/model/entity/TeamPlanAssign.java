package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 班组计划分配明细：排产明细行(颜色/尺码) × 班组 × 日期。
 * 同一明细行对不同班组各自独立，互不占用数量。
 */
@Data
@TableName("manpower_assign")
public class TeamPlanAssign implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tenantId;
    private Long batchId;
    private String batchNo;
    private Long scheduleId;
    private Long scheduleItemId;
    private String productNumber;
    private String colorName;
    private String sizeCode;
    private Long teamId;
    private String teamName;
    private LocalDate workDate;
    @TableField("worker_name")
    private String workerName;
    private BigDecimal assignedQty;
    private String assignedBy;
    private LocalDateTime assignedTime;
    private LocalDateTime createdTime;
}
