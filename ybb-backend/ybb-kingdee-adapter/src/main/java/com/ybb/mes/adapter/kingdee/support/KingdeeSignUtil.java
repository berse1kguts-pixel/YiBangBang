package com.ybb.mes.adapter.kingdee.support;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 金蝶云星辰开放平台签名工具（纯算法，无网络依赖）
 *
 * <p>对应文档《X-Api-Signature加密 / 换取app-token》。要点：
 * <ul>
 *     <li>签名原文 = 请求方式大写 + \n + path 一次 URL 编码 + \n
 *         + 参数段（值二次 URL 编码、参数名 ASCII 升序）+ \n + 小写 header 段 + \n</li>
 *     <li>header 段只取 x-api-nonce 与 x-api-timestamp，键名小写</li>
 *     <li>最终签名 = Base64( Hex( HMAC-SHA256( 密钥=签名密钥, 内容=签名原文 ) ) )</li>
 *     <li>URL 编码：十六进制字母大写、空格为 %20、字母数字及 -_.~ 不编码</li>
 * </ul>
 */
public final class KingdeeSignUtil {

    /** URL 编码用：大写十六进制（金蝶要求，如 %2F 而非 %2f） */
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    /** HMAC 结果 hex 用：小写十六进制（金蝶标准实现为小写） */
    private static final char[] HEX_LOWER = "0123456789abcdef".toCharArray();

    private KingdeeSignUtil() {
    }

    /**
     * RFC3986 风格 URL 编码：大写十六进制、空格 %20、保留字母数字与 -_.~
     */
    public static String urlEncode(String value) {
        if (value == null) {
            return "";
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder(bytes.length);
        for (byte b : bytes) {
            int c = b & 0xFF;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.' || c == '~') {
                sb.append((char) c);
            } else {
                sb.append('%').append(HEX[(c >> 4) & 0xF]).append(HEX[c & 0xF]);
            }
        }
        return sb.toString();
    }

    /**
     * 计算 HMAC-SHA256，返回小写十六进制
     */
    public static String hmacSha256Hex(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] out = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            char[] cs = new char[out.length * 2];
            for (int i = 0; i < out.length; i++) {
                int v = out[i] & 0xFF;
                cs[i * 2] = HEX_LOWER[v >> 4];
                cs[i * 2 + 1] = HEX_LOWER[v & 0xF];
            }
            return new String(cs);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 计算失败", e);
        }
    }

    /**
     * hex 字符串 -> Base64（签名最终形态）
     */
    public static String hexToBase64(String hex) {
        return Base64.getEncoder().encodeToString(hex.getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * app_signature = Base64( Hex( HMAC-SHA256(appSecret, appKey) ) )，用于换取 app-token
     */
    public static String appSignature(String appSecret, String appKey) {
        return hexToBase64(hmacSha256Hex(appSecret, appKey));
    }

    /**
     * 生成签名（SDK 适配方法）
     */
    public static String generateSignature(String secret, String method, String path,
                                           Map<String, String> params, String nonce, String timestamp) {
        return apiSignature(method, path, params, nonce, timestamp, secret);
    }

    /**
     * 新版网关签名入口（供纯 SDK 的 ApiClient / AuthApplication 调用）。
     *
     * <p>签名源串仍沿用平台规范 apiSignature（method + path + 排序后的 query 参数）；
     * clientId 与 JSON 请求体不参与签名，保留入参是为了让调用方语义完整、后续协议升级时无需改调用点。
     *
     * @param headers 至少包含 x-api-nonce / x-api-timestamp（大小写不敏感）
     */
    public static String sign(String clientId, String secret, String method, String path,
                              Map<String, String> params, Map<String, String> headers, String bodyJson) {
        String nonce = null;
        String timestamp = null;
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                String k = e.getKey() == null ? "" : e.getKey().toLowerCase();
                if ("x-api-nonce".equals(k)) {
                    nonce = e.getValue();
                } else if ("x-api-timestamp".equals(k)) {
                    timestamp = e.getValue();
                }
            }
        }
        if (nonce == null || nonce.isBlank()) {
            nonce = String.valueOf(System.nanoTime());
        }
        if (timestamp == null || timestamp.isBlank()) {
            timestamp = String.valueOf(System.currentTimeMillis());
        }
        return apiSignature(method, path, params, nonce, timestamp, secret);
    }

    /**
     * 生成 X-Api-Signature
     *
     * @param method    请求方式大写，如 GET / POST
     * @param path      接口路径，如 /jdyconnector/app_management/kingdee_auth_token（不含域名与 query）
     * @param params    请求参数（换 token 时含 app_key、app_signature；业务 JSON 请求传 null）
     * @param nonce     X-Api-Nonce（随机正整数）
     * @param timestamp X-Api-TimeStamp（毫秒时间戳）
     * @param secret    HMAC 密钥：签名密钥（应用 Secret）
     */
    public static String apiSignature(String method, String path, Map<String, String> params,
                                      String nonce, String timestamp, String secret) {
        StringBuilder source = new StringBuilder();
        source.append(method.toUpperCase()).append('\n');
        source.append(urlEncode(path)).append('\n');
        if (params != null && !params.isEmpty()) {
            List<String> keys = new ArrayList<>(params.keySet());
            Collections.sort(keys);
            boolean first = true;
            for (String key : keys) {
                if (!first) {
                    source.append('&');
                }
                first = false;
                source.append(key).append('=').append(urlEncode(urlEncode(params.get(key))));
            }
        }
        source.append('\n');
        source.append("x-api-nonce:").append(nonce).append('\n');
        source.append("x-api-timestamp:").append(timestamp).append('\n');
        return hexToBase64(hmacSha256Hex(secret, source.toString()));
    }
}
