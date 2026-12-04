package com.ybb.mes.tenant.outsource.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 委外回收单头 (os_outsource_return)
 */
@Data
@TableName("os_outsource_return")
public class OutsourceReturn implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 回收单号（如 HS20261202001） */
    private String returnNo;

    private Long orderId;

    private String orderNo;

    private Long factoryId;

    private String factoryName;

    private LocalDateTime returnTime;

    private String returnBy;

    /** REGISTERED-已回收待检 / INSPECTED-已质检 */
    private String status;

    private BigDecimal totalQty;

    private BigDecimal inspectedQty;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
