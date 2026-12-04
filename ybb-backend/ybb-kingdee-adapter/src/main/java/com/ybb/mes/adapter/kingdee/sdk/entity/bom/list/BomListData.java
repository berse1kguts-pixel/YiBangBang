package com.ybb.mes.adapter.kingdee.sdk.entity.bom.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;

/**
 * 金蝶 BOM 单列表分页数据实体
 */
@Data
public class BomListData {

    /**
     * 当前页码
     */
    @JSONField(name = "page")
    private Integer page;

    /**
     * 每页条数
     */
    @JSONField(name = "page_size")
    private Integer pageSize;

    /**
     * 总记录数
     */
    @JSONField(name = "total")
    private Long total;

    /**
     * 金蝶接口返回的总数 (部分版本为 count 字符串)
     */
    @JSONField(name = "count")
    private String count;

    public Long getTotal() {
        if (total != null) {
            return total;
        }
        if (count != null && !count.isBlank()) {
            try {
                return Long.parseLong(count);
            } catch (Exception ignored) {
            }
        }
        return rows != null ? (long) rows.size() : 0L;
    }

    /**
     * 总页数
     */
    @JSONField(name = "page_count")
    private Integer pageCount;

    /**
     * 单据列表记录
     */
    @JSONField(name = "rows")
    private List<BomListRow> rows;
}
