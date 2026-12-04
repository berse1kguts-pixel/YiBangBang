package com.ybb.mes.common.cad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 华为云 API 网关（APIG）APP 签名工具（SDK-HMAC-SHA256 认证口径）。
 *
 * <p>严格对齐《API 网关 开发指南 · 使用 APP 认证调用 API》：
 * <pre>
 * CanonicalRequest = method \n CanonicalURI \n CanonicalQueryString \n
 *                    CanonicalHeaders \n SignedHeaders \n HexEncode(SHA256(body))
 * StringToSign     = "SDK-HMAC-SHA256" \n X-Sdk-Date \n HexEncode(SHA256(CanonicalRequest))
 * signature        = HexEncode(HMAC-SHA256(appSecret, StringToSign))
 * </pre>
 *
 * <p>规范口径：CanonicalURI 必以 {@code /} 开头、以 {@code /} 结尾；CanonicalHeaders 每行以
 * {@code \n} 结尾，其后再接公式分隔符 {@code \n}，即官方文档所述“空行”。已用官方示例向量
 * （GET /app1/）校验一致。平台端连通性探测与租户端 SDK 共用本类，避免双端签名口径漂移。
 */
public final class WebCadSigner {

    /** APIG 签名算法标识 */
    public static final String ALGORITHM = "SDK-HMAC-SHA256";

    /** 签名时间头（ISO8601 UTC：yyyyMMddTHHmmssZ） */
    public static final String HEADER_SDK_DATE = "X-Sdk-Date";

    /** 签名结果头 */
    public static final String HEADER_AUTHORIZATION = "Authorization";

    /** 参与签名的消息头（顺序固定，X-Sdk-Date 必签） */
    private static final String SIGNED_HEADERS = "host;x-sdk-date";

    private static final DateTimeFormatter SDK_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private WebCadSigner() {
    }

    /** 签名结果：请求需携带 {@link #HEADER_SDK_DATE} 与 {@link #HEADER_AUTHORIZATION} 两个头 */
    public record SignedHeaders(String sdkDate, String authorization) {
    }

    /**
     * 对一次 APIG 请求做 APP 签名。
     *
     * @param appKey         凭据 Key（Authorization 中的 Access）
     * @param appSecret      凭据 Secret（HMAC 密钥，明文，仅运行时内存）
     * @param method         HTTP 方法（GET/POST）
     * @param host           网关域名（不含协议与端口）
     * @param path           请求绝对路径（无 query）
     * @param canonicalQuery 已按 RFC3986 编码并排序的规范查询串；无查询传 {@code null} 或空串
     * @param body           请求体字节；GET 或无体传 {@code null}
     * @param now            签名时间（UTC）
     */
    public static SignedHeaders sign(String appKey, String appSecret, String method,
                                     String host, String path, String canonicalQuery,
                                     byte[] body, Instant now) {
        String date = SDK_DATE_FORMAT.format(now == null ? Instant.now() : now);
        String canonicalHeaders = "host:" + host + "\n" + "x-sdk-date:" + date + "\n";
        // 公式：method\nuri\nquery\ncanonicalHeaders\nsignedHeaders\nbodyHash
        // canonicalHeaders 自身以 \n 结尾，再叠加公式中的 \n 即文档所述“空行”。
        String canonicalRequest = method + "\n"
                + canonicalUri(path) + "\n"
                + (canonicalQuery == null ? "" : canonicalQuery) + "\n"
                + canonicalHeaders + "\n"
                + SIGNED_HEADERS + "\n"
                + sha256Hex(body);
        String stringToSign = ALGORITHM + "\n" + date + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
        String signature = hmacSha256Hex(appSecret, stringToSign);
        String authorization = ALGORITHM + " Access=" + appKey
                + ", SignedHeaders=" + SIGNED_HEADERS
                + ", Signature=" + signature;
        return new SignedHeaders(date, authorization);
    }

    /** 规范 URI：必须以 / 开头、以 / 结尾 */
    private static String canonicalUri(String path) {
        String p = (path == null || path.isBlank()) ? "/" : path;
        if (!p.startsWith("/")) {
            p = "/" + p;
        }
        if (!p.endsWith("/")) {
            p = p + "/";
        }
        return p;
    }

    private static String sha256Hex(byte[] data) {
        try {
            byte[] bytes = data == null ? new byte[0] : data;
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("计算 SHA-256 失败: " + e.getMessage(), e);
        }
    }

    private static String hmacSha256Hex(String secret, String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec((secret == null ? "" : secret).getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("计算 HMAC-SHA256 失败: " + e.getMessage(), e);
        }
    }
}
