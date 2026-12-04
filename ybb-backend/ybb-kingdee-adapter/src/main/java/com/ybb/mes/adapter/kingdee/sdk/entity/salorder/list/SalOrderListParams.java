package com.ybb.mes.adapter.kingdee.sdk.entity.salorder.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶销售订单列表查询入参。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalOrderListParams {

    @JSONField(name = "bill_no")
    private String billNo;

    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 10;
}
