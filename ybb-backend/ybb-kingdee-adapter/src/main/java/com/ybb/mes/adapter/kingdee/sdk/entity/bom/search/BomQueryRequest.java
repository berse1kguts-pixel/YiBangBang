package com.ybb.mes.adapter.kingdee.sdk.entity.bom.search;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BomQueryRequest extends BaseRequest<BomQueryResponse> {

    public BomQueryRequest(BomQueryParams params) {
        if (params == null || params.getMaterialId() == null) {
            throw new IllegalArgumentException("按产品查询金蝶 BOM 时，产品 materialId 不能为空");
        }
        setApiName("按产品查询 BOM 单");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.BOM_QUERY_BY_PRODUCT_PATH);
        setQueryParams(params);
    }

    public BomQueryRequest(String materialId) {
        this(BomQueryParams.builder().materialId(materialId).build());
    }
}
