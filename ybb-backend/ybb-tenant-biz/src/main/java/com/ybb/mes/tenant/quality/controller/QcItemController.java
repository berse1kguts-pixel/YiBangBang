package com.ybb.mes.tenant.quality.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.quality.model.dto.QcItemSaveReq;
import com.ybb.mes.tenant.quality.model.entity.QcItem;
import com.ybb.mes.tenant.quality.service.QcItemService;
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

@Tag(name = "企业端 - 质检项标准字典")
@RestController
@RequestMapping("/api/tenant/qc/items")
@RequiredArgsConstructor
public class QcItemController {

    private final QcItemService qcItemService;

    @Operation(summary = "质检项分页")
    @GetMapping
    public R<PageResult<QcItem>> page(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "15") long size,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String category,
                                      @RequestParam(required = false) String defectGrade,
                                      @RequestParam(required = false) Integer status) {
        return R.ok(qcItemService.page(page, size, keyword, category, defectGrade, status));
    }

    @Operation(summary = "按工段获取启用质检项列表")
    @GetMapping("/options")
    public R<List<QcItem>> listByCategory(@RequestParam(required = false) String category) {
        return R.ok(qcItemService.listByCategory(category));
    }

    @Operation(summary = "新增质检项")
    @PostMapping
    public R<Void> create(@Valid @RequestBody QcItemSaveReq req) {
        qcItemService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑质检项")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody QcItemSaveReq req) {
        qcItemService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "启停质检项状态")
    @PutMapping("/{id}/status")
    public R<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        qcItemService.toggleStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "删除质检项")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        qcItemService.delete(id);
        return R.ok();
    }

    @Operation(summary = "一键恢复行业通用预设项")
    @PostMapping("/reset-presets")
    public R<Void> resetPresets() {
        qcItemService.resetPresetItems();
        return R.ok();
    }
}
