package com.ybb.mes.tenant.basicdata.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 本地 MES BOM 列表行 VO（聚合 BOM 主档及关联的工艺路线就绪状态）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocalBomPageRowVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tenantId;
    private String kdId;
    private String number;
    private String productNumber;
    private String productName;
    private String colorName;
    private String sizeName;
    private String productUnitName;
    private String version;
    private String status;
    private Integer enable;
    private Integer isDefault;
    private BigDecimal yield;
    private LocalDateTime kdModifyTime;
    private LocalDateTime syncTime;

    /**
     * 关联的工艺路线ID
     */
    private Long routingId;

    /**
     * 工艺路线编码
     */
    private String routingCode;

    /**
     * 工艺路线名称 (如 男装T恤标准生产路线)
     */
    private String routingName;

    /**
     * 工序道数
     */
    private Integer stepCount;

    /**
     * BOM 子项用料分录数量
     */
    private Integer itemCount;

    /**
     * 工艺状态: UNBOUND-未绑定, BOUND-已绑定生效, NEED_REVIEW-待核验(BOM发生变更)
     */
    private String routingStatus;

    /**
     * BOM/物料属性类型: GARMENT-自制成衣(成品), SEMI_FINISHED-自制半成品, CUT_PIECE-裁片
     */
    private String bomType;

    /**
     * 层级: 1-顶层成衣, 2-二级部件/半成品, 3-三级裁片
     */
    private Integer level;

    /**
     * 所属上级父件商品编码 (若被上层 BOM 引用)
     */
    private String parentProductNumber;

    /**
     * 树形子节点 (下级半成品/部件 BOM)
     */
    private java.util.List<LocalBomPageRowVO> children;
}
