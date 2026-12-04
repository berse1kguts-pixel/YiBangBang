package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 金蝶商品保存（新增 / 修改）请求体
 * 对应官方文档「商品保存」body 参数，id 为空代表新增，id 不为空代表更新
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSaveParams {

    /**
     * 计量单位 id (必填)
     */
    @JSONField(name = "base_unit_id")
    private String baseUnitId;

    /**
     * 商品名称 (必填)
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 预警天数
     */
    @JSONField(name = "alarm_day")
    private String alarmDay;

    /**
     * 附件地址
     */
    @JSONField(name = "attachments_url")
    private List<MaterialSaveAttachment> attachmentsUrl;

    /**
     * 辅助属性
     */
    @JSONField(name = "aux_entity")
    private List<MaterialSaveAuxEntity> auxEntity;

    /**
     * 报表辅助单位
     */
    @JSONField(name = "aux_unit_id")
    private String auxUnitId;

    /**
     * 条形码
     */
    @JSONField(name = "barcode")
    private String barcode;

    /**
     * 商品条码
     */
    @JSONField(name = "barcode_entity")
    private List<MaterialSaveBarcodeEntity> barcodeEntity;

    /**
     * 套装信息对象
     */
    @JSONField(name = "bomentity")
    private List<MaterialSaveBomEntity> bomEntity;

    /**
     * 品牌 id
     */
    @JSONField(name = "brand_id")
    private String brandId;

    /**
     * 品牌编码
     */
    @JSONField(name = "brand_number")
    private String brandNumber;

    /**
     * 商品类型 (普通：1、套装：2、服务：3)，不填默认 1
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
     * 商品类型为套装时传递：套装分摊规则，1：按金额分摊，2：按成本分摊
     */
    @JSONField(name = "computation_rule")
    private Integer computationRule;

    /**
     * 换算单位 1
     */
    @JSONField(name = "conversion_unit1_id")
    private String conversionUnit1Id;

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
     * 成本计算方法, 1：移动平均法，2：加权平均法，3：先进先出法
     */
    @JSONField(name = "cost_method")
    private String costMethod;

    /**
     * 自定义字段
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
     * 辅助单位 1，启动多单位才需要传递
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
     * 商品 id，新增不填，更新时必填 (id 为空时代表新增)
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 是否忽略告警信息 (如：商品名称已存在) 保存商品
     */
    @JSONField(name = "ignore_warn")
    private Boolean ignoreWarn;

    /**
     * 商品图片，商品图片服务器连接 (上传图片接口的返回值) 的集合
     */
    @JSONField(name = "images")
    private List<String> images;

    /**
     * 进项税率
     */
    @JSONField(name = "in_tax_rate")
    private String inTaxRate;

    /**
     * 库存管理方式, 0：统一库存，1：分仓库存，默认统一库存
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
     * 是否启用辅助属性，默认 false
     */
    @JSONField(name = "is_asst_attr")
    private Boolean isAsstAttr;

    /**
     * 按辅助属性核算成本，默认 false
     */
    @JSONField(name = "is_aux_cost")
    private Boolean isAuxCost;

    /**
     * 按批次核算成本，默认 false
     */
    @JSONField(name = "is_bat_ch_cost")
    private Boolean isBatChCost;

    /**
     * 是否启用批次管理
     */
    @JSONField(name = "is_batch")
    private Boolean isBatch;

    /**
     * 是否启浮动单位，默认 false，不启用
     */
    @JSONField(name = "is_float")
    private Boolean isFloat;

    /**
     * 库存预警：根据辅助属性设置
     */
    @JSONField(name = "is_inv_aux_set")
    private Boolean isInvAuxSet;

    /**
     * 是否启用保质期
     */
    @JSONField(name = "is_kf_period")
    private Boolean isKfPeriod;

    /**
     * 生产检验，默认 false
     */
    @JSONField(name = "is_mo_inspect")
    private Boolean isMoInspect;

    /**
     * 是否启用多单位，默认 false，不启用
     */
    @JSONField(name = "is_multi_unit")
    private Boolean isMultiUnit;

    /**
     * 是否可委外，默认 false (购买生产模块才传)
     */
    @JSONField(name = "is_out_source")
    private Boolean isOutSource;

    /**
     * 采购检验，默认 false
     */
    @JSONField(name = "is_pur_inspect")
    private Boolean isPurInspect;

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
     * 是否可自制，默认 false (购买生产模块才传)
     */
    @JSONField(name = "is_self_restraint")
    private Boolean isSelfRestraint;

    /**
     * 是否启用序列号管理
     */
    @JSONField(name = "is_serial")
    private Boolean isSerial;

    /**
     * 委外检验，默认 false
     */
    @JSONField(name = "is_subm_inspect")
    private Boolean isSubmInspect;

    /**
     * 是否可为子件
     */
    @JSONField(name = "is_subpart")
    private Boolean isSubpart;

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
     * 保质期单位，1：天，2：月，3：年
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
     * 规格型号
     */
    @JSONField(name = "model")
    private String model;

    /**
     * 商品标签编码，多个标签使用英文逗号分隔
     */
    @JSONField(name = "mul_label_number")
    private String mulLabelNumber;

    /**
     * 净重
     */
    @JSONField(name = "net_weight")
    private String netWeight;

    /**
     * 商品编码，不传递则由后台生成 (不设置编码规则时和更新时必传)
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 商品类别 id (与 parent_number 二选一)
     */
    @JSONField(name = "parent_id")
    private String parentId;

    /**
     * 商品类别编码 (与 parent_id 二选一)
     */
    @JSONField(name = "parent_number")
    private String parentNumber;

    /**
     * 商品价格
     */
    @JSONField(name = "price_entity")
    private List<MaterialSavePriceEntity> priceEntity;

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
     * 默认生产车间 id (与 product_department_number 二选一)
     */
    @JSONField(name = "product_department_id")
    private String productDepartmentId;

    /**
     * 默认生产车间编码 (与 product_department_id 二选一)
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
     * 默认仓位
     */
    @JSONField(name = "space_id")
    private String spaceId;

    /**
     * 默认仓库
     */
    @JSONField(name = "stock_id")
    private String stockId;

    /**
     * 库存管理，只有当 inv_mgr_type 为 1 时才会生效
     */
    @JSONField(name = "store_entity")
    private List<MaterialSaveStoreEntity> storeEntity;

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
     * 体积单位
     */
    @JSONField(name = "volume_unit_id")
    private String volumeUnitId;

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
