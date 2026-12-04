package com.ybb.mes.common.storage.provider;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.storage.AbstractOssProvider;
import com.ybb.mes.common.storage.UploadRequest;
import com.ybb.mes.common.storage.config.LocalProviderConfig;
import com.ybb.mes.common.storage.config.OssProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * 本地物理磁盘存储 Provider 实现（适合离线或超轻量环境，配合 Nginx 静态文件托管）
 */
@Slf4j
@Component("localOssProvider")
public class LocalOssProvider extends AbstractOssProvider {

    public static final String PROVIDER_NAME = "local";

    public LocalOssProvider(OssProperties ossProperties) {
        super(ossProperties);
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    private LocalProviderConfig getConfig() {
        return ossProperties.getLocal();
    }

    private File getPhysicalFile(String objectKey) {
        return new File(getConfig().getUploadDir(), objectKey);
    }

    @Override
    protected long doUpload(UploadRequest request, String objectKey) throws Exception {
        File target = getPhysicalFile(objectKey);
        FileUtil.mkdir(target.getParentFile());
        Files.copy(request.getInputStream(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return request.getSize() > 0 ? request.getSize() : target.length();
    }

    @Override
    protected InputStream doDownload(String objectKey) throws Exception {
        File target = getPhysicalFile(objectKey);
        if (!target.exists()) {
            throw new BizException("本地文件不存在: " + objectKey);
        }
        try {
            return new FileInputStream(target);
        } catch (FileNotFoundException e) {
            throw new BizException("无法读取本地文件: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(String objectKey) throws Exception {
        File target = getPhysicalFile(objectKey);
        if (target.exists()) {
            FileUtil.del(target);
        }
    }

    @Override
    protected String doGetUrl(String objectKey) {
        String domain = StrUtil.nullToEmpty(ossProperties.getDomain()).replaceAll("/+$", "");
        String prefix = StrUtil.nullToEmpty(getConfig().getPathPrefix()).replaceAll("^/+|/+$", "");
        if (StrUtil.isNotBlank(domain)) {
            return domain + "/" + prefix + "/" + objectKey;
        }
        return "/" + prefix + "/" + objectKey;
    }

    @Override
    protected String extractObjectKey(String fileUrlOrPath) {
        if (StrUtil.isBlank(fileUrlOrPath)) {
            return "";
        }
        String path = fileUrlOrPath;
        String prefix = "/" + StrUtil.nullToEmpty(getConfig().getPathPrefix()).replaceAll("^/+|/+$", "") + "/";
        int idx = path.indexOf(prefix);
        if (idx >= 0) {
            path = path.substring(idx + prefix.length());
        }
        return path.replaceAll("^/+", "");
    }
}
