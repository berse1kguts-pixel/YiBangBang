package com.ybb.mes.tenant.integration.webcad.sdk;

import com.ybb.mes.common.cad.entity.CadConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * WebCAD SDK 核心配置实体（对标金蝶 KingdeeConfig）。
 *
 * <p>独立于业务系统，只封装调用华为云 WebCAD 开放平台所需的认证参数。
 * 由 {@code CadCredentialProvider} 读库解密后构造，密文不会进入 SDK。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class WebCadConfig {

    /** 网关地址，默认华为云 2D 转换网关 */
    @Builder.Default
    private String gatewayUrl = CadConfig.DEFAULT_GATEWAY;

    /** 服务接入 Key */
    private String appKey;

    /** 授权密钥（明文，仅存在于运行时内存） */
    private String appSecret;

    /** 连接超时（秒） */
    @Builder.Default
    private int connectTimeoutSeconds = 10;

    /** 读取超时（秒） */
    @Builder.Default
    private int readTimeoutSeconds = 30;

    public static WebCadConfig of(String appKey, String appSecret) {
        return WebCadConfig.builder().appKey(appKey).appSecret(appSecret).build();
    }
}
