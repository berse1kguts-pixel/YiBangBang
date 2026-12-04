package com.ybb.mes.tenant.open.controller;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.open.OpenScope;
import com.ybb.mes.common.open.PermanentAuthCodec;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.open.entity.OpenApp;
import com.ybb.mes.tenant.open.entity.OpenAuditLog;
import com.ybb.mes.tenant.open.service.OpenAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 租户后台：数据开放与 AI (MCP) 接入管理接口
 */
@Tag(name = "企业端 - 数据开放与AI中心")
@RestController
@RequestMapping("/api/tenant/open-apps")
@RequiredArgsConstructor
public class OpenAppManageController {

    private final OpenAppService openAppService;
    private final PermanentAuthCodec permanentAuthCodec;

    @Operation(summary = "查询本厂全部授权应用列表与Scope目录")
    @GetMapping
    public R<Map<String, Object>> list() {
        String tenantId = AuthContext.tenantId();
        List<OpenApp> apps = openAppService.listApps(tenantId);
        List<Map<String, Object>> appDetails = apps.stream().map(this::toAppDetail).toList();
        List<Map<String, String>> availableScopes = new ArrayList<>();
        OpenScope.DESCRIPTIONS.forEach((code, desc) ->
                availableScopes.add(Map.of("code", code, "description", desc)));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("apps", appDetails);
        res.put("availableScopes", availableScopes);
        return R.ok(res);
    }

    @Operation(summary = "新建授权应用（API三方应用 / MCP智能体 / 吊挂数采推送）")
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody CreateOpenAppReq req) {
        String tenantId = AuthContext.tenantId();
        OpenApp created = openAppService.createApp(
                tenantId, req.getAppName(), req.getAppType(), req.getScopes(), req.getRemark());
        return R.ok(toAppDetail(created));
    }

    @Operation(summary = "更新指定应用配置")
    @PutMapping("/{id}")
    public R<Map<String, Object>> updateById(@PathVariable Long id, @RequestBody UpdateOpenAppReq req) {
        String tenantId = AuthContext.tenantId();
        OpenApp updated = openAppService.updateAppById(
                tenantId, id, req.getAppName(), req.getAppType(), req.getScopes(), req.getStatus(), req.getRemark());
        return R.ok(toAppDetail(updated));
    }

    @Operation(summary = "重置指定应用永久密钥（旧密钥立即失效，新密钥同样永久使用）")
    @PostMapping("/{id}/reset-secret")
    public R<Map<String, Object>> resetSecretById(@PathVariable Long id) {
        String tenantId = AuthContext.tenantId();
        OpenApp app = openAppService.resetSecretById(tenantId, id);
        return R.ok(toAppDetail(app));
    }

    @Operation(summary = "为指定应用换取测试 Access Token")
    @PostMapping("/{id}/test-token")
    public R<Map<String, Object>> issueTestTokenById(@PathVariable Long id) {
        String tenantId = AuthContext.tenantId();
        OpenApp app = openAppService.getAppById(tenantId, id);
        String secret = openAppService.decryptSecret(app);
        return R.ok(openAppService.issueOAuthToken(app.getClientId(), secret, null));
    }

    @Operation(summary = "删除指定授权应用")
    @DeleteMapping("/{id}")
    public R<Void> deleteById(@PathVariable Long id) {
        openAppService.deleteAppById(AuthContext.tenantId(), id);
        return R.ok();
    }

    @Operation(summary = "获取本厂开放凭证与授权Scope目录（兼容旧接口）")
    @GetMapping("/current")
    public R<Map<String, Object>> current() {
        String tenantId = AuthContext.tenantId();
        OpenApp app = openAppService.ensureDefaultApp(tenantId);
        return R.ok(toAppDetail(app));
    }

    @Operation(summary = "更新应用名称、授权Scopes或启停状态")
    @PutMapping("/current")
    public R<Map<String, Object>> update(@RequestBody UpdateOpenAppReq req) {
        String tenantId = AuthContext.tenantId();
        OpenApp app = openAppService.updateApp(
                tenantId, req.getAppName(), req.getScopes(), req.getStatus(), req.getRemark());
        return R.ok(toAppDetail(app));
    }

    @Operation(summary = "重置 Client Secret（立即使旧密钥失效）")
    @PostMapping("/current/reset-secret")
    public R<Map<String, Object>> resetSecret() {
        String tenantId = AuthContext.tenantId();
        OpenApp app = openAppService.resetSecret(tenantId);
        return R.ok(toAppDetail(app));
    }

    @Operation(summary = "在控制台直接换取一枚测试 Access Token（方便老板直接复制给 MCP）")
    @PostMapping("/current/test-token")
    public R<Map<String, Object>> issueTestToken() {
        String tenantId = AuthContext.tenantId();
        OpenApp app = openAppService.ensureDefaultApp(tenantId);
        String secret = openAppService.decryptSecret(app);
        return R.ok(openAppService.issueOAuthToken(app.getClientId(), secret, null));
    }

    @Operation(summary = "分页查询开放接口与 MCP 审计日志")
    @GetMapping("/audit-logs")
    public R<PageResult<OpenAuditLog>> auditLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int pageSize,
            @RequestParam(required = false) String channel
    ) {
        return R.ok(openAppService.pageAuditLogs(AuthContext.tenantId(), page, pageSize, channel));
    }

    private Map<String, Object> toAppDetail(OpenApp app) {
        List<String> selectedScopes = StrUtil.isBlank(app.getScopes())
                ? List.of()
                : Arrays.stream(app.getScopes().split(","))
                        .map(String::trim)
                        .filter(StrUtil::isNotBlank)
                        .toList();

        List<Map<String, String>> availableScopes = new ArrayList<>();
        OpenScope.DESCRIPTIONS.forEach((code, desc) ->
                availableScopes.add(Map.of("code", code, "description", desc)));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", app.getId());
        res.put("tenantId", app.getTenantId());
        res.put("appName", app.getAppName());
        res.put("appType", StrUtil.blankToDefault(app.getAppType(), "API"));
        res.put("clientId", app.getClientId());
        res.put("clientSecret", openAppService.decryptSecret(app));
        res.put("permanentToken", permanentAuthCodec.encode(app.getTenantId(), app.getClientId(), app.getScopes()));
        res.put("scopes", selectedScopes);
        res.put("availableScopes", availableScopes);
        res.put("status", app.getStatus());
        res.put("lastUsedTime", app.getLastUsedTime());
        res.put("remark", app.getRemark());
        return res;
    }

    @Data
    public static class CreateOpenAppReq {
        private String appName;
        private String appType;
        private List<String> scopes;
        private String remark;
    }

    @Data
    public static class UpdateOpenAppReq {
        private String appName;
        private String appType;
        private List<String> scopes;
        private Integer status;
        private String remark;
    }
}
