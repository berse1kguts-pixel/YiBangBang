package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 金蝶商品物料详情数据实体（商品详情接口完整字段）
 * 对应 GET /jdy/v2/bd/material_detail 响应 Data
 */
@Data
public class MaterialDetailData {

    @JSONField(name = "id")
    private String id;

    /**
     * 预警天数
     */
    @JSONField(name = "alarm_day")
    private String alarmDay;

    /**
     * 附件地址
     */
    @JSONField(name = "attachments_url")
    private List<MaterialDetailAttachment> attachmentsUrl;

    /**
     * 辅助属性组合 (SKU) 分录
     */
    @JSONField(name = "aux_entity")
    private List<MaterialDetailAuxEntity> auxEntity;

    /**
     * 报表辅助单位
     */
    @JSONField(name = "aux_unit_id")
    private String auxUnitId;

    /**
     * 辅助单位名称
     */
    @JSONField(name = "aux_unit_name")
    private String auxUnitName;

    /**
     * 报表辅助单位
     */
    @JSONField(name = "aux_unit_number")
    private String auxUnitNumber;

    /**
     * 倒冲仓位 id
     */
    @JSONField(name = "backflushed_space_id")
    private String backflushedSpaceId;

    /**
     * 倒冲仓位名称
     */
    @JSONField(name = "backflushed_space_name")
    private String backflushedSpaceName;

    /**
     * 倒冲仓位编码
     */
    @JSONField(name = "backflushed_space_number")
    private String backflushedSpaceNumber;

    /**
     * 倒冲仓库 id
     */
    @JSONField(name = "backflushed_stock_id")
    private String backflushedStockId;

    /**
     * 倒冲仓库名称
     */
    @JSONField(name = "backflushed_stock_name")
    private String backflushedStockName;

    /**
     * 倒冲仓库编码
     */
    @JSONField(name = "backflushed_stock_number")
    private String backflushedStockNumber;

    /**
     * 条形码
     */
    @JSONField(name = "barcode")
    private String barcode;

    /**
     * 商品条码
     */
    @JSONField(name = "barcode_entity")
    private List<MaterialDetailBarcode> barcodeEntity;

    /**
     * 计量单位 id
     */
    @JSONField(name = "base_unit_id")
    private String baseUnitId;

    /**
     * 基本单位名称
     */
    @JSONField(name = "base_unit_name")
    private String baseUnitName;

    /**
     * 套装信息分录
     */
    @JSONField(name = "bom_entity")
    private List<MaterialDetailBomEntity> bomEntity;

    /**
     * 品牌 id
     */
    @JSONField(name = "brand_id")
    private String brandId;

    /**
     * 商品类型 (普通：1、套装：2、服务：3)
     */
    @JSONField(name = "check_type")
    private String checkType;

    /**
     * 换算率 1
     */
    @JSONField(name = "coefficient1")
    private BigDecimal coefficient1;

    /**
     * 换算率 2
     */
    @JSONField(name = "coefficient2")
    private BigDecimal coefficient2;

    /**
     * 换算率 3
     */
    @JSONField(name = "coefficient3")
    private BigDecimal coefficient3;

    /**
     * 换算单位 1
     */
    @JSONField(name = "conversion_unit_id1")
    private String conversionUnitId1;

    /**
     * 换算单位 2
     */
    @JSONField(name = "conversion_unit_id2")
    private String conversionUnitId2;

    /**
     * 换算单位 3
     */
    @JSONField(name = "conversion_unit_id3")
    private String conversionUnitId3;

    /**
     * 成本计算方法 (1：移动平均法，2：加权平均法，3：先进先出法)
     */
    @JSONField(name = "cost_method")
    private String costMethod;

    /**
     * 自定义字段（金蝶返回的动态键值对，键由账套自定义字段配置决定，无法静态实体化）
     */
    @JSONField(name = "custom_field")
    private Map<String, Object> customField;

    /**
     * 状态 (1 启用，0 禁用)
     */
    @JSONField(name = "enable")
    private String enable;

    /**
     * 税收分类编码
     */
    @JSONField(name = "fetch_category_id")
    private String fetchCategoryId;

    /**
     * 辅助单位 1 (启用多单位才返回)
     */
    @JSONField(name = "fix_unit_id1")
    private String fixUnitId1;

    /**
     * 辅助单位 2
     */
    @JSONField(name = "fix_unit_id2")
    private String fixUnitId2;

    /**
     * 辅助单位 3
     */
    @JSONField(name = "fix_unit_id3")
    private String fixUnitId3;

    /**
     * 毛重
     */
    @JSONField(name = "gross_weight")
    private String grossWeight;

    /**
     * 助记码
     */
    @JSONField(name = "help_code")
    private String helpCode;

    /**
     * 高
     */
    @JSONField(name = "high")
    private String high;

    /**
     * 商品图片
     */
    @JSONField(name = "images")
    private List<MaterialDetailImage> images;

    /**
     * 进项税率
     */
    @JSONField(name = "in_tax_rate")
    private String inTaxRate;

    /**
     * 库存管理方式 (0：统一库存，1：分仓库存)
     */
    @JSONField(name = "inv_mgr_type")
    private String invMgrType;

    /**
     * 商品开票规格
     */
    @JSONField(name = "invoice_model")
    private String invoiceModel;

    /**
     * 商品开票名称
     */
    @JSONField(name = "invoice_name")
    private String invoiceName;

