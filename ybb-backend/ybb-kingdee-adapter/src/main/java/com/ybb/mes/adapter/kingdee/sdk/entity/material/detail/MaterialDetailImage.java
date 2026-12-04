package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶商品详情 - 商品图片分录实体
 */
@Data
public class MaterialDetailImage {

    @JSONField(name = "id")
    private String id;

    /**
     * 序号 id
     */
    @JSONField(name = "index")
    private String index;

    /**
     * 图片地址
     */
    @JSONField(name = "url")
    private String url;

    /**
     * 辅助属性 id
     */
    @JSONField(name = "aux_prop_id")
    private String auxPropId;
}
