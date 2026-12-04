package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶商品物料详情强类型请求类
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialDetailRequest extends BaseRequest<MaterialDetailResponse> {

    public MaterialDetailRequest(MaterialDetailParams params) {
        if (params == null || (params.getId() == null && params.getNumber() == null)) {
            throw new IllegalArgumentException("查询金蝶商品详情时，id 和 number 至少需要提供一个");
        }
        setApiName("获取商品物料详情");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.MATERIAL_DETAIL_PATH);
        setQueryParams(params);
    }

    public MaterialDetailRequest(String id, String number) {
        this(MaterialDetailParams.builder().id(id).number(number).build());
    }
}
