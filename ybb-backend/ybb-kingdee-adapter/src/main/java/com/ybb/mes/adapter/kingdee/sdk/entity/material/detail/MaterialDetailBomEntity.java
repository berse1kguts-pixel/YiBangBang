package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;

/**
 * 金蝶商品详情 - 套装信息 (bom_entity) 分录实体
 */
@Data
public class MaterialDetailBomEntity {

    /**
     * 分录 id
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 商品 id
     */
    @JSONField(name = "material_id")
    private String materialId;

    /**
     * 商品名称
     */
    @JSONField(name = "material_name")
    private String materialName;

    /**
     * 商品编码
     */
    @JSONField(name = "material_number")
    private String materialNumber;

    /**
     * 数量
     */
    @JSONField(name = "qty")
    private String qty;

    /**
     * 计量单位 id
     */
    @JSONField(name = "unit_id")
    private String unitId;

    /**
     * 计量单位名称
     */
    @JSONField(name = "unit_name")
    private String unitName;

    /**
     * 计量单位编码
     */
    @JSONField(name = "unit_number")
    private String unitNumber;

    /**
     * 单价
     */
    @JSONField(name = "price")
    private String price;

    /**
     * 参考成本
     */
    @JSONField(name = "entry_cost_price")
    private String entryCostPrice;

    /**
     * 是否赠品
     */
    @JSONField(name = "is_free")
    private Boolean isFree;

    /**
     * 是否替换
     */
    @JSONField(name = "is_replace")
    private Boolean isReplace;

    /**
     * 替换商品分录
     */
    @JSONField(name = "material_replace")
    private List<MaterialDetailMaterialReplace> materialReplace;

    /**
     * 辅助属性 1 id
     */
    @JSONField(name = "aux1_id")
    private String aux1Id;

    /**
     * 辅助属性 1 名称
     */
    @JSONField(name = "aux1_name")
    private String aux1Name;

    /**
     * 辅助属性 1 编码
     */
    @JSONField(name = "aux1_number")
    private String aux1Number;

    /**
     * 辅助属性 2 id
     */
    @JSONField(name = "aux2_id")
    private String aux2Id;

    /**
     * 辅助属性 2 名称
     */
    @JSONField(name = "aux2_name")
    private String aux2Name;

    /**
     * 辅助属性 2 编码
     */
    @JSONField(name = "aux2_number")
    private String aux2Number;

    /**
     * 辅助属性 3 id
     */
    @JSONField(name = "aux3_id")
    private String aux3Id;

    /**
     * 辅助属性 3 名称
     */
    @JSONField(name = "aux3_name")
    private String aux3Name;

    /**
     * 辅助属性 3 编码
     */
    @JSONField(name = "aux3_number")
    private String aux3Number;

    /**
     * 辅助属性 4 id
     */
    @JSONField(name = "aux4_id")
    private String aux4Id;

    /**
     * 辅助属性 4 名称
     */
    @JSONField(name = "aux4_name")
    private String aux4Name;

    /**
     * 辅助属性 4 编码
     */
    @JSONField(name = "aux4_number")
    private String aux4Number;

    /**
     * 辅助属性 5 id
     */
    @JSONField(name = "aux5_id")
    private String aux5Id;

    /**
     * 辅助属性 5 名称
     */
    @JSONField(name = "aux5_name")
    private String aux5Name;

    /**
     * 辅助属性 5 编码
     */
    @JSONField(name = "aux5_number")
    private String aux5Number;

    /**
     * 辅助属性 id
     */
    @JSONField(name = "bom_aux_id")
    private String bomAuxId;

    /**
     * 辅助属性名称
     */
    @JSONField(name = "bom_aux_name")
    private String bomAuxName;

    /**
     * 辅助属性编码
     */
    @JSONField(name = "bom_aux_number")
    private String bomAuxNumber;
}
