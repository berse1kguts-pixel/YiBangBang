package com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶辅助属性维度列表查询参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuxTypeListParams {

    /**
     * 当前页，默认 1
     */
    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    /**
     * 每页条数，默认 20，最大 100
     */
    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 20;
}
