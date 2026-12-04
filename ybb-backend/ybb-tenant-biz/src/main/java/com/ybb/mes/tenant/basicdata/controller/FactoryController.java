package com.ybb.mes.tenant.basicdata.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.basicdata.model.dto.FactorySaveDTO;
import com.ybb.mes.tenant.basicdata.model.entity.Factory;
import com.ybb.mes.tenant.basicdata.service.FactoryService;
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

@Tag(name = "企业端 - 工厂档案")
@RestController
@RequestMapping("/api/tenant/factories")
@RequiredArgsConstructor
public class FactoryController {

    private final FactoryService factoryService;

    @Operation(summary = "工厂档案分页")
    @GetMapping
    public R<PageResult<Factory>> page(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String status) {
        return R.ok(factoryService.page(page, size, keyword, status));
    }

    @Operation(summary = "启用工厂下拉选项（委外加工登记用）")
    @GetMapping("/options")
    public R<List<Factory>> options() {
        return R.ok(factoryService.options());
    }

    @Operation(summary = "新增工厂档案")
    @PostMapping
    public R<Void> create(@Valid @RequestBody FactorySaveDTO dto) {
        factoryService.create(dto);
        return R.ok();
    }

    @Operation(summary = "编辑工厂档案")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody FactorySaveDTO dto) {
        factoryService.update(id, dto);
        return R.ok();
    }

    @Operation(summary = "启停工厂档案")
    @PutMapping("/{id}/status")
    public R<Void> toggleStatus(@PathVariable Long id, @RequestParam String status) {
        factoryService.toggleStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "删除工厂档案")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        factoryService.delete(id);
        return R.ok();
    }
}
