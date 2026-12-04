package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.CutBundleCreateReq;
import com.ybb.mes.tenant.production.model.vo.CutBundleBatchVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleOverviewVO;
import com.ybb.mes.tenant.production.model.vo.CutBundlePendingBedVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleSizeSummaryVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleVO;
import com.ybb.mes.tenant.production.service.CutBundleService;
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
import java.util.List;
import java.util.Map;

/**
 * 企业端 - 裁片分包（扎包）
 */
@Tag(name = "企业端 - 裁片分包", description = "按床次已报工数量拆分扎包，一次分包生成批次主表与扎包明细，支持标签打印")
@RestController
@RequestMapping("/api/tenant/cut-bundles")
@RequiredArgsConstructor
public class CutBundleController {

    private final CutBundleService cutBundleService;

    @Operation(summary = "分包批次分页（台账主表）")
    @GetMapping("/batches")
    public R<PageResult<CutBundleBatchVO>> batches(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false)
                                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                   @RequestParam(required = false)
                                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(cutBundleService.batches(page, size, keyword, status, startDate, endDate));
    }

    @Operation(summary = "批次扎包明细")
    @GetMapping("/batches/{id}/details")
    public R<List<CutBundleVO>> batchDetails(@PathVariable Long id) {
        return R.ok(cutBundleService.batchDetails(id));
    }

    @Operation(summary = "作废分包批次")
    @PostMapping("/batches/{id}/void")
    public R<Void> voidBatch(@PathVariable Long id,
                             @RequestBody(required = false) Map<String, String> body) {
        cutBundleService.voidBatch(id, body == null ? null : body.get("reason"));
        return R.ok();
    }

    @Operation(summary = "待分包床次分页")
    @GetMapping("/pending-beds")
    public R<PageResult<CutBundlePendingBedVO>> pendingBeds(@RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "10") long size,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(defaultValue = "false") Boolean includeFinished) {
        return R.ok(cutBundleService.pendingBeds(page, size, keyword, includeFinished));
    }

    @Operation(summary = "分包概览指标")
    @GetMapping("/overview")
    public R<CutBundleOverviewVO> overview() {
        return R.ok(cutBundleService.overview());
    }

    @Operation(summary = "床次分包参考（已报工/已分包/待分包）")
    @GetMapping("/bed-summary")
    public R<List<CutBundleSizeSummaryVO>> bedSummary(@RequestParam Long cutPlanId,
                                                      @RequestParam Long bedId) {
        return R.ok(cutBundleService.bedSummary(cutPlanId, bedId));
    }

    @Operation(summary = "新建分包批次")
    @PostMapping
    public R<CutBundleBatchVO> create(@Valid @RequestBody CutBundleCreateReq req) {
        return R.ok(cutBundleService.create(req));
    }
}
