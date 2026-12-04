package com.ybb.mes.admin.model.vo;

import lombok.Data;

/**
 * 金蝶配置连接测试结果（换取 app-token 是否成功）
 */
@Data
public class KingdeeTestResult {

    private boolean success;

    private String message;

    /** 耗时（毫秒） */
    private long costMs;

    /** 实际请求的接口地址（不含签名） */
    private String apiUrl;

    /** app-token 脱敏预览（前 8 位），便于确认拿到 token */
    private String tokenPreview;

    /** app-token 有效期至（yyyy-MM-dd HH:mm:ss） */
    private String expireTime;

    public static KingdeeTestResult ok(String message, long costMs, String apiUrl,
                                       String tokenPreview, String expireTime) {
        KingdeeTestResult r = new KingdeeTestResult();
        r.success = true;
        r.message = message;
        r.costMs = costMs;
        r.apiUrl = apiUrl;
        r.tokenPreview = tokenPreview;
        r.expireTime = expireTime;
        return r;
    }

    public static KingdeeTestResult fail(String message, long costMs, String apiUrl) {
        KingdeeTestResult r = new KingdeeTestResult();
        r.success = false;
        r.message = message;
        r.costMs = costMs;
        r.apiUrl = apiUrl;
        return r;
    }
}
