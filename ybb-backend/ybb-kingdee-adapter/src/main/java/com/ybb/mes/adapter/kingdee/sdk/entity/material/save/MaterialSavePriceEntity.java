package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品保存 - 商品价格分录 (PriceEntitySave)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSavePriceEntity {

    /**
     * 分录 id，新增分录时不填，修改分录时必填
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 条形码
     */
    @JSONField(name = "price_barcode")
    private String priceBarcode;

    /**
     * 参考成本
     */
    @JSONField(name = "price_cost_price")
    private String priceCostPrice;

    /**
     * 配送价
     */
    @JSONField(name = "price_distribution_price")
    private String priceDistributionPrice;

    /**
     * 最高采购价
     */
    @JSONField(name = "price_max_purchase_price")
    private String priceMaxPurchasePrice;

    /**
     * 最低含税采购价
     */
    @JSONField(name = "price_min_pur_tax_price")
    private String priceMinPurTaxPrice;

    /**
     * 最低销售价
     */
    @JSONField(name = "price_min_sales_price")
    private String priceMinSalesPrice;

    /**
     * 最近采购单价
     */
    @JSONField(name = "price_near_pur_price")
    private String priceNearPurPrice;

    /**
     * 最近采购含税单价
     */
    @JSONField(name = "price_near_pur_tax_price")
    private String priceNearPurTaxPrice;

    /**
     * 最近采购入库成本
     */
    @JSONField(name = "price_near_pur_unit_cost")
    private String priceNearPurUnitCost;

    /**
     * 最近销售单价
     */
    @JSONField(name = "price_near_sal_price")
    private String priceNearSalPrice;

    /**
     * 最近销售含税单价
     */
    @JSONField(name = "price_near_sal_tax_price")
    private String priceNearSalTaxPrice;

    /**
     * 最近成交供应商
     */
    @JSONField(name = "price_near_supplier")
    private String priceNearSupplier;

    /**
     * 委外价
     */
    @JSONField(name = "price_outsourceprice")
    private String priceOutsourceprice;

    /**
     * 采购价
     */
    @JSONField(name = "price_purchase_price")
    private String pricePurchasePrice;

    /**
     * 零售价
     */
    @JSONField(name = "price_retail_price")
    private String priceRetailPrice;

    /**
     * 批发价
     */
    @JSONField(name = "price_trade_price")
    private String priceTradePrice;

    /**
     * 统一会员价
     */
    @JSONField(name = "price_vip_price")
    private String priceVipPrice;

    /**
     * 价格等级 1
     */
    @JSONField(name = "price_sale_price1")
    private String priceSalePrice1;

    /**
     * 价格等级 2
     */
    @JSONField(name = "price_sale_price2")
    private String priceSalePrice2;

    /**
     * 价格等级 3
     */
    @JSONField(name = "price_sale_price3")
    private String priceSalePrice3;

    /**
     * 价格等级 4
     */
    @JSONField(name = "price_sale_price4")
    private String priceSalePrice4;

    /**
     * 价格等级 5
     */
    @JSONField(name = "price_sale_price5")
    private String priceSalePrice5;

    /**
     * 价格等级 6
     */
    @JSONField(name = "price_sale_price6")
    private String priceSalePrice6;

    /**
     * 价格等级 7
     */
    @JSONField(name = "price_sale_price7")
    private String priceSalePrice7;

    /**
     * 价格等级 8
     */
    @JSONField(name = "price_sale_price8")
    private String priceSalePrice8;

    /**
     * 价格等级 9
     */
    @JSONField(name = "price_sale_price9")
    private String priceSalePrice9;

    /**
     * 价格等级 10
     */
    @JSONField(name = "price_sale_price10")
    private String priceSalePrice10;

    /**
     * 价格单位 id
     */
    @JSONField(name = "price_unit_id")
    private String priceUnitId;

    /**
     * 价格单位名称
     */
    @JSONField(name = "price_unit_name")
    private String priceUnitName;

    /**
     * 价格单位编码
     */
    @JSONField(name = "price_unit_number")
    private String priceUnitNumber;
}
