package com.ybb.mes.gateway.controller;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.gateway.model.dto.OAuthTokenRequest;
import com.ybb.mes.gateway.model.vo.OAuthTokenResponse;
import com.ybb.mes.gateway.service.GatewayOpenAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 独立开放网关 OAuth 2.0 授权端点 (Client Credentials)
 */
@Tag(name = "开放网关 - OAuth 2.0 授权")
@RestController
@RequestMapping("/api/open/oauth")
@RequiredArgsConstructor
public class GatewayOAuthController {

    private final GatewayOpenAppService openAppService;

    @Operation(summary = "换取 OAuth 2.0 访问令牌 (client_credentials)")
    @PostMapping(value = "/token", consumes = {MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.APPLICATION_JSON_VALUE, MediaType.ALL_VALUE})
    public ResponseEntity<OAuthTokenResponse> token(
            @ModelAttribute OAuthTokenRequest formRequest,
            @RequestBody(required = false) OAuthTokenRequest jsonRequest,
            HttpServletRequest request
    ) {
        OAuthTokenRequest tokenRequest = resolveRequest(formRequest, jsonRequest, request);
        if (StrUtil.isNotBlank(tokenRequest.getGrantType()) && !"client_credentials".equals(tokenRequest.getGrantType())) {
            throw new BizException(400, "unsupported_grant_type: 仅支持 client_credentials");
        }

        OAuthTokenResponse response = openAppService.issueOAuthToken(
                tokenRequest.getClientId(),
                tokenRequest.getClientSecret(),
                tokenRequest.getScope()
        );
        return ResponseEntity.ok(response);
    }

    private OAuthTokenRequest resolveRequest(OAuthTokenRequest formReq, OAuthTokenRequest jsonReq, HttpServletRequest request) {
        OAuthTokenRequest target = new OAuthTokenRequest();
        String grantType = jsonReq != null && StrUtil.isNotBlank(jsonReq.getGrantType()) ? jsonReq.getGrantType() : (formReq != null ? formReq.getGrantType() : null);
        String clientId = jsonReq != null && StrUtil.isNotBlank(jsonReq.getClientId()) ? jsonReq.getClientId() : (formReq != null ? formReq.getClientId() : null);
        String clientSecret = jsonReq != null && StrUtil.isNotBlank(jsonReq.getClientSecret()) ? jsonReq.getClientSecret() : (formReq != null ? formReq.getClientSecret() : null);
        String scope = jsonReq != null && StrUtil.isNotBlank(jsonReq.getScope()) ? jsonReq.getScope() : (formReq != null ? formReq.getScope() : null);

        // 兼容 HTTP Basic Auth (Authorization: Basic base64(clientId:clientSecret))
        String authHeader = request.getHeader("Authorization");
        if (StrUtil.isBlank(clientId) && authHeader != null && authHeader.startsWith("Basic ")) {
            try {
                String decoded = new String(Base64.getDecoder().decode(authHeader.substring(6).trim()), StandardCharsets.UTF_8);
                int idx = decoded.indexOf(':');
                if (idx > 0) {
                    clientId = decoded.substring(0, idx);
                    clientSecret = decoded.substring(idx + 1);
                }
            } catch (Exception ignored) {
            }
        }

        target.setGrantType(grantType);
        target.setClientId(clientId);
        target.setClientSecret(clientSecret);
        target.setScope(scope);
        return target;
    }
}
