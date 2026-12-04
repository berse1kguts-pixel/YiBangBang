package com.ybb.mes.gateway.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.PermanentAuthCodec;
import com.ybb.mes.gateway.auth.GatewayOpenContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 本系统业务上游转发客户端
 * <p>开放平台网关只做统一验签与边缘数采落盘；涉及本系统业务与金蝶接口时，直接调用本系统内部服务。
 * 若本系统正在重启或出现内部异常，统一收敛返回友好错误提示，不暴露内部异常或连接拒绝堆栈。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GatewayUpstreamClient {

    private static final String UPSTREAM_UNAVAILABLE_MSG = "内部系统异常或正在重启维护，请稍后再试或通知管理员";

    private final PermanentAuthCodec permanentAuthCodec;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Value("${ybb.gateway.upstream-url:http://127.0.0.1:8088}")
    private String upstreamUrl;

    /**
     * 转发 GET 请求至本系统业务端
     */
    public ResponseEntity<String> forwardGet(HttpServletRequest request) {
        return forward("GET", request, null);
    }

    /**
     * 转发 POST JSON 请求至本系统业务端
     */
    public ResponseEntity<String> forwardPost(HttpServletRequest request, String body) {
        return forward("POST", request, body);
    }

    private ResponseEntity<String> forward(String method, HttpServletRequest request, String body) {
        String path = request.getRequestURI();
        String query = request.getQueryString();
        String base = upstreamUrl.endsWith("/") ? upstreamUrl.substring(0, upstreamUrl.length() - 1) : upstreamUrl;
        String targetUrl = base + path + (StrUtil.isNotBlank(query) ? "?" + query : "");

        OpenPrincipal principal = GatewayOpenContext.get();
        if (principal == null || StrUtil.isBlank(principal.getTenantId())) {
            throw new BizException(401, "缺少有效租户身份，拒绝跨服务转发");
        }
        String internalToken = permanentAuthCodec.encode(
                principal.getTenantId(),
                principal.getClientId(),
                String.join(",", principal.getScopes())
        );

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .header("X-Permanent-Token", internalToken)
                    .header("X-Tenant-Id", principal.getTenantId())
                    .header("X-Open-Client-Id", StrUtil.blankToDefault(principal.getClientId(), ""));
            if ("POST".equalsIgnoreCase(method)) {
                builder.POST(HttpRequest.BodyPublishers.ofString(body != null ? body : "", StandardCharsets.UTF_8));
            } else {
                builder.GET();
            }

            HttpResponse<String> resp = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = resp.statusCode();
            if (status >= 500) {
                log.warn("[OpenGateway] 上游业务服务返回异常状态 status={}, path={}, body={}", status, path, StrUtil.sub(resp.body(), 0, 200));
                throw new BizException(503, UPSTREAM_UNAVAILABLE_MSG);
            }
            return ResponseEntity.status(status)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(resp.body());
        } catch (BizException be) {
            throw be;
        } catch (Exception ex) {
            log.warn("[OpenGateway] 上游业务服务不可达或超时 path={}, err={}", path, ex.getMessage());
            throw new BizException(503, UPSTREAM_UNAVAILABLE_MSG);
        }
    }

    /**
     * 专用于 MCP JSON-RPC 2.0 转发（上游异常时按 JSON-RPC 错误格式返回）
     */
    public ResponseEntity<String> forwardMcp(HttpServletRequest request, Object id, String body) {
        try {
            return forwardPost(request, body);
        } catch (BizException ex) {
            String errJson = JSON.toJSONString(java.util.Map.of(
                    "jsonrpc", "2.0",
                    "id", id != null ? id : "",
                    "error", java.util.Map.of(
                            "code", -32000,
                            "message", ex.getMessage()
                    )
            ));
            return ResponseEntity.status(HttpStatus.OK)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errJson);
        }
    }
}
