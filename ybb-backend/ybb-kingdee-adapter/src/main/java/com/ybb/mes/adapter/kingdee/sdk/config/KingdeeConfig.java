package com.ybb.mes.adapter.kingdee.sdk.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;

/**
 * 金蝶云 SDK 核心配置实体
 * 独立于业务系统，封装金蝶 OpenAPI 所需的认证参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class KingdeeConfig {

    /**
     * 网关服务器地址 (如 https://api.kingdee.com)
     */
    @Builder.Default
    private String serverUrl = ApiConstants.DEFAULT_GATEWAY;

    /**
     * 路由域名 / 企业域 (如 https://tf.jdy.com)
     */
    private String domain;

    /**
     * 客户端 ID (Client ID)
     */
    private String clientId;

    /**
     * 客户端签名私钥 (Client Secret / Sign Secret)
     */
    private String clientSecret;

    /**
     * 网关签名密钥 (Sign Secret)
     */
    private String signSecret;

    /**
     * 已生效的访问 Token (若预先提供，SDK 无需每次自行发起鉴权请求)
     */
    private String token;

    /**
     * 应用 Key (App Key)
     */
    private String appKey;

    /**
     * 应用密钥 (App Secret)
     */
    private String appSecret;

    /**
     * 账套 / 实例 ID
     */
    private String accountId;

    /**
     * 快速构建工厂方法
     */
    public static KingdeeConfig of(String clientId, String clientSecret, String appKey, String appSecret) {
        return KingdeeConfig.builder()
                .clientId(clientId)
                .clientSecret(clientSecret)
                .appKey(appKey)
                .appSecret(appSecret)
                .build();
    }
}
