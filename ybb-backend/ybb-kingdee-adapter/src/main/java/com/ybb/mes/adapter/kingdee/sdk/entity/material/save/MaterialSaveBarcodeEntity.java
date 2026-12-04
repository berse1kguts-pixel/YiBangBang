package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品保存 - 商品条码分录 (BarcodeEntitySave)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSaveBarcodeEntity {

    /**
     * 分录 id，新增分录时不填，修改分录时必填
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 条形码
     */
    @JSONField(name = "barcode")
    private String barcode;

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
}
