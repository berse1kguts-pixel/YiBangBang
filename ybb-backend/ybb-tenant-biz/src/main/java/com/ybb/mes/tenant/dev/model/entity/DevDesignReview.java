package com.ybb.mes.tenant.dev.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设计评审与审版记录 (dev_design_review)
 */
@Data
@TableName("dev_design_review")
public class DevDesignReview implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long productDevelopmentId;

    /** APPROVED / REJECTED */
    private String reviewStatus;

    private String reviewRemark;

    private String reviewerId;

    private String reviewerName;

    private LocalDateTime reviewTime;

    private LocalDateTime createdTime;
}
