package com.ybb.mes.tenant.quality.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.quality.model.dto.QcPlanSaveDTO;
import com.ybb.mes.tenant.quality.model.entity.QcPlan;
import com.ybb.mes.tenant.quality.model.vo.QcPlanDetailVO;
import com.ybb.mes.tenant.quality.service.QcPlanService;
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

@Tag(name = "企业端 - 质检方案管理")
@RestController
@RequestMapping("/api/tenant/qc/plans")
@RequiredArgsConstructor
public class QcPlanController {

    private final QcPlanService qcPlanService;

    @Operation(summary = "工艺路线挂载用：启用方案下拉选项")
    @GetMapping("/options")
    public R<List<QcPlan>> options(@RequestParam(required = false) String inspectStage) {
        return R.ok(qcPlanService.options(inspectStage));
    }

    @Operation(summary = "匹配可用质检方案（款号/工序/阶段）")
    @GetMapping("/match")
    public R<List<QcPlan>> match(@RequestParam(required = false) String styleNo,
                                 @RequestParam(required = false) Long stepId,
                                 @RequestParam(required = false) String stage) {
        return R.ok(qcPlanService.match(styleNo, stepId, stage));
    }

    @Operation(summary = "质检方案分页")
    @GetMapping
    public R<PageResult<QcPlan>> page(@RequestParam(defaultValue = "1") long pageNo,
                                      @RequestParam(defaultValue = "15") long pageSize,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String planType,
                                      @RequestParam(required = false) String inspectStage,
                                      @RequestParam(required = false) Integer status) {
        return R.ok(qcPlanService.page(pageNo, pageSize, keyword, planType, inspectStage, status));
    }

    @Operation(summary = "质检方案详情（含检测项）")
    @GetMapping("/{id}")
    public R<QcPlanDetailVO> detail(@PathVariable Long id) {
        return R.ok(qcPlanService.detail(id));
    }

    @Operation(summary = "新增质检方案")
    @PostMapping
    public R<Void> create(@Valid @RequestBody QcPlanSaveDTO dto) {
        qcPlanService.create(dto);
        return R.ok();
    }

    @Operation(summary = "修改质检方案")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody QcPlanSaveDTO dto) {
        qcPlanService.update(id, dto);
        return R.ok();
    }

    @Operation(summary = "启停质检方案")
    @PutMapping("/{id}/status")
    public R<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        qcPlanService.toggleStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "逻辑删除质检方案")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        qcPlanService.delete(id);
        return R.ok();
    }
}
