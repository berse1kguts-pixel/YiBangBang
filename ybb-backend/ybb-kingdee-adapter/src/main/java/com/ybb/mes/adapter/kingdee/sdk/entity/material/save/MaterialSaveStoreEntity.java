package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品保存 - 库存管理分录 (Store)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSaveStoreEntity {

    /**
     * 分录 id，新增分录时不填，修改分录时必填
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 仓库 id (必填)
     */
    @JSONField(name = "store_id")
    private String storeId;

    /**
     * 仓位 id，仓库启用仓位管理时必填
     */
    @JSONField(name = "space_id")
    private String spaceId;

    /**
     * SKUID，新增时不传递，会自动生成
     */
    @JSONField(name = "sku_id")
    private String skuId;

    /**
     * 最高库存数量
     */
    @JSONField(name = "max_qty")
    private String maxQty;

    /**
     * 最低库存数量
     */
    @JSONField(name = "min_qty")
    private String minQty;

    /**
     * 安全库存数量
     */
    @JSONField(name = "sec_qty")
    private String secQty;
}
