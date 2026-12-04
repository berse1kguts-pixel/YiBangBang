package com.ybb.mes.adapter.kingdee.sdk.entity.motask.detail;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶生产任务单详情强类型请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MoTaskDetailRequest extends BaseRequest<MoTaskDetailResponse> {

    public MoTaskDetailRequest(MoTaskDetailParams params) {
        if (params == null || params.getId() == null || params.getId().isBlank()) {
            throw new IllegalArgumentException("查询金蝶生产任务单详情时，id 不能为空");
        }
        setApiName("获取生产任务单详情");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.MO_TASK_DETAIL_PATH);
        setQueryParams(params);
    }

    public MoTaskDetailRequest(String id) {
        this(MoTaskDetailParams.builder().id(id).build());
    }
}
