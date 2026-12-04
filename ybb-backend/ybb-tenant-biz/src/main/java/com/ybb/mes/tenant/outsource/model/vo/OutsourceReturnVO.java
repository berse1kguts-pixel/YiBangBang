package com.ybb.mes.tenant.outsource.model.vo;

import com.ybb.mes.tenant.outsource.model.entity.OutsourceReturnItem;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 委外回收单（列表 / 详情共用）。
 */
@Data
public class OutsourceReturnVO {

    private Long id;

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

    /** 明细扎数 */
    private Integer itemCount;

    /** 详情时返回 */
    private List<OutsourceReturnItem> items;
}
