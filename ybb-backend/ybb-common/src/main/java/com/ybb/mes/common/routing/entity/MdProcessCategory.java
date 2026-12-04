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
 * 工艺大类主档 (对应表 md_process_category)
 * 预置大类：CUT 裁剪、SEW 缝制、PACK 包装
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_process_category")
public class MdProcessCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户号
     */
    private String tenantId;

    /**
     * 大类编码 (CUT / SEW / PACK)
     */
    private String categoryCode;

    /**
     * 大类名称 (裁剪 / 缝制 / 包装)
     */
    private String categoryName;

    /**
     * 图标标识 (如 scissor, skin, fire, archive, check-circle, tool, tag, experiment)
     */
    private String icon;

    /**
     * 展示顺序
     */
    private Integer sortNo;

    /**
     * 状态 1-启用 0-停用
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
