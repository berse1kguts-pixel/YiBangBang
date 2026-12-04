package com.ybb.mes.admin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.admin.service.PlatformAuthService;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.JwtTokenUtil;
import com.ybb.mes.common.auth.LoginResult;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.auth.UserType;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.system.entity.SysPlatformUser;
import com.ybb.mes.common.system.mapper.SysPlatformUserMapper;
import com.ybb.mes.common.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PlatformAuthServiceImpl implements PlatformAuthService {

    private final SysPlatformUserMapper platformUserMapper;
    private final JwtTokenUtil jwtTokenUtil;

    @Override
    public LoginResult login(String username, String password) {
        SysPlatformUser user = platformUserMapper.selectOne(Wrappers.<SysPlatformUser>lambdaQuery()
                .eq(SysPlatformUser::getUsername, username));
        if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException("账号已停用，请联系管理员");
        }

        LoginUser loginUser = LoginUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .userType(UserType.PLATFORM)
                .admin(user.getIsSuper() != null && user.getIsSuper() == 1)
                .build();

        return LoginResult.builder()
                .token(jwtTokenUtil.create(loginUser))
                .userType(UserType.PLATFORM)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .admin(loginUser.isAdmin())
                .build();
    }

    @Override
    public LoginResult profile() {
        LoginUser current = AuthContext.require();
        SysPlatformUser user = platformUserMapper.selectById(current.getUserId());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return LoginResult.builder()
                .userType(UserType.PLATFORM)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .admin(user.getIsSuper() != null && user.getIsSuper() == 1)
                .build();
    }
}
