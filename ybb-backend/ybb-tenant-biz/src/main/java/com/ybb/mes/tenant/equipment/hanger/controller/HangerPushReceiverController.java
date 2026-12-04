package com.ybb.mes.tenant.equipment.hanger.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushRequest;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushResponse;
import com.ybb.mes.tenant.equipment.hanger.service.HangerProductionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 现场吊挂数采工具推送接收端点
 */
@Tag(name = "现场数采 - 吊挂数据接收网关")
@RestController
@RequestMapping("/api/tenant/equipment/hanger/push")
@RequiredArgsConstructor
@Slf4j
public class HangerPushReceiverController {

    private final HangerProductionService hangerProductionService;

    @Operation(summary = "接收现场吊挂数采工具批量上报产量作业流水")
    @PostMapping
    public R<HangerPushResponse> receiveHangerData(@Valid @RequestBody HangerPushRequest request) {
        log.info("[数采接收网关] 收到上报: 租户={}, 吊挂品牌={}, 线别={}, 条数={}",
                request.getTenantId(), request.getHangerBrand(), request.getLineName(),
                request.getRecords() != null ? request.getRecords().size() : 0);
        HangerPushResponse response = hangerProductionService.ingestPushData(request);
        return R.ok(response);
    }
}
