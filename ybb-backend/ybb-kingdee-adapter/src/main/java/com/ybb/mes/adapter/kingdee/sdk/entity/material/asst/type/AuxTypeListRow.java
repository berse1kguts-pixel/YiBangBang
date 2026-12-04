package com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶辅助属性维度行数据 (如 颜色、尺码)
 */
@Data
public class AuxTypeListRow {

    /**
     * 辅助属性维度 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 维度编码
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 维度名称 (如 颜色、尺码)
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 上级维度 ID
     */
    @JSONField(name = "parent_id")
    private String parentId;

    /**
     * 是否启用 (1: 启用, 0: 禁用)
     */
    @JSONField(name = "enable")
    private String enable;
}
