package com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 金蝶 BOM 单子件分录 (用料明细)
 */
@Data
public class BomMaterialEntity {

    /**
     * 分录 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 分录行号
     */
    @JSONField(name = "seq")
    private Integer seq;

    /**
     * 子件物料 ID
     */
    @JSONField(name = "material_id")
    private String materialId;

    /**
     * 子件物料编码
     */
    @JSONField(name = "material_number")
    private String materialNumber;

    /**
     * 子件物料名称
     */
    @JSONField(name = "material_name")
    private String materialName;

    /**
     * 规格型号
     */
    @JSONField(name = "model")
    private String model;

    /**
     * 单位 ID
     */
    @JSONField(name = "material_unit_id")
    private String materialUnitId;

    /**
     * 基本单位 ID
     */
    @JSONField(name = "material_baseunit_id")
    private String materialBaseunitId;

    /**
     * 材料用量分子 (定额用量)
     */
    @JSONField(name = "dosage_numerator")
    private String dosageNumerator;

    /**
     * 产品基数分母
     */
    @JSONField(name = "dosage_denominator")
    private String dosageDenominator;

    /**
     * 单位用量
     */
    @JSONField(name = "unitqty")
    private BigDecimal unitqty;

    /**
     * 损耗率 (%)
     */
    @JSONField(name = "scrap")
    private BigDecimal scrap;

    /**
     * 固定损耗
     */
    @JSONField(name = "fixed_loss")
    private BigDecimal fixedLoss;

    /**
     * 辅助属性 ID (金蝶辅助属性组合内码，金蝶材料分录对应 material_auxprop_id)
     */
    @JSONField(name = "material_auxprop_id", alternateNames = {"aux_prop_id"})
    private String auxPropId;

    /**
     * 辅助属性名称 (如: 红色/S码)
     */
    @JSONField(name = "material_auxprop_name", alternateNames = {"aux_prop_name"})
    private String auxPropName;

    /**
     * 辅助属性 1 内码 (如颜色值 ID，金蝶 BOM 分录返回 aux1_id)
     */
    @JSONField(name = "aux1_id", alternateNames = {"aux_id1"})
    private String auxId1;

    /**
     * 辅助属性 1 名称 (如颜色名: 红色)
     */
    @JSONField(name = "aux1_name", alternateNames = {"aux_name1"})
    private String aux1Name;

    /**
     * 辅助属性 2 内码 (如尺码值 ID，金蝶 BOM 分录返回 aux2_id)
     */
    @JSONField(name = "aux2_id", alternateNames = {"aux_id2"})
    private String auxId2;

    /**
     * 辅助属性 2 名称 (如尺码名: S / M / L / XL)
     */
    @JSONField(name = "aux2_name", alternateNames = {"aux_name2"})
    private String aux2Name;

    /**
     * 辅助属性 - 颜色 (如: 红色)
     */
    @JSONField(name = "color_name", alternateNames = {"colorName"})
    private String colorName;

    /**
     * 辅助属性 - 尺码 (如: S / M / L / XL)
     */
    @JSONField(name = "size_name", alternateNames = {"sizeName"})
    private String sizeName;

    /**
     * 用料工位 / 裁片位置 (如大身、领面、袖口、口袋)
     */
    @JSONField(name = "machinepos")
    private String machinepos;

    /**
     * 是否关键件 (1: 是, 0: 否)
     */
    @JSONField(name = "iskeypieces")
    private String isKeyPieces;

    /**
     * 是否替代件 (1: 是, 0: 否)
     */
    @JSONField(name = "isrepitem")
    private String isRepItem;

    /**
     * 发料方式 (D: 直接领料, A: 倒冲领料, B: 不领料)
     */
    @JSONField(name = "issue_pattern")
    private String issuePattern;

    /**
     * 物料备注
     */
    @JSONField(name = "material_remark")
    private String materialRemark;

    /**
     * 自定义字段
     */
    @JSONField(name = "custom_entity_field")
    private Map<String, Object> customEntityField;

    /**
     * 计量单位名称（金蝶只返回 material_unit_id，由业务层换取后回填，便于前端直接展示）
     */
    @JSONField(name = "material_unit_name")
    private String materialUnitName;
}
