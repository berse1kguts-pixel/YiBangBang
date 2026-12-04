package com.ybb.mes.adapter.kingdee.sdk.entity.material.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 商品标签（Mullabel）
 * <p>
 * 字段说明见《商品列表》文档 Mullabel 表。
 */
@Data
public class MaterialListLabel {

    /** id */
    @JSONField(name = "id")
    private String id;

    /** 名称 */
    @JSONField(name = "name")
    private String name;

    /** 商品标签编码 */
    @JSONField(name = "number")
    private String number;
}
