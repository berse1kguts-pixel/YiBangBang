package com.ybb.mes.tenant.dev.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.dev.model.dto.DevProjectSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.model.vo.DevProjectDetailVO;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "企业端 - 产品开发 / 项目立项")
@RestController
@RequestMapping("/api/tenant/dev/project")
@RequiredArgsConstructor
public class ProductDevelopmentController {

    private final DevProjectService devProjectService;

    @Operation(summary = "开发项目分页（按波段 / 审版状态 / 名称检索）")
    @GetMapping("/page")
    public R<PageResult<DevProductDevelopment>> page(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) String developWave,
                                                      @RequestParam(required = false) String reviewStatus,
                                                      @RequestParam(required = false) String keyword) {
        return R.ok(devProjectService.page(page, size, developWave, reviewStatus, keyword));
    }

    @Operation(summary = "已有开发波段（筛选下拉）")
    @GetMapping("/waves")
    public R<List<String>> waves() {
        return R.ok(devProjectService.listWaves());
    }

    @Operation(summary = "开发项目详情（含款式图、制版、审版、核价）")
    @GetMapping("/{id}")
    public R<DevProjectDetailVO> detail(@PathVariable Long id) {
        return R.ok(devProjectService.detail(id));
    }

    @Operation(summary = "新增开发项目")
    @PostMapping
    public R<Long> create(@Valid @RequestBody DevProjectSaveReq req) {
        return R.ok(devProjectService.create(req));
    }

    @Operation(summary = "修改开发项目")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody DevProjectSaveReq req) {
        devProjectService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "逻辑删除开发项目")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        devProjectService.delete(id);
        return R.ok();
    }
}
