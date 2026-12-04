package com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶计量单位详情入参 (id 与 number 二选一)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasureUnitDetailParams {

    /** 计量单位 ID */
    @JSONField(name = "id")
    private String id;

    /** 计量单位编码 */
    @JSONField(name = "number")
    private String number;
}
