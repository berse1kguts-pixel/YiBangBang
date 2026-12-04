package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 班组计划分配批次：一次分配（多明细行 × 多天）= 一条批次
 */
@Data
@TableName("manpower_assign_batch")
public class TeamPlanBatch implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantId;
    private String batchNo;
    private Long teamId;
    private String teamName;
    private LocalDate startDate;
    private LocalDate endDate;
    /** AUTO-自动平均排 MANUAL-手动排 */
    private String assignMode;
    private Integer itemCount;
    private BigDecimal totalQty;
    private String assignedBy;
    private LocalDateTime assignedTime;
    private String remark;
    private LocalDateTime createdTime;
}
