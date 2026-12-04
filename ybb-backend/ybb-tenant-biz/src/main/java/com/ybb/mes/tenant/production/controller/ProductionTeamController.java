package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.dto.ProductionTeamSaveReq;
import com.ybb.mes.tenant.production.model.vo.ProductionTeamEmployeeVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTeamVO;
import com.ybb.mes.tenant.production.service.ProductionTeamService;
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

@Tag(name = "企业端 - 生产班组")
@RestController
@RequestMapping("/api/tenant/production-teams")
@RequiredArgsConstructor
public class ProductionTeamController {

    private final ProductionTeamService teamService;

    @Operation(summary = "班组分页")
    @GetMapping
    public R<PageResult<ProductionTeamVO>> page(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String processCode,
                                                @RequestParam(required = false) String status) {
        return R.ok(teamService.page(page, size, keyword, processCode, status));
    }

    @Operation(summary = "选择员工分页")
    @GetMapping("/employees")
    public R<PageResult<ProductionTeamEmployeeVO>> employees(@RequestParam(defaultValue = "1") long page,
                                                             @RequestParam(defaultValue = "10") long size,
                                                             @RequestParam(required = false) String keyword) {
        return R.ok(teamService.employeePage(page, size, keyword));
    }

    @Operation(summary = "班组详情")
    @GetMapping("/{id}")
    public R<ProductionTeamVO> detail(@PathVariable Long id) {
        return R.ok(teamService.detail(id));
    }

    @Operation(summary = "新增班组")
    @PostMapping
    public R<Void> create(@Valid @RequestBody ProductionTeamSaveReq req) {
        teamService.create(req);
        return R.ok();
    }

    @Operation(summary = "编辑班组")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody ProductionTeamSaveReq req) {
        teamService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除班组")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        teamService.delete(id);
        return R.ok();
    }
}
