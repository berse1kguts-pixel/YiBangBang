package com.ybb.mes.tenant.open.controller;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.open.service.OpenAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * OAuth 2.0 授权端点（一厂一授权：Client Credentials 模式）
 */
@Tag(name = "数据开放中心 - OAuth 2.0 授权")
@RestController
@RequestMapping("/api/open/oauth")
@RequiredArgsConstructor
public class OpenOAuthController {

    private final OpenAppService openAppService;

    /**
     * 标准 OAuth 2.0 Token 端点（兼容 application/x-www-form-urlencoded、Basic Auth 与 JSON）
     */
    @Operation(summary = "换取 OAuth 2.0 Access Token (client_credentials)")
    @PostMapping(value = "/token", consumes = {MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.ALL_VALUE})
    public ResponseEntity<Map<String, Object>> token(
            @RequestParam(value = "grant_type", required = false) String formGrantType,
            @RequestParam(value = "client_id", required = false) String formClientId,
            @RequestParam(value = "client_secret", required = false) String formClientSecret,
            @RequestParam(value = "scope", required = false) String formScope,
            @RequestBody(required = false) Map<String, String> jsonBody,
            HttpServletRequest request
    ) {
        String grantType = StrUtil.blankToDefault(formGrantType, jsonBody != null ? jsonBody.get("grant_type") : null);
        if (StrUtil.isNotBlank(grantType) && !"client_credentials".equals(grantType)) {
            throw new BizException(400, "unsupported_grant_type: 仅支持 client_credentials");
        }

        String clientId = StrUtil.blankToDefault(formClientId, jsonBody != null ? jsonBody.get("client_id") : null);
        String clientSecret = StrUtil.blankToDefault(formClientSecret, jsonBody != null ? jsonBody.get("client_secret") : null);
        String scope = StrUtil.blankToDefault(formScope, jsonBody != null ? jsonBody.get("scope") : null);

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

        return ResponseEntity.ok(openAppService.issueOAuthToken(clientId, clientSecret, scope));
    }
}
