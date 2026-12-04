package com.ybb.mes.admin.model.vo;

import lombok.Data;

/**
 * WebCAD 配置连通性测试结果
 */
@Data
public class CadTestResult {

    private boolean success;

    private String message;

    /** 耗时（毫秒） */
    private long costMs;

    /** 实际探测的接口地址 */
    private String apiUrl;

    public static CadTestResult ok(String message, long costMs, String apiUrl) {
        CadTestResult r = new CadTestResult();
        r.success = true;
        r.message = message;
        r.costMs = costMs;
        r.apiUrl = apiUrl;
        return r;
    }

    public static CadTestResult fail(String message, long costMs, String apiUrl) {
        CadTestResult r = new CadTestResult();
        r.success = false;
        r.message = message;
        r.costMs = costMs;
        r.apiUrl = apiUrl;
        return r;
    }
}
