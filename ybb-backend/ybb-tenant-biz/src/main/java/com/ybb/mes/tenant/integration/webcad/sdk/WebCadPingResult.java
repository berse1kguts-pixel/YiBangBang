package com.ybb.mes.tenant.integration.webcad.sdk;

/**
 * WebCAD 网关轻量鉴权探测结果（纯 SDK 值对象）
 */
public record WebCadPingResult(boolean success, int httpStatus, String message, long costMs, String apiUrl) {

    public static WebCadPingResult ok(String message, int httpStatus, long costMs, String apiUrl) {
        return new WebCadPingResult(true, httpStatus, message, costMs, apiUrl);
    }

    public static WebCadPingResult fail(String message, int httpStatus, long costMs, String apiUrl) {
        return new WebCadPingResult(false, httpStatus, message, costMs, apiUrl);
    }
}
