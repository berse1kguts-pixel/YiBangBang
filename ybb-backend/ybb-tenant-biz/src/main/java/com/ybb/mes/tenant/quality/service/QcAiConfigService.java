package com.ybb.mes.tenant.quality.service;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.storage.OssTemplate;
import com.ybb.mes.tenant.quality.mapper.QcAiConfigMapper;
import com.ybb.mes.tenant.quality.model.entity.QcAiConfig;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 租户 AI 视觉质检大模型配置与连通性服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QcAiConfigService {

    public static final String DEFAULT_PROVIDER = "openai-compatible";
    public static final String DEFAULT_ENDPOINT = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
    public static final String DEFAULT_MODEL = "qwen-vl-plus";
    public static final int DEFAULT_TIMEOUT_MS = 25000;

    private final QcAiConfigMapper qcAiConfigMapper;
    private final AesCrypto aesCrypto;
    private final OssTemplate ossTemplate;

    @Value("${ybb.qc.ai.api-key:}")
    private String systemFallbackApiKey;

    /**
     * 获取或初始化当前租户的 AI 视觉质检配置
     */
    public synchronized QcAiConfig getOrCreateDefault(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            tenantId = "1001";
        }
        QcAiConfig config = qcAiConfigMapper.selectOne(new LambdaQueryWrapper<QcAiConfig>()
                .eq(QcAiConfig::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (config != null) {
            return config;
        }

        String initialEncryptedKey = StrUtil.isNotBlank(systemFallbackApiKey)
                ? aesCrypto.encrypt(systemFallbackApiKey)
                : null;

        QcAiConfig created = QcAiConfig.builder()
                .tenantId(tenantId)
                .provider(DEFAULT_PROVIDER)
                .endpoint(DEFAULT_ENDPOINT)
                .apiKey(initialEncryptedKey)
                .modelName(DEFAULT_MODEL)
                .promptTemplate("你是服装厂成衣终检专家。请根据现场拍摄的成衣与菲票照片，检查成衣外观平整度、线头修剪、污渍及破损情况，返回严格 JSON 格式：{\"result\":\"PASS或REWORK\",\"score\":0到100整数,\"summary\":\"不超过80字的简明中文质检评语\"}")
                .isEnabled(1)
                .timeoutMs(DEFAULT_TIMEOUT_MS)
                .remark("默认多模态视觉大模型配置")
                .build();
        qcAiConfigMapper.insert(created);
        return qcAiConfigMapper.selectById(created.getId());
    }

    /**
     * 更新租户 AI 视觉质检配置
     */
    public QcAiConfig updateConfig(String tenantId, UpdateReq req) {
        QcAiConfig current = getOrCreateDefault(tenantId);

        LambdaUpdateWrapper<QcAiConfig> update = new LambdaUpdateWrapper<QcAiConfig>()
                .eq(QcAiConfig::getId, current.getId())
                .eq(QcAiConfig::getTenantId, tenantId);

        if (StrUtil.isNotBlank(req.getProvider())) {
            update.set(QcAiConfig::getProvider, req.getProvider().trim());
        }
        if (StrUtil.isNotBlank(req.getEndpoint())) {
            update.set(QcAiConfig::getEndpoint, req.getEndpoint().trim());
        }
        if (StrUtil.isNotBlank(req.getModelName())) {
            update.set(QcAiConfig::getModelName, req.getModelName().trim());
        }
        if (req.getPromptTemplate() != null) {
            update.set(QcAiConfig::getPromptTemplate, req.getPromptTemplate().trim());
        }
        if (req.getIsEnabled() != null) {
            update.set(QcAiConfig::getIsEnabled, req.getIsEnabled());
        }
        if (req.getTimeoutMs() != null && req.getTimeoutMs() > 0) {
            update.set(QcAiConfig::getTimeoutMs, req.getTimeoutMs());
        }
        if (req.getRemark() != null) {
            update.set(QcAiConfig::getRemark, req.getRemark().trim());
        }

        // 若传入新的 apiKey 且非掩码字符串，则加密更新
        if (StrUtil.isNotBlank(req.getApiKey()) && !isMaskedKey(req.getApiKey())) {
            update.set(QcAiConfig::getApiKey, aesCrypto.encrypt(req.getApiKey().trim()));
        }

        qcAiConfigMapper.update(null, update);
        return qcAiConfigMapper.selectById(current.getId());
    }

    /**
     * 解密 API Key 供后台调用
     */
    public String decryptApiKey(QcAiConfig config) {
        if (config == null || StrUtil.isBlank(config.getApiKey())) {
            return StrUtil.blankToDefault(systemFallbackApiKey, "");
        }
        try {
            return aesCrypto.decrypt(config.getApiKey());
        } catch (Exception e) {
            log.warn("解密 AI 模型 API Key 失败: {}", e.getMessage());
            return "";
        }
    }

    /**
     * 测试模型配置连通性（带上测试文字与图片发起实际推理）
     */
    public TestResult testConnection(String tenantId, TestReq req) {
        QcAiConfig config = getOrCreateDefault(tenantId);

        String endpoint = StrUtil.blankToDefault(req.getEndpoint(), config.getEndpoint());
        String modelName = StrUtil.blankToDefault(req.getModelName(), config.getModelName());
        int timeoutMs = req.getTimeoutMs() != null && req.getTimeoutMs() > 0 ? req.getTimeoutMs() : config.getTimeoutMs();

        String rawKey = StrUtil.isNotBlank(req.getApiKey()) && !isMaskedKey(req.getApiKey())
                ? req.getApiKey().trim()
                : decryptApiKey(config);

        if (StrUtil.isBlank(rawKey)) {
            throw new BizException("请先填写有效的 API Key 后再进行连通性测试");
        }

        long startTime = System.currentTimeMillis();
        try {
            JSONArray contentArr = new JSONArray();
            String testPrompt = StrUtil.blankToDefault(req.getPrompt(),
                    "你好，这是一次测试。请确认你是否能作为服装质检助手工作，直接输出简短中文回复检查结果");
            contentArr.add(new JSONObject().set("type", "text").set("text", testPrompt));

            // 如果携带了测试图片 URL，进行图文多模态组装
            if (StrUtil.isNotBlank(req.getPhotoUrl())) {
                String imgData = toDataUriOrUrl(req.getPhotoUrl());
                contentArr.add(new JSONObject()
                        .set("type", "image_url")
                        .set("image_url", new JSONObject().set("url", imgData)));
            }

            JSONObject body = new JSONObject()
                    .set("model", modelName)
                    .set("temperature", 0.3)
                    .set("messages", new JSONArray().put(
                            new JSONObject().set("role", "user").set("content", contentArr)
                    ));

            try (HttpResponse resp = HttpRequest.post(endpoint)
                    .header("Authorization", "Bearer " + rawKey)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(timeoutMs)
                    .execute()) {

                long durationMs = System.currentTimeMillis() - startTime;
                if (!resp.isOk()) {
                    return TestResult.builder()
                            .success(false)
                            .durationMs(durationMs)
                            .statusCode(resp.getStatus())
                            .message("模型端点返回 HTTP " + resp.getStatus() + ": " + resp.body())
                            .build();
                }

                JSONObject respJson = JSONUtil.parseObj(resp.body());
                String reply = respJson.getByPath("choices[0].message.content", String.class);
                return TestResult.builder()
                        .success(true)
                        .durationMs(durationMs)
                        .statusCode(resp.getStatus())
                        .modelReply(reply)
                        .message("连通性测试成功，耗时 " + durationMs + "ms")
                        .build();
            }
        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startTime;
            log.warn("AI模型连通性测试异常: {}", e.getMessage());
            return TestResult.builder()
                    .success(false)
                    .durationMs(durationMs)
                    .statusCode(500)
                    .message("连接失败: " + e.getMessage())
                    .build();
        }
    }

    /**
     * 将图片地址转为模型可接受的 image_url：
     * 1. 已是 data: / 完整公网 http(s) URL → 原样返回（模型可自行拉取公网图）；
     * 2. 本地存储相对路径（如 /seaweed/bucket/key、/uploads/...）→ 走 OSS 存储层读文件转 Base64；
     * 3. 内网 http(s) 地址 → HTTP 下载转 Base64；
     * 4. 上述都失败 → 返回原值并告警，由模型/后续流程判定，绝不静默改写成非法值。
     */
    public String toDataUriOrUrl(String url) {
        if (StrUtil.isBlank(url)) return "";
        String target = url.trim();
        if (target.startsWith("data:")) return target;

        boolean absoluteHttp = target.startsWith("http://") || target.startsWith("https://");
        boolean publicHttp = absoluteHttp && !isInternalUrl(target);

        // 公网完整 URL 直接交给模型自行拉取
        if (publicHttp) {
            return target;
        }

        // 相对路径（存储层 Key）或内网地址：读取字节流转 Base64
        try {
            byte[] bytes;
            if (absoluteHttp) {
                bytes = HttpUtil.downloadBytes(target);
            } else {
                // 相对路径，统一从 OSS 存储层读取，绕开 domain 配置缺失导致的 URL 不完整
                try (java.io.InputStream in = ossTemplate.download(target)) {
                    bytes = in == null ? null : IoUtil.readBytes(in);
                }
            }
            if (bytes != null && bytes.length > 0) {
                String base64 = Base64.encode(bytes);
                String mime = guessImageMime(target);
                return "data:" + mime + ";base64," + base64;
            }
            log.warn("图片读取为空，原样返回: {}", target);
        } catch (Exception e) {
            log.warn("图片转 Base64 失败，原样返回 [{}]: {}", target, e.getMessage());
        }
        return target;
    }

    /** 是否内网/本机地址（按 URL 主机段精确匹配，避免公网链接误伤） */
    private boolean isInternalUrl(String url) {
        String host = url;
        int schemeIdx = url.indexOf("://");
        if (schemeIdx >= 0) {
            host = url.substring(schemeIdx + 3);
        }
        int slash = host.indexOf('/');
        if (slash >= 0) {
            host = host.substring(0, slash);
        }
        int colon = host.indexOf(':');
        if (colon >= 0) {
            host = host.substring(0, colon);
        }
        return host.equals("localhost")
                || host.equals("127.0.0.1")
                || host.startsWith("192.168.")
                || host.startsWith("10.")
                || (host.startsWith("172.") && isPrivate172(host));
    }

    /** 172.16.0.0 ~ 172.31.255.255 为内网段 */
    private boolean isPrivate172(String host) {
        try {
            String[] parts = host.split("\\.");
            if (parts.length < 2) return false;
            int second = Integer.parseInt(parts[1]);
            return second >= 16 && second <= 31;
        } catch (Exception e) {
            return false;
        }
    }

    /** 依据路径后缀推断图片 MIME，默认 jpeg */
    private String guessImageMime(String url) {
        String lower = url.toLowerCase();
        if (lower.contains(".png")) return "image/png";
        if (lower.contains(".webp")) return "image/webp";
        if (lower.contains(".gif")) return "image/gif";
        if (lower.contains(".bmp")) return "image/bmp";
        return "image/jpeg";
    }

    private boolean isMaskedKey(String key) {
        return key != null && (key.contains("****") || key.trim().equals("********"));
    }

    @Data
    public static class UpdateReq {
        private String provider;
        private String endpoint;
        private String apiKey;
        private String modelName;
        private String promptTemplate;
        private Integer isEnabled;
        private Integer timeoutMs;
        private String remark;
    }

    @Data
    public static class TestReq {
        private String provider;
        private String endpoint;
        private String apiKey;
        private String modelName;
        private String prompt;
        private String photoUrl;
        private Integer timeoutMs;
    }

    @Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TestResult {
        private boolean success;
        private long durationMs;
        private int statusCode;
        private String modelReply;
        private String message;
    }
}