    /**
     * 是否可为组件
     */
    @JSONField(name = "is_assembly")
    private Boolean isAssembly;

    /**
     * 是否启用辅助属性
     */
    @JSONField(name = "is_asst_attr")
    private Boolean isAsstAttr;

    /**
     * 是否倒冲领料
     */
    @JSONField(name = "is_backflushed")
    private Boolean isBackflushed;

    /**
     * 是否启用批次管理
     */
    @JSONField(name = "is_batch")
    private Boolean isBatch;

    /**
     * 是否启用保质期
     */
    @JSONField(name = "is_kf_period")
    private Boolean isKfPeriod;

    /**
     * 是否启用多单位
     */
    @JSONField(name = "is_multi_unit")
    private Boolean isMultiUnit;

    /**
     * 是否可采购
     */
    @JSONField(name = "is_purchase")
    private Boolean isPurchase;

    /**
     * 是否可销售
     */
    @JSONField(name = "is_sale")
    private Boolean isSale;

    /**
     * 是否启用序列号管理
     */
    @JSONField(name = "is_serial")
    private Boolean isSerial;

    /**
     * 是否可为子件
     */
    @JSONField(name = "is_subpart")
    private Boolean isSubpart;

    /**
     * 是否免税
     */
    @JSONField(name = "is_tax_free")
    private Boolean isTaxFree;

    /**
     * 是否启用称重
     */
    @JSONField(name = "is_weight")
    private Boolean isWeight;

    /**
     * 保质期
     */
    @JSONField(name = "kf_period")
    private String kfPeriod;

    /**
     * 保质期单位 (1：天，2：月，3：年)
     */
    @JSONField(name = "kf_period_type")
    private String kfPeriodType;

    /**
     * 长
     */
    @JSONField(name = "length")
    private String length;

    /**
     * 最高库存
     */
    @JSONField(name = "max_inventory_qty")
    private String maxInventoryQty;

    /**
     * 最低库存
     */
    @JSONField(name = "min_inventory_qty")
    private String minInventoryQty;

    /**
     * 最小包装量 (基本单位)
     */
    @JSONField(name = "min_package_qty")
    private BigDecimal minPackageQty;

    /**
     * 规格型号
     */
    @JSONField(name = "model")
    private String model;

    /**
     * 修改时间
     */
    @JSONField(name = "modify_time")
    private String modifyTime;

    /**
     * 商品标签
     */
    @JSONField(name = "mul_label")
    private List<MaterialDetailLabel> mulLabel;

    /**
     * 商品名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 净重
     */
    @JSONField(name = "net_weight")
    private String netWeight;

    /**
     * 商品编码
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 商品类别 id
     */
    @JSONField(name = "parent_id")
    private String parentId;

    /**
     * 商品类别编码
     */
    @JSONField(name = "parent_number")
    private String parentNumber;

    /**
     * 商品价格
     */
    @JSONField(name = "price_entity")
    private List<MaterialDetailPrice> priceEntity;

    /**
     * 生产许可证
     */
    @JSONField(name = "pro_license")
    private String proLicense;

    /**
     * 产地
     */
    @JSONField(name = "producing_pace")
    private String producingPace;

    /**
     * 默认生产车间 id
     */
    @JSONField(name = "product_department_id")
    private String productDepartmentId;

    /**
     * 默认生产车间编码
     */
    @JSONField(name = "product_department_number")
    private String productDepartmentNumber;

    /**
     * 采购员
     */
    @JSONField(name = "purchase_id")
    private String purchaseId;

    /**
     * 采购单位
     */
    @JSONField(name = "purchase_unit_id")
    private String purchaseUnitId;

    /**
     * 可用库存
     */
    @JSONField(name = "qty_inv")
    private String qtyInv;

    /**
     * 注册证号
     */
    @JSONField(name = "refistration_number")
    private String refistrationNumber;

    /**
     * 描述
     */
    @JSONField(name = "remark")
    private String remark;

    /**
     * 销售单位
     */
    @JSONField(name = "sale_unit_id")
    private String saleUnitId;

    /**
     * 预警库存
     */
    @JSONField(name = "sec_inventory_qty")
    private String secInventoryQty;

    /**
     * 商品简称
     */
    @JSONField(name = "short_name")
    private String shortName;

    /**
     * 默认仓位
     */
    @JSONField(name = "space_id")
    private String spaceId;

    /**
     * 标准工时单位 (1 时，2 分，3 秒)
     */
    @JSONField(name = "standard_time_type")
    private String standardTimeType;

    /**
     * 默认仓库
     */
    @JSONField(name = "stock_id")
    private String stockId;

    /**
     * 库存单位
     */
    @JSONField(name = "store_unit_id")
    private String storeUnitId;

    /**
     * 销项税率
     */
    @JSONField(name = "tax_rate")
    private String taxRate;

    /**
     * 即时库存
     */
    @JSONField(name = "valid_qty")
    private String validQty;

    /**
     * 默认供应商
     */
    @JSONField(name = "vender_id")
    private String venderId;

    /**
     * 体积
     */
    @JSONField(name = "volume")
    private String volume;

    /**
     * 重量单位
     */
    @JSONField(name = "weight_unit_id")
    private String weightUnitId;

    /**
     * 宽
     */
    @JSONField(name = "wide")
    private String wide;
}
