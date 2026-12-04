package com.ybb.mes.adapter.kingdee.support;

import com.ybb.mes.adapter.kingdee.sdk.entity.auth.TokenResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 金蝶 app-token 运行时缓存。
 *
 * <p>统一给 adapter 内授权接口与 SDK 执行器使用，避免同一 clientId 在多个类里
 * 保存多份 token 导致刷新后仍被旧缓存污染。业务 DB 仍是最终持久化来源，
 * 这里只做进程内短时复用。</p>
 */
@Slf4j
@Component
public class KingdeeTokenCache {

    private static final long DEFAULT_EXPIRE_SECONDS = 23L * 60 * 60;
    private static final long SAFE_MARGIN_MILLIS = 60_000L;

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    private record CacheEntry(String token, long expireAtMillis) {
        boolean isValid() {
            return token != null && !token.isBlank() && System.currentTimeMillis() < expireAtMillis - SAFE_MARGIN_MILLIS;
        }
    }

    public String getValidToken(String cacheKey) {
        if (cacheKey == null || cacheKey.isBlank()) {
            return null;
        }
        CacheEntry entry = cache.get(cacheKey);
        return entry != null && entry.isValid() ? entry.token() : null;
    }

    public void put(String cacheKey, TokenResult tokenResult) {
        if (cacheKey == null || cacheKey.isBlank() || tokenResult == null || !tokenResult.isSuccess()
                || tokenResult.getAccessToken() == null || tokenResult.getAccessToken().isBlank()) {
            return;
        }
        long seconds = tokenResult.getExpiresIn() == null || tokenResult.getExpiresIn() <= 0
                ? DEFAULT_EXPIRE_SECONDS
                : tokenResult.getExpiresIn();
        cache.put(cacheKey, new CacheEntry(tokenResult.getAccessToken(),
                System.currentTimeMillis() + seconds * 1000L));
    }

    public void invalidate(String cacheKey) {
        if (cacheKey != null && !cacheKey.isBlank()) {
            cache.remove(cacheKey);
        }
    }

    public static String keyOf(String clientId) {
        return clientId == null || clientId.isBlank() ? "__default__" : clientId.trim();
    }
}
