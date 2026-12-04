package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 裁剪计划
 */
@Data
public class CutPlanVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String cutPlanNo;

    private Long scheduleId;

    private String scheduleNo;

    private String productNumber;

    private String productName;

    private Long bomId;

    private String bomNumber;

    private BigDecimal planCutQty;

    /** 累计报工件数 */
    private BigDecimal actualCutQty;

    private Long teamId;

    private String teamName;

    private LocalDate cutDate;

    /** DRAFT / CONFIRMED / CLOSED */
    private String status;

    private String remark;

    private String confirmedBy;

    private LocalDateTime confirmedTime;

    private String closedBy;

    private LocalDateTime closedTime;

    private String closeReason;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;

    /** 床次数量（列表展示用） */
    private Integer bedCount;

    private List<CutPlanBedVO> beds;

    private List<CutPlanSizeVO> sizes;

    private List<CutPlanItemVO> items;
}
