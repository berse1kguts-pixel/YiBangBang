package com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶 BOM 详情强类型请求类
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BomDetailRequest extends BaseRequest<BomDetailResponse> {

    public BomDetailRequest(BomDetailParams params) {
        if (params == null || (params.getId() == null && params.getNumber() == null)) {
            throw new IllegalArgumentException("查询金蝶 BOM 详情时，id 和 number 至少需要提供一个");
        }
        setApiName("获取 BOM 单详情");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.BOM_DETAIL_PATH);
        setQueryParams(params);
    }

    public BomDetailRequest(String id, String number) {
        this(BomDetailParams.builder().id(id).number(number).build());
    }
}
