package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.TeamPlanBatchSaveReq;
import com.ybb.mes.tenant.production.model.vo.TeamPlanAssignVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanBatchVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanCalendarVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanScheduleItemVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanTeamViewVO;
import com.ybb.mes.tenant.production.service.TeamPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "企业端 - 班组计划与分配")
@RestController
@RequestMapping("/api/tenant/team-plans")
@RequiredArgsConstructor
public class TeamPlanController {

    private final TeamPlanService teamPlanService;

    @Operation(summary = "班组日历（行=班组，列=日期）")
    @GetMapping("/calendar")
    public R<TeamPlanCalendarVO> calendar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(teamPlanService.calendar(startDate, endDate));
    }

    @Operation(summary = "某天某班组的分配明细")
    @GetMapping("/day-assignments")
    public R<PageResult<TeamPlanAssignVO>> dayAssignments(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long teamId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate workDate) {
        return R.ok(teamPlanService.dayAssignments(page, size, teamId, workDate));
    }

    @Operation(summary = "班组维度计划列表（按班组聚合逐日分配）")
    @GetMapping("/team-view")
    public R<PageResult<TeamPlanTeamViewVO>> teamView(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String scheduleNo,
            @RequestParam(required = false) String product) {
        return R.ok(teamPlanService.teamView(page, size, teamId, startDate, endDate, scheduleNo, product));
    }

    @Operation(summary = "跨生产单搜索可分配明细行")
    @GetMapping("/assignable-items")
    public R<List<TeamPlanScheduleItemVO>> assignableItems(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long teamId) {
        return R.ok(teamPlanService.assignableItems(keyword, teamId));
    }

    @Operation(summary = "分配批次分页")
    @GetMapping("/batches")
    public R<PageResult<TeamPlanBatchVO>> batches(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(teamPlanService.batches(page, size, keyword, teamId, startDate, endDate));
    }

    @Operation(summary = "分配批次详情")
    @GetMapping("/batches/{id}")
    public R<TeamPlanBatchVO> batchDetail(@PathVariable Long id) {
        return R.ok(teamPlanService.batchDetail(id));
    }

    @Operation(summary = "新建分配批次（多生产单明细 × 多天）")
    @PostMapping("/batches")
    public R<Void> createBatch(@Valid @RequestBody TeamPlanBatchSaveReq req) {
        teamPlanService.createBatch(req);
        return R.ok();
    }

    @Operation(summary = "删除某班组某明细行的全部分配")
    @DeleteMapping("/team-view")
    public R<Void> removeTeamPlan(@RequestParam Long teamId, @RequestParam Long scheduleId) {
        teamPlanService.removeTeamPlan(teamId, scheduleId);
        return R.ok();
    }

    @Operation(summary = "删除整个分配批次")
    @DeleteMapping("/batches/{id}")
    public R<Void> deleteBatch(@PathVariable Long id) {
        teamPlanService.deleteBatch(id);
        return R.ok();
    }

    @Operation(summary = "删除单条分配明细")
    @DeleteMapping("/assignments/{id}")
    public R<Void> deleteAssignment(@PathVariable Long id) {
        teamPlanService.deleteAssignment(id);
        return R.ok();
    }
}
