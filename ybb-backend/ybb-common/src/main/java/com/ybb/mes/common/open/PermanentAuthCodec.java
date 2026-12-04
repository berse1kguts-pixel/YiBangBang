package com.ybb.mes.common.open;

import com.ybb.mes.common.crypto.AesCrypto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 服务端本地自解密无状态永久授权码编解码器
 *
 * <p>授权码格式：{@code ybb_perm_<urlSafeBase64(ENC:AES(tenantId|clientId|scopes|ts))>}
 * 接收端服务实例持有同一 {@link AesCrypto} 密钥，收到请求后本地内存级 AES 解密即可识别租户身份，
 * 无需访问数据库或 OAuth 换票，实现单实例 7x24 永不停机高并发接收。
 */
@Component
@RequiredArgsConstructor
public class PermanentAuthCodec {

    public static final String PREFIX = "ybb_perm_";

    private final AesCrypto aesCrypto;

    public String encode(String tenantId, String clientId, String scopes) {
        if (tenantId == null || tenantId.isBlank() || clientId == null || clientId.isBlank()) {
            return "";
        }
        String safeScopes = scopes == null ? "" : scopes.replace("|", ",");
        String payload = tenantId.trim() + "|" + clientId.trim() + "|" + safeScopes + "|" + System.currentTimeMillis();
        String encrypted = aesCrypto.encrypt(payload);
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(encrypted.getBytes(StandardCharsets.UTF_8));
        return PREFIX + encoded;
    }

    public OpenPrincipal decode(String token) {
        if (token == null || !token.startsWith(PREFIX)) {
            return null;
        }
        try {
            String rawBase64 = token.substring(PREFIX.length()).trim();
            String encrypted = new String(Base64.getUrlDecoder().decode(rawBase64), StandardCharsets.UTF_8);
            String plain = aesCrypto.decrypt(encrypted);
            if (plain == null || !plain.contains("|")) {
                return null;
            }
            String[] parts = plain.split("\\|", -1);
            if (parts.length < 3 || parts[0].isBlank() || parts[1].isBlank()) {
                return null;
            }
            Set<String> scopeSet = Arrays.stream(parts[2].split("[,\\s]+"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            return OpenPrincipal.builder()
                    .tenantId(parts[0])
                    .clientId(parts[1])
                    .scopes(scopeSet)
                    .build();
        } catch (Exception e) {
            return null;
        }
    }
}
