package com.ybb.mes.common.storage.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * SeaweedFS 专属配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeaweedProviderConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * Filer HTTP REST API 根地址 (默认 http://127.0.0.1:8888)
     */
    @Builder.Default
    private String filerUrl = "http://127.0.0.1:8888";

    /**
     * S3 端点地址 (如果 SeaweedFS 开启了 -s3，默认 http://127.0.0.1:8333)
     */
    @Builder.Default
    private String s3Endpoint = "http://127.0.0.1:8333";

    /**
     * 存储桶名称 / 根目录名
     */
    @Builder.Default
    private String bucket = "ybb-mes";

    /**
     * S3 访问密钥 Access Key
     */
    @Builder.Default
    private String accessKey = "any-user";

    /**
     * S3 访问私钥 Secret Key
     */
    @Builder.Default
    private String secretKey = "any-password";

    /**
     * 是否优先使用高性能、零 SDK 依赖的 Filer HTTP 原生协议
     */
    @Builder.Default
    private boolean preferFilerHttp = true;
}
