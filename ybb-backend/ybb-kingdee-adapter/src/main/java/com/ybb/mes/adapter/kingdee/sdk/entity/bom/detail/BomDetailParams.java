package com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶 BOM 单详情查询参数 (id 与 number 二选一)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BomDetailParams {

    /**
     * BOM 单内码 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * BOM 单编号
     */
    @JSONField(name = "number")
    private String number;
}
