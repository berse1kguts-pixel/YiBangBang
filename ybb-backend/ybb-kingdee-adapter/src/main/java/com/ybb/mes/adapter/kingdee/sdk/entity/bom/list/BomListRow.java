package com.ybb.mes.adapter.kingdee.sdk.entity.bom.list;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 金蝶 BOM 列表简要行数据
 */
@Data
public class BomListRow {

    /**
     * BOM 单金蝶内码 ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * BOM 编号
     */
    @JSONField(name = "number")
    private String number;

    /**
     * 父件商品 ID
     */
    @JSONField(name = "product_id")
    private String productId;

    /**
     * 父件编码
     */
    @JSONField(name = "product_number")
    private String productNumber;

    /**
     * 父件名称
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
     * 父件单位
     */
    @JSONField(name = "product_unit_name")
    private String productUnitName;

    /**
     * BOM 版本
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
     * 金蝶修改时间
     */
    @JSONField(name = "modify_time")
    private String modifyTime;

    /**
     * 创建时间
     */
    @JSONField(name = "create_time")
    private String createTime;

    /**
     * MES 本地比对状态: NOT_SYNCED-未同步, UP_TO_DATE-已是最新, OUTDATED-待更新(金蝶有变动)
     */
    private String syncStatus;

    /**
     * 同步状态文本描述
     */
    private String syncStatusDesc;

    /**
     * 本地 BOM ID (若已同步)
     */
    private Long localBomId;

    /**
     * 本地版本号
     */
    private String localVersion;

    /**
     * 本地最后同步时间
     */
    private String localSyncTime;

    /**
     * 绑定的工艺路线ID
     */
    private Long routingId;

    /**
     * 绑定的工艺路线名称
     */
    private String routingName;

    /**
     * 工艺路线就绪状态: UNBOUND-未绑定, BOUND-已绑定, NEED_REVIEW-待核验(BOM发生变更)
     */
    private String routingStatus;
}
