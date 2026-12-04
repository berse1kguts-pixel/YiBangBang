package com.ybb.mes.tenant.quality.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * AI 拍照快检极简提交请求
 */
@Data
public class AiPhotoQcSubmitDTO {

    /** 扎号（由扫码菲票获得） */
    @NotBlank(message = "请先扫描菲票扎号")
    private String bundleNo;

    /** 检验工段: CUT / SEW / PACK */
    private String inspectStage;

    /** 现场拍照图片 URL 列表 */
    @NotEmpty(message = "请至少上传一张现场质检照片")
    private List<String> photoUrls;

    /** 检验员ID（代报工场景） */
    private Long inspectorId;

    /** 检验员姓名（代报工场景） */
    private String inspectorName;
}
