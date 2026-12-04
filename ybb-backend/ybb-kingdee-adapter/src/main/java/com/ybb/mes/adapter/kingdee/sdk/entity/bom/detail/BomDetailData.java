package com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 金蝶 BOM 单详情主表数据
 */
@Data
public class BomDetailData {

    /**
     * BOM 单金蝶内码 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * BOM 单编号
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 成衣父件商品 ID
     */
    @JSONField(name = "product_id")
    private String productId;

    /**
     * 成衣父件编码
     */
    @JSONField(name = "product_number")
    private String productNumber;

    /**
     * 成衣父件名称
     */
    @JSONField(name = "product_name")
    private String productName;

    /**
     * 父件辅助属性组合 ID
     */
    @JSONField(name = "product_auxprop_id")
    private String productAuxpropId;

    /**
     * 父件辅助属性组合名称
     */
    @JSONField(name = "product_auxprop_name")
    private String productAuxpropName;

    /**
     * 父件辅助属性1 ID (通常为颜色)
     */
    @JSONField(name = "product_aux1_id")
    private String productAux1Id;

    /**
     * 父件辅助属性1 名称 (如 红色)
     */
    @JSONField(name = "product_aux1_name")
    private String productAux1Name;

    /**
     * 父件辅助属性2 ID (通常为尺码)
     */
    @JSONField(name = "product_aux2_id")
    private String productAux2Id;

    /**
     * 父件辅助属性2 名称 (如 XL)
     */
    @JSONField(name = "product_aux2_name")
    private String productAux2Name;

    /**
     * 成衣解析后颜色
     */
    private String colorName;

    /**
     * 成衣解析后尺码
     */
    private String sizeName;

    /**
     * 父件单位 ID
     */
    @JSONField(name = "product_unit_id")
    private String productUnitId;

    /**
     * 父件单位名称
     */
    @JSONField(name = "product_unit_name")
    private String productUnitName;

    /**
     * 版本号 (如 V1.0)
     */
    @JSONField(name = "version")
    private String version;

    /**
     * 审核状态 (Z: 未审核, C: 已审核)
     */
    @JSONField(name = "status")
    private String status;

    /**
     * 是否启用 (1: 启用, 0: 禁用)
     */
    @JSONField(name = "enable")
    private String enable;

    /**
     * 跳过该层级直接领用下级物料 (1: 是, 0: 否)
     * 金蝶云原生 JSON 报文字段为全小写 "isskip"
     */
    @JSONField(name = "isskip")
    private String isSkip;

    /**
     * 成品率 (%)
     */
    @JSONField(name = "yield")
    private BigDecimal yield;

    /**
     * BOM 备注
     */
    @JSONField(name = "bom_remark")
    private String bomRemark;

    /**
     * 创建时间
     */
    @JSONField(name = "create_time")
    private String createTime;

    /**
     * 修改时间
     */
    @JSONField(name = "modify_time")
    private String modifyTime;

    /**
     * 审核时间
     */
    @JSONField(name = "audit_time")
    private String auditTime;

    /**
     * 子件物料用料分录
     */
    @JSONField(name = "material_entity")
    private List<BomMaterialEntity> materialEntity;

    /**
     * 自定义扩展字段
     */
    @JSONField(name = "custom_field")
    private Map<String, Object> customField;
}
