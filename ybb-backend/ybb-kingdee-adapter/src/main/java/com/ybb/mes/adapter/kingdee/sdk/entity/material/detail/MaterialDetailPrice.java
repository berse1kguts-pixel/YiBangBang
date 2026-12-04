package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品价格分录（PriceEntityDetails）
 * <p>
 * 字段说明见《商品详情》文档 PriceEntityDetails 表。
 * 金额字段金蝶以字符串返回，保持 string 绑定。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDetailPrice {

    /** id */
    @JSONField(name = "id")
    private String id;

    /** 辅助属性id */
    @JSONField(name = "price_aux_id")
    private String priceAuxId;

    /** 辅助属性1id */
    @JSONField(name = "price_aux_id1")
    private String priceAuxId1;

    /** 辅助属性2id */
    @JSONField(name = "price_aux_id2")
    private String priceAuxId2;

    /** 辅助属性3id */
    @JSONField(name = "price_aux_id3")
    private String priceAuxId3;

    /** 辅助属性4id */
    @JSONField(name = "price_aux_id4")
    private String priceAuxId4;

    /** 辅助属性5id */
    @JSONField(name = "price_aux_id5")
    private String priceAuxId5;

    /** 辅助属性1名称 */
    @JSONField(name = "price_aux_name1")
    private String priceAuxName1;

    /** 辅助属性2名称 */
    @JSONField(name = "price_aux_name2")
    private String priceAuxName2;

    /** 辅助属性3名称 */
    @JSONField(name = "price_aux_name3")
    private String priceAuxName3;

    /** 辅助属性4名称 */
    @JSONField(name = "price_aux_name4")
    private String priceAuxName4;

    /** 辅助属性5名称 */
    @JSONField(name = "price_aux_name5")
    private String priceAuxName5;

    /** 辅助属性1编码 */
    @JSONField(name = "price_aux_number1")
    private String priceAuxNumber1;

    /** 辅助属性2编码 */
    @JSONField(name = "price_aux_number2")
    private String priceAuxNumber2;

    /** 辅助属性3编码 */
    @JSONField(name = "price_aux_number3")
    private String priceAuxNumber3;

    /** 辅助属性4编码 */
    @JSONField(name = "price_aux_number4")
    private String priceAuxNumber4;

    /** 辅助属性5编码 */
    @JSONField(name = "price_aux_number5")
    private String priceAuxNumber5;

    /** 条形码 */
    @JSONField(name = "price_barcode")
    private String priceBarcode;

    /** 参考成本 */
    @JSONField(name = "price_cost_price")
    private String priceCostPrice;

    /** 配送价 */
    @JSONField(name = "price_distribution_price")
    private String priceDistributionPrice;

    /** 最高采购价 */
    @JSONField(name = "price_max_purchase_price")
    private String priceMaxPurchasePrice;

    /** 最低含税采购价 */
    @JSONField(name = "price_min_pur_tax_price")
    private String priceMinPurTaxPrice;

    /** 最低销售价 */
    @JSONField(name = "price_min_sales_price")
    private String priceMinSalesPrice;

    /** 最近采购单价 */
    @JSONField(name = "price_near_pur_price")
    private String priceNearPurPrice;

    /** 最近采购含税单价 */
    @JSONField(name = "price_near_pur_tax_price")
    private String priceNearPurTaxPrice;

    /** 最近采购入库成本 */
    @JSONField(name = "price_near_pur_unit_cost")
    private String priceNearPurUnitCost;

    /** 最近销售单价 */
    @JSONField(name = "price_near_sal_price")
    private String priceNearSalPrice;

    /** 最近销售含税单价 */
    @JSONField(name = "price_near_sal_tax_price")
    private String priceNearSalTaxPrice;

    /** 最近成交供应商 */
    @JSONField(name = "price_near_supplier")
    private String priceNearSupplier;

    /** 委外价 */
    @JSONField(name = "price_outsourceprice")
    private String priceOutsourceprice;

    /** 采购价 */
    @JSONField(name = "price_purchase_price")
    private String pricePurchasePrice;

    /** 零售价 */
    @JSONField(name = "price_retail_price")
    private String priceRetailPrice;

    /** 价格等级1 */
    @JSONField(name = "price_sale_price1")
    private String priceSalePrice1;

    /** 价格等级2 */
    @JSONField(name = "price_sale_price2")
    private String priceSalePrice2;

    /** 价格等级3 */
    @JSONField(name = "price_sale_price3")
    private String priceSalePrice3;

    /** 价格等级4 */
    @JSONField(name = "price_sale_price4")
    private String priceSalePrice4;

    /** 价格等级5 */
    @JSONField(name = "price_sale_price5")
    private String priceSalePrice5;

    /** 价格等级6 */
    @JSONField(name = "price_sale_price6")
    private String priceSalePrice6;

    /** 价格等级7 */
    @JSONField(name = "price_sale_price7")
    private String priceSalePrice7;

    /** 价格等级8 */
    @JSONField(name = "price_sale_price8")
    private String priceSalePrice8;

    /** 价格等级9 */
    @JSONField(name = "price_sale_price9")
    private String priceSalePrice9;

    /** 价格等级10 */
    @JSONField(name = "price_sale_price10")
    private String priceSalePrice10;

    /** 批发价 */
    @JSONField(name = "price_trade_price")
    private String priceTradePrice;

    /** 价格单位id */
    @JSONField(name = "price_unit_id")
    private String priceUnitId;

    /** 价格单位名称 */
    @JSONField(name = "price_unit_name")
    private String priceUnitName;

    /** 价格单位编码 */
    @JSONField(name = "price_unit_number")
    private String priceUnitNumber;

    /** 统一会员价 */
    @JSONField(name = "price_vip_price")
    private String priceVipPrice;

}
