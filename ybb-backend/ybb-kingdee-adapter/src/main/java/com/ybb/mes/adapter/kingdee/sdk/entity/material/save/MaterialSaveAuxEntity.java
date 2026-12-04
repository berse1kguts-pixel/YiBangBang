package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品保存 - 辅助属性分录 (Auxentity)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSaveAuxEntity {

    /**
     * 分录 id，新增分录时不填，修改分录时必填
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 辅助属性 id (传递则更新)
     */
    @JSONField(name = "sku_id")
    private String skuId;

    /**
     * SKU 编码
     */
    @JSONField(name = "sku_number")
    private String skuNumber;

    /**
     * 辅助属性是否启用，默认 false
     */
    @JSONField(name = "aux_enable")
    private String auxEnable;

    /**
     * 辅助属性名称连接，使用 / 分隔每个属性
     */
    @JSONField(name = "aux_combination_name")
    private String auxCombinationName;

    /**
     * 多个辅助属性 id 连接串，使用英文逗号隔开
     */
    @JSONField(name = "concat_type_id")
    private String concatTypeId;

    /**
     * 辅助属性类型 1
     */
    @JSONField(name = "aux_type_id1")
    private String auxTypeId1;

    /**
     * 辅助属性类型 2
     */
    @JSONField(name = "aux_type_id2")
    private String auxTypeId2;

    /**
     * 辅助属性类型 3
     */
    @JSONField(name = "aux_type_id3")
    private String auxTypeId3;

    /**
     * 辅助属性类型 4
     */
    @JSONField(name = "aux_type_id4")
    private String auxTypeId4;

    /**
     * 辅助属性类型 5
     */
    @JSONField(name = "aux_type_id5")
    private String auxTypeId5;

    /**
     * 辅助属性 1
     */
    @JSONField(name = "aux_id1")
    private String auxId1;

    /**
     * 辅助属性 2
     */
    @JSONField(name = "aux_id2")
    private String auxId2;

    /**
     * 辅助属性 3
     */
    @JSONField(name = "aux_id3")
    private String auxId3;

    /**
     * 辅助属性 4
     */
    @JSONField(name = "aux_id4")
    private String auxId4;

    /**
     * 辅助属性 5
     */
    @JSONField(name = "aux_id5")
    private String auxId5;

    /**
     * 辅助属性 1 名称
     */
    @JSONField(name = "aux1_name")
    private String aux1Name;

    /**
     * 辅助属性 2 名称
     */
    @JSONField(name = "aux2_name")
    private String aux2Name;

    /**
     * 辅助属性 3 名称
     */
    @JSONField(name = "aux3_name")
    private String aux3Name;

    /**
     * 辅助属性 4 名称
     */
    @JSONField(name = "aux4_name")
    private String aux4Name;

    /**
     * 辅助属性 5 名称
     */
    @JSONField(name = "aux5_name")
    private String aux5Name;

    /**
     * 辅助属性主图
     */
    @JSONField(name = "picture_url")
    private String pictureUrl;
}
