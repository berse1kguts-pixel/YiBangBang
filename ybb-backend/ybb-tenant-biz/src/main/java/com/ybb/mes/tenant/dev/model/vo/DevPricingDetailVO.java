package com.ybb.mes.tenant.dev.model.vo;

import com.ybb.mes.tenant.dev.model.dto.DevPricingSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevFirmPricing;
import lombok.Data;

import java.util.List;

/**
 * 核价详情：费用汇总 + 面辅料 BOM 明细 + 颜色尺码
 */
@Data
public class DevPricingDetailVO {

    private Long projectId;

    private String projectNo;

    private String projectName;

    private String styleNo;

    private String reviewStatus;

    private DevFirmPricing pricing;

    private List<DevPricingSaveReq.BomItem> fabricBom;

    private List<DevPricingSaveReq.BomItem> accessoryBom;

    private List<String> styleColors;

    private List<String> styleSizes;
}
