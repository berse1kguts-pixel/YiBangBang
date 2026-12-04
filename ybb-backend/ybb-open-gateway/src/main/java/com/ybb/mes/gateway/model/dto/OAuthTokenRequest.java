package com.ybb.mes.gateway.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * OAuth 2.0 获取 Access Token 请求入参实体
 */
@Data
@Schema(description = "OAuth 2.0 换取令牌请求")
public class OAuthTokenRequest {

    @JsonProperty("grant_type")
    @Schema(description = "授权类型，固定 client_credentials", example = "client_credentials")
    private String grantType;

    @JsonProperty("client_id")
    @Schema(description = "应用 Client ID", example = "ybb_1001_hanger_xxx")
    private String clientId;

    @JsonProperty("client_secret")
    @Schema(description = "应用 Client Secret", example = "95337553...")
    private String clientSecret;

    @Schema(description = "请求的 Scope 权限范围（空格分隔或逗号分隔，可选）", example = "mes:board:read")
    private String scope;
}
