package com.ybb.mes.gateway.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * MCP JSON-RPC 2.0 请求实体
 */
@Data
@Schema(description = "MCP JSON-RPC 2.0 请求")
public class McpRpcRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "JSON-RPC 协议版本，固定 2.0", example = "2.0")
    private String jsonrpc;

    @Schema(description = "请求ID")
    private Object id;

    @Schema(description = "调用的 RPC 方法", example = "initialize / tools/list / tools/call")
    private String method;

    @Schema(description = "调用参数")
    private Object params;
}
