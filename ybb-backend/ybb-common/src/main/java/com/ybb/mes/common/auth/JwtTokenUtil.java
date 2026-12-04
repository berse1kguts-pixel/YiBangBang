package com.ybb.mes.common.auth;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.ybb.mes.common.open.OpenPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 轻量 JWT 令牌工具（HS256）
 */
@Component
public class JwtTokenUtil {

    private static final String KEY_USER_ID = "uid";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_REAL_NAME = "realName";
    private static final String KEY_USER_TYPE = "userType";
    private static final String KEY_TENANT_ID = "tenantId";
    private static final String KEY_TENANT_NAME = "tenantName";
    private static final String KEY_ADMIN = "admin";
    private static final String KEY_CLIENT_ID = "clientId";
    private static final String KEY_SCOPES = "scopes";
    public static final String USER_TYPE_OPEN = "OPEN_API";

    @Value("${ybb.jwt.secret}")
    private String secret;

    @Value("${ybb.jwt.expire-hours:12}")
    private long expireHours;

    public String create(LoginUser user) {
        long now = System.currentTimeMillis();
        return JWT.create()
                .setPayload(KEY_USER_ID, user.getUserId())
                .setPayload(KEY_USERNAME, user.getUsername())
                .setPayload(KEY_REAL_NAME, user.getRealName())
                .setPayload(KEY_USER_TYPE, user.getUserType())
                .setPayload(KEY_TENANT_ID, user.getTenantId())
                .setPayload(KEY_TENANT_NAME, user.getTenantName())
                .setPayload(KEY_ADMIN, user.isAdmin())
                .setIssuedAt(new Date(now))
                .setExpiresAt(new Date(now + expireHours * 3600_000L))
                .setKey(secret.getBytes(StandardCharsets.UTF_8))
                .sign();
    }

    /**
     * 解析并校验令牌，无效或过期返回 null
     */
    public LoginUser parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            JWT jwt = JWTUtil.parseToken(token).setKey(secret.getBytes(StandardCharsets.UTF_8));
            if (!jwt.verify()) {
                return null;
            }
            Long expire = Convert.toLong(jwt.getPayload("exp"));
            if (expire != null && expire * 1000L < System.currentTimeMillis()) {
                return null;
            }
            return LoginUser.builder()
                    .userId(Convert.toLong(jwt.getPayload(KEY_USER_ID)))
                    .username(Convert.toStr(jwt.getPayload(KEY_USERNAME)))
                    .realName(Convert.toStr(jwt.getPayload(KEY_REAL_NAME)))
                    .userType(Convert.toStr(jwt.getPayload(KEY_USER_TYPE)))
                    .tenantId(Convert.toStr(jwt.getPayload(KEY_TENANT_ID)))
                    .tenantName(Convert.toStr(jwt.getPayload(KEY_TENANT_NAME)))
                    .admin(Convert.toBool(jwt.getPayload(KEY_ADMIN), false))
                    .build();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 签发 OAuth 2.0 开放接口访问令牌（不混用普通用户端接口）
     */
    public String createOpenToken(String tenantId, String clientId, String scopes, long expireSeconds) {
        long now = System.currentTimeMillis();
        return JWT.create()
                .setPayload(KEY_USER_TYPE, USER_TYPE_OPEN)
                .setPayload(KEY_TENANT_ID, tenantId)
                .setPayload(KEY_CLIENT_ID, clientId)
                .setPayload(KEY_SCOPES, StrUtil.blankToDefault(scopes, ""))
                .setIssuedAt(new Date(now))
                .setExpiresAt(new Date(now + expireSeconds * 1000L))
                .setKey(secret.getBytes(StandardCharsets.UTF_8))
                .sign();
    }

    /**
     * 解析 OAuth 2.0 开放令牌
     */
    public OpenPrincipal parseOpenToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            JWT jwt = JWTUtil.parseToken(token).setKey(secret.getBytes(StandardCharsets.UTF_8));
            if (!jwt.verify()) {
                return null;
            }
            Long expire = Convert.toLong(jwt.getPayload("exp"));
            if (expire != null && expire * 1000L < System.currentTimeMillis()) {
                return null;
            }
            String userType = Convert.toStr(jwt.getPayload(KEY_USER_TYPE));
            if (!USER_TYPE_OPEN.equals(userType)) {
                return null;
            }
            String scopeStr = Convert.toStr(jwt.getPayload(KEY_SCOPES), "");
            Set<String> scopeSet = Arrays.stream(scopeStr.split("[,\\s]+"))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            return OpenPrincipal.builder()
                    .tenantId(Convert.toStr(jwt.getPayload(KEY_TENANT_ID)))
                    .clientId(Convert.toStr(jwt.getPayload(KEY_CLIENT_ID)))
                    .scopes(scopeSet)
                    .build();
        } catch (Exception e) {
            return null;
        }
    }
}
