package com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶通用批量操作（审核 / 反审核等）强类型请求
 * 请求方式 POST，报文体为 {@link CommonOperateParams}
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CommonOperateRequest extends BaseRequest<CommonOperateResponse> {

    public CommonOperateRequest(CommonOperateParams params) {
        if (params == null || params.getEntityNumber() == null || params.getEntityNumber().isBlank()) {
            throw new IllegalArgumentException("金蝶通用操作时，entity_number 不能为空");
        }
        if (params.getOperateType() == null || params.getOperateType().isBlank()) {
            throw new IllegalArgumentException("金蝶通用操作时，operate_type 不能为空");
        }
        boolean hasIds = params.getIds() != null && !params.getIds().isEmpty();
        boolean hasNumbers = params.getNumbers() != null && !params.getNumbers().isEmpty();
        if (!hasIds && !hasNumbers) {
            throw new IllegalArgumentException("金蝶通用操作时，ids 和 numbers 至少需要提供一个");
        }
        setApiName("通用批量操作(" + params.getOperateType() + ")");
        setHttpMethod("POST");
        setRequestPath(ApiConstants.COMMON_OPERATE_PATH);
        setRequestBody(params);
    }
}
