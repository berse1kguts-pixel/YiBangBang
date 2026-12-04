package com.ybb.mes.adapter.kingdee.sdk.entity.material.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 金蝶商品物料列表查询参数（GET /jdy/v2/bd/material params）
 * <p>
 * 字段说明见《商品列表》文档 params 表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialListParams {

    /**
     * 当前页，默认 1
     */
    @Builder.Default
    @JSONField(name = "page")
    private Integer page = 1;

    /**
     * 每页显示条数，默认 10
     */
    @Builder.Default
    @JSONField(name = "page_size")
    private Integer pageSize = 10;

    /**
     * 模糊搜索 - 名称
     */
    @JSONField(name = "search")
    private String search;

    /**
     * 商品 id 集合
     */
    @JSONField(name = "ids")
    private List<String> ids;

    /**
     * 上级 id 集合（商品类别）
     */
    @JSONField(name = "parent")
    private List<String> parent;

    /**
     * 可用状态，1：可用，0：禁用，-1：全部，不传默认查询可用商品
     */
    @JSONField(name = "enable")
    private String enable;

    /**
     * 是否添加数据权限校验，默认 false
     */
    @JSONField(name = "is_data_perm")
    private Boolean isDataPerm;

    /**
     * 是否返回多单位信息，默认 false
     */
    @JSONField(name = "show_units")
    private Boolean showUnits;

    /**
     * 创建时间 - 开始时间的时间戳(毫秒)
     */
    @JSONField(name = "create_start_time")
    private String createStartTime;

    /**
     * 创建时间 - 结束时间的时间戳(毫秒)
     */
    @JSONField(name = "create_end_time")
    private String createEndTime;

    /**
     * 修改时间 - 开始时间的时间戳(毫秒)
     */
    @JSONField(name = "modify_start_time")
    private String modifyStartTime;

    /**
     * 修改时间 - 结束时间的时间戳(毫秒)
     */
    @JSONField(name = "modify_end_time")
    private String modifyEndTime;
}
