package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.system.model.dto.TenantPasswordReq;
import com.ybb.mes.tenant.system.model.dto.TenantStatusReq;
import com.ybb.mes.tenant.system.model.dto.TenantUserSaveReq;
import com.ybb.mes.tenant.system.model.vo.TenantUserVO;
import com.ybb.mes.tenant.system.service.TenantUserService;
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

@Tag(name = "企业端 - 用户管理")
@RestController
@RequestMapping("/api/tenant/users")
@RequiredArgsConstructor
public class TenantUserController {

    private final TenantUserService tenantUserService;

    @Operation(summary = "用户分页")
    @GetMapping
    public R<PageResult<TenantUserVO>> page(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Long deptId,
                                            @RequestParam(required = false) Integer status) {
        AuthContext.requireTenantAdmin();
        return R.ok(tenantUserService.page(page, size, keyword, deptId, status));
    }

    @Operation(summary = "新增用户")
    @PostMapping
    public R<Void> create(@Valid @RequestBody TenantUserSaveReq req) {
        AuthContext.requireTenantAdmin();
        tenantUserService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑用户")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody TenantUserSaveReq req) {
        AuthContext.requireTenantAdmin();
        tenantUserService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "重置密码")
    @PutMapping("/{id}/password")
    public R<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody TenantPasswordReq req) {
        AuthContext.requireTenantAdmin();
        tenantUserService.resetPassword(id, req.getPassword());
        return R.ok();
    }

    @Operation(summary = "启用/停用")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody TenantStatusReq req) {
        AuthContext.requireTenantAdmin();
        tenantUserService.updateStatus(id, req.getStatus());
        return R.ok();
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        AuthContext.requireTenantAdmin();
        tenantUserService.delete(id);
        return R.ok();
    }
}
