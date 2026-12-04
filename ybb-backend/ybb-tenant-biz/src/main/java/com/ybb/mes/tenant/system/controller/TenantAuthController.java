package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.auth.LoginResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.system.model.dto.TenantAvatarReq;
import com.ybb.mes.tenant.system.model.dto.TenantLoginReq;
import com.ybb.mes.tenant.system.service.TenantAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "企业端 - 登录与个人信息")
@RestController
@RequiredArgsConstructor
public class TenantAuthController {

    private final TenantAuthService tenantAuthService;

    @Operation(summary = "企业用户登录")
    @PostMapping("/api/auth/tenant/login")
    public R<LoginResult> login(@Valid @RequestBody TenantLoginReq req) {
        return R.ok(tenantAuthService.login(req));
    }

    @Operation(summary = "当前登录用户及菜单")
    @GetMapping("/api/tenant/profile")
    public R<LoginResult> profile() {
        return R.ok(tenantAuthService.profile());
    }

    @Operation(summary = "更新当前用户头像")
    @PutMapping("/api/tenant/profile/avatar")
    public R<Void> updateAvatar(@Valid @RequestBody TenantAvatarReq req) {
        tenantAuthService.updateAvatar(req.getAvatar());
        return R.ok();
    }
}
