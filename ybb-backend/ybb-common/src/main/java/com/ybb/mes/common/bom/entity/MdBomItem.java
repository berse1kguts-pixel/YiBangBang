package com.ybb.mes.common.bom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BOM 用料明细实体 (对应表 md_bom_item)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_bom_item")
public class MdBomItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 本地主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户ID
     */
    private String tenantId;

    /**
     * 本地 md_bom.id
     */
    private Long bomId;

    /**
     * 分录行号/项次
     */
    private Integer seq;

    /**
     * 子件物料金蝶ID
     */
    private String materialId;

    /**
     * 子件物料编码
     */
    private String materialNumber;

    /**
     * 子件物料名称
     */
    private String materialName;

    /**
     * 子件单位金蝶ID
     */
    private String materialUnitId;

    /**
     * 子件单位名称
     */
    private String materialUnitName;

    /**
     * 辅助属性组合ID (金蝶 aux_prop_id)
     */
    private String auxPropId;

    /**
     * 辅助属性名称 (如: 红色/S)
     */
    private String auxPropName;

    /**
     * 辅助属性 - 颜色 (如: 红色)
     */
    private String colorName;

    /**
     * 辅助属性 - 尺码 (如: S / M / L / XL)
     */
    private String sizeName;

    /**
     * 用量分子 (定额用量)
     */
    private BigDecimal dosageNumerator;

    /**
     * 用量分母 (基数)
     */
    private BigDecimal dosageDenominator;

    /**
     * 损耗率(%)
     */
    private BigDecimal scrap;

    /**
     * 固定损耗
     */
    private BigDecimal fixedLoss;

    /**
     * 用料位置 (如 大身/领子/袖口/口袋)
     */
    private String machinepos;

    /**
     * 规格型号
     */
    private String model;

    /**
     * 子件备注
     */
    private String materialRemark;

    /**
     * 同步时间
     */
    private LocalDateTime syncTime;
}
