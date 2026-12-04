package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.CutPlanPreviewReq;
import com.ybb.mes.tenant.production.model.dto.CutPlanSaveReq;
import com.ybb.mes.tenant.production.model.vo.CutPlanItemVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanScheduleOptionVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanVO;
import com.ybb.mes.tenant.production.service.CutPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 企业端 - 裁剪计划与配料（计划层）
 */
@Tag(name = "企业端 - 裁剪计划与配料", description = "基于排产单生成裁剪计划，按 BOM 自动展开配料、按床次分配尺码")
@RestController
@RequestMapping("/api/tenant/cut-plans")
@RequiredArgsConstructor
public class CutPlanController {

    private final CutPlanService cutPlanService;

    @Operation(summary = "裁剪计划分页")
    @GetMapping
    public R<PageResult<CutPlanVO>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false)
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutDate,
                                         @RequestParam(required = false) String teamName) {
        return R.ok(cutPlanService.page(page, size, keyword, status, cutDate, teamName));
    }

    @Operation(summary = "未完成裁剪单分页（工作台裁剪任务用，排除已完成/关闭）")
    @GetMapping("/unfinished")
    public R<PageResult<CutPlanVO>> unfinished(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(required = false) String teamName) {
        return R.ok(cutPlanService.pageUnfinished(page, size, status, teamName));
    }

    @Operation(summary = "可创建裁剪计划的排产单（剔除已排满的商品明细）")
    @GetMapping("/schedule-options")
    public R<List<CutPlanScheduleOptionVO>> scheduleOptions(@RequestParam(required = false) Long excludePlanId) {
        return R.ok(cutPlanService.scheduleOptions(excludePlanId));
    }

    @Operation(summary = "配料分析：按床次颜色/尺码取锁定 BOM 展开")
    @PostMapping("/bom-preview")
    public R<List<CutPlanItemVO>> previewBom(@Valid @RequestBody CutPlanPreviewReq req) {
        return R.ok(cutPlanService.previewBom(req));
    }

    @Operation(summary = "裁剪计划详情")
    @GetMapping("/{id}")
    public R<CutPlanVO> detail(@PathVariable Long id) {
        return R.ok(cutPlanService.detail(id));
    }

    @Operation(summary = "新建裁剪计划")
    @PostMapping
    public R<CutPlanVO> create(@Valid @RequestBody CutPlanSaveReq req) {
        return R.ok(cutPlanService.create(req));
    }

    @Operation(summary = "编辑裁剪计划（仅草稿）")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody CutPlanSaveReq req) {
        cutPlanService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "下达裁剪计划")
    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id) {
        cutPlanService.confirm(id);
        return R.ok();
    }

    @Operation(summary = "关闭裁剪计划")
    @PostMapping("/{id}/close")
    public R<Void> close(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        cutPlanService.close(id, body == null ? null : body.get("reason"));
        return R.ok();
    }

    @Operation(summary = "删除裁剪计划（仅草稿）")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        cutPlanService.delete(id);
        return R.ok();
    }
}
