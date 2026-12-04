package com.ybb.mes.admin.controller;

import com.ybb.mes.admin.model.dto.PasswordReq;
import com.ybb.mes.admin.model.dto.PlatformUserSaveReq;
import com.ybb.mes.admin.model.dto.StatusReq;
import com.ybb.mes.admin.model.vo.PlatformUserVO;
import com.ybb.mes.admin.service.PlatformAuthService;
import com.ybb.mes.admin.service.PlatformUserService;
import com.ybb.mes.common.auth.LoginResult;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "平台端 - 用户与个人中心")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class PlatformUserController {

    private final PlatformUserService platformUserService;
    private final PlatformAuthService platformAuthService;

    @Operation(summary = "当前登录用户")
    @GetMapping("/profile")
    public R<LoginResult> profile() {
        return R.ok(platformAuthService.profile());
    }

    @Operation(summary = "平台用户分页")
    @GetMapping("/users")
    public R<PageResult<PlatformUserVO>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Integer status) {
        return R.ok(platformUserService.page(page, size, keyword, status));
    }

    @Operation(summary = "新增平台用户")
    @PostMapping("/users")
    public R<Void> create(@Valid @RequestBody PlatformUserSaveReq req) {
        platformUserService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑平台用户")
    @PutMapping("/users/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody PlatformUserSaveReq req) {
        platformUserService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "重置密码")
    @PutMapping("/users/{id}/password")
    public R<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordReq req) {
        platformUserService.resetPassword(id, req.getPassword());
        return R.ok();
    }

    @Operation(summary = "启用/停用")
    @PutMapping("/users/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusReq req) {
        platformUserService.updateStatus(id, req.getStatus());
        return R.ok();
    }

    @Operation(summary = "删除平台用户")
    @DeleteMapping("/users/{id}")
    public R<Void> delete(@PathVariable Long id) {
        platformUserService.delete(id);
        return R.ok();
    }
}
