package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 生产任务单（金蝶快照 + 接受状态）
 */
@Data
public class ProductionTaskVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String kdId;

    private String billNo;

    private LocalDate billDate;

    private LocalDate planStartDate;

    private LocalDate planEndDate;

    /** A-新增 Z-未审核 C-已审核 */
    private String billStatus;

    /** C-未完工 S-已完工 H-手动完工 */
    private String billCloseState;

    /** 领料状态：1-未领料 2-部分领料 3-完全领料 4-超额领料 */
    private String pickStatus;

    /** 入库状态：A-未入库 Z-部分入库 C-完全入库（金蝶 realiostatus） */
    private String realIoStatus;

    private String deptName;

    private String plannerName;

    private String auditorName;

    private String remark;

    /** PENDING / ACCEPTED / REJECTED / CLOSED */
    private String acceptStatus;

    private String acceptedBy;

    private LocalDateTime acceptedTime;

    private String rejectReason;

    private String closedBy;

    private LocalDateTime closedTime;

    private String closeReason;

    private LocalDateTime kdModifyTime;

    private LocalDateTime syncTime;

    private Integer kdDeleted;

    private Integer itemCount;

    private BigDecimal totalQty;

    private BigDecimal scheduledQty;

    /** 排产进度：NONE-未排 PARTIAL-部分排产 ALL-已排完 */
    private String scheduleProgress;

    /** 商品摘要，如「SP0001 男士衬衫 等 2 项」 */
    private String productSummary;

    /** 商品编码（多商品时用逗号分隔），用于任务列表独立展示 */
    private String productCodes;

    /** 关联金蝶销售订单号 */
    private String saleOrderNo;

    /** 关联金蝶销售订单内码ID */
    private String saleOrderKdId;

    /** 已生成的排产单（最新一张未关闭） */
    private Long scheduleId;

    private String scheduleNo;

    private String scheduleStatus;

    /** 未完成排产单数量（草稿/已审核/生产中） */
    private Integer activeScheduleCount;

    /** 已完工排产单数量 */
    private Integer finishedScheduleCount;

    private List<ProductionTaskItemVO> items;
}
