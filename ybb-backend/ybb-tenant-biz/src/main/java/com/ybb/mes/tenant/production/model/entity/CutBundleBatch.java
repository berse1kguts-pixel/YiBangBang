package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 裁片分包批次 (cut_bundle_batch)
 *
 * <p>一次分包操作生成一条批次主记录，批次下按扎保存明细（cut_bundle）。
 */
@Data
@TableName("cut_bundle_batch")
public class CutBundleBatch implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 分包批次号 */
    private String batchNo;

    private Long cutPlanId;

    private String cutPlanNo;

    private String scheduleNo;

    private Long bedId;

    private String bedNo;

    private String productNumber;

    private String productName;

    /** 批次扎数 */
    private Integer bundleCount;

    /** 批次总件数 */
    private BigDecimal totalQty;

    /** NORMAL-正常, VOID-已作废 */
    private String status;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
