package com.ybb.mes.tenant.system.service;

import com.ybb.mes.tenant.system.model.dto.TenantInfoReq;
import com.ybb.mes.tenant.system.model.vo.TenantInfoVO;

/**
 * 企业信息（企业端维护自己的名称、LOGO、联系方式等）
 */
public interface TenantInfoService {

    TenantInfoVO get();

    void update(TenantInfoReq req);
}
