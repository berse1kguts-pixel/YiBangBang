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
 * 商品图片/附件实体 (对应表 md_product_file)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_product_file")
public class MdProductFile implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 商品金蝶ID */
    private String productKdId;

    /** 类型：IMAGE-商品图片 SKU_IMAGE-SKU图片 ATTACHMENT-附件 */
    private String fileType;

    /** 金蝶 SKU 分录 ID（SKU_IMAGE 时有值，商品级图片为空） */
    private String skuId;

    /** SKU 编码（SKU_IMAGE 时有值） */
    private String skuNumber;

    /** 颜色属性值金蝶ID（对应金蝶 aux_id1，SKU_IMAGE 时有值） */
    private String aux1ValueId;

    /** 颜色名（对应金蝶 aux1_name，如红色/黑色，SKU_IMAGE 时有值） */
    private String aux1ValueName;

    /** 文件地址 */
    private String url;

    /** 排序 */
    private Integer sortNo;

    /** 同步落地时间 */
    private LocalDateTime syncTime;
}
