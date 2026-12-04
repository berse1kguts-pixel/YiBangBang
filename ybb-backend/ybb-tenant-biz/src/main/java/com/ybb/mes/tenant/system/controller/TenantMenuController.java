package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysMenu;
import com.ybb.mes.tenant.system.service.TenantMenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "企业端 - 菜单")
@RestController
@RequestMapping("/api/tenant/menus")
@RequiredArgsConstructor
public class TenantMenuController {

    private final TenantMenuService tenantMenuService;

    @Operation(summary = "当前用户可见菜单树")
    @GetMapping("/my")
    public R<List<SysMenu>> myMenus() {
        return R.ok(tenantMenuService.myMenus(AuthContext.require()));
    }

    @Operation(summary = "租户全部菜单树（角色授权使用）")
    @GetMapping("/tree")
    public R<List<SysMenu>> tree() {
        AuthContext.requireTenantAdmin();
        return R.ok(tenantMenuService.tenantMenuTree(AuthContext.tenantId()));
    }
}
