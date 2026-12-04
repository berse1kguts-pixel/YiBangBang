package com.ybb.mes.gateway.service;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.JwtTokenUtil;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.gateway.model.vo.OAuthTokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 独立开放网关：应用凭证校验、OAuth 2.0 签发与审计日志服务（直连数据库，零依赖业务后台）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GatewayOpenAppService {

    public static final long TOKEN_EXPIRE_SECONDS = 7200L;

    private final JdbcTemplate jdbcTemplate;
    private final AesCrypto aesCrypto;
    private final JwtTokenUtil jwtTokenUtil;

    /**
     * 校验永久授权凭证 (client_id + client_secret)
     */
    public OpenPrincipal authenticatePermanentCredentials(String clientId, String clientSecret) {
        if (StrUtil.isBlank(clientId) || StrUtil.isBlank(clientSecret)) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT tenant_id, client_id, client_secret, scopes, status FROM open_app WHERE client_id = ? LIMIT 1",
                clientId.trim()
        );
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> app = rows.get(0);
        Integer status = app.get("status") instanceof Number n ? n.intValue() : 0;
        if (status != 1) {
            return null;
        }
        String storedSecret = decryptSafe(String.valueOf(app.get("client_secret")));
        if (!clientSecret.trim().equals(storedSecret)) {
            return null;
        }
        touchLastUsedQuietly(clientId.trim());
        String scopeStr = app.get("scopes") != null ? String.valueOf(app.get("scopes")) : "";
        Set<String> scopeSet = Arrays.stream(scopeStr.split("[,\\s]+"))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return OpenPrincipal.builder()
                .tenantId(String.valueOf(app.get("tenant_id")))
                .clientId(String.valueOf(app.get("client_id")))
                .scopes(scopeSet)
                .build();
    }

    /**
     * OAuth 2.0 Client Credentials 换取 Access Token
     */
    public OAuthTokenResponse issueOAuthToken(String clientId, String clientSecret, String requestedScope) {
        if (StrUtil.isBlank(clientId) || StrUtil.isBlank(clientSecret)) {
            throw new BizException(401, "invalid_client: 缺少 client_id 或 client_secret");
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT tenant_id, client_id, client_secret, scopes, status FROM open_app WHERE client_id = ? LIMIT 1",
                clientId.trim()
        );
        if (rows.isEmpty()) {
            throw new BizException(401, "invalid_client: 凭证无效");
        }
        Map<String, Object> app = rows.get(0);
        Integer status = app.get("status") instanceof Number n ? n.intValue() : 0;
        if (status != 1) {
            throw new BizException(403, "invalid_client: 该开放应用已被停用");
        }
        String storedSecret = decryptSafe(String.valueOf(app.get("client_secret")));
        if (!clientSecret.trim().equals(storedSecret)) {
            throw new BizException(401, "invalid_client: 凭证无效");
        }

        String tenantId = String.valueOf(app.get("tenant_id"));
        String appScopesRaw = app.get("scopes") != null ? String.valueOf(app.get("scopes")) : "";
        Set<String> allowedScopes = Arrays.stream(appScopesRaw.split("[,\\s]+"))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Set<String> grantedScopes;
        if (StrUtil.isNotBlank(requestedScope)) {
            grantedScopes = Arrays.stream(requestedScope.split("[,\\s]+"))
                    .map(String::trim)
                    .filter(allowedScopes::contains)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (grantedScopes.isEmpty()) {
                throw new BizException(403, "invalid_scope: 所请求 scope 未在应用授权范围内");
            }
        } else {
            grantedScopes = allowedScopes;
        }

        String scopeJoined = String.join(",", grantedScopes);
        String accessToken = jwtTokenUtil.createOpenToken(tenantId, clientId.trim(), scopeJoined, TOKEN_EXPIRE_SECONDS);

        touchLastUsedQuietly(clientId.trim());
        recordAudit(tenantId, clientId.trim(), "OAUTH", "/api/open/oauth/token", scopeJoined,
                "grant_type=client_credentials", true, 0, null);

        return OAuthTokenResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(TOKEN_EXPIRE_SECONDS)
                .scope(String.join(" ", grantedScopes))
                .tenantId(tenantId)
                .build();
    }

    /**
     * 校验应用是否启用
     */
    public boolean isClientActive(String clientId) {
        if (StrUtil.isBlank(clientId)) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM open_app WHERE client_id = ? AND status = 1",
                Integer.class,
                clientId.trim()
        );
        return count != null && count > 0;
    }

    /**
     * Fail-Open 写入调用审计日志（审计异常绝不阻断业务请求）
     */
    public void recordAudit(String tenantId, String clientId, String channel, String actionName,
                            String scope, String paramsSummary, boolean success, int durationMs, String errorMsg) {
        try {
            jdbcTemplate.update(
                    "INSERT INTO open_audit_log (tenant_id, client_id, channel, action_name, scope, params_summary, success, duration_ms, error_msg, created_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())",
                    StrUtil.blankToDefault(tenantId, "unknown"),
                    StrUtil.blankToDefault(clientId, "unknown"),
                    channel,
                    actionName,
                    scope,
                    StrUtil.sub(paramsSummary, 0, 500),
                    success ? 1 : 0,
                    durationMs,
                    StrUtil.sub(errorMsg, 0, 500)
            );
        } catch (Exception e) {
            log.warn("[OpenGateway] 写入审计日志失败(已降级忽略): {}", e.getMessage());
        }
    }

    private void touchLastUsedQuietly(String clientId) {
        try {
            jdbcTemplate.update("UPDATE open_app SET last_used_time = NOW() WHERE client_id = ?", clientId);
        } catch (Exception ignored) {
        }
    }

    private String decryptSafe(String stored) {
        if (StrUtil.isBlank(stored)) {
            return "";
        }
        try {
            return aesCrypto.decrypt(stored);
        } catch (Exception e) {
            return stored;
        }
    }
}
