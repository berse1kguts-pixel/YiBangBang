package com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶计量单位详情（官方 /jdy/v2/bd/measure_unit_detail 规范，与 BomDetailData 同构）
 */
@Data
public class MeasureUnitDetailData {

    /** 计量单位 ID */
    @JSONField(name = "id")
    private String id;

    /** 计量单位编码 */
    @JSONField(name = "number")
    private String number;

    /** 计量单位名称 */
    @JSONField(name = "name")
    private String name;

    /** 计量单位长编码 */
    @JSONField(name = "long_number")
    private String longNumber;

    /** 换算类型 */
    @JSONField(name = "conversion_type")
    private Integer conversionType;

    /** 可用状态：1-可用 0-不可用 */
    @JSONField(name = "enable")
    private String enable;

    /** 是否叶子节点 */
    @JSONField(name = "is_leaf")
    private Boolean isLeaf;

    /** 级次 */
    @JSONField(name = "level")
    private Integer level;

    /** 数量小数位 */
    @JSONField(name = "precision")
    private Integer precision;

    /** 精度处理 */
    @JSONField(name = "precision_account")
    private Integer precisionAccount;

    /** 创建人 */
    @JSONField(name = "creator_id")
    private String creatorId;

    /** 创建时间 */
    @JSONField(name = "create_time")
    private String createTime;

    /** 修改人 */
    @JSONField(name = "modifier_id")
    private String modifierId;

    /** 修改时间 */
    @JSONField(name = "modify_time")
    private String modifyTime;
}
