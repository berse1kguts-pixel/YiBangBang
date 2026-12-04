package com.ybb.mes.tenant.basicdata.controller;

import com.ybb.mes.tenant.basicdata.model.entity.KdSyncLog;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.basicdata.model.dto.SyncTaskUpdateReq;
import com.ybb.mes.tenant.basicdata.model.vo.SyncTaskVO;
import com.ybb.mes.tenant.basicdata.service.SyncTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 企业端 · 任务管理（金蝶同步任务配置与执行记录）
 */
@Tag(name = "企业端 - 任务管理")
@RestController
@RequestMapping("/api/tenant/sync-tasks")
@RequiredArgsConstructor
public class SyncTaskController {

    private final SyncTaskService syncTaskService;

    @Operation(summary = "同步任务分页")
    @GetMapping
    public R<PageResult<SyncTaskVO>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer enabled) {
        return R.ok(syncTaskService.pageTasks(AuthContext.tenantId(), page, size, keyword, enabled));
    }

    @Operation(summary = "修改同步任务配置")
    @PutMapping("/{id}")
    public R<SyncTaskVO> update(@PathVariable Long id, @RequestBody SyncTaskUpdateReq req) {
        AuthContext.requireTenantAdmin();
        return R.ok(syncTaskService.updateTask(AuthContext.tenantId(), id, req));
    }

    @Operation(summary = "立即执行同步任务（异步）")
    @PostMapping("/{id}/run")
    public R<Void> run(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        AuthContext.requireTenantAdmin();
        String mode = body != null ? body.get("mode") : null;
        syncTaskService.runTask(AuthContext.tenantId(), id, mode, "TASK");
        return R.ok();
    }

    @Operation(summary = "执行记录分页（全部任务）")
    @GetMapping("/logs")
    public R<PageResult<KdSyncLog>> logs(@RequestParam(defaultValue = "1") Integer page,
                                         @RequestParam(defaultValue = "10") Integer size,
                                         @RequestParam(required = false) Long taskId,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) String triggerType) {
        return R.ok(syncTaskService.pageLogs(AuthContext.tenantId(), page, size, taskId, status, triggerType));
    }
}
