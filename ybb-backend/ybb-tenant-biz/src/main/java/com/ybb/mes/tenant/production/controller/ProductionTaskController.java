package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.constant.KdSyncConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.TaskRejectReq;
import com.ybb.mes.tenant.basicdata.model.vo.MoTaskSyncResult;
import com.ybb.mes.tenant.production.model.vo.KingdeeTaskDetailVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTaskVO;
import com.ybb.mes.tenant.production.model.vo.SaleOrderVO;
import com.ybb.mes.tenant.support.kingdee.KdMoTaskService;
import com.ybb.mes.tenant.support.kingdee.KdSaleOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 企业端 - 金蝶生产任务单
 */
@Tag(name = "企业端 - 生产任务单", description = "金蝶生产任务单同步、待接受任务池、任务接受与拒绝")
@RestController
@RequestMapping("/api/tenant/production-tasks")
@RequiredArgsConstructor
public class ProductionTaskController {

    private final KdMoTaskService kdMoTaskService;

    private final KdSaleOrderService kdSaleOrderService;

    @Operation(summary = "生产任务单分页")
    @GetMapping
    public R<PageResult<ProductionTaskVO>> page(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String acceptStatus,
                                                @RequestParam(required = false) String billStatus) {
        return R.ok(kdMoTaskService.pageTasks(AuthContext.tenantId(), page, size, keyword, acceptStatus, billStatus));
    }

    @Operation(summary = "生产任务单详情")
    @GetMapping("/{id}")
    public R<ProductionTaskVO> detail(@PathVariable Long id) {
        return R.ok(kdMoTaskService.getTaskDetail(AuthContext.tenantId(), id));
    }

    @Operation(summary = "生产任务单金蝶实时详情（商品/材料分录）")
    @GetMapping("/{id}/kingdee-detail")
    public R<KingdeeTaskDetailVO> kingdeeDetail(@PathVariable Long id) {
        return R.ok(kdMoTaskService.getKingdeeDetail(AuthContext.tenantId(), id));
    }

    @Operation(summary = "生产任务单关联的金蝶销售订单明细")
    @GetMapping("/{id}/sale-order")
    public R<SaleOrderVO> saleOrder(@PathVariable Long id) {
        return R.ok(kdSaleOrderService.getByTaskId(AuthContext.tenantId(), id));
    }

    @Operation(summary = "接受生产任务单")
    @PostMapping("/{id}/accept")
    public R<Void> accept(@PathVariable Long id) {
        kdMoTaskService.accept(AuthContext.tenantId(), id);
        return R.ok();
    }

    @Operation(summary = "拒绝生产任务单")
    @PostMapping("/{id}/reject")
    public R<Void> reject(@PathVariable Long id, @Valid @RequestBody TaskRejectReq req) {
        kdMoTaskService.reject(AuthContext.tenantId(), id, req.getReason());
        return R.ok();
    }

    @Operation(summary = "关闭生产任务单")
    @PostMapping("/{id}/close")
    public R<Void> close(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        kdMoTaskService.close(AuthContext.tenantId(), id, body == null ? null : body.get("reason"));
        return R.ok();
    }

    @Operation(summary = "手动同步金蝶生产任务单")
    @PostMapping("/sync")
    public R<MoTaskSyncResult> sync(@RequestBody(required = false) Map<String, String> body) {
        String mode = body == null ? null : body.get("mode");
        return R.ok(kdMoTaskService.syncTasks(AuthContext.tenantId(), mode, KdSyncConstants.TRIGGER_MANUAL));
    }

    @Operation(summary = "生产任务单同步状态")
    @GetMapping("/sync-status")
    public R<Map<String, Object>> syncStatus() {
        return R.ok(kdMoTaskService.getSyncStatus(AuthContext.tenantId()));
    }
}
