package com.ybb.mes.gateway.controller;

import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.gateway.auth.GatewayOpenContext;
import com.ybb.mes.gateway.model.dto.McpRpcRequest;
import com.ybb.mes.gateway.model.vo.McpServerInfoVO;
import com.ybb.mes.gateway.service.GatewayUpstreamClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/**
 * 独立开放网关 MCP Server 端点（Streamable HTTP / JSON-RPC 2.0）
 * <p>网关统一完成验签，业务能力直接调用本系统内部接口；若本系统重启或异常，返回友好 JSON-RPC 提示。
 */
@Tag(name = "开放网关 - MCP Server")
@RestController
@RequestMapping("/api/open/mcp")
@RequiredArgsConstructor
public class GatewayMcpController {

    private static final String PROTOCOL_VERSION = "2024-11-05";

    private final GatewayUpstreamClient upstreamClient;

    @Operation(summary = "MCP Server 元信息探针")
    @GetMapping
    public McpServerInfoVO info() {
        OpenPrincipal principal = GatewayOpenContext.get();
        return McpServerInfoVO.builder()
                .name("ybb-mes-mcp")
                .version("1.0.0")
                .protocolVersion(PROTOCOL_VERSION)
                .gateway("ybb-open-gateway")
                .tenantId(principal != null ? principal.getTenantId() : null)
                .scopes(principal != null ? principal.getScopes() : Set.of())
                .build();
    }

    @Operation(summary = "MCP JSON-RPC 2.0 统一入口")
    @PostMapping
    public ResponseEntity<String> handleRpc(@RequestBody McpRpcRequest rpcRequest, HttpServletRequest request) {
        String method = rpcRequest != null ? rpcRequest.getMethod() : "";

        if ("notifications/initialized".equals(method) || "notifications/cancelled".equals(method)) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).build();
        }
        Object id = rpcRequest != null ? rpcRequest.getId() : null;
        return upstreamClient.forwardMcp(request, id, JSON.toJSONString(rpcRequest));
    }
}
