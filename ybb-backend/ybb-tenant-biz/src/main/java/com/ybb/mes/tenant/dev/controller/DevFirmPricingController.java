package com.ybb.mes.tenant.dev.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.dev.model.dto.DevPricingSaveReq;
import com.ybb.mes.tenant.dev.model.vo.DevPricingDetailVO;
import com.ybb.mes.tenant.dev.service.DevPricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "企业端 - 成本核价")
@RestController
@RequestMapping("/api/tenant/dev/pricing")
@RequiredArgsConstructor
public class DevFirmPricingController {

    private final DevPricingService devPricingService;

    @Operation(summary = "获取核价详情（带出面料 / 辅料 BOM 与各项费用）")
    @GetMapping("/{projectId}")
    public R<DevPricingDetailVO> get(@PathVariable Long projectId) {
        return R.ok(devPricingService.get(projectId));
    }

    @Operation(summary = "保存核价单并自动计算基准总成本")
    @PostMapping("/save")
    public R<DevPricingDetailVO> save(@RequestBody DevPricingSaveReq req) {
        return R.ok(devPricingService.save(req));
    }
}
