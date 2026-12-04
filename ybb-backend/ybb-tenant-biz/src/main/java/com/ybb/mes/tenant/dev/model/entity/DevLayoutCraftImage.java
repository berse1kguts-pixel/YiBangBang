package com.ybb.mes.tenant.dev.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 制版工艺图纸与相册 (dev_layout_craft_image)
 */
@Data
@TableName("dev_layout_craft_image")
public class DevLayoutCraftImage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long productDevelopmentId;

    private String imageUrl;

    private String imageName;

    private Integer sortOrder;

    private LocalDateTime createdTime;
}
