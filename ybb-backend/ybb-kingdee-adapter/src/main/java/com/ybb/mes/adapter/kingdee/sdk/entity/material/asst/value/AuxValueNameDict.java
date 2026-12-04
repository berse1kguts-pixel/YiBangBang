package com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 辅助属性取值名称字典 (ID -> 名称，如 2609616338661937152 -> 红色)
 * 强类型封装字典查找，Map 仅作为内部实现，不暴露到接口层
 */
public class AuxValueNameDict {

    private final Map<String, String> nameById;

    public AuxValueNameDict(List<AuxValueListRow> values) {
        Map<String, String> map = new LinkedHashMap<>();
        if (values != null) {
            for (AuxValueListRow val : values) {
                if (val != null && val.getId() != null && !val.getId().isBlank()
                        && val.getName() != null && !val.getName().isBlank()) {
                    map.put(val.getId(), val.getName());
                }
            }
        }
        this.nameById = map;
    }

    /**
     * 按辅助属性取值 ID 查询名称，未命中返回 null
     */
    public String getName(String id) {
        return id == null ? null : nameById.get(id);
    }

    public boolean isEmpty() {
        return nameById.isEmpty();
    }
}
