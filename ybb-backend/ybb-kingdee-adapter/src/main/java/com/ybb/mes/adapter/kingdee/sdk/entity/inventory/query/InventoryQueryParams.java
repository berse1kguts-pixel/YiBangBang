package com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 金蝶即时库存查询入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryQueryParams {

    /** 当前页 */
    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    /** 每页条数，可选 50/100/500/1000 */
    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 100;

    /** 模糊搜索 (支持商品名称) */
    @JSONField(name = "search")
    private String search;

    /** 物料商品 ID 集合 (单个或多个) */
    @JSONField(name = "filter_material_id")
    private List<String> filterMaterialId;

    /** 仓库 ID 集合 */
    @JSONField(name = "filter_stock_id")
    private List<String> filterStockId;

    /** 是否显示辅助属性 */
    @Builder.Default
    @JSONField(name = "show_aux_prop_id")
    private Boolean showAuxPropId = true;

    /** 是否显示批次和保质期 */
    @Builder.Default
    @JSONField(name = "show_batch_no_kf_period")
    private Boolean showBatchNoKfPeriod = true;

    /** 是否显示仓位 */
    @Builder.Default
    @JSONField(name = "show_sp")
    private Boolean showSp = false;

    /** 是否显示零库存 */
    @Builder.Default
    @JSONField(name = "show_zero")
    private Boolean showZero = false;

    /** 是否计算成本 */
    @Builder.Default
    @JSONField(name = "calc_cost")
    private Boolean calcCost = false;
}
