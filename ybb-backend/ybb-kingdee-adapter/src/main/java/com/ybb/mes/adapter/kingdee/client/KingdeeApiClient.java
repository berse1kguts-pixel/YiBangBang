package com.ybb.mes.adapter.kingdee.client;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.support.KingdeeHttpTransport;
import com.ybb.mes.adapter.kingdee.support.KingdeeSignUtil;
import com.ybb.mes.common.exception.BizException;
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
 * 金蝶 OpenAPI 网关通用请求客户端 (纯接口交互，零 DB 依赖)
 *
 * <p>按金蝶云星辰开放平台规范装配公共鉴权头：
 * X-Api-ClientID / X-Api-Auth-Version / X-Api-TimeStamp / X-Api-Nonce /
 * X-Api-SignHeaders / X-Api-Signature，业务请求额外携带 app-token 与 X-GW-Router-Addr。
 *
 * <p>注意：新代码应优先使用 KingdeeConnector 的领域门面与强类型 Application，
 * 此类仅保留给需要 JSON 透传的兼容场景使用。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KingdeeApiClient {

    private final KingdeeHttpTransport transport;

    /**
     * 发送 GET 请求
     */
    public JSONObject get(KingdeeConfig config, String apiPath, Map<String, ?> queryParams) {
        return execute(config, "GET", apiPath, toStringMap(queryParams), null);
    }

    /**
     * 发送 POST 请求（JSON 请求体）
     */
    public JSONObject post(KingdeeConfig config, String apiPath, Object body) {
        return execute(config, "POST", apiPath, null, body);
    }

    private Map<String, String> toStringMap(Map<String, ?> source) {
        if (source == null) {
            return null;
        }
        Map<String, String> target = new LinkedHashMap<>();
        source.forEach((k, v) -> target.put(k, v == null ? "" : String.valueOf(v)));
        return target;
    }

    private JSONObject execute(
            KingdeeConfig config,
            String method,
            String apiPath,
            Map<String, String> queryParams,
            Object body
    ) {
        if (config == null) {
            throw new BizException("金蝶凭证配置不能为空");
        }

        String bodyJson = body == null ? null : (body instanceof String s ? s : JSON.toJSONString(body));
        String gateway = ApiConstants.resolveGateway(config.getServerUrl());
        String url = gateway + apiPath + buildQuery(queryParams);

        String timestamp = String.valueOf(System.currentTimeMillis());
        String nonce = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 999999));
        String signHeaders = "x-api-timestamp,x-api-nonce";

        Map<String, String> headerMap = new LinkedHashMap<>();
        headerMap.put("x-api-timestamp", timestamp);
        headerMap.put("x-api-nonce", nonce);

        String signSecret = config.getSignSecret() != null && !config.getSignSecret().isBlank()
                ? config.getSignSecret()
                : config.getClientSecret();

        String signature = KingdeeSignUtil.sign(
                config.getClientId(),
                signSecret,
                method,
                apiPath,
                queryParams,
                headerMap,
                bodyJson
        );

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json;charset=UTF-8")
                .header("X-Api-ClientID", config.getClientId() != null ? config.getClientId() : "")
                .header("X-Api-Auth-Version", "2.0")
                .header("X-Api-TimeStamp", timestamp)
                .header("X-Api-Nonce", nonce)
                .header("X-Api-SignHeaders", signHeaders)
                .header("X-Api-Signature", signature);

        if (config.getToken() != null && !config.getToken().isBlank()) {
            builder.header("app-token", config.getToken());
        }
        if (config.getDomain() != null && !config.getDomain().isBlank()) {
            builder.header("X-GW-Router-Addr", config.getDomain());
        }

        if ("POST".equalsIgnoreCase(method)) {
            builder.POST(bodyJson == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(bodyJson));
        } else {
            builder.GET();
        }

        try {
            HttpResponse<String> resp = transport.client().send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return JSON.parseObject(resp.body());
        } catch (Exception e) {
            log.error("[KingdeeApiClient] 请求异常 {} {}: {}", method, apiPath, e.getMessage());
            throw new BizException("金蝶接口通信异常: " + e.getMessage());
        }
    }

    private static String buildQuery(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("?");
        params.forEach((k, v) -> {
            if (sb.length() > 1) {
                sb.append('&');
            }
            sb.append(KingdeeSignUtil.urlEncode(k))
                    .append('=')
                    .append(KingdeeSignUtil.urlEncode(v == null ? "" : v));
        });
        return sb.toString();
    }
}
