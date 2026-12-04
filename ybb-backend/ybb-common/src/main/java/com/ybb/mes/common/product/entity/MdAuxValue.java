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
 * 辅助属性值实体 (对应表 md_aux_value，来源金蝶 aux_attribute)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_aux_value")
public class MdAuxValue implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 金蝶属性值内码ID */
    private String kdId;

    /** 属性值编码 */
    private String number;

    /** 属性值名称 */
    private String name;

    /** 所属维度金蝶ID */
    private String typeKdId;

    /** 是否启用：1-是 0-否 */
    private Integer enable;

    /** 同步落地时间 */
    private LocalDateTime syncTime;
}
