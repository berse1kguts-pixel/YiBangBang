package com.ybb.mes.tenant.dev.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.dev.model.dto.DevReviewSubmitReq;
import com.ybb.mes.tenant.dev.model.entity.DevDesignReview;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.model.vo.DevProjectDetailVO;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import com.ybb.mes.tenant.dev.service.DevReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "企业端 - 设计评审 / 审版中心")
@RestController
@RequestMapping("/api/tenant/dev/review")
@RequiredArgsConstructor
public class DevDesignReviewController {

    private final DevReviewService devReviewService;
    private final DevProjectService devProjectService;

    @Operation(summary = "待审版任务分页")
    @GetMapping("/pending-page")
    public R<PageResult<DevProductDevelopment>> pendingPage(@RequestParam(defaultValue = "1") long page,
                                                             @RequestParam(defaultValue = "10") long size,
                                                             @RequestParam(required = false) String developWave,
                                                             @RequestParam(required = false) String keyword) {
        return R.ok(devReviewService.pendingPage(page, size, developWave, keyword));
    }

    @Operation(summary = "审版抽屉左侧详情（款式与尺寸表）")
    @GetMapping("/detail/{projectId}")
    public R<DevProjectDetailVO> detail(@PathVariable Long projectId) {
        return R.ok(devProjectService.detail(projectId));
    }

    @Operation(summary = "提交审版结果（通过 / 驳回）")
    @PostMapping("/submit")
    public R<Void> submit(@RequestBody DevReviewSubmitReq req) {
        devReviewService.submit(req);
        return R.ok();
    }

    @Operation(summary = "该款式的历史审版流转记录")
    @GetMapping("/records/{projectId}")
    public R<List<DevDesignReview>> records(@PathVariable Long projectId) {
        return R.ok(devReviewService.records(projectId));
    }
}
