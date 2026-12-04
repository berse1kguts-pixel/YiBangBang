package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.ScheduleSaveReq;
import com.ybb.mes.tenant.production.model.vo.ScheduleRemarkVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleSectionProgressVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleVO;
import com.ybb.mes.tenant.production.service.ScheduleService;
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
import java.util.Map;

/**
 * 企业端 - 生产排产
 */
@Tag(name = "企业端 - 生产排产", description = "基于已接受生产任务单创建、调整与审核排产单")
@RestController
@RequestMapping("/api/tenant/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @Operation(summary = "排产单分页")
    @GetMapping
    public R<PageResult<ScheduleVO>> page(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String status) {
        return R.ok(scheduleService.page(page, size, keyword, status));
    }

    @Operation(summary = "排产单详情")
    @GetMapping("/{id}")
    public R<ScheduleVO> detail(@PathVariable Long id) {
        return R.ok(scheduleService.detail(id));
    }

    @Operation(summary = "排产单工段/工序完工进度")
    @GetMapping("/{id}/section-progress")
    public R<ScheduleSectionProgressVO> sectionProgress(@PathVariable Long id) {
        return R.ok(scheduleService.sectionProgress(id));
    }

    @Operation(summary = "新建排产单")
    @PostMapping
    public R<ScheduleVO> create(@Valid @RequestBody ScheduleSaveReq req) {
        return R.ok(scheduleService.create(req));
    }

    @Operation(summary = "编辑排产单（仅草稿）")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody ScheduleSaveReq req) {
        scheduleService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "审核排产单")
    @PostMapping("/{id}/audit")
    public R<Void> audit(@PathVariable Long id) {
        scheduleService.audit(id);
        return R.ok();
    }

    @Operation(summary = "弃审排产单（已审核退回草稿）")
    @PostMapping("/{id}/unaudit")
    public R<Void> unaudit(@PathVariable Long id) {
        scheduleService.unaudit(id);
        return R.ok();
    }

    @Operation(summary = "排产单开工（已审核转生产中）")
    @PostMapping("/{id}/start")
    public R<Void> start(@PathVariable Long id) {
        scheduleService.start(id);
        return R.ok();
    }

    @Operation(summary = "排产单暂停（生产中转已暂停）")
    @PostMapping("/{id}/pause")
    public R<Void> pause(@PathVariable Long id) {
        scheduleService.pause(id);
        return R.ok();
    }

    @Operation(summary = "排产单恢复开工（已暂停转生产中）")
    @PostMapping("/{id}/resume")
    public R<Void> resume(@PathVariable Long id) {
        scheduleService.resume(id);
        return R.ok();
    }

    @Operation(summary = "排产单完工（生产中转已完工）")
    @PostMapping("/{id}/finish")
    public R<Void> finish(@PathVariable Long id) {
        scheduleService.finish(id);
        return R.ok();
    }

    @Operation(summary = "排产单备注列表")
    @GetMapping("/{id}/remarks")
    public R<List<ScheduleRemarkVO>> remarks(@PathVariable Long id) {
        return R.ok(scheduleService.listRemarks(id));
    }

    @Operation(summary = "追加排产单备注")
    @PostMapping("/{id}/remarks")
    public R<Void> addRemark(@PathVariable Long id, @RequestBody Map<String, String> body) {
        scheduleService.addRemark(id, body == null ? null : body.get("content"));
        return R.ok();
    }

    @Operation(summary = "关闭排产单（作废并释放占用数量）")
    @PostMapping("/{id}/close")
    public R<Void> close(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        scheduleService.close(id, body == null ? null : body.get("reason"));
        return R.ok();
    }

    @Operation(summary = "删除排产单（仅草稿）")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        scheduleService.delete(id);
        return R.ok();
    }
}
