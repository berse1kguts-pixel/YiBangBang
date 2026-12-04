package com.ybb.mes.admin.model.dto;

import lombok.Data;

/**
 * 租户金蝶配置保存入参
 *
 * <p>密钥字段（appSecret / signSecret）留空或传占位符表示不修改已保存的密钥。
 */
@Data
public class TenantKingdeeConfigReq {

    /** 应用ID */
    private String clientId;

    /** 授权Key */
    private String appKey;

    /** 授权密钥 */
    private String appSecret;

    /** 签名密钥（应用Secret） */
    private String signSecret;

    /** API网关地址 */
    private String gatewayUrl;

    /** 环境IDC域名 */
    private String domain;

    /** 实例ID */
    private String outerInstanceId;

    /** 账套ID */
    private String accountId;

    /** 自动更新密钥：1-启用 0-停用 */
    private Integer autoSyncAuth;

    /** 状态：1-启用 0-停用 */
    private Integer status;

    /** 同步策略模式：AUTO-智能混合(Webhook优先+定时兜底) POLLING_ONLY-纯定时轮询(无公网本地部署) */
    private String syncMode;

    private String remark;
}
