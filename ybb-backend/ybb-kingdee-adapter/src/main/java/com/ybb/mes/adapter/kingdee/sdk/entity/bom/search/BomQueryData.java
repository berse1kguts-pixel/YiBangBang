package com.ybb.mes.adapter.kingdee.sdk.entity.bom.search;

import com.alibaba.fastjson2.annotation.JSONField;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 按产品查询 BOM 数据实体
 */
@Data
public class BomQueryData {

    @JSONField(name = "page")
    private Integer page;

    @JSONField(name = "page_size")
    private Integer pageSize;

    @JSONField(name = "total")
    private Long total;

    @JSONField(name = "rows")
    private List<BomQueryRow> rows;
}
