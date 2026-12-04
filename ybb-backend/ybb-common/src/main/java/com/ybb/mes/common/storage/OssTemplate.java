package com.ybb.mes.common.storage;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.storage.config.OssProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 统一对象存储 OSS 客户端模板（Primary Bean）
 * 集中管理所有 OssProvider，支持动态切换与定向调度，默认采用 SeaweedFS Provider
 */
@Slf4j
@Primary
@Component("ossTemplate")
public class OssTemplate implements OssProvider, StorageService {

    private final OssProperties ossProperties;
    private final Map<String, OssProvider> providerMap = new ConcurrentHashMap<>();

    public OssTemplate(OssProperties ossProperties, List<OssProvider> providers) {
        this.ossProperties = ossProperties;
        if (providers != null) {
            for (OssProvider p : providers) {
                // 跳过自身，防止循环引用
                if (p != this) {
                    providerMap.put(p.getProviderName().toLowerCase(), p);
                    log.info("[OSS] 注册存储 Provider: {}", p.getProviderName());
                }
            }
        }
    }

    /**
     * 获取当前生效的默认 Provider (按 ybb.oss.active-provider，默认 seaweed)
     */
    public OssProvider getProvider() {
        String active = StrUtil.blankToDefault(ossProperties.getActiveProvider(), "seaweed").toLowerCase();
        // 兼容 minio 别名路由到 s3
        if ("minio".equals(active) && !providerMap.containsKey("minio")) {
            active = "s3";
        }
        OssProvider provider = providerMap.get(active);
        if (provider == null) {
            log.warn("[OSS] 未找到指定的 Provider [{}], 回退至默认 seaweed Provider", active);
            provider = providerMap.get("seaweed");
        }
        if (provider == null) {
            throw new BizException("系统未初始化任何可用的 OSS Provider");
        }
        return provider;
    }

    /**
     * 按名称定向获取指定 Provider（实现多 Provider 并存随时自由切换）
     */
    public OssProvider getProvider(String providerName) {
        if (StrUtil.isBlank(providerName)) {
            return getProvider();
        }
        String name = providerName.trim().toLowerCase();
        if ("minio".equals(name) && !providerMap.containsKey("minio")) {
            name = "s3";
        }
        OssProvider p = providerMap.get(name);
        if (p == null) {
            throw new BizException("未找到名为 [" + providerName + "] 的 OSS Provider");
        }
        return p;
    }

    /**
     * 获取当前注册的所有 Provider 列表
     */
    public Map<String, OssProvider> getAllProviders() {
        return Collections.unmodifiableMap(providerMap);
    }

    @Override
    public String getProviderName() {
        return getProvider().getProviderName();
    }

    @Override
    public StorageType getStorageType() {
        return StorageType.fromString(getProvider().getProviderName());
    }

    @Override
    public StorageResult upload(MultipartFile file, String category) {
        return getProvider().upload(file, category);
    }

    @Override
    public StorageResult upload(UploadRequest request) {
        return getProvider().upload(request);
    }

    @Override
    public InputStream download(String fileUrlOrPath) {
        // 智能根据 URL 特征匹配 Provider，匹配不到则走当前默认 Provider
        OssProvider target = resolveProviderByUrl(fileUrlOrPath);
        return target.download(fileUrlOrPath);
    }

    @Override
    public void delete(String fileUrlOrPath) {
        OssProvider target = resolveProviderByUrl(fileUrlOrPath);
        target.delete(fileUrlOrPath);
    }

    @Override
    public String getUrl(String objectKey) {
        return getProvider().getUrl(objectKey);
    }

    /**
     * 根据 URL 特征智能推断所属的 Provider
     */
    private OssProvider resolveProviderByUrl(String fileUrlOrPath) {
        if (StrUtil.isNotBlank(fileUrlOrPath)) {
            if (fileUrlOrPath.contains("/seaweed/")) {
                OssProvider p = providerMap.get("seaweed");
                if (p != null) return p;
            } else if (fileUrlOrPath.contains("/uploads/")) {
                OssProvider p = providerMap.get("local");
                if (p != null) return p;
            } else if (fileUrlOrPath.contains("/s3/")) {
                OssProvider p = providerMap.get("s3");
                if (p != null) return p;
            }
        }
        return getProvider();
    }
}
