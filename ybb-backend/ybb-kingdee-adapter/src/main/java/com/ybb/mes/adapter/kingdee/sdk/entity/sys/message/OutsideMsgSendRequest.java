package com.ybb.mes.adapter.kingdee.sdk.entity.sys.message;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶第三方消息外推强类型请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OutsideMsgSendRequest extends BaseRequest<OutsideMsgSendResponse> {

    public OutsideMsgSendRequest(OutsideMsgRequest body) {
        if (body == null) {
            throw new IllegalArgumentException("金蝶第三方消息请求体不能为空");
        }
        setApiName("第三方消息外推");
        setHttpMethod("POST");
        setRequestPath(ApiConstants.OUTSIDE_MSG_PATH);
        setRequestBody(body);
    }
}
