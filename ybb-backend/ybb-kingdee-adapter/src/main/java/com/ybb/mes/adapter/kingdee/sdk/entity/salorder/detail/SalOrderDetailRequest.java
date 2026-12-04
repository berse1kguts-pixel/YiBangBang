package com.ybb.mes.adapter.kingdee.sdk.entity.salorder.detail;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶销售订单详情强类型请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SalOrderDetailRequest extends BaseRequest<SalOrderDetailResponse> {

    public SalOrderDetailRequest(SalOrderDetailParams params) {
        if (params == null || params.getId() == null || params.getId().isBlank()) {
            throw new IllegalArgumentException("查询金蝶销售订单详情时，id 不能为空");
        }
        setApiName("获取销售订单详情");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.SAL_ORDER_DETAIL_PATH);
        setQueryParams(params);
    }

    public SalOrderDetailRequest(String id) {
        this(SalOrderDetailParams.builder().id(id).build());
    }
}
