package com.ybb.mes.tenant.basicdata.model.vo;

import com.ybb.mes.common.product.entity.MdProduct;
import com.ybb.mes.common.product.entity.MdProductAuxValue;
import com.ybb.mes.common.product.entity.MdProductFile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 本地商品详情视图（基础信息 + 辅助属性 + 图片附件）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MdProductDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商品基础信息 */
    private MdProduct product;

    /** 辅助属性（维度 + 值） */
    private List<MdProductAuxValue> auxValues;

    /** 图片与附件 */
    private List<MdProductFile> files;
}
