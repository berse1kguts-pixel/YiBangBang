package com.ybb.mes.adapter.kingdee.sdk.entity.bom.search;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶根据产品查询 BOM 参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BomQueryParams {

    /**
     * 产品物料 ID (必填)
     */
    @JSONField(name = "material_id")
    private String materialId;

    /**
     * 当前页
     */
    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    /**
     * 每页条数
     */
    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 20;

    /**
     * 模糊搜索 (编码)
     */
    @JSONField(name = "search")
    private String search;
}
