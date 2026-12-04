package com.ybb.mes.adapter.kingdee.sdk.entity.material.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商品多单位（Unit）
 * <p>
 * 字段说明见《商品列表》文档 Unit 表。
 */
@Data
public class MaterialListUnit {

    /** id */
    @JSONField(name = "id")
    private String id;

    /** 换算率 */
    @JSONField(name = "coefficient")
    private BigDecimal coefficient;

    /** 换算单位换算类型 */
    @JSONField(name = "conversion_unit_conversion_type")
    private String conversionUnitConversionType;

    /** 换算单位创建时间 */
    @JSONField(name = "conversion_unit_createtime")
    private String conversionUnitCreatetime;

    /** 换算单位禁用时间 */
    @JSONField(name = "conversion_unit_disable_date")
    private String conversionUnitDisableDate;

    /** 换算单位状态（0：禁用，1：启用） */
    @JSONField(name = "conversion_unit_enable")
    private String conversionUnitEnable;

    /** 换算单位id */
    @JSONField(name = "conversion_unit_id")
    private String conversionUnitId;

    /** 换算单位是否叶子 */
    @JSONField(name = "conversion_unit_is_leaf")
    private Boolean conversionUnitIsLeaf;

    /** 换算单位级次 */
    @JSONField(name = "conversion_unit_level")
    private Integer conversionUnitLevel;

    /** 换算单位长编码 */
    @JSONField(name = "conversion_unit_long_number")
    private String conversionUnitLongNumber;

    /** 换算单位修改时间 */
    @JSONField(name = "conversion_unit_modify_time")
    private String conversionUnitModifyTime;

    /** 换算单位名称 */
    @JSONField(name = "conversion_unit_name")
    private String conversionUnitName;

    /** 换算单位编码 */
    @JSONField(name = "conversion_unit_number")
    private String conversionUnitNumber;

    /** 换算单位数量小数位 */
    @JSONField(name = "conversion_unit_precision")
    private String conversionUnitPrecision;

    /** 换算单位精度 */
    @JSONField(name = "conversion_unit_precision_account")
    private String conversionUnitPrecisionAccount;

    /** 序号 */
    @JSONField(name = "index")
    private Integer index;

    /** 是否基本单位 */
    @JSONField(name = "is_default")
    private Boolean isDefault;

    /** 是否浮动单位 */
    @JSONField(name = "is_float")
    private Boolean isFloat;

    /** 商品id */
    @JSONField(name = "material_id")
    private String materialId;

    /** 单位换算类型 */
    @JSONField(name = "unit_conversion_type")
    private String unitConversionType;

    /** 单位创建时间 */
    @JSONField(name = "unit_create_time")
    private String unitCreateTime;

    /** 单位禁用时间 */
    @JSONField(name = "unit_disable_date")
    private String unitDisableDate;

    /** 单位状态（0：禁用，1：启用） */
    @JSONField(name = "unit_enable")
    private String unitEnable;

    /** 单位id */
    @JSONField(name = "unit_id")
    private String unitId;

    /** 单位是否叶子 */
    @JSONField(name = "unit_is_leaf")
    private Boolean unitIsLeaf;

    /** 单位级次 */
    @JSONField(name = "unit_level")
    private Integer unitLevel;

    /** 单位长编码 */
    @JSONField(name = "unit_long_number")
    private String unitLongNumber;

    /** 单位修改时间 */
    @JSONField(name = "unit_modify_time")
    private String unitModifyTime;

    /** 单位编码 */
    @JSONField(name = "unit_number")
    private String unitNumber;

    /** 单位数量小数位 */
    @JSONField(name = "unit_precision")
    private String unitPrecision;

    /** 单位精度 */
    @JSONField(name = "unit_precision_account")
    private Integer unitPrecisionAccount;

    /** 单位名称 */
    @JSONField(name = "unitid_name")
    private String unitidName;
}
