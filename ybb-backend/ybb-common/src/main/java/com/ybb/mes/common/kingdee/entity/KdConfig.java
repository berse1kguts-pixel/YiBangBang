package com.ybb.mes.common.kingdee.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 租户金蝶配置实体 (kd_config)
 *
 * <p>字段与金蝶云星辰开放平台「授权信息」/「应用详情」对齐：
 * 应用ID、授权Key、授权密钥、签名密钥、API网关、环境IDC域名、实例ID、账套ID。
 * 授权密钥 / 签名密钥 / app-token 均以 AES 密文存储，对外不返回明文。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("kd_config")
public class KdConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户编号（业务编号，如 1001） */
    private String tenantId;

    /** API 网关地址，默认 https://api.kingdee.com */
    private String serverUrl;

    /** 应用ID（clientId，请求头 X-Api-ClientID） */
    private String clientId;

    /** 授权Key（app_key，换取 app-token 使用） */
    private String appKey;

    /** 授权密钥（app_secret，AES 加密存储） */
    private String appSecret;

    /** 签名密钥（应用Secret，X-Api-Signature 签名使用，AES 加密存储） */
    private String signSecret;

    /** 环境IDC域名（业务请求头 X-GW-Router-Addr），如 https://tf.jdy.com */
    private String domain;

    /** 第三方实例ID（应用详情页获取，用于「主动获取授权」刷新密钥） */
    private String outerInstanceId;

    /** 账套ID（主动获取授权返回，多账套时用于匹配） */
    private String accountId;

    /** 最近一次成功获取的 app-token（AES 加密存储） */
    private String accessToken;

    /** app-token 过期时间 */
    private LocalDateTime tokenExpireTime;

    /** 最近一次主动同步授权的时间 */
    private LocalDateTime lastSyncTime;

    /** 自动更新密钥：1-启用 0-停用（金蝶 app_secret 每日刷新） */
    private Integer autoSyncAuth;

    /** 同步策略模式：AUTO-智能混合(Webhook优先+定时兜底) POLLING_ONLY-纯定时轮询(无公网本地部署) */
    private String syncMode;

    /** 最近一次收到 Webhook 事件的心跳时间 */
    private LocalDateTime lastWebhookTime;

    /** 状态：1-启用 0-停用 */
    private Integer status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
