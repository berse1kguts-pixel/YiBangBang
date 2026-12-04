package com.ybb.mes.tenant.support;

import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.common.kingdee.entity.KdConfig;

/**
 * 业务层与金蝶 SDK 配置适配工具
 * 负责将系统持久层实体 (KdConfig) 转换为 SDK 独立入参配置 (KingdeeConfig)
 */
public final class SdkConfigAdapter {

    private SdkConfigAdapter() {
    }

    /**
     * 将持久层解密后的 KdConfig 转换为 SDK 独立配置
     */
    public static KingdeeConfig toKingdeeConfig(KdConfig kdConfig) {
        if (kdConfig == null) {
            throw new IllegalArgumentException("金蝶配置 KdConfig 实体不能为空");
        }
        return KingdeeConfig.builder()
                .serverUrl(kdConfig.getServerUrl())
                .domain(kdConfig.getDomain())
                .clientId(kdConfig.getClientId())
                .clientSecret(kdConfig.getSignSecret())
                .signSecret(kdConfig.getSignSecret())
                .token(kdConfig.getAccessToken())
                .appKey(kdConfig.getAppKey())
                .appSecret(kdConfig.getAppSecret())
                .accountId(kdConfig.getAccountId())
                .build();
    }
}
