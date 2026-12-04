package com.ybb.mes.tenant.basicdata.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.routing.entity.MdProcess;
import com.ybb.mes.common.routing.entity.MdProcessCategory;
import com.ybb.mes.tenant.basicdata.model.dto.ProcessSaveDTO;
import com.ybb.mes.tenant.basicdata.model.dto.RoutingStepsSaveDTO;
import com.ybb.mes.tenant.basicdata.service.ProcessConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 工艺工序字典配置与工艺路线编排控制器
 */
@Tag(name = "租户业务 · 工艺与工序字典配置", description = "支持裁剪/缝制/包装大类维护、标准工序字段配置及路线工序整表保存")
@RestController
@RequestMapping("/api/kingdee/bom")
@RequiredArgsConstructor
public class ProcessConfigController {

    private final ProcessConfigService processConfigService;

    private String resolveTenantId(String tenantId) {
        if (tenantId != null && !tenantId.isBlank()) {
            return tenantId;
        }
        try {
            return AuthContext.tenantId();
        } catch (Exception e) {
            return "1001";
        }
    }

    @Operation(summary = "查询工艺大类列表")
    @GetMapping("/process/categories")
    public R<List<MdProcessCategory>> getCategories(@RequestParam(required = false) String tenantId) {
        return R.ok(processConfigService.getCategories(resolveTenantId(tenantId)));
    }

    @Operation(summary = "保存工艺大类 (新增/编辑)")
    @PostMapping("/process/category/save")
    public R<Void> saveCategory(@RequestParam(required = false) String tenantId,
                                @RequestBody MdProcessCategory category) {
        processConfigService.saveCategory(resolveTenantId(tenantId), category);
        return R.ok();
    }

    @Operation(summary = "删除工艺大类")
    @DeleteMapping("/process/category/{id}")
    public R<Void> deleteCategory(@RequestParam(required = false) String tenantId,
                                  @PathVariable Long id) {
        processConfigService.deleteCategory(resolveTenantId(tenantId), id);
        return R.ok();
    }

    @Operation(summary = "查询工序字典列表 (可按大类过滤)")
    @GetMapping("/process/list")
    public R<List<MdProcess>> getProcesses(@RequestParam(required = false) String tenantId,
                                          @RequestParam(required = false) Long categoryId,
                                          @RequestParam(required = false, defaultValue = "false") Boolean includeDisabled) {
        return R.ok(processConfigService.getProcesses(resolveTenantId(tenantId), categoryId, includeDisabled));
    }

    @Operation(summary = "保存工序字典 (新增/编辑工序字段)")
    @PostMapping("/process/save")
    public R<Void> saveProcess(@RequestParam(required = false) String tenantId,
                               @RequestBody ProcessSaveDTO dto) {
        processConfigService.saveProcess(resolveTenantId(tenantId), dto);
        return R.ok();
    }

    @Operation(summary = "删除工序 (若已被引用则自动停用)")
    @DeleteMapping("/process/{id}")
    public R<Void> deleteProcess(@RequestParam(required = false) String tenantId,
                                 @PathVariable Long id) {
        processConfigService.deleteProcess(resolveTenantId(tenantId), id);
        return R.ok();
    }

    @Operation(summary = "幂等初始化预置工序字典 (3大类+8工序)")
    @PostMapping("/process/init-default")
    public R<Void> initDefault(@RequestParam(required = false) String tenantId) {
        processConfigService.initDefaultProcess(resolveTenantId(tenantId));
        return R.ok();
    }

    @Operation(summary = "整表保存工艺路线工序明细 (支持调序、增删工序、修改实际工价)")
    @PostMapping("/routing/steps/save")
    public R<Void> saveRoutingSteps(@RequestParam(required = false) String tenantId,
                                   @RequestBody RoutingStepsSaveDTO dto) {
        processConfigService.saveRoutingSteps(resolveTenantId(tenantId), dto);
        return R.ok();
    }
}
