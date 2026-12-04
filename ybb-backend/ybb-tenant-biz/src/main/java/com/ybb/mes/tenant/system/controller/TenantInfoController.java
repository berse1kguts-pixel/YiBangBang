package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.system.model.dto.TenantInfoReq;
import com.ybb.mes.tenant.system.model.vo.TenantInfoVO;
import com.ybb.mes.tenant.system.service.TenantInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "企业端 - 企业信息")
@RestController
@RequiredArgsConstructor
public class TenantInfoController {

    private final TenantInfoService tenantInfoService;

    @Operation(summary = "获取企业信息")
    @GetMapping("/api/tenant/info")
    public R<TenantInfoVO> get() {
        return R.ok(tenantInfoService.get());
    }

    @Operation(summary = "保存企业信息（仅超管）")
    @PutMapping("/api/tenant/info")
    public R<Void> update(@Valid @RequestBody TenantInfoReq req) {
        tenantInfoService.update(req);
        return R.ok();
    }
}
