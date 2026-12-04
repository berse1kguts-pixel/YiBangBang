package com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶计量单位详情强类型请求（与 BomDetailRequest 同构）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MeasureUnitDetailRequest extends BaseRequest<MeasureUnitDetailResponse> {

    public MeasureUnitDetailRequest(MeasureUnitDetailParams params) {
        if (params == null
                || ((params.getId() == null || params.getId().trim().isEmpty())
                && (params.getNumber() == null || params.getNumber().trim().isEmpty()))) {
            throw new IllegalArgumentException("查询金蝶计量单位详情时，id 与 number 至少传一个");
        }
        setApiName("获取计量单位详情");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.MEASURE_UNIT_DETAIL_PATH);
        setQueryParams(params);
    }

    public MeasureUnitDetailRequest(String id, String number) {
        this(MeasureUnitDetailParams.builder().id(id).number(number).build());
    }
}
