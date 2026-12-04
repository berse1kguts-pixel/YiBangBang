package com.ybb.mes.admin.controller;

import com.ybb.mes.admin.service.SysSloganService;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysSlogan;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 平台端 - 工位提示语管理（全局配置，所有租户共用）
 */
@Tag(name = "平台端 - 工位提示语", description = "工位端退出/交接班小结提示语维护（全局），多条启用随机轮换")
@RestController
@RequestMapping("/api/admin/slogans")
@RequiredArgsConstructor
public class SysSloganController {

    private final SysSloganService sloganService;

    @Operation(summary = "提示语分页")
    @GetMapping
    public R<PageResult<SysSlogan>> page(@RequestParam(required = false) String scene,
                                         @RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "20") long size) {
        return R.ok(sloganService.page(scene, page, size));
    }

    @Operation(summary = "新增提示语")
    @PostMapping
    public R<SysSlogan> save(@RequestBody SysSlogan req) {
        return R.ok(sloganService.save(req));
    }

    @Operation(summary = "修改提示语")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody SysSlogan req) {
        sloganService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除提示语")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        sloganService.delete(id);
        return R.ok();
    }
}
