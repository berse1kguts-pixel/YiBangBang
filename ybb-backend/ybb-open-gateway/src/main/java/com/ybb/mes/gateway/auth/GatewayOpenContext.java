package com.ybb.mes.gateway.auth;

import com.ybb.mes.common.open.OpenPrincipal;

/**
 * 开放网关请求级鉴权上下文
 */
public final class GatewayOpenContext {

    private static final ThreadLocal<OpenPrincipal> HOLDER = new ThreadLocal<>();

    private GatewayOpenContext() {
    }

    public static void set(OpenPrincipal principal) {
        HOLDER.set(principal);
    }

    public static OpenPrincipal get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
