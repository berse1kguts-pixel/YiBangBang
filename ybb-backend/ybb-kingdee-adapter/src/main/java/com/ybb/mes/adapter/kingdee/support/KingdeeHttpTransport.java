package com.ybb.mes.adapter.kingdee.support;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * 金蝶适配器统一 HTTP 传输层。
 *
 * <p>adapter 内部所有金蝶请求共用同一个 HttpClient 实例，避免每个 Application /
 * Client 各建连接池。此类只负责传输，不负责签名、Token 与业务语义。</p>
 */
@Slf4j
@Component
public class KingdeeHttpTransport {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public HttpClient client() {
        return httpClient;
    }
}
