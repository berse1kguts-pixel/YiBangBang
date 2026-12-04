package com.ybb.mes.admin.service;

import com.ybb.mes.common.auth.LoginResult;

public interface PlatformAuthService {

    LoginResult login(String username, String password);

    LoginResult profile();
}
