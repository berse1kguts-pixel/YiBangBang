package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 金蝶商品/物料即时库存行（/jdy/v2/inv/inv_inventory_ims）
 */
@Data
public class MaterialStockVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String materialId;

    private String materialNumber;

    private String materialName;

    private String stockId;

    private String stockName;

    private String batchNo;

    private String unitName;

    /** 即时库存数量 */
    private BigDecimal qty;

    /** 可用库存数量 */
    private BigDecimal validQty;
}
