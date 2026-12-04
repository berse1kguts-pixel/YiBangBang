package com.ybb.mes.tenant.productionline.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.productionline.model.dto.ProductionLineSaveReq;
import com.ybb.mes.tenant.productionline.model.entity.ProductionLine;
import com.ybb.mes.tenant.productionline.service.ProductionLineService;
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

@Tag(name = "企业端 - 产线")
@RestController
@RequestMapping("/api/tenant/production-lines")
@RequiredArgsConstructor
public class ProductionLineController {

    private final ProductionLineService productionLineService;

    @Operation(summary = "产线分页")
    @GetMapping
    public R<PageResult<ProductionLine>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String hangerBrand,
                                              @RequestParam(required = false) String status) {
        return R.ok(productionLineService.page(page, size, keyword, hangerBrand, status));
    }

    @Operation(summary = "启用产线列表")
    @GetMapping("/options")
    public R<List<ProductionLine>> options() {
        return R.ok(productionLineService.options());
    }

    @Operation(summary = "新增产线")
    @PostMapping
    public R<Void> create(@Valid @RequestBody ProductionLineSaveReq req) {
        productionLineService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑产线")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody ProductionLineSaveReq req) {
        productionLineService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除产线")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        productionLineService.delete(id);
        return R.ok();
    }
}
