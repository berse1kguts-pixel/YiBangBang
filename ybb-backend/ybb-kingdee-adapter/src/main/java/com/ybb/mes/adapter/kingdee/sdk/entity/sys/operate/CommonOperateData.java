package com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 金蝶通用批量操作返回数据实体（Data）
 * <p>
 * 字段说明见《通用操作(审核\反审核\删除)》文档 Data 表。
 */
@Data
public class CommonOperateData {

    /**
     * 单据 id 数组对象
     */
    @JSONField(name = "ids")
    private List<String> ids;

    /**
     * id 与编码 map（金蝶按记录 id 动态返回键值对，无法静态实体化）
     */
    @JSONField(name = "id_number_map")
    private Map<String, String> idNumberMap;
}
