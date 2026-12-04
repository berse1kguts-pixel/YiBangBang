package com.ybb.mes.common.storage;

/**
 * 存储服务类型枚举
 */
public enum StorageType {
    /**
     * SeaweedFS（默认推荐：极低内存、高吞吐、兼容 S3 与 Filer REST）
     */
    SEAWEED,

    /**
     * 本地磁盘存储 + Nginx 静态目录托管（零额外中间件）
     */
    LOCAL,

    /**
     * 标准 S3 协议（适用于 MinIO、AWS S3、阿里云 OSS、腾讯云 COS 等）
     */
    S3,

    /**
     * MinIO 专属标识（等同于 S3 协议实现）
     */
    MINIO;

    public static StorageType fromString(String val) {
        if (val == null || val.isBlank()) {
            return SEAWEED;
        }
        try {
            return StorageType.valueOf(val.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return SEAWEED;
        }
    }
}
