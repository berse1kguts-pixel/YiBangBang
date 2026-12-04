package com.ybb.mes.adapter.kingdee.sdk.entity.bom.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶 BOM 单列表查询参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BomListParams {

    /**
     * 当前页，默认 1
     */
    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    /**
     * 每页条数，默认 20，最大 100
     */
    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 20;

    /**
     * BOM 单编号，支持模糊搜索
     */
    @JSONField(name = "search")
    private String search;

    /**
     * 创建开始时间
     */
    @JSONField(name = "begin_date")
    private String beginDate;

    /**
     * 创建截止时间
     */
    @JSONField(name = "expire_date")
    private String expireDate;

    /**
     * 启用状态
     */
    @JSONField(name = "enable")
    private String enable;
}
