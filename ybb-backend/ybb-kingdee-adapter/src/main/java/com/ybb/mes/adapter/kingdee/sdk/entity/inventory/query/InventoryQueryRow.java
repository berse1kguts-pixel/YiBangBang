package com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 金蝶库存明细分录行（官方 /jdy/v2/inv/inv_inventory_ims 规范，与 BomQueryRow 同构）
 */
@Data
public class InventoryQueryRow {

    /** 商品内码 ID */
    @JSONField(name = "material_id")
    private String materialId;

    /** 商品编码 */
    @JSONField(name = "material_number")
    private String materialNumber;

    /** 商品名称 */
    @JSONField(name = "material_name")
    private String materialName;

    /** 规格型号 */
    @JSONField(name = "material_model")
    private String materialModel;

    /** 仓库 ID */
    @JSONField(name = "stock_id")
    private String stockId;

    /** 仓库编码 */
    @JSONField(name = "stock_number")
    private String stockNumber;

    /** 仓库名称 */
    @JSONField(name = "stockid_name")
    private String stockName;

    /** 仓位 ID */
    @JSONField(name = "sp_id")
    private String spId;

    /** 仓位名称 */
    @JSONField(name = "sp_name")
    private String spName;

    /** 辅助属性 ID */
    @JSONField(name = "aux_prop_id")
    private String auxPropId;

    /** 辅助属性名称 */
    @JSONField(name = "aux_prop_name")
    private String auxPropName;

    /** 基本单位 ID */
    @JSONField(name = "base_unit_id")
    private String baseUnitId;

    /** 基本单位名称 */
    @JSONField(name = "base_unit_name")
    private String baseUnitName;

    /** 批次号 */
    @JSONField(name = "batch_no")
    private String batchNo;

    /** 即时库存数量 (基本单位) */
    @JSONField(name = "qty")
    private BigDecimal qty;

    /** 可用库存数量 (基本单位) */
    @JSONField(name = "valid_qty")
    private BigDecimal validQty;

    /** 辅助单位即时库存 */
    @JSONField(name = "aux_qty")
    private BigDecimal auxQty;

    /** 辅助单位可用库存 */
    @JSONField(name = "valid_aux_qty")
    private BigDecimal validAuxQty;
}
