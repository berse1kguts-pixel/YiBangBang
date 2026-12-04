package com.ybb.mes.common.storage.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 标准 S3 / MinIO 专属配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class S3ProviderConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * S3 / MinIO 服务端点 (如 http://127.0.0.1:9000)
     */
    @Builder.Default
    private String endpoint = "http://127.0.0.1:9000";

    /**
     * 存储桶名称
     */
    @Builder.Default
    private String bucket = "ybb-mes";

    /**
     * 访问密钥 Access Key
     */
    @Builder.Default
    private String accessKey = "minioadmin";

    /**
     * 安全密钥 Secret Key
     */
    @Builder.Default
    private String secretKey = "minioadmin";

    /**
     * 是否启用 PathStyle 访问模式 (MinIO / 自建 S3 必须为 true)
     */
    @Builder.Default
    private boolean pathStyleAccess = true;
}
