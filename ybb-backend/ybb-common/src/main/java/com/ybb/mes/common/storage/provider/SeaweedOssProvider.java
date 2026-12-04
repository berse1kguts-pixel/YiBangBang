package com.ybb.mes.common.storage.provider;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.storage.AbstractOssProvider;
import com.ybb.mes.common.storage.UploadRequest;
import com.ybb.mes.common.storage.config.OssProperties;
import com.ybb.mes.common.storage.config.SeaweedProviderConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * SeaweedFS 对象存储 Provider 实现（系统默认 Provider）
 * 基于 SeaweedFS Filer HTTP REST API，纯 Go 高并发架构，轻量低内存、零额外依赖
 */
@Slf4j
@Component("seaweedOssProvider")
public class SeaweedOssProvider extends AbstractOssProvider {

    public static final String PROVIDER_NAME = "seaweed";

    public SeaweedOssProvider(OssProperties ossProperties) {
        super(ossProperties);
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    private SeaweedProviderConfig getConfig() {
        return ossProperties.getSeaweed();
    }

    @Override
    protected long doUpload(UploadRequest request, String objectKey) throws Exception {
        SeaweedProviderConfig cfg = getConfig();
        String filerUrl = cfg.getFilerUrl().replaceAll("/+$", "");
        String bucket = cfg.getBucket().replaceAll("^/+|/+$", "");
        String targetUrl = filerUrl + "/" + bucket + "/" + objectKey.replaceAll("^/+", "");

        byte[] bytes = IoUtil.readBytes(request.getInputStream());
        long actualSize = request.getSize() > 0 ? request.getSize() : bytes.length;

        HttpResponse response = HttpRequest.put(targetUrl)
                .header("Content-Type", StrUtil.isNotBlank(request.getContentType()) ? request.getContentType() : "application/octet-stream")
                .body(bytes)
                .timeout(30000)
                .execute();

        if (response.getStatus() != HttpStatus.HTTP_OK && response.getStatus() != HttpStatus.HTTP_CREATED) {
            log.error("[SeaweedFS] Filer 写入异常: status={}, body={}", response.getStatus(), response.body());
            throw new BizException("SeaweedFS 存储写入失败，HTTP 状态码: " + response.getStatus());
        }

        return actualSize;
    }

    @Override
    protected InputStream doDownload(String objectKey) throws Exception {
        SeaweedProviderConfig cfg = getConfig();
        String filerUrl = cfg.getFilerUrl().replaceAll("/+$", "");
        String bucket = cfg.getBucket().replaceAll("^/+|/+$", "");
        String downloadUrl = filerUrl + "/" + bucket + "/" + objectKey.replaceAll("^/+", "");

        HttpResponse response = HttpRequest.get(downloadUrl)
                .timeout(30000)
                .execute();

        if (response.getStatus() != HttpStatus.HTTP_OK) {
            throw new BizException("SeaweedFS 文件读取失败，状态码: " + response.getStatus());
        }
        return new ByteArrayInputStream(response.bodyBytes());
    }

    @Override
    protected void doDelete(String objectKey) throws Exception {
        SeaweedProviderConfig cfg = getConfig();
        String filerUrl = cfg.getFilerUrl().replaceAll("/+$", "");
        String bucket = cfg.getBucket().replaceAll("^/+|/+$", "");
        String deleteUrl = filerUrl + "/" + bucket + "/" + objectKey.replaceAll("^/+", "");

        HttpRequest.delete(deleteUrl)
                .timeout(15000)
                .execute();
    }

    @Override
    protected String doGetUrl(String objectKey) {
        SeaweedProviderConfig cfg = getConfig();
        String bucket = cfg.getBucket().replaceAll("^/+|/+$", "");
        String domain = StrUtil.nullToEmpty(ossProperties.getDomain()).replaceAll("/+$", "");
        if (StrUtil.isNotBlank(domain)) {
            return domain + "/seaweed/" + bucket + "/" + objectKey;
        }
        return "/seaweed/" + bucket + "/" + objectKey;
    }

    @Override
    protected String extractObjectKey(String fileUrlOrPath) {
        if (StrUtil.isBlank(fileUrlOrPath)) {
            return "";
        }
        String path = fileUrlOrPath;
        if (path.contains("/seaweed/")) {
            path = path.substring(path.indexOf("/seaweed/") + "/seaweed/".length());
        } else if (path.startsWith("http://") || path.startsWith("https://")) {
            int slashIndex = path.indexOf("/", path.indexOf("//") + 2);
            path = slashIndex >= 0 ? path.substring(slashIndex) : path;
        }
        String bucket = getConfig().getBucket().replaceAll("^/+|/+$", "");
        if (path.startsWith(bucket + "/")) {
            path = path.substring(bucket.length() + 1);
        } else if (path.startsWith("/" + bucket + "/")) {
            path = path.substring(bucket.length() + 2);
        }
        return path.replaceAll("^/+", "");
    }
}
