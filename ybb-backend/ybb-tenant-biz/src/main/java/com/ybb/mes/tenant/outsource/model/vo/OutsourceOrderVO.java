package com.ybb.mes.tenant.outsource.model.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 委外单列表行。
 */
@Data
public class OutsourceOrderVO {

    private Long id;

    private String orderNo;

    private Long factoryId;

    private String factoryName;

    private String outsourceType;

    private String processName;

    private String processRequire;

    private String contactPerson;

    private String contactPhone;

    private String priority;

    private LocalDate expectReturnTime;

    private LocalDateTime sendTime;

    private String sendBy;

    /** DRAFT/OUTSOURCING/PARTIAL_RETURNED/RETURNED/INSPECTED/REWORK/SCRAPPED/CLOSED/CANCELLED */
    private String status;

    private BigDecimal totalQty;

    private BigDecimal returnedQty;

    private BigDecimal inspectedQty;

    /** 质检汇总：PASS / REWORK / SCRAP */
    private String qcResult;

    private LocalDateTime lastReturnTime;

    /** 明细扎数 */
    private Integer bundleCount;

    /** 已回收扎数 */
    private Integer returnedBundleCount;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;
}
