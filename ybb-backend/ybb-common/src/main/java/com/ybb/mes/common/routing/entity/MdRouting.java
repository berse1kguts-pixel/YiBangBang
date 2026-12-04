package com.ybb.mes.common.routing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工艺路线主档 (对应表 md_routing)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_routing")
public class MdRouting implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户编号
     */
    private String tenantId;

    /**
     * 工艺路线编码
     */
    private String routingCode;

    /**
     * 工艺路线名称
     */
    private String routingName;

    /**
     * 关联成衣款号
     */
    private String productNumber;

    /**
     * 路线版本 (如 V1.0, V2.0)
     */
    private String version;

    /**
     * 默认绑定的 BOM ID
     */
    private Long bomId;

    /**
     * 状态: 1-正常生效, 2-已归档(过季/废弃)
     */
    private Integer status;

    /**
     * 整件总标准工时 (秒)
     */
    private java.math.BigDecimal totalStdHour;

    /**
     * 整件计件总工价 (元)
     */
    private java.math.BigDecimal totalPiecePrice;

    /**
     * 备注
     */
    private String remark;

    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
