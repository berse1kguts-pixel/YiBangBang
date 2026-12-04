package com.ybb.mes.admin.controller;

import com.ybb.mes.admin.model.dto.MenuAssignReq;
import com.ybb.mes.admin.model.dto.PasswordReq;
import com.ybb.mes.admin.model.dto.StatusReq;
import com.ybb.mes.admin.model.dto.TenantCadConfigReq;
import com.ybb.mes.admin.model.dto.TenantKingdeeConfigReq;
import com.ybb.mes.admin.model.dto.TenantSaveReq;
import com.ybb.mes.admin.model.vo.CadTestResult;
import com.ybb.mes.admin.model.vo.TenantCadConfigVO;
import com.ybb.mes.admin.model.vo.TenantKingdeeConfigVO;
import com.ybb.mes.admin.service.CadConfigService;
import com.ybb.mes.admin.service.TenantManageService;
import com.ybb.mes.admin.model.vo.KingdeeTestResult;
import com.ybb.mes.admin.model.vo.SyncAuthResult;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysTenant;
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

@Tag(name = "平台端 - 租户管理")
@RestController
@RequestMapping("/api/admin/tenants")
@RequiredArgsConstructor
public class TenantManageController {

    private final TenantManageService tenantManageService;
    private final CadConfigService cadConfigService;

    @Operation(summary = "租户分页")
    @GetMapping
    public R<PageResult<SysTenant>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status) {
        return R.ok(tenantManageService.page(page, size, keyword, status));
    }

    @Operation(summary = "创建租户（默认创建 admin 超管并分配全部菜单）")
    @PostMapping
    public R<Void> create(@Valid @RequestBody TenantSaveReq req) {
        tenantManageService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑租户")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody TenantSaveReq req) {
        tenantManageService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "启用/停用租户")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusReq req) {
        tenantManageService.updateStatus(id, req.getStatus());
        return R.ok();
    }

    @Operation(summary = "删除租户")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        tenantManageService.delete(id);
        return R.ok();
    }

    @Operation(summary = "租户已分配菜单ID")
    @GetMapping("/{id}/menu-ids")
    public R<List<Long>> menuIds(@PathVariable Long id) {
        return R.ok(tenantManageService.getMenuIds(id));
    }

    @Operation(summary = "为租户分配菜单")
    @PutMapping("/{id}/menus")
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody MenuAssignReq req) {
        tenantManageService.assignMenus(id, req.getMenuIds());
        return R.ok();
    }

    @Operation(summary = "租户金蝶配置")
    @GetMapping("/{id}/kingdee-config")
    public R<TenantKingdeeConfigVO> kingdeeConfig(@PathVariable Long id) {
        return R.ok(tenantManageService.getKingdeeConfig(id));
    }

    @Operation(summary = "保存租户金蝶配置")
    @PutMapping("/{id}/kingdee-config")
    public R<Void> saveKingdeeConfig(@PathVariable Long id, @RequestBody TenantKingdeeConfigReq req) {
        tenantManageService.saveKingdeeConfig(id, req);
        return R.ok();
    }

    @Operation(summary = "测试金蝶连接（换取 app-token）")
    @PostMapping("/{id}/kingdee-config/test")
    public R<KingdeeTestResult> testKingdeeConfig(@PathVariable Long id,
                                                  @RequestBody TenantKingdeeConfigReq req) {
        return R.ok(tenantManageService.testKingdeeConfig(id, req));
    }

    @Operation(summary = "同步金蝶授权（拉取最新密钥）")
    @PostMapping("/{id}/kingdee-config/sync-auth")
    public R<SyncAuthResult> syncKingdeeAuth(@PathVariable Long id) {
        return R.ok(tenantManageService.syncKingdeeAuth(id));
    }

    @Operation(summary = "重置租户超管密码")
    @PutMapping("/{id}/admin-password")
    public R<Void> resetAdminPassword(@PathVariable Long id, @Valid @RequestBody PasswordReq req) {
        tenantManageService.resetAdminPassword(id, req.getPassword());
        return R.ok();
    }

    // ==================== 租户 WebCAD 图纸预览授权配置 ====================

    @Operation(summary = "查询租户 CAD 配置（密钥脱敏）")
    @GetMapping("/{id}/cad-config")
    public R<TenantCadConfigVO> cadConfig(@PathVariable Long id) {
        return R.ok(cadConfigService.get(id));
    }

    @Operation(summary = "保存租户 CAD 配置（AppSecret AES 加密）")
    @PutMapping("/{id}/cad-config")
    public R<Void> saveCadConfig(@PathVariable Long id, @RequestBody TenantCadConfigReq req) {
        cadConfigService.save(id, req);
        return R.ok();
    }

    @Operation(summary = "测试 WebCAD 开放平台连通性")
    @PostMapping("/{id}/cad-config/test")
    public R<CadTestResult> testCadConfig(@PathVariable Long id, @RequestBody TenantCadConfigReq req) {
        return R.ok(cadConfigService.test(id, req));
    }
}
