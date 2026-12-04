package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 金蝶商品保存返回数据实体
 */
@Data
public class MaterialSaveData {

    /**
     * 单据 id 数组对象
     */
    @JSONField(name = "ids")
    private List<String> ids;

    /**
     * id 与编码 map
     */
    @JSONField(name = "id_number_map")
    private Map<String, String> idNumberMap;
}
