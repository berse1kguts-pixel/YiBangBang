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
 * 吊挂数采连通性探测返回实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "吊挂数采凭证连通性响应")
public class HangerPingVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "租户ID", example = "1001")
    private String tenantId;

    @Schema(description = "Client ID", example = "ybb_1001_hanger_xxx")
    private String clientId;

    @Schema(description = "已授权 Scopes")
    private Set<String> scopes;

    @Schema(description = "网关服务标识", example = "ybb-open-gateway")
    private String gateway;
}
