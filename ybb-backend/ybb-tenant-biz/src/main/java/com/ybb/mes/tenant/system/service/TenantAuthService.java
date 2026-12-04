package com.ybb.mes.tenant.system.service;

import com.ybb.mes.common.auth.LoginResult;
import com.ybb.mes.tenant.system.model.dto.TenantLoginReq;

public interface TenantAuthService {

    LoginResult login(TenantLoginReq req);

    LoginResult profile();

    void updateAvatar(String avatar);
}
