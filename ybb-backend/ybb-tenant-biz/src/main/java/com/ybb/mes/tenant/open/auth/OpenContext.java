package com.ybb.mes.tenant.open.auth;

import com.ybb.mes.common.open.OpenPrincipal;

/**
 * 开放接口调用上下文
 */
public final class OpenContext {

    private static final ThreadLocal<OpenPrincipal> HOLDER = new ThreadLocal<>();

    private OpenContext() {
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
