package com.ybb.mes.gateway.controller;

import com.ybb.mes.gateway.service.GatewayUpstreamClient;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 独立开放网关 OpenAPI v1 统一入口
 * <p>网关完成验签与租户解析后，直接调用本系统内部接口；若本系统重启或异常，网关统一返回友好提示。
 */
@RestController
@RequestMapping("/api/open/v1")
@RequiredArgsConstructor
public class GatewayOpenDataController {

    private final GatewayUpstreamClient upstreamClient;

    @GetMapping("/board/boss")
    public ResponseEntity<String> bossBoard(HttpServletRequest request) {
        return upstreamClient.forwardGet(request);
    }

    @GetMapping("/board/manager")
    public ResponseEntity<String> managerBoard(HttpServletRequest request) {
        return upstreamClient.forwardGet(request);
    }

    @GetMapping("/tasks")
    public ResponseEntity<String> tasks(HttpServletRequest request) {
        return upstreamClient.forwardGet(request);
    }

    @GetMapping("/products")
    public ResponseEntity<String> products(HttpServletRequest request) {
        return upstreamClient.forwardGet(request);
    }

    @GetMapping("/inventory")
    public ResponseEntity<String> inventory(HttpServletRequest request) {
        return upstreamClient.forwardGet(request);
    }

    @GetMapping("/qc/summary")
    public ResponseEntity<String> qcSummary(HttpServletRequest request) {
        return upstreamClient.forwardGet(request);
    }
}
