package com.ybb.mes.admin.model.vo;

import lombok.Data;

/**
 * 租户金蝶配置详情（密钥不回显明文，仅返回占位符）
 */
@Data
public class TenantKingdeeConfigVO {

    private String clientId;

    private String appKey;

    /** 已配置时返回占位符 ****** */
    private String appSecret;

    /** 已配置时返回占位符 ****** */
    private String signSecret;

    private String gatewayUrl;

    private String domain;

    private String outerInstanceId;

    private String accountId;

    private Integer autoSyncAuth;

    private Integer status;

    /** 同步策略模式：AUTO-智能混合(Webhook优先+定时兜底) POLLING_ONLY-纯定时轮询(无公网本地部署) */
    private String syncMode;

    /** 最近一次收到 Webhook 心跳时间 */
    private String lastWebhookTime;

    private String remark;

    /** 最近一次同步授权成功时间 */
    private String lastSyncTime;

    /** app-token 过期时间 */
    private String tokenExpireTime;
}
