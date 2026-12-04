package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品保存 - 套装信息分录 (Bomentity)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSaveBomEntity {

    /**
     * 分录 id，新增分录时不填，修改分录时必填
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 套装商品 id (必填)
     */
    @JSONField(name = "material_id")
    private String materialId;

    /**
     * 数量 (必填)
     */
    @JSONField(name = "qty")
    private String qty;

    /**
     * 套装单位 id (必填)
     */
    @JSONField(name = "unit_id")
    private String unitId;

    /**
     * 辅助属性 id
     */
    @JSONField(name = "aux_id")
    private String auxId;

    /**
     * 辅助属性 1 id
     */
    @JSONField(name = "aux_id1")
    private String auxId1;

    /**
     * 辅助属性 2 id
     */
    @JSONField(name = "aux_id2")
    private String auxId2;

    /**
     * 辅助属性 3 id
     */
    @JSONField(name = "aux_id3")
    private String auxId3;

    /**
     * 辅助属性 4 id
     */
    @JSONField(name = "aux_id4")
    private String auxId4;

    /**
     * 辅助属性 5 id
     */
    @JSONField(name = "aux_id5")
    private String auxId5;

    /**
     * 套装参考成本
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
     * 替换商品，商品编码，多个编码使用英文逗号隔开
     */
    @JSONField(name = "material_replace")
    private String materialReplace;

    /**
     * 单价
     */
    @JSONField(name = "price")
    private String price;
}
