package com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶辅助属性值行数据 (如 红色、白色、S、M、L)
 */
@Data
public class AuxValueListRow {

    /**
     * 辅助属性值 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 属性值编码
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 属性值名称 (如 红色、XL)
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 所属辅助属性维度 ID (如 颜色维度)
     */
    @JSONField(name = "group_id")
    private String groupId;

    /**
     * 所属辅助属性维度 ID (部分版本为 parent)
     */
    @JSONField(name = "parent")
    private String parent;

    /**
     * 是否启用 (1: 启用, 0: 禁用)
     */
    @JSONField(name = "enable")
    private String enable;
}
