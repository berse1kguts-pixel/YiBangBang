package com.ybb.mes.adapter.kingdee.sdk.entity.bom.list;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶 BOM 列表查询强类型请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BomListRequest extends BaseRequest<BomListResponse> {

    public BomListRequest(BomListParams params) {
        setApiName("获取 BOM 单列表");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.BOM_LIST_PATH);
        setQueryParams(params != null ? params : new BomListParams());
    }

    public BomListRequest() {
        this(new BomListParams());
    }
}
