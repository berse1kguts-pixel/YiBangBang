package com.ybb.mes.tenant.dev.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品开发与设计项目 (dev_product_development)
 *
 * <p>is_deleted 由 application.yml 的 mybatis-plus.global-config.db-config.logic-delete-field 全局接管，
 * 无需在实体上重复标注 @TableLogic。
 */
@Data
@TableName("dev_product_development")
public class DevProductDevelopment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审版状态：未提交 */
    public static final String REVIEW_DRAFT = "DRAFT";
    /** 审版状态：待审核 */
    public static final String REVIEW_PENDING = "PENDING";
    /** 审版状态：已通过 */
    public static final String REVIEW_APPROVED = "APPROVED";
    /** 审版状态：已驳回 */
    public static final String REVIEW_REJECTED = "REJECTED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 项目编号，如 PRJ202611001 */
    private String projectNo;

    private String projectName;

    private String styleNo;

    private String developWave;

    /** 计划上市时间 YYYY-MM-DD */
    private String launchTime;

    private String designLeaderId;

    private String designLeaderName;

    private String projectMembers;

    private String patternMakerId;

    private String patternMakerName;

    /** LUXURY / MID_HIGH / MID / MASS */
    private String brandPosition;

    private String styleTheme;

    private String targetCustomerTags;

    private String planFileUrl;

    private String trendReportUrl;

    /** 参考款式图 URL 列表（JSON Array 字符串） */
    private String referenceImages;

    /** 是否已制版：1-是 0-否 */
    private Integer isPattern;

    private LocalDateTime patternTime;

    private String reviewStatus;

    /** 是否已同步金蝶商品：1-是 0-否 */
    private Integer isSyncedKd;

    /** 金蝶物料/商品内码ID */
    private String kdMaterialId;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private String updatedBy;

    private LocalDateTime updatedTime;

    private Integer isDeleted;
}
