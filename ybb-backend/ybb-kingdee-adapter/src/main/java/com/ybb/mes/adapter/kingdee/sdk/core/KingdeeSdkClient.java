package com.ybb.mes.adapter.kingdee.sdk.core;

import com.alibaba.fastjson2.JSON;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.auth.TokenResult;
import com.ybb.mes.adapter.kingdee.sdk.function.AuthApplication;
import com.ybb.mes.adapter.kingdee.support.KingdeeHttpTransport;
import com.ybb.mes.adapter.kingdee.support.KingdeeSignUtil;
import com.ybb.mes.adapter.kingdee.support.KingdeeTokenCache;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 金蝶云 SDK 核心泛型请求执行器
 * 负责底层 HTTP 通信、V2.0 签名计算、Token 自动装配、反序列化为强类型实体
 *
 * <p>HTTP 连接与 token 缓存统一复用 adapter 层的 KingdeeHttpTransport /
 * KingdeeTokenCache；本类不再自建 HttpClient 或维护静态 tokenMap。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KingdeeSdkClient {

    private final KingdeeHttpTransport transport;
    private final KingdeeTokenCache tokenCache;
    private final AuthApplication authApplication;

    /**
     * 执行强类型请求并返回绑定实体
     *
     * @param config  金蝶凭据配置
     * @param request 强类型请求
     * @param <T>     强类型响应实体
     * @return 响应数据
     */
    public <T extends BaseResponse<?>> T execute(KingdeeConfig config, BaseRequest<T> request) {
        return doExecute(config, request, true);
    }

    private <T extends BaseResponse<?>> T doExecute(KingdeeConfig config, BaseRequest<T> request, boolean retryIfTokenExpired) {
        if (config == null) {
            throw new BizException("金蝶配置 (KingdeeConfig) 不能为空");
        }
        if (request == null) {
            throw new BizException("金蝶请求实体不能为空");
        }

        String token = getOrRefreshToken(config);
        String gateway = ApiConstants.resolveGateway(config.getServerUrl());
        String apiPath = request.getRequestPath();
        String method = request.getHttpMethod() == null ? "GET" : request.getHttpMethod().toUpperCase();

        String nonce = String.valueOf(ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        String timestamp = String.valueOf(System.currentTimeMillis());

        Map<String, String> queryStrMap = toStringMap(request.getQueryParams());
        String signKey = (config.getSignSecret() != null && !config.getSignSecret().isBlank())
                ? config.getSignSecret() : config.getClientSecret();
        String signature = KingdeeSignUtil.apiSignature(
                method,
                apiPath,
                queryStrMap == null ? Collections.emptyMap() : queryStrMap,
                nonce,
                timestamp,
                signKey
        );

        String url = gateway + apiPath;
        if (queryStrMap != null && !queryStrMap.isEmpty()) {
            url += "?" + buildQuery(queryStrMap);
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("X-Api-ClientID", config.getClientId() == null ? "" : config.getClientId().trim())
                .header("X-Api-Auth-Version", "2.0")
                .header("X-Api-TimeStamp", timestamp)
                .header("X-Api-Nonce", nonce)
                .header("X-Api-SignHeaders", "X-Api-TimeStamp,X-Api-Nonce")
                .header("X-Api-Signature", signature)
                .header("app-token", token == null ? "" : token)
                .header("X-GW-Router-Addr", config.getDomain() == null ? "" : config.getDomain().trim());

        if ("POST".equals(method)) {
            String bodyJson = request.getRequestBody() == null ? "" : JSON.toJSONString(request.getRequestBody());
            builder.POST(HttpRequest.BodyPublishers.ofString(bodyJson));
        } else {
            builder.GET();
        }

        long start = System.currentTimeMillis();
        try {
            HttpResponse<String> response = transport.client().send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long cost = System.currentTimeMillis() - start;
            int status = response.statusCode();
            String responseBody = response.body();

            log.info("[Kingdee SDK] {} {} cost={}ms status={} resp={}",
                    method, apiPath, cost, status,
                    (responseBody != null && responseBody.length() > 300) ? responseBody.substring(0, 300) + "..." : responseBody);

            Class<T> responseClass = request.getResponseClass();
            T result = JSON.parseObject(responseBody, responseClass);

            // 若遇到 Token 失效 (金蝶错误码 10001 或 1030002006)，自动清空缓存并重试一次
            if (result != null && result.getErrCode() != null) {
                int errCode = result.getErrCode();
                if ((errCode == 10001 || errCode == 1030002006) && retryIfTokenExpired) {
                    log.warn("[Kingdee SDK] Token 已失效 (errCode={})，正在刷新后重试一次...", errCode);
                    String cacheKey = KingdeeTokenCache.keyOf(config.getClientId());
                    tokenCache.invalidate(cacheKey);
                    config.setToken(null);
                    return doExecute(config, request, false);
                }
            }

            return result;
        } catch (Exception e) {
            log.error("[Kingdee SDK] 请求发生网络或解析异常: url={}, msg={}", url, e.getMessage(), e);
            throw new BizException("金蝶接口请求失败: " + e.getMessage());
        }
    }

    /**
     * 获取或刷新应用访问 Token (app-token)
     *
     * <p>优先级：配置内已有 token > adapter 共享缓存 > 调用 AuthApplication 换票。</p>
     */
    public synchronized String getOrRefreshToken(KingdeeConfig config) {
        if (config == null) {
            throw new BizException("金蝶配置 (KingdeeConfig) 不能为空");
        }
        if (config.getToken() != null && !config.getToken().isBlank()) {
            return config.getToken();
        }
        String cacheKey = KingdeeTokenCache.keyOf(config.getClientId());
        String cached = tokenCache.getValidToken(cacheKey);
        if (cached != null) {
            return cached;
        }

        TokenResult result = authApplication.refreshToken(config);
        if (result == null || !result.isSuccess()) {
            String desc = result == null ? "" : result.getMessage();
            throw new BizException("获取金蝶 app-token 异常: " + desc);
        }
        tokenCache.put(cacheKey, result);
        return result.getAccessToken();
    }

    /**
     * 将查询参数统一转换为字符串 Map：
     * 入参既可以是强类型 Params 实体（按 @JSONField 字段名展开，null 自动忽略），
     * 也可以是 Map，Map 形态仅限本类内部/兼容旧调用
     */
    private Map<String, String> toStringMap(Object source) {
        if (source == null) {
            return null;
        }
        Map<String, Object> sourceMap;
        if (source instanceof Map<?, ?> map) {
            sourceMap = new LinkedHashMap<>();
            map.forEach((k, v) -> {
                if (k != null) {
                    sourceMap.put(String.valueOf(k), v);
                }
            });
        } else {
            sourceMap = JSON.parseObject(JSON.toJSONString(source));
        }
        if (sourceMap == null || sourceMap.isEmpty()) {
            return null;
        }
        Map<String, String> target = new LinkedHashMap<>();
        sourceMap.forEach((k, v) -> {
            if (v != null) {
                if (v instanceof Collection<?> coll) {
                    String joined = coll.stream()
                            .filter(item -> item != null)
                            .map(String::valueOf)
                            .collect(Collectors.joining(","));
                    if (!joined.isEmpty()) {
                        target.put(k, joined);
                    }
                } else {
                    target.put(k, String.valueOf(v));
                }
            }
        });
        return target.isEmpty() ? null : target;
    }

    private String buildQuery(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (sb.length() > 0) {
                sb.append("&");
            }
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
                    .append("=")
                    .append(URLEncoder.encode(entry.getValue() == null ? "" : entry.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }
}
