package com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query;

import lombok.Data;

import java.util.List;

/**
 * 金蝶即时库存查询结果数据（与 BomQueryData 同构）
 */
@Data
public class InventoryQueryData {

    /** 当前页 */
    private Integer page;

    /** 每页条数 */
    private Integer pageSize;

    /** 当前页实际条数 */
    private Integer currentPageSize;

    /** 总页数 */
    private Integer totalPage;

    /** 总条数 */
    private Integer count;

    /** 库存分录行 */
    private List<InventoryQueryRow> rows;
}
