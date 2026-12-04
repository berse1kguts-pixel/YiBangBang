package com.ybb.mes.adapter.kingdee.sdk.entity.material.list;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶商品物料列表请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialListRequest extends BaseRequest<MaterialListResponse> {

    public MaterialListRequest(MaterialListParams params) {
        setApiName("获取商品物料列表");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.MATERIAL_LIST_PATH);
        setQueryParams(params != null ? params : new MaterialListParams());
    }

    public MaterialListRequest() {
        this(new MaterialListParams());
    }
}
