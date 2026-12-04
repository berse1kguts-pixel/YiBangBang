package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 班组计划列表行：一个班组的一个生产单，展开后为该单下各颜色尺码明细
 */
@Data
public class TeamPlanTeamViewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long teamId;
    private String teamName;
    private Long scheduleId;
    private String scheduleNo;
    private String productNumber;
    private String productName;
    /** 该生产单计划总数（各颜色尺码合计） */
    private BigDecimal planQty;
    /** 交期 */
    private LocalDate deliveryDate;
    /** 已分配合计（各颜色尺码合计） */
    private BigDecimal totalQty;
    /** key = yyyy-MM-dd，value = 该生产单当天分配合计 */
    private Map<String, BigDecimal> dailyQty;
    /** 展开行：颜色尺码明细 */
    private List<TeamPlanTeamViewItemVO> items;
    /** 所有分配明细（供查看抽屉） */
    private List<TeamPlanAssignVO> assignments;
}
