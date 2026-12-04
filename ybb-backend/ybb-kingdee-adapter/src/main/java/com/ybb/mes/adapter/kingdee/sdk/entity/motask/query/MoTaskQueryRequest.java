package com.ybb.mes.adapter.kingdee.sdk.entity.motask.query;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶生产任务单列表查询强类型请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MoTaskQueryRequest extends BaseRequest<MoTaskQueryResponse> {

    public MoTaskQueryRequest(MoTaskQueryParams params) {
        setApiName("查询生产任务单列表");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.MO_TASK_LIST_PATH);
        setQueryParams(params != null ? params : new MoTaskQueryParams());
    }

    public MoTaskQueryRequest() {
        this(new MoTaskQueryParams());
    }
}
