package com.ybb.mes.adapter.kingdee.sdk.entity.material.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;

/**
 * 金蝶商品物料列表行数据（Row）
 * <p>
 * 字段说明见《商品列表》文档 Row 表。
 */
@Data
public class MaterialListRow {

    /** id */
    @JSONField(name = "id")
    private String id;

    /** 仓库id */
    @JSONField(name = "stock_id")
    private String stockId;

    /** 商品条形码 */
    @JSONField(name = "barcode")
    private String barcode;

    /** 计量单位id */
    @JSONField(name = "base_unit_id")
    private String baseUnitId;

    /** 计量单位名称 */
    @JSONField(name = "base_unit_name")
    private String baseUnitName;

    /** 计量单位编码 */
    @JSONField(name = "base_unit_number")
    private String baseUnitNumber;

    /** 品牌id */
    @JSONField(name = "brand_id")
    private String brandId;

    /** 品牌名称 */
    @JSONField(name = "brand_name")
    private String brandName;

    /** 品牌编码 */
    @JSONField(name = "brand_number")
    private String brandNumber;

    /** 商品类别 1：普通 2：套装 3：服务 */
    @JSONField(name = "check_type")
    private String checkType;

    /** 助记码 */
    @JSONField(name = "help_code")
    private String helpCode;

    /** 商品开票规格 */
    @JSONField(name = "invoice_model")
    private String invoiceModel;

    /** 商品开票名称 */
    @JSONField(name = "invoice_name")
    private String invoiceName;

    /** 是否辅助属性 */
    @JSONField(name = "is_asst_attr")
    private Boolean isAsstAttr;

    /** 是否带批次 */
    @JSONField(name = "is_batch")
    private Boolean isBatch;

    /** 是否有保质期 */
    @JSONField(name = "is_kf_period")
    private Boolean isKfPeriod;

    /** 生产检验 */
    @JSONField(name = "is_mo_inspect")
    private Boolean isMoInspect;

    /** 是否多单位 */
    @JSONField(name = "is_multi_unit")
    private Boolean isMultiUnit;

    /** 采购检验 */
    @JSONField(name = "is_pur_inspect")
    private Boolean isPurInspect;

    /** 是否可自制 */
    @JSONField(name = "is_self_restraint")
    private String isSelfRestraint;

    /** 是否序列号 */
    @JSONField(name = "is_serial")
    private Boolean isSerial;

    /** 是否开启辅助属性条码 */
    @JSONField(name = "is_show_aux_barcode")
    private Boolean isShowAuxBarcode;

    /** 委外检验 */
    @JSONField(name = "is_subm_inspect")
    private Boolean isSubmInspect;

    /** 是否免税 */
    @JSONField(name = "is_tax_free")
    private Boolean isTaxFree;

    /** 是否启用称重 */
    @JSONField(name = "is_weight")
    private Boolean isWeight;

    /** 商品规格 */
    @JSONField(name = "model")
    private String model;

    /** 商品标签 */
    @JSONField(name = "mul_label")
    private List<MaterialListLabel> mulLabel;

    /** 名称 */
    @JSONField(name = "name")
    private String name;

    /** 编码 */
    @JSONField(name = "number")
    private String number;

    /** 商品类别ID */
    @JSONField(name = "parent_id")
    private String parentId;

    /** 商品类别名称 */
    @JSONField(name = "parent_name")
    private String parentName;

    /** 商品类别编码 */
    @JSONField(name = "parent_number")
    private String parentNumber;

    /** 生产许可证 */
    @JSONField(name = "pro_license")
    private String proLicense;

    /** 产地 */
    @JSONField(name = "producing_pace")
    private String producingPace;

    /** 采购单位 */
    @JSONField(name = "purchase_unit_id")
    private String purchaseUnitId;

    /** 描述 */
    @JSONField(name = "remark")
    private String remark;

    /** 商品简称 */
    @JSONField(name = "short_name")
    private String shortName;

    /** 仓库名称 */
    @JSONField(name = "stock_name")
    private String stockName;

    /** 仓库编码 */
    @JSONField(name = "stock_number")
    private String stockNumber;

    /** 多单位 */
    @JSONField(name = "units")
    private List<MaterialListUnit> units;

    /** 商品主图 */
    @JSONField(name = "url")
    private String url;
}
