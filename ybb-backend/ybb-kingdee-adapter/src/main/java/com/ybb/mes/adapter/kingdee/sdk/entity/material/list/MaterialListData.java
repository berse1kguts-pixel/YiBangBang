package com.ybb.mes.adapter.kingdee.sdk.entity.material.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;

/**
 * 金蝶商品物料列表数据包（Data）
 * <p>
 * 字段说明见《商品列表》文档 Data 表。
 */
@Data
public class MaterialListData {

    /** 当前页码 */
    @JSONField(name = "current_page")
    private Integer currentPage;

    /** 总条数 */
    @JSONField(name = "count")
    private String count;

    /** 当前页条数 */
    @JSONField(name = "current_page_size")
    private Integer currentPageSize;

    /** 当前页码 */
    @JSONField(name = "page")
    private Integer page;

    /** 每页条数 */
    @JSONField(name = "page_size")
    private Integer pageSize;

    /** 总页数 */
    @JSONField(name = "total_page")
    private Integer totalPage;

    /** 数据行 */
    @JSONField(name = "rows")
    private List<MaterialListRow> rows;
}
