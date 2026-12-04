package com.ybb.mes.tenant.production.model.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 班组计划分配批次（一次分配）
 */
@Data
public class TeamPlanBatchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String batchNo;
    private Long teamId;
    private String teamName;
    private LocalDate startDate;
    private LocalDate endDate;
    /** AUTO / MANUAL */
    private String assignMode;
    private Integer itemCount;
    private BigDecimal totalQty;
    private String assignedBy;
    private LocalDateTime assignedTime;
    private String remark;
    private LocalDateTime createdTime;
    /** 仅详情返回：该批次下每日分配明细 */
    private List<TeamPlanAssignVO> lines;
}
