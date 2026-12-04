package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 金蝶销售订单明细记录（列表定位 + 详情接口组装）
 */
@Data
public class SaleOrderVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;

    /** 销售订单号 */
    private String billNo;

    private LocalDate billDate;

    private String customerName;

    private String deptName;

    private String empName;

    /** A-新增 Z-未审核 C-已审核 */
    private String billStatus;

    /** C-未关闭 S-已关闭 */
    private String billCloseState;

    private String remark;

    private BigDecimal totalAmount;

    private List<SaleOrderItemVO> items;
}
