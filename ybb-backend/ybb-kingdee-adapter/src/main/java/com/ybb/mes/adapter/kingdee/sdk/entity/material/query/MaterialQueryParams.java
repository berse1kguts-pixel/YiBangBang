package com.ybb.mes.adapter.kingdee.sdk.entity.material.query;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品档案 JSON 兼容查询入参。
 *
 * <p>商品同步链路字段覆盖面广，data 保留原始 JSONObject；
 * 请求入参、请求类、响应类则与 inventory.query 等标准接口保持一致。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialQueryParams {

    @JSONField(name = "id")
    private String id;

    @JSONField(name = "number")
    private String number;

    @JSONField(name = "page")
    private Integer page;

    @JSONField(name = "page_size")
    private Integer pageSize;

    @JSONField(name = "enable")
    private Integer enable;

    @JSONField(name = "modify_start_time")
    private Long modifyStartTime;

    @JSONField(name = "modify_end_time")
    private Long modifyEndTime;
}
