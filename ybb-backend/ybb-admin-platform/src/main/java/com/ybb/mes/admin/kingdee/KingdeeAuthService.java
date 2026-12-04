package com.ybb.mes.admin.kingdee;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ybb.mes.common.kingdee.entity.KdConfig;
import com.ybb.mes.common.kingdee.mapper.KdConfigMapper;
import com.ybb.mes.adapter.kingdee.support.KingdeeSignUtil;
import com.ybb.mes.admin.model.vo.KingdeeTestResult;
import com.ybb.mes.admin.model.vo.SyncAuthResult;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 租户金蝶认证与密钥管理服务
 *
 * <p>金蝶云星辰开放平台调用链路：
 * <ol>
 *     <li>app_signature = Base64(Hex(HMAC-SHA256(app_secret, app_key)))；</li>
 *     <li>携带公共鉴权头（X-Api-Signature 使用签名密钥/应用Secret 生成）换取 app-token；</li>
 *     <li>app-token 24h 有效，内存缓存 + 库表快照双重复用，避免频繁换取触发频率限制；</li>
 *     <li>app_secret 每日刷新：配置了实例ID时，可「同步授权」拉取最新 app_key/app_secret/domain；</li>
 *     <li>换 token 失败（密钥已刷新）时自动同步授权并重试一次，实现密钥自愈；</li>
 *     <li>开启「自动更新密钥」的租户，每天首次启动及每日定时自动同步一次。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KingdeeAuthService {

    /** 前端密钥占位符（编辑时留空/占位符表示不修改） */
    public static final String SECRET_PLACEHOLDER = "******";

    private static final String DEFAULT_GATEWAY = "https://api.kingdee.com";

    /** 换取 app-token 接口路径 */
    private static final String TOKEN_PATH = "/jdyconnector/app_management/kingdee_auth_token";

    /** 主动获取授权接口路径 */
    private static final String SYNC_AUTH_PATH = "/jdyconnector/app_management/push_app_authorize";

    /** app-token 有效期 24h，按 23h 保守续期 */
    private static final long TOKEN_TTL_MS = 23L * 3600 * 1000;

    /** 复用数据库快照时要求的剩余有效期下限 */
    private static final long TOKEN_REUSE_MIN_MS = 5L * 60 * 1000;

    /** 换 token 失败触发「同步授权」自愈的最小间隔（1 小时） */
    private static final long AUTO_SYNC_MIN_INTERVAL_MS = 1L * 3600 * 1000;

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final KdConfigMapper kdConfigMapper;

    private final AesCrypto aesCrypto;

    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /** tenantId -> 有效期内 app-token（进程内缓存） */
    private final Map<String, TokenBox> tokenCache = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------ 配置读写

    /**
     * 查询租户配置原始记录（密钥为密文）
     */
    public KdConfig getByTenantId(String tenantId) {
        KdConfig config = kdConfigMapper.selectOne(new LambdaQueryWrapper<KdConfig>()
                .eq(KdConfig::getTenantId, tenantId)
                .orderByDesc(KdConfig::getId)
                .last("LIMIT 1"));
        if (config == null) {
            throw new BizException("租户 [" + tenantId + "] 尚未配置金蝶账号信息");
        }
        return config;
    }

    /**
     * 查询启用状态的金蝶配置（业务调用使用）
     */
    public KdConfig requireEnabledConfig(String tenantId) {
        KdConfig config = getByTenantId(tenantId);
        if (config.getStatus() == null || config.getStatus() != 1) {
            throw new BizException("租户 [" + tenantId + "] 的金蝶配置已停用");
        }
        return config;
    }

    /**
     * 导出对外展示副本（密钥字段置空，仅保留是否已配置标记）
     */
    public KdConfig getMasked(String tenantId) {
        KdConfig config = getByTenantId(tenantId);
        config.setAppSecret(StringUtils.hasText(config.getAppSecret()) ? SECRET_PLACEHOLDER : "");
        config.setSignSecret(StringUtils.hasText(config.getSignSecret()) ? SECRET_PLACEHOLDER : "");
        config.setAccessToken("");
        return config;
    }

    /**
     * 保存租户金蝶配置：密钥留空/占位符表示保持原有密文
     */
    public void saveOrUpdate(KdConfig incoming) {
        if (!StringUtils.hasText(incoming.getTenantId())) {
            throw new BizException("租户编号不能为空");
        }
        KdConfig old = kdConfigMapper.selectOne(new LambdaQueryWrapper<KdConfig>()
                .eq(KdConfig::getTenantId, incoming.getTenantId())
                .orderByDesc(KdConfig::getId)
                .last("LIMIT 1"));

        String appSecret = old == null ? encrypt(incoming.getAppSecret())
                : keepOrEncrypt(incoming.getAppSecret(), old.getAppSecret());
        String signSecret = old == null ? encrypt(incoming.getSignSecret())
                : keepOrEncrypt(incoming.getSignSecret(), old.getSignSecret());

        boolean authChanged = old == null
                || !eqText(incoming.getClientId(), old.getClientId())
                || !eqText(incoming.getAppKey(), old.getAppKey())
                || !eqText(incoming.getOuterInstanceId(), old.getOuterInstanceId())
                || isNewSecret(incoming.getAppSecret(), old.getAppSecret())
                || isNewSecret(incoming.getSignSecret(), old.getSignSecret());

        incoming.setServerUrl(normalizeGateway(incoming.getServerUrl()));
        incoming.setAppSecret(appSecret);
        incoming.setSignSecret(signSecret);
        incoming.setAutoSyncAuth(incoming.getAutoSyncAuth() == null ? 1 : incoming.getAutoSyncAuth());
        incoming.setStatus(incoming.getStatus() == null ? 1 : incoming.getStatus());

        if (old == null) {
            incoming.setCreatedTime(LocalDateTime.now());
            incoming.setUpdatedTime(LocalDateTime.now());
            kdConfigMapper.insert(incoming);
        } else {
            incoming.setId(old.getId());
            incoming.setAccessToken(authChanged ? "" : old.getAccessToken());
            incoming.setTokenExpireTime(authChanged ? null : old.getTokenExpireTime());
            incoming.setLastSyncTime(old.getLastSyncTime());
            incoming.setCreatedTime(old.getCreatedTime());
            incoming.setUpdatedTime(LocalDateTime.now());
            kdConfigMapper.updateById(incoming);
        }
        if (authChanged) {
            tokenCache.remove(incoming.getTenantId());
        }
    }

    // ------------------------------------------------------------------ 测试连接

    /**
     * 测试连接（使用表单传入的明文凭据，不落库）
     */
    public KingdeeTestResult testConnection(KdConfig cfg) {
        if (cfg == null) {
            return KingdeeTestResult.fail("参数不能为空", 0, TOKEN_PATH);
        }
        if (!StringUtils.hasText(cfg.getClientId()) || !StringUtils.hasText(cfg.getAppKey())
                || !StringUtils.hasText(cfg.getAppSecret())) {
            return KingdeeTestResult.fail("请先填写应用ID、授权Key、授权密钥", 0, TOKEN_PATH);
        }
        if (!StringUtils.hasText(cfg.getSignSecret())) {
            return KingdeeTestResult.fail(
                    "请先填写签名密钥：开放平台「应用详情」的“应用Secret(Client Secret)”，X-Api-Signature 必须使用它签名",
                    0, TOKEN_PATH);
        }
        return toTestResult(fetchToken(cfg.getClientId(), cfg.getAppKey(), cfg.getAppSecret(),
                cfg.getSignSecret(), cfg.getServerUrl()));
    }

    /**
     * 测试已保存配置的连接
     */
    public KingdeeTestResult testByTenantId(String tenantId) {
        KdConfig cfg = getByTenantId(tenantId);
        decryptSecrets(cfg);
        NetResult nr = fetchToken(cfg.getClientId(), cfg.getAppKey(), cfg.getAppSecret(),
                cfg.getSignSecret(), cfg.getServerUrl());
        if (nr.ok) {
            persistToken(tenantId, nr.token, nr.expireAtMs);
        }
        return toTestResult(nr);
    }

    // ------------------------------------------------------------------ app-token

    /**
     * 获取指定租户的有效 app-token（自动续期 + 密钥自愈）
     */
    public synchronized String getValidToken(String tenantId) {
        KdConfig cfg = requireEnabledConfig(tenantId);
        TokenBox box = tokenCache.get(tenantId);
        if (box != null && box.expireAtMs > System.currentTimeMillis() + TOKEN_REUSE_MIN_MS) {
            return box.token;
        }
        decryptSecrets(cfg);
        // 复用库表快照：跨重启仍有效期内则直接使用
        String storedToken = cfg.getAccessToken();
        long storedExpire = toEpoch(cfg.getTokenExpireTime());
        if (StringUtils.hasText(storedToken) && storedExpire > System.currentTimeMillis() + TOKEN_REUSE_MIN_MS) {
            tokenCache.put(tenantId, new TokenBox(storedToken, storedExpire));
            return storedToken;
        }
        NetResult nr = fetchToken(cfg.getClientId(), cfg.getAppKey(), cfg.getAppSecret(),
                cfg.getSignSecret(), cfg.getServerUrl());
        // app_secret 每日刷新：换取失败时自动同步授权后重试一次
        if (!nr.ok && canAutoSync(cfg)) {
            log.info("金蝶换取 app-token 失败，自动同步授权后重试，tenantId={}", tenantId);
            try {
                syncAuthorization(tenantId, "auto");
            } catch (Exception ex) {
                log.warn("自动同步授权失败：tenantId={}，{}", tenantId, ex.getMessage());
            }
            cfg = getByTenantId(tenantId);
            decryptSecrets(cfg);
            nr = fetchToken(cfg.getClientId(), cfg.getAppKey(), cfg.getAppSecret(),
                    cfg.getSignSecret(), cfg.getServerUrl());
        }
        if (!nr.ok) {
            throw new BizException("获取金蝶 app-token 失败：" + nr.message);
        }
        persistToken(tenantId, nr.token, nr.expireAtMs);
        return nr.token;
    }

    // ------------------------------------------------------------------ 同步授权

    /**
     * 主动获取授权：拉取最新 app_key / app_secret / domain 并落库
     */
    public SyncAuthResult syncAuthorization(String tenantId, String triggerType) {
        KdConfig cfg = getByTenantId(tenantId);
        if (!StringUtils.hasText(cfg.getOuterInstanceId())) {
            throw new BizException("请先填写实例ID（开放平台应用详情页获取），方可同步授权信息");
        }
        decryptSecrets(cfg);
        if (!StringUtils.hasText(cfg.getSignSecret())) {
            throw new BizException("缺少签名密钥：X-Api-Signature 必须使用应用Secret 签名，"
                    + "请到开放平台「应用详情」复制“应用Secret(Client Secret)”填入「签名密钥」");
        }
        String gateway = normalizeGateway(cfg.getServerUrl());
        String clientId = trim(cfg.getClientId());
        String signKey = cfg.getSignSecret().trim();

        long start = System.currentTimeMillis();
        String nonce = String.valueOf(ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        String timestamp = String.valueOf(System.currentTimeMillis());

        LinkedHashMap<String, String> params = new LinkedHashMap<>();
        params.put("outerInstanceId", cfg.getOuterInstanceId().trim());

        String signature = KingdeeSignUtil.apiSignature("POST", SYNC_AUTH_PATH, params, nonce, timestamp, signKey);
        String url = gateway + SYNC_AUTH_PATH + "?" + buildQuery(params);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("X-Api-ClientID", clientId)
                    .header("X-Api-Auth-Version", "2.0")
                    .header("X-Api-TimeStamp", timestamp)
                    .header("X-Api-Nonce", nonce)
                    .header("X-Api-SignHeaders", "X-Api-TimeStamp,X-Api-Nonce")
                    .header("X-Api-Signature", signature)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode node = parseJson(resp.body());
            long cost = System.currentTimeMillis() - start;
            boolean ok = resp.statusCode() == 200 && node != null
                    && (node.path("code").asInt(0) == 200 || node.path("errcode").asInt(-1) == 0);
            if (!ok) {
                String desc = node == null ? "" : node.path("msg").asText(
                        node.path("description").asText(""));
                String msg = StringUtils.hasText(desc) ? desc : "HTTP " + resp.statusCode();
                log.warn("同步授权失败：tenantId={}，trigger={}，{}", tenantId, triggerType, msg);
                return SyncAuthResult.fail("同步授权失败：" + truncate(msg, 200) + "（耗时 " + cost + " ms）");
            }
            JsonNode picked = pickAuthorizeRow(node.path("data"), cfg.getAccountId());
            if (picked == null) {
                return SyncAuthResult.fail("接口已响应，但未找到可用的授权账套数据（请检查实例ID / 账套ID 是否正确）");
            }
            return applyAuthorizeRow(cfg, picked, cost);
        } catch (Exception e) {
            String msg = truncate(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), 200);
            log.warn("同步授权异常：tenantId={}，trigger={}，{}", tenantId, triggerType, msg);
            return SyncAuthResult.fail("同步授权失败：" + msg);
        }
    }

    /**
     * 自动更新密钥：对开启开关且当天尚未更新过的配置执行一次同步授权
     *
     * @param triggerType startup-启动 / daily-每日定时
     * @return 实际执行更新的配置数量
     */
    public int autoSyncAuth(String triggerType) {
        List<KdConfig> list = kdConfigMapper.selectList(new LambdaQueryWrapper<KdConfig>()
                .eq(KdConfig::getStatus, 1)
                .eq(KdConfig::getAutoSyncAuth, 1)
                .ne(KdConfig::getOuterInstanceId, "")
                .ne(KdConfig::getSignSecret, ""));
        LocalDate today = LocalDate.now();
        int done = 0;
        for (KdConfig cfg : list) {
            if (cfg.getLastSyncTime() != null && cfg.getLastSyncTime().toLocalDate().equals(today)) {
                continue;
            }
            try {
                SyncAuthResult result = syncAuthorization(cfg.getTenantId(), triggerType);
                if (result.isSuccess()) {
                    done++;
                }
            } catch (Exception e) {
                log.warn("自动更新金蝶密钥失败：tenantId={}，{}", cfg.getTenantId(), e.getMessage());
            }
        }
        if (done > 0) {
            log.info("自动更新金蝶密钥完成（{}），共 {} 个租户", triggerType, done);
        }
        return done;
    }

    /**
     * 生成调用金蝶业务接口所需签名（供 KingdeeApiClient 使用）
     */
    public String generateSign(String signSecret, String method, String path,
                               Map<String, String> params, String nonce, String timestamp) {
        return KingdeeSignUtil.apiSignature(method, path, params, nonce, timestamp, signSecret);
    }

    /**
     * 读取租户明文配置（仅内部业务调用使用）
     */
    public KdConfig getDecryptedConfig(String tenantId) {
        KdConfig cfg = requireEnabledConfig(tenantId);
        decryptSecrets(cfg);
        return cfg;
    }

    // ------------------------------------------------------------------ 内部实现

    /** 从授权接口返回的多条数据中挑出本配置对应的那一条 */
    private JsonNode pickAuthorizeRow(JsonNode rows, String accountId) {
        if (rows == null || !rows.isArray() || rows.isEmpty()) {
            return null;
        }
        JsonNode defaultRow = null;
        for (JsonNode row : rows) {
            int status = row.path("status").asInt(1);
            if (status != 1) {
                continue;
            }
            if (defaultRow == null) {
                defaultRow = row;
            }
            if (StringUtils.hasText(accountId)
                    && accountId.trim().equals(row.path("accountId").asText(""))) {
                return row;
            }
        }
        return defaultRow;
    }

    /** 将授权接口返回的账套数据落到配置上 */
    private SyncAuthResult applyAuthorizeRow(KdConfig cfg, JsonNode row, long costMs) {
        String newAppKey = row.path("appKey").asText("");
        String newAppSecret = row.path("appSecret").asText("");
        String newDomain = row.path("domain").asText("");
        String newAccountId = row.path("accountId").asText("");
        String accountName = row.path("accountName").asText("");
        String companyName = row.path("agreementCompanyName").asText("");
        long instanceExpires = row.path("instanceExpiresTime").asLong(0L);
        String expiresText = instanceExpires > 0
                ? LocalDateTime.ofInstant(Instant.ofEpochMilli(instanceExpires), ZoneId.systemDefault())
                .format(TIME_FORMATTER)
                : "";

        boolean changed = !eqText(newAppKey, cfg.getAppKey())
                || !eqText(newDomain, cfg.getDomain())
                || StringUtils.hasText(newAppSecret) && !eqText(newAppSecret, cfg.getAppSecret());

        KdConfig update = new KdConfig();
        update.setId(cfg.getId());
        boolean hasAuth = StringUtils.hasText(newAppKey) && StringUtils.hasText(newAppSecret);
        if (hasAuth) {
            update.setAppKey(newAppKey);
            update.setAppSecret(aesCrypto.encrypt(newAppSecret));
        }
        if (StringUtils.hasText(newDomain)) {
            update.setDomain(newDomain);
        }
        if (StringUtils.hasText(newAccountId)) {
            update.setAccountId(newAccountId);
        }
        update.setLastSyncTime(LocalDateTime.now());
        update.setUpdatedTime(LocalDateTime.now());
        kdConfigMapper.updateById(update);
        tokenCache.remove(cfg.getTenantId());

        String msg = "同步成功（耗时 " + costMs + " ms）"
                + (changed ? "，已更新授权信息" : "，授权信息未变化")
                + (StringUtils.hasText(accountName) ? "；账套：" + accountName : "")
                + (StringUtils.hasText(expiresText) ? "；实例有效期至 " + expiresText : "");
        log.info("金蝶同步授权完成：tenantId={}，changed={}", cfg.getTenantId(), changed);
        return SyncAuthResult.ok(msg, changed, accountName, companyName, newDomain, expiresText);
    }

    /** 换 token 失败后是否允许自动同步（1 小时内最多一次） */
    private boolean canAutoSync(KdConfig cfg) {
        if (!StringUtils.hasText(cfg.getOuterInstanceId())) {
            return false;
        }
        LocalDateTime last = cfg.getLastSyncTime();
        if (last == null) {
            return true;
        }
        return last.isBefore(LocalDateTime.now().minusMinutes(AUTO_SYNC_MIN_INTERVAL_MS / 60000));
    }

    /** 换取 app-token 的网络请求 */
    private NetResult fetchToken(String clientId, String appKey, String appSecret,
                                 String signSecret, String gatewayUrl) {
        String gateway = normalizeGateway(gatewayUrl);
        NetResult nr = new NetResult();
        nr.apiUrl = gateway + TOKEN_PATH;
        // 官方规范：X-Api-Signature 必须以应用Secret（签名密钥）为 HMAC 密钥
        if (!StringUtils.hasText(signSecret)) {
            nr.message = "缺少签名密钥：X-Api-Signature 必须使用应用Secret 签名，"
                    + "请到开放平台「应用详情」复制“应用Secret(Client Secret)”填入「签名密钥」";
            return nr;
        }
        String signKey = signSecret.trim();
        long start = System.currentTimeMillis();

        String nonce = String.valueOf(ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        String timestamp = String.valueOf(System.currentTimeMillis());

        LinkedHashMap<String, String> params = new LinkedHashMap<>();
        params.put("app_key", trim(appKey));
        params.put("app_signature", KingdeeSignUtil.appSignature(trim(appSecret), trim(appKey)));

        String signature = KingdeeSignUtil.apiSignature("GET", TOKEN_PATH, params, nonce, timestamp, signKey);
        String url = gateway + TOKEN_PATH + "?" + buildQuery(params);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("X-Api-ClientID", trim(clientId))
                    .header("X-Api-Auth-Version", "2.0")
                    .header("X-Api-TimeStamp", timestamp)
                    .header("X-Api-Nonce", nonce)
                    .header("X-Api-SignHeaders", "X-Api-TimeStamp,X-Api-Nonce")
                    .header("X-Api-Signature", signature)
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            nr.costMs = System.currentTimeMillis() - start;
            JsonNode node = parseJson(resp.body());
            if (resp.statusCode() == 200 && node != null && node.path("errcode").asInt(-1) == 0) {
                String token = node.path("data").path("app-token").asText("");
                if (StringUtils.hasText(token)) {
                    nr.ok = true;
                    nr.token = token;
                    nr.expireAtMs = System.currentTimeMillis() + TOKEN_TTL_MS;
                    nr.message = "已获取 app-token";
                    log.info("金蝶换取 app-token 成功，clientId={}", clientId);
                    return nr;
                }
            }
            String desc = node == null ? "" : node.path("description").asText("");
            if (StringUtils.hasText(desc)) {
                nr.message = "errcode=" + node.path("errcode").asText("") + "，description=" + desc;
            } else {
                nr.message = "HTTP " + resp.statusCode() + "：" + truncate(resp.body() == null ? "" : resp.body(), 300);
            }
            log.warn("金蝶换取 app-token 失败：clientId={}，{}", clientId, nr.message);
        } catch (Exception e) {
            nr.costMs = System.currentTimeMillis() - start;
            nr.message = truncate(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), 300);
            log.warn("金蝶换取 app-token 异常：clientId={}，{}", clientId, nr.message);
        }
        return nr;
    }

    private JsonNode parseJson(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            return null;
        }
    }

    private KingdeeTestResult toTestResult(NetResult nr) {
        if (nr.ok) {
            String expireTime = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(nr.expireAtMs), ZoneId.systemDefault()).format(TIME_FORMATTER);
            String preview = nr.token.length() > 8 ? nr.token.substring(0, 8) + "***" : "***";
            return KingdeeTestResult.ok("连接成功：已获取 app-token（有效期至 " + expireTime + "）",
                    nr.costMs, nr.apiUrl, preview, expireTime);
        }
        return KingdeeTestResult.fail("连接失败：" + nr.message, nr.costMs, nr.apiUrl);
    }

    /** 缓存并持久化 app-token 快照 */
    private void persistToken(String tenantId, String token, long expireAtMs) {
        LocalDateTime expireTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(expireAtMs), ZoneId.systemDefault());
        tokenCache.put(tenantId, new TokenBox(token, expireAtMs));
        KdConfig update = new KdConfig();
        update.setId(getByTenantId(tenantId).getId());
        update.setAccessToken(aesCrypto.encrypt(token));
        update.setTokenExpireTime(expireTime);
        update.setUpdatedTime(LocalDateTime.now());
        kdConfigMapper.updateById(update);
    }

    private void decryptSecrets(KdConfig cfg) {
        cfg.setAppSecret(aesCrypto.decrypt(cfg.getAppSecret()));
        cfg.setSignSecret(aesCrypto.decrypt(cfg.getSignSecret()));
        cfg.setAccessToken(aesCrypto.decrypt(cfg.getAccessToken()));
    }

    private String encrypt(String plain) {
        return StringUtils.hasText(plain) && !SECRET_PLACEHOLDER.equals(plain.trim())
                ? aesCrypto.encrypt(plain.trim()) : "";
    }

    /** 编辑时：留空/占位符 -> 保留旧密文；否则加密新值 */
    private String keepOrEncrypt(String incoming, String oldCipher) {
        if (!StringUtils.hasText(incoming) || SECRET_PLACEHOLDER.equals(incoming.trim())) {
            return oldCipher == null ? "" : oldCipher;
        }
        return aesCrypto.encrypt(incoming.trim());
    }

    /** 判断是否下发了新密钥（有值且非占位符），用于决定是否作废 token */
    private boolean isNewSecret(String incoming, String oldCipher) {
        if (!StringUtils.hasText(incoming) || SECRET_PLACEHOLDER.equals(incoming.trim())) {
            return false;
        }
        String oldPlain = aesCrypto.decrypt(oldCipher);
        return !eqText(incoming.trim(), oldPlain);
    }

    private String normalizeGateway(String gatewayUrl) {
        if (!StringUtils.hasText(gatewayUrl)) {
            return DEFAULT_GATEWAY;
        }
        String s = gatewayUrl.trim();
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    /** 按参数名 ASCII 升序拼接 query（值只做一次 URL 编码），顺序与签名一致 */
    private String buildQuery(Map<String, String> params) {
        List<String> keys = new ArrayList<>(params.keySet());
        Collections.sort(keys);
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (String key : keys) {
            if (!first) {
                sb.append('&');
            }
            first = false;
            sb.append(key).append('=').append(KingdeeSignUtil.urlEncode(params.get(key)));
        }
        return sb.toString();
    }

    private long toEpoch(LocalDateTime time) {
        return time == null ? 0L : time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private String trim(String v) {
        return v == null ? "" : v.trim();
    }

    private boolean eqText(String a, String b) {
        return trim(a).equals(trim(b));
    }

    private String truncate(String msg, int max) {
        if (msg == null) {
            return "";
        }
        return msg.length() > max ? msg.substring(0, max) + "..." : msg;
    }

    /** 进程内 token 缓存 */
    private static class TokenBox {
        final String token;
        final long expireAtMs;

        TokenBox(String token, long expireAtMs) {
            this.token = token;
            this.expireAtMs = expireAtMs;
        }
    }

    /** 换取 token 的原始结果 */
    private static class NetResult {
        boolean ok;
        String message = "";
        String token = "";
        long expireAtMs;
        long costMs;
        String apiUrl = "";
    }
}
