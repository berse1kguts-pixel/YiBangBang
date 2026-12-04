package com.ybb.mes.adapter.kingdee.sdk.function;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.auth.TokenResult;
import com.ybb.mes.adapter.kingdee.support.KingdeeHttpTransport;
import com.ybb.mes.adapter.kingdee.support.KingdeeSignUtil;
import com.ybb.mes.adapter.kingdee.support.KingdeeTokenCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 金蝶 OpenAPI 授权交互应用层 (纯接口调用，零 DB 依赖)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthApplication {

    private final KingdeeHttpTransport transport;
    private final KingdeeTokenCache tokenCache;

    /**
     * 换取 app-token (纯接口调用)
     *
     * @param config 包含 serverUrl, clientId, clientSecret, appKey, appSecret 的配置对象
     * @return 换取的 TokenResult
     */
    public TokenResult requestToken(KingdeeConfig config) {
        if (config == null) {
            return TokenResult.builder().success(false).message("金蝶配置对象不能为空").build();
        }
        String gateway = ApiConstants.resolveGateway(config.getServerUrl());

        Map<String, Object> bodyMap = new LinkedHashMap<>();
        bodyMap.put("app_key", config.getAppKey());
        bodyMap.put("app_secret", config.getAppSecret());
        String bodyJson = JSON.toJSONString(bodyMap);

        String timestamp = String.valueOf(System.currentTimeMillis());
        String nonce = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 999999));
        String signHeaders = "x-api-timestamp,x-api-nonce";

        Map<String, String> headerMap = new LinkedHashMap<>();
        headerMap.put("x-api-timestamp", timestamp);
        headerMap.put("x-api-nonce", nonce);

        String signSecret = config.getSignSecret() != null ? config.getSignSecret() : config.getClientSecret();
        String signature = KingdeeSignUtil.sign(
                config.getClientId(),
                signSecret,
                "POST",
                ApiConstants.ACCESS_TOKEN_PATH,
                null,
                headerMap,
                bodyJson
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(gateway + ApiConstants.ACCESS_TOKEN_PATH))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .header("X-Api-ClientID", config.getClientId() != null ? config.getClientId() : "")
                    .header("X-Api-Auth-Version", "2.0")
                    .header("X-Api-TimeStamp", timestamp)
                    .header("X-Api-Nonce", nonce)
                    .header("X-Api-SignHeaders", signHeaders)
                    .header("X-Api-Signature", signature)
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson))
                    .build();

            HttpResponse<String> response = transport.client().send(request, HttpResponse.BodyHandlers.ofString());
            JSONObject json = JSON.parseObject(response.body());
            if (json == null) {
                return TokenResult.builder().success(false).message("金蝶未返回数据").build();
            }

            int code = json.getIntValue("code", -1);
            if (code == 200 || code == 0) {
                JSONObject data = json.getJSONObject("data");
                String appToken = data != null ? data.getString("app_token") : null;
                long expireIn = data != null ? data.getLongValue("expire_in", 86400L) : 86400L;
                TokenResult result = TokenResult.builder()
                        .success(true)
                        .accessToken(appToken)
                        .expiresIn(expireIn)
                        .code(code)
                        .message("success")
                        .build();
                tokenCache.put(KingdeeTokenCache.keyOf(config.getClientId()), result);
                return result;
            } else {
                String msg = json.getString("msg");
                return TokenResult.builder()
                        .success(false)
                        .code(code)
                        .message(msg != null ? msg : "换取 Token 失败")
                        .build();
            }
        } catch (Exception e) {
            log.error("[Kingdee Auth] 换取 Token 网络异常: {}", e.getMessage());
            return TokenResult.builder().success(false).message(e.getMessage()).build();
        }
    }

    /**
     * 按现有 GET + app_key/app_signature 口径刷新 app-token。
     *
     * <p>下沉 tenant-biz 中原本自建 HttpClient 的换票实现：
     * adapter 只负责拼 URL、签名、发请求、解析结果；DB 解密与加密落库仍由业务层完成。</p>
     */
    public TokenResult refreshToken(KingdeeConfig config) {
        if (config == null) {
            return TokenResult.builder().success(false).message("金蝶配置对象不能为空").build();
        }
        String signSecret = config.getSignSecret() != null && !config.getSignSecret().isBlank()
                ? config.getSignSecret().trim()
                : (config.getClientSecret() == null ? "" : config.getClientSecret().trim());
        if (signSecret.isBlank()) {
            return TokenResult.builder().success(false).message("缺少签名密钥，无法刷新金蝶 token").build();
        }

        String gateway = ApiConstants.resolveGateway(config.getServerUrl());
        String path = ApiConstants.ACCESS_TOKEN_PATH;
        String nonce = String.valueOf(ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        String timestamp = String.valueOf(System.currentTimeMillis());

        Map<String, String> params = new LinkedHashMap<>();
        params.put("app_key", trimToEmpty(config.getAppKey()));
        params.put("app_signature", KingdeeSignUtil.appSignature(
                trimToEmpty(config.getAppSecret()), trimToEmpty(config.getAppKey())));

        String signature = KingdeeSignUtil.generateSignature(
                signSecret, "GET", path, params, nonce, timestamp);
        String url = gateway + path + "?" + buildQuery(params);

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("X-Api-ClientID", trimToEmpty(config.getClientId()))
                    .header("X-Api-Auth-Version", "2.0")
                    .header("X-Api-TimeStamp", timestamp)
                    .header("X-Api-Nonce", nonce)
                    .header("X-Api-SignHeaders", "X-Api-TimeStamp,X-Api-Nonce")
                    .header("X-Api-Signature", signature)
                    .GET()
                    .build();

            HttpResponse<String> resp = transport.client().send(request, HttpResponse.BodyHandlers.ofString());
            JSONObject json = resp.body() == null || resp.body().isBlank() ? null : JSON.parseObject(resp.body());
            JSONObject data = json == null ? null : json.getJSONObject("data");
            String token = data == null ? null : data.getString("app-token");
            if (token == null || token.isBlank()) {
                token = data == null ? null : data.getString("app_token");
            }
            if (resp.statusCode() != 200 || token == null || token.isBlank()) {
                String desc = json == null ? "" : json.getString("description");
                return TokenResult.builder()
                        .success(false)
                        .code(resp.statusCode())
                        .message(desc == null || desc.isBlank() ? "HTTP " + resp.statusCode() : desc)
                        .build();
            }

            long expiresIn = data == null ? 0L : data.getLongValue("expire", 0L);
            if (expiresIn <= 0 && data != null) {
                expiresIn = data.getLongValue("expire_in", 0L);
            }
            TokenResult result = TokenResult.builder()
                    .success(true)
                    .accessToken(token)
                    .expiresIn(expiresIn > 0 ? expiresIn : 23L * 60 * 60)
                    .code(resp.statusCode())
                    .message("success")
                    .build();
            tokenCache.put(KingdeeTokenCache.keyOf(config.getClientId()), result);
            return result;
        } catch (Exception e) {
            log.error("[Kingdee Auth] 刷新 Token 异常: {}", e.getMessage());
            return TokenResult.builder().success(false).message(e.getMessage()).build();
        }
    }

    /**
     * 主动获取授权信息 (纯接口调用)
     */
    public JSONObject pushAppAuthorize(KingdeeConfig config, String outerInstanceId) {
        if (config == null) {
            throw new IllegalArgumentException("金蝶配置对象不能为空");
        }
        String gateway = ApiConstants.resolveGateway(config.getServerUrl());

        Map<String, Object> bodyMap = new LinkedHashMap<>();
        bodyMap.put("outer_instance_id", outerInstanceId);
        String bodyJson = JSON.toJSONString(bodyMap);

        String timestamp = String.valueOf(System.currentTimeMillis());
        String nonce = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 999999));
        String signHeaders = "x-api-timestamp,x-api-nonce";

        Map<String, String> headerMap = new LinkedHashMap<>();
        headerMap.put("x-api-timestamp", timestamp);
        headerMap.put("x-api-nonce", nonce);

        String signSecret = config.getSignSecret() != null ? config.getSignSecret() : config.getClientSecret();
        String signature = KingdeeSignUtil.sign(
                config.getClientId(),
                signSecret,
                "POST",
                ApiConstants.PUSH_APP_AUTHORIZE_PATH,
                null,
                headerMap,
                bodyJson
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(gateway + ApiConstants.PUSH_APP_AUTHORIZE_PATH))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .header("X-Api-ClientID", config.getClientId() != null ? config.getClientId() : "")
                    .header("X-Api-Auth-Version", "2.0")
                    .header("X-Api-TimeStamp", timestamp)
                    .header("X-Api-Nonce", nonce)
                    .header("X-Api-SignHeaders", signHeaders)
                    .header("X-Api-Signature", signature)
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson))
                    .build();

            HttpResponse<String> response = transport.client().send(request, HttpResponse.BodyHandlers.ofString());
            return JSON.parseObject(response.body());
        } catch (Exception e) {
            log.error("[Kingdee Auth] 主动同步授权异常: {}", e.getMessage());
            throw new RuntimeException("金蝶主动授权请求失败: " + e.getMessage(), e);
        }
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String buildQuery(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        params.forEach((k, v) -> {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(KingdeeSignUtil.urlEncode(k))
                    .append('=')
                    .append(KingdeeSignUtil.urlEncode(v == null ? "" : v));
        });
        return sb.toString();
    }
}
