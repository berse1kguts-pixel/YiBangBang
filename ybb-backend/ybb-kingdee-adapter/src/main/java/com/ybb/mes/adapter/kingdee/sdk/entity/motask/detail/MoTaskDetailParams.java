package com.ybb.mes.adapter.kingdee.sdk.entity.motask.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶生产任务单详情查询入参。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoTaskDetailParams {

    @JSONField(name = "id")
    private String id;
}
