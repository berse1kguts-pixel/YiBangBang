package com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶辅助属性维度列表强类型请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AuxTypeListRequest extends BaseRequest<AuxTypeListResponse> {

    public AuxTypeListRequest(AuxTypeListParams params) {
        setApiName("获取辅助属性类型列表");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.AUX_TYPE_PATH);
        setQueryParams(params != null ? params : new AuxTypeListParams());
    }

    public AuxTypeListRequest(Integer page, Integer pageSize) {
        this(AuxTypeListParams.builder().page(page).pageSize(pageSize).build());
    }
}
