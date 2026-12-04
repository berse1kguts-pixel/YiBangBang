package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.tenant.system.model.dto.RoleMenuAssignReq;
import com.ybb.mes.tenant.system.model.dto.TenantRoleSaveReq;
import com.ybb.mes.tenant.system.service.TenantRoleService;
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

import java.util.List;

@Tag(name = "企业端 - 角色管理")
@RestController
@RequestMapping("/api/tenant/roles")
@RequiredArgsConstructor
public class TenantRoleController {

    private final TenantRoleService tenantRoleService;

    @Operation(summary = "角色分页")
    @GetMapping
    public R<PageResult<SysRole>> page(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Integer status) {
        AuthContext.requireTenantAdmin();
        return R.ok(tenantRoleService.page(page, size, keyword, status));
    }

    @Operation(summary = "启用角色列表")
    @GetMapping("/all")
    public R<List<SysRole>> all() {
        AuthContext.requireTenantAdmin();
        return R.ok(tenantRoleService.listEnabled());
    }

    @Operation(summary = "新增角色")
    @PostMapping
    public R<Void> create(@Valid @RequestBody TenantRoleSaveReq req) {
        AuthContext.requireTenantAdmin();
        tenantRoleService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑角色")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody TenantRoleSaveReq req) {
        AuthContext.requireTenantAdmin();
        tenantRoleService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        AuthContext.requireTenantAdmin();
        tenantRoleService.delete(id);
        return R.ok();
    }

    @Operation(summary = "角色已分配菜单ID")
    @GetMapping("/{id}/menu-ids")
    public R<List<Long>> menuIds(@PathVariable Long id) {
        AuthContext.requireTenantAdmin();
        return R.ok(tenantRoleService.menuIds(id));
    }

    @Operation(summary = "为角色分配菜单")
    @PutMapping("/{id}/menus")
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody RoleMenuAssignReq req) {
        AuthContext.requireTenantAdmin();
        tenantRoleService.assignMenus(id, req.getMenuIds());
        return R.ok();
    }
}
