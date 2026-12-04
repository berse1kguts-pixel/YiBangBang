package com.ybb.mes.common.storage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 统一对象存储 OSS 配置根属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "ybb.oss")
public class OssProperties {

    /**
     * 当前激活的 Provider 标识: seaweed(默认), local, s3, minio
     */
    private String activeProvider = "seaweed";

    /**
     * 外部公网/客户端访问的基础域名或前缀（如 http://192.168.114.100:18089）
     */
    private String domain = "";

    /**
     * SeaweedFS Provider 专属配置实体
     */
    private SeaweedProviderConfig seaweed = new SeaweedProviderConfig();

    /**
     * Local 本地磁盘 Provider 专属配置实体
     */
    private LocalProviderConfig local = new LocalProviderConfig();

    /**
     * S3 / MinIO Provider 专属配置实体
     */
    private S3ProviderConfig s3 = new S3ProviderConfig();
}
