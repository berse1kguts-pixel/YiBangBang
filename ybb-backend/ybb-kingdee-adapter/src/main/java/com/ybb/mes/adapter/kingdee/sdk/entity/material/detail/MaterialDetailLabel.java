package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶商品详情 - 商品标签分录实体
 */
@Data
public class MaterialDetailLabel {

    @JSONField(name = "id")
    private String id;

    /**
     * 名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 商品标签编码
     */
    @JSONField(name = "number")
    private String number;
}
