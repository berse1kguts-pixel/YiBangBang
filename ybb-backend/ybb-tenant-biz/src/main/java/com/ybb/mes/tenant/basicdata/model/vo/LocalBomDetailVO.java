package com.ybb.mes.tenant.basicdata.model.vo;

import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.bom.entity.MdBomItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 本地 BOM 完整详情 VO（主单 + 用料分录明细）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocalBomDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * BOM 主档
     */
    private MdBom bom;

    /**
     * 用料明细分录列表
     */
    private List<MdBomItem> items;
}
