package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.CutReportSubmitReq;
import com.ybb.mes.tenant.production.model.vo.CutBedTicketVO;
import com.ybb.mes.tenant.production.model.vo.CutReportVO;
import com.ybb.mes.tenant.production.model.vo.ReportSummaryVO;
import com.ybb.mes.tenant.production.service.CutReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 企业端 - 人员报工与进度（当前接入裁剪报工）
 */
@Tag(name = "企业端 - 人员报工", description = "统一报工中心：当前支持裁剪报工，按工票二维码或电脑端提交")
@RestController
@RequestMapping("/api/tenant/cut-reports")
@RequiredArgsConstructor
public class CutReportController {

    private final CutReportService cutReportService;

    @Operation(summary = "报工分页")
    @GetMapping
    public R<PageResult<CutReportVO>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String reportType,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(cutReportService.page(page, size, keyword, reportType, startDate, endDate));
    }

    @Operation(summary = "报工概览")
    @GetMapping("/summary")
    public R<ReportSummaryVO> summary(@RequestParam(required = false) String reportType) {
        return R.ok(cutReportService.summary(reportType));
    }

    @Operation(summary = "裁剪报工详情")
    @GetMapping("/{id}")
    public R<CutReportVO> detail(@PathVariable Long id) {
        return R.ok(cutReportService.detail(id));
    }

    @Operation(summary = "床次工票（扫码加载）")
    @GetMapping("/bed-ticket")
    public R<CutBedTicketVO> bedTicket(@RequestParam(required = false) String token,
                                       @RequestParam(required = false) Long bedId) {
        return R.ok(cutReportService.bedTicket(token, bedId));
    }

    @Operation(summary = "提交裁剪报工")
    @PostMapping
    public R<CutReportVO> submit(@Valid @RequestBody CutReportSubmitReq req) {
        return R.ok(cutReportService.submit(req));
    }
}
