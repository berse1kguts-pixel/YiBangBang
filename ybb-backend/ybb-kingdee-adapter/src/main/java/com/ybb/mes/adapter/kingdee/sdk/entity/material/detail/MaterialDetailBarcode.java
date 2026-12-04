package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶商品详情 - 商品条码分录实体
 */
@Data
public class MaterialDetailBarcode {

    @JSONField(name = "id")
    private String id;

    /**
     * 条形码
     */
    @JSONField(name = "barcode")
    private String barcode;

    /**
     * sku_id
     */
    @JSONField(name = "barcode_prop_aux_id")
    private String barcodePropAuxId;

    /**
     * sku_name
     */
    @JSONField(name = "barcode_prop_aux_name")
    private String barcodePropAuxName;

    /**
     * sku_number
     */
    @JSONField(name = "barcode_prop_aux_number")
    private String barcodePropAuxNumber;

    /**
     * 条码备注
     */
    @JSONField(name = "barcode_remark")
    private String barcodeRemark;

    /**
     * 条码单位 id
     */
    @JSONField(name = "barcode_unit_id")
    private String barcodeUnitId;

    /**
     * 条码单位名称
     */
    @JSONField(name = "barcode_unit_name")
    private String barcodeUnitName;

    /**
     * 条码单位编码
     */
    @JSONField(name = "barcode_unit_number")
    private String barcodeUnitNumber;
}
