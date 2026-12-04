package com.ybb.mes.tenant.open.controller;

import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.OpenScope;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushRequest;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushResponse;
import com.ybb.mes.tenant.equipment.hanger.service.HangerProductionService;
import com.ybb.mes.tenant.open.auth.OpenContext;
import com.ybb.mes.tenant.open.service.OpenAppService;
import com.ybb.mes.tenant.open.service.OpenDataService;
import com.ybb.mes.tenant.production.model.vo.BossBoardVO;
import com.ybb.mes.tenant.production.model.vo.ManagerBoardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 数据开放中心 OpenAPI（供三方系统、BI、IoT 与外部集成调用，需 Bearer Access Token）
 */
@Tag(name = "数据开放中心 - OpenAPI v1")
@RestController
@RequestMapping("/api/open/v1")
@RequiredArgsConstructor
public class OpenDataController {

    private static final String CHANNEL = "OPENAPI";

    private final OpenDataService openDataService;
    private final HangerProductionService hangerProductionService;
    private final OpenAppService openAppService;

    @Operation(summary = "全厂经营概览（交付率/在手订单/今日产出/风险订单）")
    @GetMapping("/board/boss")
    public R<BossBoardVO> bossBoard() {
        return R.ok(openDataService.getBossBoard(CHANNEL, "/api/open/v1/board/boss"));
    }

    @Operation(summary = "车间在制与工段大盘")
    @GetMapping("/board/manager")
    public R<ManagerBoardVO> managerBoard() {
        return R.ok(openDataService.getManagerBoard(CHANNEL, "/api/open/v1/board/manager"));
    }

    @Operation(summary = "查询生产任务单列表")
    @GetMapping("/tasks")
    public R<Map<String, Object>> tasks(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String acceptStatus,
            @RequestParam(required = false, defaultValue = "10") Integer limit
    ) {
        return R.ok(openDataService.queryTasks(CHANNEL, "/api/open/v1/tasks", keyword, acceptStatus, limit));
    }

    @Operation(summary = "查询商品档案列表")
    @GetMapping("/products")
    public R<Map<String, Object>> products(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "10") Integer limit
    ) {
        return R.ok(openDataService.queryProducts(CHANNEL, "/api/open/v1/products", keyword, limit));
    }

    @Operation(summary = "查询金蝶实时库存")
    @GetMapping("/inventory")
    public R<Map<String, Object>> inventory(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "10") Integer limit
    ) {
        return R.ok(openDataService.queryInventory(CHANNEL, "/api/open/v1/inventory", keyword, limit));
    }

    @Operation(summary = "查询质检汇总与近7日不合格记录")
    @GetMapping("/qc/summary")
    public R<Map<String, Object>> qcSummary(
            @RequestParam(required = false, defaultValue = "7") Integer days
    ) {
        return R.ok(openDataService.queryQcSummary(CHANNEL, "/api/open/v1/qc/summary", days));
    }

    @Operation(summary = "吊挂边缘数采客户端批量上报产量流水（OAuth2.0 永久授权码接入）")
    @PostMapping("/hanger/push")
    public R<HangerPushResponse> pushHangerProduction(@Valid @RequestBody HangerPushRequest request) {
        long start = System.currentTimeMillis();
        OpenPrincipal principal = OpenContext.get();
        // 强制绑定已认证的企业租户ID，防止跨租户伪造
        request.setTenantId(principal.getTenantId());
        HangerPushResponse response = hangerProductionService.ingestPushData(request);
        openAppService.recordAudit(
                principal.getTenantId(),
                principal.getClientId(),
                CHANNEL,
                "/api/open/v1/hanger/push",
                OpenScope.HANGER_WRITE,
                "brand=" + request.getHangerBrand() + ",line=" + request.getLineName()
                        + ",count=" + (request.getRecords() != null ? request.getRecords().size() : 0),
                true,
                (int) (System.currentTimeMillis() - start),
                null
        );
        return R.ok(response);
    }

    @Operation(summary = "验证永久授权码连通性并返回当前授权信息")
    @GetMapping("/hanger/ping")
    public R<Map<String, Object>> pingHangerAuth() {
        OpenPrincipal principal = OpenContext.get();
        return R.ok(Map.of(
                "tenantId", principal.getTenantId(),
                "clientId", principal.getClientId(),
                "scopes", principal.getScopes()
        ));
    }
}
