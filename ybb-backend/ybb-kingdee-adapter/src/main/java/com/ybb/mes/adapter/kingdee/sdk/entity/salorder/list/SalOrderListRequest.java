package com.ybb.mes.adapter.kingdee.sdk.entity.salorder.list;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶销售订单列表查询强类型请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SalOrderListRequest extends BaseRequest<SalOrderListResponse> {

    public SalOrderListRequest(SalOrderListParams params) {
        if (params == null || params.getBillNo() == null || params.getBillNo().isBlank()) {
            throw new IllegalArgumentException("查询金蝶销售订单列表时，billNo 不能为空");
        }
        setApiName("查询销售订单列表");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.SAL_ORDER_LIST_PATH);
        setQueryParams(params);
    }

    public SalOrderListRequest(String billNo, int page, int pageSize) {
        this(SalOrderListParams.builder()
                .billNo(billNo)
                .page(page)
                .pageSize(pageSize)
                .build());
    }
}
