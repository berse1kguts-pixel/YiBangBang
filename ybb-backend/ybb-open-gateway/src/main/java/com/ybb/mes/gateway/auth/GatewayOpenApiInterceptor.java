package com.ybb.mes.gateway.auth;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.auth.JwtTokenUtil;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.PermanentAuthCodec;
import com.ybb.mes.common.result.R;
import com.ybb.mes.gateway.service.GatewayOpenAppService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 独立开放网关统一鉴权拦截器
 * <p>支持：1) 本地 AES 自解密永久授权码 (0查库) 2) X-Client-Id/Secret 3) HTTP Basic Auth 4) OAuth 2.0 Bearer JWT
 */
@Component
@RequiredArgsConstructor
public class GatewayOpenApiInterceptor implements HandlerInterceptor {

    private final PermanentAuthCodec permanentAuthCodec;
    private final JwtTokenUtil jwtTokenUtil;
    private final GatewayOpenAppService openAppService;

    @Override
    public boolean preHandle(HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        OpenPrincipal principal = null;
        String authorization = request.getHeader("Authorization");

        // 0. 优先支持服务端本地自解密无状态永久授权码（0 数据库查询开销）
        String permToken = request.getHeader("X-Permanent-Token");
        if (StrUtil.isBlank(permToken) && authorization != null && authorization.startsWith("Bearer " + PermanentAuthCodec.PREFIX)) {
            permToken = authorization.substring(7).trim();
        }
        if (StrUtil.isNotBlank(permToken)) {
            principal = permanentAuthCodec.decode(permToken);
            if (principal == null) {
                writeError(response, 401, "自解密永久授权码无效");
                return false;
            }
        }

        // 1. 永久授权码请求头（X-Client-Id + X-Client-Secret）
        if (principal == null) {
            String headerClientId = request.getHeader("X-Client-Id");
            String headerClientSecret = request.getHeader("X-Client-Secret");
            if (StrUtil.isNotBlank(headerClientId) && StrUtil.isNotBlank(headerClientSecret)) {
                principal = openAppService.authenticatePermanentCredentials(headerClientId, headerClientSecret);
                if (principal == null) {
                    writeError(response, 401, "永久授权凭证 (X-Client-Id / X-Client-Secret) 无效或应用已停用");
                    return false;
                }
            } else if (authorization != null && authorization.startsWith("Basic ")) {
                // 2. HTTP Basic Auth (Basic base64(client_id:client_secret))
                try {
                    String decoded = new String(Base64.getDecoder().decode(authorization.substring(6).trim()), StandardCharsets.UTF_8);
                    int idx = decoded.indexOf(':');
                    if (idx > 0) {
                        principal = openAppService.authenticatePermanentCredentials(
                                decoded.substring(0, idx), decoded.substring(idx + 1));
                    }
                } catch (Exception ignored) {
                }
                if (principal == null) {
                    writeError(response, 401, "Basic 永久授权凭证无效或应用已停用");
                    return false;
                }
            } else {
                // 3. 标准 OAuth 2.0 Bearer Access Token
                String token = (authorization != null && authorization.startsWith("Bearer "))
                        ? authorization.substring(7).trim()
                        : request.getParameter("access_token");

                principal = jwtTokenUtil.parseOpenToken(token);
                if (principal == null || StrUtil.isBlank(principal.getTenantId())) {
                    writeError(response, 401, "无效或已过期的 OAuth 2.0 授权凭证");
                    return false;
                }
                if (!openAppService.isClientActive(principal.getClientId())) {
                    writeError(response, 403, "该开放应用已被停用或不存在");
                    return false;
                }
            }
        }

        GatewayOpenContext.set(principal);
        return true;
    }

    @Override
    public void afterCompletion(@NotNull HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull Object handler, Exception ex) {
        GatewayOpenContext.clear();
    }

    private void writeError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(JSON.toJSONString(R.fail(code, message)));
    }
}
