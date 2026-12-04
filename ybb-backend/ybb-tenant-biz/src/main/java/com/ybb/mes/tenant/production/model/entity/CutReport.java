package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 裁剪报工单 (cut_report)
 */
@Data
@TableName("cut_report")
public class CutReport implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 报工单号 */
    private String reportNo;

    /** 报工类型: CUTTING-裁剪报工, SEWING-缝制扫码报工 */
    private String reportType;

    /** 缝制报工专用：扎包/工序维度 */
    private Long bundleId;
    private String bundleNo;
    private Long routingId;
    private Long routingStepId;
    private String stepCode;
    private String stepName;
    private BigDecimal piecePrice;
    private BigDecimal wageAmount;
    private String workerId;

    private Long cutPlanId;

    private String cutPlanNo;

    private Long bedId;

    private String bedNo;

    private Long teamId;

    private String teamName;

    private String productNumber;

    private String productName;

    /** 本次报工总件数 */
    private BigDecimal totalQty;

    /** 报工来源: PC-电脑, QR-扫码 */
    private String source;

    private String reportUser;

    private LocalDateTime reportTime;

    private String remark;

    private LocalDateTime createdTime;
}
