package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.tenant.system.model.dto.TenantDeptSaveReq;
import com.ybb.mes.tenant.system.service.TenantDeptService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "企业端 - 部门管理")
@RestController
@RequestMapping("/api/tenant/depts")
@RequiredArgsConstructor
public class TenantDeptController {

    private final TenantDeptService tenantDeptService;

    @Operation(summary = "部门树")
    @GetMapping("/tree")
    public R<List<SysDept>> tree() {
        AuthContext.requireTenantAdmin();
        return R.ok(tenantDeptService.tree());
    }

    @Operation(summary = "查询质检部门及质检人员列表")
    @GetMapping("/qc-inspectors")
    public R<List<java.util.Map<String, Object>>> qcInspectors() {
        return R.ok(tenantDeptService.getQcInspectors());
    }

    @Operation(summary = "新增部门")
    @PostMapping
    public R<Void> create(@Valid @RequestBody TenantDeptSaveReq req) {
        AuthContext.requireTenantAdmin();
        tenantDeptService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑部门")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody TenantDeptSaveReq req) {
        AuthContext.requireTenantAdmin();
        tenantDeptService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除部门")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        AuthContext.requireTenantAdmin();
        tenantDeptService.delete(id);
        return R.ok();
    }
}
