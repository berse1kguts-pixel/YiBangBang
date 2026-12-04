package com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶辅助属性值列表强类型请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AuxValueListRequest extends BaseRequest<AuxValueListResponse> {

    public AuxValueListRequest(AuxValueListParams params) {
        setApiName("获取辅助属性值列表");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.AUX_ATTRIBUTE_PATH);
        setQueryParams(params != null ? params : new AuxValueListParams());
    }

    public AuxValueListRequest(String typeId, Integer page, Integer pageSize) {
        this(AuxValueListParams.builder().typeId(typeId).page(page).pageSize(pageSize).build());
    }
}
