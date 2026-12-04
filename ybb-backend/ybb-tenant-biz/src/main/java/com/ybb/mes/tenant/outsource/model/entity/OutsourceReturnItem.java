package com.ybb.mes.tenant.outsource.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 委外回收单明细 (os_outsource_return_item)
 */
@Data
@TableName("os_outsource_return_item")
public class OutsourceReturnItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long returnId;

    /** 委外单明细ID(os_bundle_dispatch.id) */
    private Long dispatchId;

    private Long bundleId;

    private String bundleNo;

    private String productNumber;

    private String productName;

    private String colorName;

    private String sizeCode;

    private BigDecimal returnQty;

    private Integer defectQty;

    /** PASS / REWORK / SCRAP */
    private String inspectResult;

    private Long qcRecordId;

    private String disposition;

    private String remark;

    private LocalDateTime createdTime;
}
