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
 * BOM 主档实体 (对应表 md_bom)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_bom")
public class MdBom implements Serializable {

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
     * 金蝶 BOM 内码ID
     */
    private String kdId;

    /**
     * BOM 编码
     */
    private String number;

    /**
     * 父件商品/款号编码
     */
    private String productNumber;

    /**
     * 父件成衣名称
     */
    private String productName;

    /**
     * 成衣颜色属性
     */
    private String colorName;

    /**
     * 成衣尺码属性
     */
    private String sizeName;

    /**
     * 父件单位
     */
    private String productUnitName;

    /**
     * BOM 版本号
     */
    private String version;

    /**
     * 审核状态: C-已审核, A-创建/草稿, B-审核中
     */
    private String status;

    /**
     * 是否启用: 1-启用, 0-停用
     */
    private Integer enable;

    /**
     * 是否默认有效版本: 1-是, 0-否
     */
    private Integer isDefault;

    /**
     * 成品率(%)
     */
    private BigDecimal yield;

    /**
     * 金蝶端更新时间
     */
    private LocalDateTime kdModifyTime;

    /**
     * 同步落地时间
     */
    private LocalDateTime syncTime;

    /**
     * 关联 MES 工艺路线ID
     */
    private Long routingId;

    /**
     * 工艺路线绑定状态: UNBOUND-未绑定, BOUND-已绑定, NEED_REVIEW-待核验(BOM发生变更)
     */
    private String routingStatus;
}
