package com.ybb.mes.gateway.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * MCP Server 元信息响应实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "MCP Server 元信息")
public class McpServerInfoVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "服务名称", example = "ybb-mes-mcp")
    private String name;

    @Schema(description = "服务版本", example = "1.0.0")
    private String version;

    @Schema(description = "MCP 协议版本", example = "2024-11-05")
    private String protocolVersion;

    @Schema(description = "网关服务标识", example = "ybb-open-gateway")
    private String gateway;

    @Schema(description = "当前租户ID", example = "1001")
    private String tenantId;

    @Schema(description = "已授权的 Scopes 集合")
    private Set<String> scopes;
}
