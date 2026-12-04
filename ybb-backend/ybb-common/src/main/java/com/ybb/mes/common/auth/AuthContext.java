package com.ybb.mes.common.auth;

import com.ybb.mes.common.exception.BizException;

/**
 * 当前请求登录用户上下文（ThreadLocal）
 */
public final class AuthContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return user;
    }

    /** 当前租户编号 */
    public static String tenantId() {
        return require().getTenantId();
    }

    public static boolean isAdmin() {
        LoginUser user = HOLDER.get();
        return user != null && user.isAdmin();
    }

    /** 仅租户超级管理员可操作 */
    public static void requireTenantAdmin() {
        LoginUser user = require();
        if (!UserType.TENANT.equals(user.getUserType())) {
            throw new BizException(403, "无权访问企业端接口");
        }
        if (!user.isAdmin()) {
            throw new BizException(403, "仅企业超级管理员可操作");
        }
    }

    public static void clear() {
        HOLDER.remove();
    }
}
