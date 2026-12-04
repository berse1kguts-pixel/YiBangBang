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
 * 辅助属性维度实体 (对应表 md_aux_type，来源金蝶 aux_type)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_aux_type")
public class MdAuxType implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 金蝶属性维度内码ID */
    private String kdId;

    /** 维度编码 */
    private String number;

    /** 维度名称 */
    private String name;

    /** 上级维度金蝶ID */
    private String parentKdId;

    /** 是否启用：1-是 0-否 */
    private Integer enable;

    /** 同步落地时间 */
    private LocalDateTime syncTime;
}
