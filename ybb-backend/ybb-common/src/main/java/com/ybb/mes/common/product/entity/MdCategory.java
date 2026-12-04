package com.ybb.mes.common.product.entity;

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
 * 商品类别实体 (对应表 md_category，来源金蝶 material_group)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_category")
public class MdCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 金蝶分类内码ID */
    private String kdId;

    /** 上级分类金蝶ID */
    private String parentKdId;

    /** 分类编码 */
    private String number;

    /** 分类名称 */
    private String name;

    /** 层级 */
    private Integer level;

    /** 是否末级：1-是 0-否 */
    private Integer isLeaf;

    /** 金蝶端更新时间 */
    private LocalDateTime kdModifyTime;

    /** 同步落地时间 */
    private LocalDateTime syncTime;
}
