package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶商品物料详情查询参数 (id 与 number 二选一)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDetailParams {

    /**
     * 商品内码 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 商品编码
     */
    @JSONField(name = "number")
    private String number;
}
