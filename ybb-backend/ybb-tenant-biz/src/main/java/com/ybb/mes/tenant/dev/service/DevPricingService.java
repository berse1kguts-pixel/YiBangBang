package com.ybb.mes.tenant.dev.service;

import com.ybb.mes.tenant.dev.model.dto.DevPricingSaveReq;
import com.ybb.mes.tenant.dev.model.vo.DevPricingDetailVO;

/**
 * 成本核价与确价业务
 */
public interface DevPricingService {

    DevPricingDetailVO get(Long projectId);

    /** 保存核价单并自动计算各 BOM 小计与单件基准总成本 */
    DevPricingDetailVO save(DevPricingSaveReq req);
}
