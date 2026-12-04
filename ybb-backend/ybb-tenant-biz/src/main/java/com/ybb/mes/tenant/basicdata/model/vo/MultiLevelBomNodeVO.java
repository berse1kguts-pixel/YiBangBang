package com.ybb.mes.tenant.basicdata.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 多级 BOM 物料树节点 VO (顶层成衣 -> 二级半成品/部件 -> 三级裁片 -> 四级外购面料/辅料)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MultiLevelBomNodeVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 节点层级 (1, 2, 3, 4...)
     */
    private Integer level;

    /**
     * 节点类型: FINISHED-成品成衣, SEMI_FINISHED-半成品/部件, CUT_PIECE-裁片, RAW_MATERIAL-外购原料, ACCESSORY-外购辅料
     */
    private String nodeType;

    /**
     * 物料编码
     */
    private String materialNumber;

    /**
     * 物料名称
     */
    private String materialName;

    /**
     * 颜色
     */
    private String colorName;

    /**
     * 尺码
     */
    private String sizeName;

    /**
     * 计量单位
     */
    private String unitName;

    /**
     * 单件定额用量
     */
    private BigDecimal dosage;

    /**
     * 损耗率(%)
     */
    private BigDecimal scrap;

    /**
     * 用料位置 (如 大身/领子/袖口)
     */
    private String machinepos;

    /**
     * 本节点关联的 BOM ID (若有自身配方)
     */
    private Long bomId;

    /**
     * 本节点关联的 BOM 编码
     */
    private String bomNumber;

    /**
     * 本节点关联的工艺路线名称 (若已配置车间路线)
     */
    private String routingName;

    /**
     * 下级子件列表
     */
    private List<MultiLevelBomNodeVO> children;
}
