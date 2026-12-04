package com.ybb.mes.tenant.outsource.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 委外加工扎包登记 (os_bundle_dispatch)
 */
@Data
@TableName("os_bundle_dispatch")
public class OutsourceDispatch implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 委外单头ID(os_outsource_order.id) */
    private Long orderId;

    /** 明细号（如 WJ20261202001-01） */
    private String dispatchNo;

    /** 同一次发出的批次号（多扎共用，等于首行委外单号） */
    private String batchNo;

    private Long bundleId;

    private String bundleNo;

    private Long factoryId;

    private String factoryName;

    /** 委外类型：SEWING/PRINTING/EMBROIDERY/WASHING/PLEATING/BEADING/OTHER */
    private String outsourceType;

    /** 外协加工工序/工艺 */
    private String processName;

    /** 工艺要求/加工说明 */
    private String processRequire;

    /** 工厂联系人快照 */
    private String contactPerson;

    /** 工厂联系电话快照 */
    private String contactPhone;

    /** 优先级：NORMAL / URGENT */
    private String priority;

    private String productNumber;

    private String productName;

    private String colorName;

    private String sizeCode;

    /** 发出件数 */
    private BigDecimal qty;

    /** 已回收件数 */
    private BigDecimal returnedQty;

    private LocalDateTime sendTime;

    private LocalDate expectReturnTime;

    private LocalDateTime actualReturnTime;

    private BigDecimal returnQty;

    /**
     * DRAFT-待发出 / SENT-已发出 / PARTIAL_RETURNED-部分回收 / RETURNED-已回收待检 /
     * INSPECTED-已检合格 / REWORK-返工 / SCRAPPED-报废 / CLOSED-已结束 / CANCELLED-已取消
     */
    private String status;

    /** 发出前扎包状态（回厂合格后恢复，继续扫码流转） */
    private String prevStatus;

    private Long qcRecordId;

    private String qcResult;

    /** 预留：金蝶委外单号 */
    private String kdBillNo;

    /** 预留：NONE / PENDING / SUCCESS / FAILED */
    private String kdSyncStatus;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
