package com.ybb.mes.adapter.kingdee.sdk.entity.motask.query;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶生产任务单查询入参。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoTaskQueryParams {

    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 100;

    @JSONField(name = "modify_start_time")
    private Long modifyStartTime;

    @JSONField(name = "modify_end_time")
    private Long modifyEndTime;
}
