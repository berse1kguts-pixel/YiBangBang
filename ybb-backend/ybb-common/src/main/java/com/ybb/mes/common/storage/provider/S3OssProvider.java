package com.ybb.mes.common.storage.provider;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.storage.AbstractOssProvider;
import com.ybb.mes.common.storage.UploadRequest;
import com.ybb.mes.common.storage.config.OssProperties;
import com.ybb.mes.common.storage.config.S3ProviderConfig;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/**
 * 标准 S3 / MinIO 对象存储 Provider 实现（支持 MinIO、AWS S3、SeaweedFS-S3 网关、阿里云 OSS 等）
 */
@Slf4j
@Component("s3OssProvider")
public class S3OssProvider extends AbstractOssProvider {

    public static final String PROVIDER_NAME = "s3";

    private volatile MinioClient minioClient;
    private volatile boolean bucketInitialized = false;

    public S3OssProvider(OssProperties ossProperties) {
        super(ossProperties);
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    private S3ProviderConfig getConfig() {
        return ossProperties.getS3();
    }

    private MinioClient getClient() {
        if (minioClient == null) {
            synchronized (this) {
                if (minioClient == null) {
                    S3ProviderConfig cfg = getConfig();
                    minioClient = MinioClient.builder()
                            .endpoint(cfg.getEndpoint())
                            .credentials(cfg.getAccessKey(), cfg.getSecretKey())
                            .build();
                }
            }
        }
        return minioClient;
    }

    private void ensureBucket(MinioClient client, String bucket) {
        if (!bucketInitialized) {
            synchronized (this) {
                if (!bucketInitialized) {
                    try {
                        boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
                        if (!exists) {
                            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                            log.info("[S3] 存储桶自动创建: bucket={}", bucket);
                        }
                        bucketInitialized = true;
                    } catch (Exception e) {
                        log.warn("[S3] 检查/创建存储桶异常: bucket={}, msg={}", bucket, e.getMessage());
                    }
                }
            }
        }
    }

    @Override
    protected long doUpload(UploadRequest request, String objectKey) throws Exception {
        MinioClient client = getClient();
        String bucket = getConfig().getBucket();
        ensureBucket(client, bucket);

        long size = request.getSize();
        long partSize = size > 0 && size <= 5 * 1024 * 1024 ? -1 : 10 * 1024 * 1024;

        client.putObject(
                PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectKey)
                        .stream(request.getInputStream(), size, partSize)
                        .contentType(StrUtil.isNotBlank(request.getContentType()) ? request.getContentType() : "application/octet-stream")
                        .build()
        );
        return size;
    }

    @Override
    protected InputStream doDownload(String objectKey) throws Exception {
        MinioClient client = getClient();
        String bucket = getConfig().getBucket();
        return client.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectKey)
                        .build()
        );
    }

    @Override
    protected void doDelete(String objectKey) throws Exception {
        MinioClient client = getClient();
        String bucket = getConfig().getBucket();
        client.removeObject(
                RemoveObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectKey)
                        .build()
        );
    }

    @Override
    protected String doGetUrl(String objectKey) {
        S3ProviderConfig cfg = getConfig();
        String domain = StrUtil.nullToEmpty(ossProperties.getDomain()).replaceAll("/+$", "");
        if (StrUtil.isNotBlank(domain)) {
            return domain + "/s3/" + cfg.getBucket() + "/" + objectKey;
        }
        String endpoint = cfg.getEndpoint().replaceAll("/+$", "");
        return endpoint + "/" + cfg.getBucket() + "/" + objectKey;
    }

    @Override
    protected String extractObjectKey(String fileUrlOrPath) {
        if (StrUtil.isBlank(fileUrlOrPath)) {
            return "";
        }
        String path = fileUrlOrPath;
        String bucket = getConfig().getBucket();
        String marker = "/" + bucket + "/";
        int idx = path.indexOf(marker);
        if (idx >= 0) {
            return path.substring(idx + marker.length());
        }
        return path.replaceAll("^/+", "");
    }
}
