package com.ybb.mes.admin.controller;

import com.ybb.mes.admin.model.dto.MenuSaveReq;
import com.ybb.mes.admin.service.MenuManageService;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysMenu;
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

@Tag(name = "平台端 - 企业菜单管理")
@RestController
@RequestMapping("/api/admin/menus")
@RequiredArgsConstructor
public class MenuManageController {

    private final MenuManageService menuManageService;

    @Operation(summary = "企业菜单树")
    @GetMapping("/tree")
    public R<List<SysMenu>> tree() {
        return R.ok(menuManageService.tree());
    }

    @Operation(summary = "新增菜单")
    @PostMapping
    public R<Void> create(@Valid @RequestBody MenuSaveReq req) {
        menuManageService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑菜单")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody MenuSaveReq req) {
        menuManageService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除菜单")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        menuManageService.delete(id);
        return R.ok();
    }
}
