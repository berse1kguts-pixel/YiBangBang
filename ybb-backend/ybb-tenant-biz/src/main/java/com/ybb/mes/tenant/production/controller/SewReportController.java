package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.SewIssueReq;
import com.ybb.mes.tenant.production.model.dto.SewReportSubmitReq;
import com.ybb.mes.tenant.production.model.vo.SewFlowSummaryVO;
import com.ybb.mes.tenant.production.model.vo.SewFlowVO;
import com.ybb.mes.tenant.production.model.vo.SewIssueVO;
import com.ybb.mes.tenant.production.model.vo.SewScanVO;
import com.ybb.mes.tenant.production.service.SewReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 企业端 - 缝制扫码报工与扎单流转
 */
@Tag(name = "企业端 - 缝制扫码报工", description = "扫扎号、选工序、整扎报工，同时记录流转轨迹")
@RestController
@RequestMapping("/api/tenant/sew")
@RequiredArgsConstructor
public class SewReportController {

    private final SewReportService sewReportService;

    @Operation(summary = "扫码解析（扎信息 + 商品工艺路线工序）")
    @GetMapping("/scan")
    public R<SewScanVO> scan(@RequestParam String bundleNo) {
        return R.ok(sewReportService.scan(bundleNo));
    }

    @Operation(summary = "今日工况统计（任务/报工/计件口径/质检工作量，按当前登录人）")
    @GetMapping("/today-stats")
    public R<com.ybb.mes.tenant.production.model.vo.TodayWorkStatsVO> todayStats() {
        return R.ok(sewReportService.todayStats());
    }

    @Operation(summary = "提交工序报工（多工序连续报工）")
    @PostMapping("/report")
    public R<List<SewFlowVO>> report(@Valid @RequestBody SewReportSubmitReq req) {
        return R.ok(sewReportService.report(req));
    }

    @Operation(summary = "流转台账分页")
    @GetMapping("/flows")
    public R<PageResult<SewFlowVO>> flows(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String stepCode,
                                          @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                          @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(sewReportService.flows(page, size, keyword, stepCode, startDate, endDate));
    }

    @Operation(summary = "流转台账按扎聚合（一扎一条，展示最新动作/工序）")
    @GetMapping("/flow-summary")
    public R<PageResult<SewFlowSummaryVO>> flowSummary(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String stepCode,
                                                       @RequestParam(required = false)
                                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                       @RequestParam(required = false)
                                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(sewReportService.flowSummary(page, size, keyword, stepCode, startDate, endDate));
    }

    @Operation(summary = "单扎追溯时间轴")
    @GetMapping("/trace")
    public R<List<SewFlowVO>> trace(@RequestParam String bundleNo) {
        return R.ok(sewReportService.trace(bundleNo));
    }

    @Operation(summary = "在制看板（分页）")
    @GetMapping("/board")
    public R<PageResult<SewScanVO>> board(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String productNumber,
                                          @RequestParam(required = false) String stepCode) {
        return R.ok(sewReportService.board(page, size, productNumber, stepCode));
    }

    @Operation(summary = "已发扎列表（按班组，工作台用，分页）")
    @GetMapping("/issued")
    public R<PageResult<SewScanVO>> issued(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String teamName,
                                           @RequestParam(required = false) String productNumber) {
        return R.ok(sewReportService.issued(page, size, teamName, productNumber));
    }

    @Operation(summary = "待发扎列表（分页）")
    @GetMapping("/issuable")
    public R<PageResult<SewScanVO>> issuable(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String productNumber) {
        return R.ok(sewReportService.issuable(page, size, productNumber));
    }

    @Operation(summary = "批量发扎")
    @PostMapping("/issue")
    public R<SewIssueVO> issue(@Valid @RequestBody SewIssueReq req) {
        return R.ok(sewReportService.issue(req));
    }
}
