package com.ybb.mes.tenant.equipment.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentInspectionHandleReq;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentInspectionSaveReq;
import com.ybb.mes.tenant.equipment.model.entity.EquipmentInspection;
import com.ybb.mes.tenant.equipment.service.EquipmentInspectionService;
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

@Tag(name = "企业端 - 设备巡检")
@RestController
@RequestMapping("/api/tenant/equipment-inspections")
@RequiredArgsConstructor
public class EquipmentInspectionController {

    private final EquipmentInspectionService inspectionService;

    @Operation(summary = "巡检记录分页")
    @GetMapping
    public R<PageResult<EquipmentInspection>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String result,
                                                   @RequestParam(required = false) String handleStatus) {
        return R.ok(inspectionService.page(page, size, keyword, result, handleStatus));
    }

    @Operation(summary = "新增巡检记录")
    @PostMapping
    public R<Void> create(@Valid @RequestBody EquipmentInspectionSaveReq req) {
        inspectionService.create(req);
        return R.ok();
    }

    @Operation(summary = "处理巡检异常")
    @PutMapping("/{id}/handle")
    public R<Void> handle(@PathVariable Long id, @Valid @RequestBody EquipmentInspectionHandleReq req) {
        inspectionService.handle(id, req);
        return R.ok();
    }

    @Operation(summary = "删除巡检记录")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        inspectionService.delete(id);
        return R.ok();
    }
}
