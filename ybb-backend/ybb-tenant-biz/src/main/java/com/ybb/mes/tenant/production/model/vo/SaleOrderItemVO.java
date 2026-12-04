package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 金蝶销售订单商品分录
 */
@Data
public class SaleOrderItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String materialNumber;

    private String materialName;

    private String materialModel;

    private String colorText;

    private String sizeText;

    private BigDecimal qty;

    private BigDecimal settleQty;

    private String unitName;

    private BigDecimal price;

    private BigDecimal amount;

    private String stockName;

    private LocalDate deliveryDate;

    private String remark;
}
