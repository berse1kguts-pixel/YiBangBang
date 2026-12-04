package com.ybb.mes.admin.model.vo;

import lombok.Data;

/**
 * 主动获取授权（同步 app_key / app_secret / domain）结果
 */
@Data
public class SyncAuthResult {

    private boolean success;

    private String message;

    /** 本次是否发现并更新了授权信息（app_key / app_secret / domain 变化） */
    private boolean changed;

    /** 账套名称（金蝶返回） */
    private String accountName;

    /** 授权客户公司名称 */
    private String companyName;

    /** 环境 IDC 域名 */
    private String domain;

    /** 实例过期时间（yyyy-MM-dd HH:mm:ss），为空表示未返回 */
    private String expiresTime;

    public static SyncAuthResult ok(String message, boolean changed, String accountName,
                                    String companyName, String domain, String expiresTime) {
        SyncAuthResult r = new SyncAuthResult();
        r.success = true;
        r.message = message;
        r.changed = changed;
        r.accountName = accountName;
        r.companyName = companyName;
        r.domain = domain;
        r.expiresTime = expiresTime;
        return r;
    }

    public static SyncAuthResult fail(String message) {
        SyncAuthResult r = new SyncAuthResult();
        r.success = false;
        r.message = message;
        return r;
    }
}
