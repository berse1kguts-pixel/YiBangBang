package com.ybb.mes.tenant.dev.model.vo;

import com.ybb.mes.tenant.dev.model.dto.DevLayoutSaveReq;
import com.ybb.mes.tenant.dev.model.dto.DevPricingSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevDesignReview;
import com.ybb.mes.tenant.dev.model.entity.DevFirmPricing;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import lombok.Data;

import java.util.List;

/**
 * 开发项目详情：一次性带出款式图、制版说明、放码尺寸、图纸相册、审版流转与核价单
 */
@Data
public class DevProjectDetailVO {

    private DevProductDevelopment project;

    private List<String> referenceImages;

    private DevLayoutStyleDesc layout;

    private List<DevLayoutSaveReq.SizeParam> sizeParams;

    private List<DevLayoutCraftImage> craftImages;

    private List<DevDesignReview> reviews;

    private DevFirmPricing pricing;

    private List<DevPricingSaveReq.BomItem> fabricBom;

    private List<DevPricingSaveReq.BomItem> accessoryBom;

    private List<String> styleColors;

    private List<String> styleSizes;
}
