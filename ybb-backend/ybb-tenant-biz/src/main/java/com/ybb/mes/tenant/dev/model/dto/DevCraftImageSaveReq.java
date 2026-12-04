package com.ybb.mes.tenant.dev.model.dto;

import lombok.Data;

/**
 * 保存单张工艺图纸入参
 */
@Data
public class DevCraftImageSaveReq {

    private Long projectId;

    private String imageUrl;

    private String imageName;

    private Integer sortOrder;
}
