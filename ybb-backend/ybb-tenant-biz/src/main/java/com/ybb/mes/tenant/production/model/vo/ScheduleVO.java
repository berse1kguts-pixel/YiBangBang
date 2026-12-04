package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 生产排产单
 */
@Data
public class ScheduleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String scheduleNo;

    private Long taskId;

    private String taskBillNo;

    private LocalDate planStartDate;

    private LocalDate planEndDate;

    private LocalDate deliveryDate;

    /** DRAFT / AUDITED / IN_PROD / PAUSED / FINISHED / CLOSED */
    private String status;

    private BigDecimal totalPlanQty;

    private BigDecimal auditedQty;

    private String auditedBy;

    private LocalDateTime auditedTime;

    private String startedBy;

    private LocalDateTime startedTime;

    private String pausedBy;

    private LocalDateTime pausedTime;

    private String resumedBy;

    private LocalDateTime resumedTime;

    private String finishedBy;

    private LocalDateTime finishedTime;

    private String closedBy;

    private LocalDateTime closedTime;

    private String closeReason;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;

    /** 关联任务单总数量（展示用） */
    private BigDecimal taskTotalQty;

    /** 商品摘要 */
    private String productSummary;

    /** 成品完成件数（末道工序完成=FINISHED 扎包 qty 之和，实时计算） */
    private BigDecimal finishedQty;

    /** 成品进度百分比（finishedQty / totalPlanQty * 100，保留1位） */
    private BigDecimal progressPercent;

    /** 工段进度（裁剪/缝制/包装），与工段明细抽屉同口径 */
    private List<SectionSummary> sectionProgresses;

    /** 委外状态：NOT_STARTED / IN_PROGRESS / DONE */
    private String outsourceStatus;

    /** 委外发出件数 */
    private BigDecimal outsourceDispatchQty;

    /** 委外已回收件数 */
    private BigDecimal outsourceReturnQty;

    /** 委外进度百分比（回收 / 发出，保留1位） */
    private BigDecimal outsourceProgressPercent;

    /** 追加备注条数 */
    private Integer remarkCount;

    private List<ScheduleItemVO> items;

    /** 排产列表页工段进度摘要 */
    @Data
    public static class SectionSummary implements Serializable {

        private static final long serialVersionUID = 1L;

        /** CUT / SEW / PACK */
        private String sectionCode;

        private String sectionName;

        /** 工段完成件数 */
        private BigDecimal finishedQty;

        /** 工段应报数量 */
        private BigDecimal sectionQty;

        private BigDecimal progressPercent;

        private Boolean done;
    }
}
