package com.ybb.mes.gateway.model.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * OAuth 2.0 Access Token 响应实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "OAuth 2.0 令牌响应")
public class OAuthTokenResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonProperty("access_token")
    @Schema(description = "访问令牌")
    private String accessToken;

    @JsonProperty("token_type")
    @Builder.Default
    @Schema(description = "令牌类型，固定 Bearer", example = "Bearer")
    private String tokenType = "Bearer";

    @JsonProperty("expires_in")
    @Schema(description = "有效时长(秒)", example = "7200")
    private Long expiresIn;

    @Schema(description = "授权的数据范围", example = "mes:board:read mes:order:read")
    private String scope;

    @JsonProperty("tenant_id")
    @Schema(description = "归属租户ID", example = "1001")
    private String tenantId;
}
