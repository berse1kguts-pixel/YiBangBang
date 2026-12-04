package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶商品详情 - 套装替换商品分录实体
 */
@Data
public class MaterialDetailMaterialReplace {

    /**
     * 商品 id
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 商品名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 商品编码
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 商品计量单位 id
     */
    @JSONField(name = "base_unit_id")
    private String baseUnitId;

    /**
     * 商品计量单位名称
     */
    @JSONField(name = "base_unit_name")
    private String baseUnitName;

    /**
     * 商品计量单位编码
     */
    @JSONField(name = "base_unit_number")
    private String baseUnitNumber;
}
