package com.ybb.mes.adapter.kingdee.sdk.entity.material.query;

import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品档案 JSON 兼容查询强类型请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialQueryRequest extends BaseRequest<MaterialQueryResponse> {

    public MaterialQueryRequest(MaterialQueryPath api, MaterialQueryParams params) {
        if (api == null) {
            throw new IllegalArgumentException("商品查询接口不能为空");
        }
        setApiName("商品档案-" + api.name());
        setHttpMethod("GET");
        setRequestPath(api.path());
        setQueryParams(params != null ? params : new MaterialQueryParams());
    }
}
