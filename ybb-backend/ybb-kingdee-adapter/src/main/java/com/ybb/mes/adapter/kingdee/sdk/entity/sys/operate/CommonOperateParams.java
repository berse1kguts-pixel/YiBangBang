package com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 金蝶通用批量操作请求体（POST /jdy/v2/sys/common_operate body）
 * <p>
 * 字段说明见《通用操作(审核\反审核\删除)》文档 body 参数表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonOperateParams {

    /** 操作类型：审核 */
    public static final String OPERATE_AUDIT = "audit";

    /** 操作类型：反审核 */
    public static final String OPERATE_UNAUDIT = "unaudit";

    /**
     * 单据或基础资料类型，参照《基础资料及业务单据类型》(商品 = bd_material)
     */
    @JSONField(name = "entity_number")
    private String entityNumber;

    /**
     * 单据 id 集合
     */
    @JSONField(name = "ids")
    private List<String> ids;

    /**
     * 编码集合
     */
    @JSONField(name = "numbers")
    private List<String> numbers;

    /**
     * 是否忽略告警信息(如：名称已存在)，true 忽略，默认 false
     */
    @JSONField(name = "ignore_warn")
    private Boolean ignoreWarn;

    /**
     * 操作类型，删除 delete、审核 audit、反审核 unaudit、订单关闭 close_donothing、作废 invalid、反作废 valid
     */
    @JSONField(name = "operate_type")
    private String operateType;
}
