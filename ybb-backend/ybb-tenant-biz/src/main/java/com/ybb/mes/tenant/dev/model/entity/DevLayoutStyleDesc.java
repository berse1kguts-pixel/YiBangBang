package com.ybb.mes.tenant.dev.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 款式制版说明与工艺设计 (dev_layout_style_desc)
 *
 * <p>size_params 为 JSON 列，Java 侧以 String 承接合法 JSON 文本，避免额外 TypeHandler 配置。
 */
@Data
@TableName("dev_layout_style_desc")
public class DevLayoutStyleDesc implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String CONVERT_NONE = "NONE";
    public static final String CONVERT_CONVERTING = "CONVERTING";
    public static final String CONVERT_SUCCESS = "SUCCESS";
    public static final String CONVERT_FAILED = "FAILED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long productDevelopmentId;

    private String silhouette;

    private String fabricFeature;

    private String craftRequirement;

    /** 原始 CAD 图纸 URL (.dwg/.dxf) */
    private String cadFileUrl;

    /** 转码后 OCF 矢量切片地址（WebCAD 网页预览） */
    private String cadOcfUrl;

    /** NONE / CONVERTING / SUCCESS / FAILED */
    private String cadConvertStatus;

    /** 部位放码尺寸 JSON */
    private String sizeParams;

    /** 工艺详细说明富文本（HTML） */
    private String craftDescRich;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
