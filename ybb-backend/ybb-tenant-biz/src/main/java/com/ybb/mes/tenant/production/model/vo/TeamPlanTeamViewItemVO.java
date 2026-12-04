package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 班组计划列表展开行：一个生产单下的一个颜色尺码明细行
 */
@Data
public class TeamPlanTeamViewItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long teamId;
    private String teamName;
    private Long scheduleId;
    private Long scheduleItemId;
    private String productNumber;
    private String productName;
    private String colorName;
    private String sizeCode;
    /** 该颜色尺码的计划数 */
    private BigDecimal planQty;
    /** 该颜色尺码已分配合计 */
    private BigDecimal totalQty;
    /** 交期 */
    private LocalDate deliveryDate;
    /** key = yyyy-MM-dd */
    private Map<String, BigDecimal> dailyQty;
    /** 逐日分配明细（含记录ID，供删除） */
    private List<TeamPlanAssignVO> assignments;
}
