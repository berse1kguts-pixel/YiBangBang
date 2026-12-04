package com.ybb.mes.tenant.production.model.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 班组计划分配明细（某明细行在某班组某天的分配件数）
 */
@Data
public class TeamPlanAssignVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;
    private String batchNo;
    private Long scheduleId;
    private String scheduleNo;
    private Long scheduleItemId;
    private String productNumber;
    private String productName;
    private String colorName;
    private String sizeCode;
    private Long teamId;
    private String teamName;
    private LocalDate workDate;
    private BigDecimal assignedQty;
    private String assignedBy;
    private LocalDateTime assignedTime;
}
