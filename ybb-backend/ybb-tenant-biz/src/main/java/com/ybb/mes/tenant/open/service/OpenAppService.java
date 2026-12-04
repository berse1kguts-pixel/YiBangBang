package com.ybb.mes.tenant.open.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.JwtTokenUtil;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.OpenScope;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.open.entity.OpenApp;
import com.ybb.mes.tenant.open.entity.OpenAuditLog;
import com.ybb.mes.tenant.open.mapper.OpenAppMapper;
import com.ybb.mes.tenant.open.mapper.OpenAuditLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 租户数据开放应用与 OAuth 2.0 凭证服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenAppService {

    public static final long TOKEN_EXPIRE_SECONDS = 7200L;

    private final OpenAppMapper openAppMapper;
    private final OpenAuditLogMapper auditLogMapper;
    private final AesCrypto aesCrypto;
    private final JwtTokenUtil jwtTokenUtil;

    /**
     * 获取当前租户默认开放应用；首次访问时自动初始化一套凭证
     */
    public synchronized OpenApp ensureDefaultApp(String tenantId) {
        OpenApp app = openAppMapper.selectOne(new LambdaQueryWrapper<OpenApp>()
                .eq(OpenApp::getTenantId, tenantId)
                .orderByAsc(OpenApp::getId)
                .last("LIMIT 1"));
        if (app != null) {
            return app;
        }
        String clientId = "ybb_" + tenantId + "_" + IdUtil.fastSimpleUUID().substring(0, 8);
        String rawSecret = IdUtil.fastSimpleUUID() + IdUtil.fastSimpleUUID().substring(0, 8);
        OpenApp created = OpenApp.builder()
                .tenantId(tenantId)
                .appName("本厂数据开放与AI应用")
                .appType("API")
                .clientId(clientId)
                .clientSecret(aesCrypto.encrypt(rawSecret))
                .scopes(String.join(",", OpenScope.DESCRIPTIONS.keySet()))
                .status(1)
                .remark("默认开放凭证（供 MCP 智能体及三方系统接入）")
                .build();
        openAppMapper.insert(created);
        return openAppMapper.selectById(created.getId());
    }

    /**
     * 查询当前租户全部授权应用列表（首次访问自动初始化默认应用）
     */
    public List<OpenApp> listApps(String tenantId) {
        List<OpenApp> list = openAppMapper.selectList(new LambdaQueryWrapper<OpenApp>()
                .eq(OpenApp::getTenantId, tenantId)
                .orderByDesc(OpenApp::getId));
        if (list.isEmpty()) {
            list = List.of(ensureDefaultApp(tenantId));
        }
        return list;
    }

    /**
     * 按应用类型新建授权应用（API / MCP / HANGER），生成独立永久授权码
     */
    public OpenApp createApp(String tenantId, String appName, String appType, List<String> scopes, String remark) {
        String normalizedType = normalizeAppType(appType);
        String defaultName = switch (normalizedType) {
            case "MCP" -> "AI 智能体 (MCP)";
            case "HANGER" -> "车间吊挂数采终端";
            default -> "三方系统 API 对接";
        };
        String finalName = StrUtil.isNotBlank(appName) ? StrUtil.trim(appName) : defaultName;

        List<String> effectiveScopes = (scopes != null && !scopes.isEmpty())
                ? scopes
                : defaultScopesForType(normalizedType);
        String scopeStr = effectiveScopes.stream()
                .filter(OpenScope.DESCRIPTIONS::containsKey)
                .distinct()
                .collect(Collectors.joining(","));

        String typeTag = normalizedType.toLowerCase();
        String clientId = "ybb_" + tenantId + "_" + typeTag + "_" + IdUtil.fastSimpleUUID().substring(0, 6);
        String rawSecret = IdUtil.fastSimpleUUID() + IdUtil.fastSimpleUUID().substring(0, 8);

        OpenApp created = OpenApp.builder()
                .tenantId(tenantId)
                .appName(finalName)
                .appType(normalizedType)
                .clientId(clientId)
                .clientSecret(aesCrypto.encrypt(rawSecret))
                .scopes(scopeStr)
                .status(1)
                .remark(StrUtil.blankToDefault(remark, defaultName + "独立永久授权"))
                .build();
        openAppMapper.insert(created);
        return openAppMapper.selectById(created.getId());
    }

    public OpenApp getAppById(String tenantId, Long appId) {
        OpenApp app = openAppMapper.selectOne(new LambdaQueryWrapper<OpenApp>()
                .eq(OpenApp::getId, appId)
                .eq(OpenApp::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (app == null) {
            throw new BizException(404, "授权应用不存在");
        }
        return app;
    }

    public OpenApp updateAppById(String tenantId, Long appId, String appName, String appType,
                                List<String> scopes, Integer status, String remark) {
        OpenApp app = getAppById(tenantId, appId);
        String scopeStr = scopes == null ? app.getScopes()
                : scopes.stream()
                        .filter(OpenScope.DESCRIPTIONS::containsKey)
                        .distinct()
                        .collect(Collectors.joining(","));
        openAppMapper.update(null, new LambdaUpdateWrapper<OpenApp>()
                .eq(OpenApp::getId, app.getId())
                .eq(OpenApp::getTenantId, tenantId)
                .set(StrUtil.isNotBlank(appName), OpenApp::getAppName, StrUtil.trim(appName))
                .set(StrUtil.isNotBlank(appType), OpenApp::getAppType, normalizeAppType(appType))
                .set(scopes != null, OpenApp::getScopes, scopeStr)
                .set(status != null, OpenApp::getStatus, status)
                .set(remark != null, OpenApp::getRemark, remark));
        return openAppMapper.selectById(app.getId());
    }

    public OpenApp resetSecretById(String tenantId, Long appId) {
        OpenApp app = getAppById(tenantId, appId);
        String newSecret = IdUtil.fastSimpleUUID() + IdUtil.fastSimpleUUID().substring(0, 8);
        openAppMapper.update(null, new LambdaUpdateWrapper<OpenApp>()
                .eq(OpenApp::getId, app.getId())
                .eq(OpenApp::getTenantId, tenantId)
                .set(OpenApp::getClientSecret, aesCrypto.encrypt(newSecret)));
        return openAppMapper.selectById(app.getId());
    }

    public void deleteAppById(String tenantId, Long appId) {
        OpenApp app = getAppById(tenantId, appId);
        openAppMapper.deleteById(app.getId());
    }

    private String normalizeAppType(String appType) {
        if (StrUtil.isBlank(appType)) return "API";
        String upper = appType.trim().toUpperCase();
        if ("MCP".equals(upper) || "HANGER".equals(upper) || "API".equals(upper)) {
            return upper;
        }
        return "API";
    }

    private List<String> defaultScopesForType(String appType) {
        if ("HANGER".equals(appType)) {
            return List.of(OpenScope.HANGER_WRITE);
        }
        return List.of(
                OpenScope.BOARD_READ,
                OpenScope.ORDER_READ,
                OpenScope.PRODUCT_READ,
                OpenScope.INVENTORY_READ,
                OpenScope.QC_READ
        );
    }

    /**
     * 解密密钥（仅租户管理员在后台控制台查看/复制配置时使用）
     */
    public String decryptSecret(OpenApp app) {
        if (app == null || StrUtil.isBlank(app.getClientSecret())) {
            return "";
        }
        return aesCrypto.decrypt(app.getClientSecret());
    }

    /**
     * 重置密钥（旧密钥及依赖旧密钥新换取的凭证立即失效）
     */
    public OpenApp resetSecret(String tenantId) {
        OpenApp app = ensureDefaultApp(tenantId);
        String newSecret = IdUtil.fastSimpleUUID() + IdUtil.fastSimpleUUID().substring(0, 8);
        openAppMapper.update(null, new LambdaUpdateWrapper<OpenApp>()
                .eq(OpenApp::getId, app.getId())
                .eq(OpenApp::getTenantId, tenantId)
                .set(OpenApp::getClientSecret, aesCrypto.encrypt(newSecret)));
        return openAppMapper.selectById(app.getId());
    }

    /**
     * 更新应用配置（名称、授权 Scopes、启停状态、备注）
     */
    public OpenApp updateApp(String tenantId, String appName, List<String> scopes, Integer status, String remark) {
        OpenApp app = ensureDefaultApp(tenantId);
        String scopeStr = scopes == null ? app.getScopes()
                : scopes.stream()
                        .filter(OpenScope.DESCRIPTIONS::containsKey)
                        .distinct()
                        .collect(Collectors.joining(","));
        openAppMapper.update(null, new LambdaUpdateWrapper<OpenApp>()
                .eq(OpenApp::getId, app.getId())
                .eq(OpenApp::getTenantId, tenantId)
                .set(StrUtil.isNotBlank(appName), OpenApp::getAppName, StrUtil.trim(appName))
                .set(scopes != null, OpenApp::getScopes, scopeStr)
                .set(status != null, OpenApp::getStatus, status)
                .set(remark != null, OpenApp::getRemark, remark));
        return openAppMapper.selectById(app.getId());
    }

    /**
     * OAuth 2.0 Client Credentials 换取 Access Token
     */
    public Map<String, Object> issueOAuthToken(String clientId, String clientSecret, String requestedScope) {
        long start = System.currentTimeMillis();
        String tenantId = "unknown";
        try {
            if (StrUtil.isBlank(clientId) || StrUtil.isBlank(clientSecret)) {
                throw new BizException(401, "invalid_client: client_id 或 client_secret 不能为空");
            }
            OpenApp app = openAppMapper.selectOne(new LambdaQueryWrapper<OpenApp>()
                    .eq(OpenApp::getClientId, clientId.trim())
                    .last("LIMIT 1"));
            if (app == null) {
                throw new BizException(401, "invalid_client: 应用凭证不存在");
            }
            tenantId = app.getTenantId();
            if (!Integer.valueOf(1).equals(app.getStatus())) {
                throw new BizException(403, "access_denied: 该开放应用已被停用");
            }
            String actualSecret = decryptSecret(app);
            if (!actualSecret.equals(clientSecret.trim())) {
                throw new BizException(401, "invalid_client: client_secret 校验失败");
            }

            Set<String> grantedSet = parseScopeSet(app.getScopes());
            if (StrUtil.isNotBlank(requestedScope)) {
                Set<String> reqSet = parseScopeSet(requestedScope);
                grantedSet.retainAll(reqSet);
            }
            if (grantedSet.isEmpty()) {
                throw new BizException(403, "invalid_scope: 未匹配到任何已授权的权限范围");
            }

            String finalScope = String.join(" ", grantedSet);
            String token = jwtTokenUtil.createOpenToken(app.getTenantId(), app.getClientId(),
                    String.join(",", grantedSet), TOKEN_EXPIRE_SECONDS);

            touchLastUsed(app.getId());
            recordAudit(tenantId, app.getClientId(), "OAUTH", "/api/open/oauth/token",
                    finalScope, "grant_type=client_credentials", true,
                    (int) (System.currentTimeMillis() - start), null);

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("access_token", token);
            resp.put("token_type", "Bearer");
            resp.put("expires_in", TOKEN_EXPIRE_SECONDS);
            resp.put("scope", finalScope);
            return resp;
        } catch (BizException ex) {
            recordAudit(tenantId, StrUtil.blankToDefault(clientId, "-"), "OAUTH",
                    "/api/open/oauth/token", requestedScope, "grant_type=client_credentials",
                    false, (int) (System.currentTimeMillis() - start), ex.getMessage());
            throw ex;
        }
    }

    /**
     * 校验永久授权码（client_id + client_secret 永久有效；重置密钥后旧密钥立即失效，新密钥同样永久有效）
     */
    public OpenPrincipal authenticatePermanentCredentials(String clientId, String clientSecret) {
        if (StrUtil.isBlank(clientId) || StrUtil.isBlank(clientSecret)) {
            return null;
        }
        OpenApp app = openAppMapper.selectOne(new LambdaQueryWrapper<OpenApp>()
                .eq(OpenApp::getClientId, clientId.trim())
                .last("LIMIT 1"));
        if (app == null || !Integer.valueOf(1).equals(app.getStatus())) {
            return null;
        }
        String actualSecret = decryptSecret(app);
        if (!actualSecret.equals(clientSecret.trim())) {
            return null;
        }
        touchLastUsed(app.getId());
        return OpenPrincipal.builder()
                .tenantId(app.getTenantId())
                .clientId(app.getClientId())
                .scopes(parseScopeSet(app.getScopes()))
                .build();
    }

    /**
     * 实时校验应用是否处于启用状态（供拦截器每次请求校验）
     */
    public boolean isClientActive(String clientId) {
        if (StrUtil.isBlank(clientId)) {
            return false;
        }
        OpenApp app = openAppMapper.selectOne(new LambdaQueryWrapper<OpenApp>()
                .select(OpenApp::getId, OpenApp::getStatus)
                .eq(OpenApp::getClientId, clientId)
                .last("LIMIT 1"));
        return app != null && Integer.valueOf(1).equals(app.getStatus());
    }

    public void touchLastUsed(Long appId) {
        try {
            openAppMapper.update(null, new LambdaUpdateWrapper<OpenApp>()
                    .eq(OpenApp::getId, appId)
                    .set(OpenApp::getLastUsedTime, LocalDateTime.now()));
        } catch (Exception ignored) {
        }
    }

    /**
     * 记录开放接口/MCP审计日志（Fail-Open：日志写入失败绝不阻断业务请求）
     */
    public void recordAudit(String tenantId, String clientId, String channel, String actionName,
                            String scope, String paramsSummary, boolean success, int durationMs, String errorMsg) {
        try {
            auditLogMapper.insert(OpenAuditLog.builder()
                    .tenantId(StrUtil.blankToDefault(tenantId, "unknown"))
                    .clientId(StrUtil.blankToDefault(clientId, "-"))
                    .channel(channel)
                    .actionName(StrUtil.sub(actionName, 0, 128))
                    .scope(StrUtil.sub(scope, 0, 64))
                    .paramsSummary(StrUtil.sub(paramsSummary, 0, 500))
                    .success(success ? 1 : 0)
                    .durationMs(Math.max(durationMs, 0))
                    .errorMsg(StrUtil.sub(errorMsg, 0, 500))
                    .build());
        } catch (Exception e) {
            log.warn("[OpenAudit] 写入开放调用审计日志失败: {}", e.getMessage());
        }
    }

    public PageResult<OpenAuditLog> pageAuditLogs(String tenantId, int page, int pageSize, String channel) {
        Page<OpenAuditLog> p = new Page<>(page, pageSize);
        LambdaQueryWrapper<OpenAuditLog> qw = new LambdaQueryWrapper<OpenAuditLog>()
                .eq(OpenAuditLog::getTenantId, tenantId)
                .eq(StrUtil.isNotBlank(channel), OpenAuditLog::getChannel, channel)
                .orderByDesc(OpenAuditLog::getId);
        return PageResult.of(auditLogMapper.selectPage(p, qw));
    }

    private Set<String> parseScopeSet(String scopes) {
        if (StrUtil.isBlank(scopes)) {
            return new LinkedHashSet<>();
        }
        return Arrays.stream(scopes.split("[,\\s]+"))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
