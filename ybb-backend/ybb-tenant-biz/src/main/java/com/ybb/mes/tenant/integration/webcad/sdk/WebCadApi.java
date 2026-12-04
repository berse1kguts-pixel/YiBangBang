package com.ybb.mes.tenant.integration.webcad.sdk;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.common.cad.WebCadApiPaths;
import com.ybb.mes.common.cad.WebCadProtocol;
import com.ybb.mes.common.cad.WebCadSigner;
import com.ybb.mes.common.cad.entity.CadConfig;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadTaskStatusRequest;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadTaskStatusResponse;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * WebCAD SDK 泛型请求执行器（华为云 APIG APP 签名认证）。
 *
 * <p>纯 SDK：零 DB、零租户上下文、零 Spring 业务 Bean，由上层 new 出来使用。
 * 负责底层 HTTP 通信、SDK-HMAC-SHA256 签名装配、强类型反序列化与轻量鉴权探测。
 */
@Slf4j
public class WebCadApi {

    private final HttpClient httpClient;

    public WebCadApi() {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    /**
     * 执行强类型请求并返回绑定实体
     */
    public <T extends WebCadResponse<?>> T execute(WebCadConfig config, WebCadRequest<T> request) {
        if (config == null) {
            throw new BizException("WebCadConfig 不能为空，请由上层业务注入对应租户配置");
        }
        if (request == null) {
            throw new BizException("WebCAD 请求实体不能为空");
        }

        String gateway = trimTrailingSlash(
                request.getGatewayUrl() != null && !request.getGatewayUrl().isBlank()
                        ? request.getGatewayUrl() : config.getGatewayUrl());
        URI base = URI.create(gateway);
        String host = base.getHost();
        String basePath = base.getPath() == null ? "" : base.getPath();
        String path = request.getRequestPath();
        // 签名用的规范 URI 必须是网关看到的完整请求路径（含 /openapi/v1 前缀）
        String signedPath = basePath + path;
        String method = request.getHttpMethod() == null ? "GET" : request.getHttpMethod().toUpperCase();
        String canonicalQuery = buildQuery(request.getQueryParams());
        boolean hasBody = "POST".equals(method) && request.getRequestBody() != null;
        byte[] bodyBytes = hasBody
                ? JSON.toJSONBytes(request.getRequestBody())
                : new byte[0];

        WebCadSigner.SignedHeaders signed = WebCadSigner.sign(
                config.getAppKey(), config.getAppSecret(), method, host, signedPath,
                canonicalQuery, bodyBytes, Instant.now());

        String url = gateway + path + (canonicalQuery.isEmpty() ? "" : "?" + canonicalQuery);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(config.getReadTimeoutSeconds() <= 0
                        ? 30 : config.getReadTimeoutSeconds()))
                .header(WebCadSigner.HEADER_SDK_DATE, signed.sdkDate())
                .header(WebCadSigner.HEADER_AUTHORIZATION, signed.authorization());

        if ("POST".equals(method)) {
            builder.header("Content-Type", "application/json");
            builder.POST(hasBody
                    ? HttpRequest.BodyPublishers.ofByteArray(bodyBytes)
                    : HttpRequest.BodyPublishers.noBody());
        } else {
            builder.GET();
        }

        long start = System.currentTimeMillis();
        try {
            HttpResponse<String> response = httpClient.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long cost = System.currentTimeMillis() - start;
            String raw = response.body();
            log.info("[WebCAD SDK] {} {} cost={}ms status={} resp={}", method, path, cost,
                    response.statusCode(), raw != null && raw.length() > 300 ? raw.substring(0, 300) + "..." : raw);

            T result = raw == null || raw.isBlank()
                    ? null : JSON.parseObject(raw, request.getResponseClass());
            if (result != null) {
                result.setRawBody(raw);
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BizException("WebCAD 网关请求失败: " + describeHttpError(response.statusCode(), raw));
            }
            if (result == null) {
                throw new BizException("WebCAD 网关返回空报文");
            }
            return result;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("[WebCAD SDK] 请求异常 url={} err={}", url, e.getMessage(), e);
            throw new BizException("WebCAD 接口请求失败: " + e.getMessage());
        }
    }

    /**
     * 轻量鉴权探测：用一个不存在的 requestId 调用任务结果查询接口。
     *
     * <p>网关不存在 ping 端点，故以「鉴权通过 + 任务不存在(0000006)」作为连通性成功信号：
     * 只要网关受理凭据，即返回任务不存在而非鉴权错误。注意本调用会占用一次 API 配额。
     */
    public WebCadPingResult ping(WebCadConfig config) {
        String gateway = trimTrailingSlash(WebCadProtocol.TASK_STATUS_GATEWAY);
        String probeId = UUID.randomUUID().toString();
        String url = gateway + WebCadApiPaths.TASK_STATUS + "?requestId=" + probeId;
        if (config == null || config.getAppKey() == null || config.getAppKey().isBlank()) {
            return WebCadPingResult.fail("AppKey 未配置", 0, 0, url);
        }
        long start = System.currentTimeMillis();
        try {
            CadTaskStatusResponse result = execute(config, new CadTaskStatusRequest(probeId));
            long cost = System.currentTimeMillis() - start;
            boolean ok = WebCadProtocol.RTN_CODE_SUCCESS.equals(result.getRtnCode())
                    || WebCadProtocol.RTN_CODE_TASK_NOT_FOUND.equals(result.getRtnCode());
            if (ok) {
                return WebCadPingResult.ok("连接成功，WebCAD 网关可达且凭据已受理", 200, cost, url);
            }
            return WebCadPingResult.fail("网关返回 " + result.getRtnCode() + "：" + result.getMsg(), 200, cost, url);
        } catch (Exception e) {
            return WebCadPingResult.fail("连接失败：" + e.getMessage(), 0,
                    System.currentTimeMillis() - start, url);
        }
    }

    /** 组装 RFC3986 规范查询串（排序 + 编码，编码口径对齐 APIG：仅 ~ 不编码） */
    private String buildQuery(Object queryParams) {
        if (queryParams == null) {
            return "";
        }
        JSONObject obj = JSON.parseObject(JSON.toJSONString(queryParams));
        if (obj == null || obj.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (String key : obj.keySet()) {
            Object value = obj.get(key);
            if (key == null || value == null) {
                continue;
            }
            parts.add(rfc3986(key) + "=" + rfc3986(String.valueOf(value)));
        }
        parts.sort(String::compareTo);
        return String.join("&", parts);
    }

    private String rfc3986(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~");
    }

    /** 优先暴露 APIG 网关错误（error_msg），否则退回 HTTP 状态码 */
    private String describeHttpError(int status, String raw) {
        if (raw != null && !raw.isBlank()) {
            try {
                JSONObject json = JSON.parseObject(raw);
                String errorMsg = json.getString("error_msg");
                String errorCode = json.getString("error_code");
                if (errorMsg != null && !errorMsg.isBlank()) {
                    return errorCode == null ? errorMsg : errorCode + " " + errorMsg;
                }
            } catch (Exception ignore) {
                // 非 JSON 错误体，退回状态码
            }
        }
        return "HTTP " + status;
    }

    private String trimTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return CadConfig.DEFAULT_GATEWAY;
        }
        return value.replaceAll("/+$", "");
    }
}
