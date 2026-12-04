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
 * 商品辅助属性值实体 (对应表 md_product_aux_value，商品-维度-值)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_product_aux_value")
public class MdProductAuxValue implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 商品金蝶ID */
    private String productKdId;

    /** 属性位序（对应金蝶 aux_id1..5） */
    private Integer slotNo;

    /** 属性维度金蝶ID */
    private String typeKdId;

    /** 属性维度名称 */
    private String typeName;

    /** 属性值金蝶ID */
    private String valueKdId;

    /** 属性值名称 */
    private String valueName;

    /** 展示排序 */
    private Integer sortNo;

    /** 同步落地时间 */
    private LocalDateTime syncTime;
}
