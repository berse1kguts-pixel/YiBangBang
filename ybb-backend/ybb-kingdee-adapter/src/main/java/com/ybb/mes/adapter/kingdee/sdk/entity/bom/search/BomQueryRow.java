package com.ybb.mes.adapter.kingdee.sdk.entity.bom.search;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 按产品查询 BOM 行数据
 */
@Data
public class BomQueryRow {

    @JSONField(name = "id")
    private String id;

    @JSONField(name = "number")
    private String number;

    @JSONField(name = "version")
    private String version;

    @JSONField(name = "is_default")
    private String isDefault;

    @JSONField(name = "enable")
    private String enable;

    @JSONField(name = "status")
    private String status;

    @JSONField(name = "product_id")
    private String productId;

    @JSONField(name = "product_number")
    private String productNumber;

    @JSONField(name = "product_name")
    private String productName;
}
