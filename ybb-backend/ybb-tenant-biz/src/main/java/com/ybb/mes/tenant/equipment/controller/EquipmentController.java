package com.ybb.mes.tenant.equipment.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentSaveReq;
import com.ybb.mes.tenant.equipment.model.entity.Equipment;
import com.ybb.mes.tenant.equipment.service.EquipmentService;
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

@Tag(name = "企业端 - 设备台账")
@RestController
@RequestMapping("/api/tenant/equipments")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    @Operation(summary = "设备分页")
    @GetMapping
    public R<PageResult<Equipment>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String eqType,
                                         @RequestParam(required = false) String status) {
        return R.ok(equipmentService.page(page, size, keyword, eqType, status));
    }

    @Operation(summary = "巡检可选设备列表")
    @GetMapping("/options")
    public R<List<Equipment>> options() {
        return R.ok(equipmentService.options());
    }

    @Operation(summary = "新增设备")
    @PostMapping
    public R<Void> create(@Valid @RequestBody EquipmentSaveReq req) {
        equipmentService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑设备")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody EquipmentSaveReq req) {
        equipmentService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除设备")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return R.ok();
    }
}
