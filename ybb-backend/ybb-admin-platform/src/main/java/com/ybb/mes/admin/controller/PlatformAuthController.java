package com.ybb.mes.admin.controller;

import com.ybb.mes.admin.model.dto.PlatformLoginReq;
import com.ybb.mes.admin.service.PlatformAuthService;
import com.ybb.mes.common.auth.LoginResult;
import com.ybb.mes.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "平台端 - 登录")
@RestController
@RequestMapping("/api/auth/platform")
@RequiredArgsConstructor
public class PlatformAuthController {

    private final PlatformAuthService platformAuthService;

    @Operation(summary = "平台用户登录")
    @PostMapping("/login")
    public R<LoginResult> login(@Valid @RequestBody PlatformLoginReq req) {
        return R.ok(platformAuthService.login(req.getUsername(), req.getPassword()));
    }
}
