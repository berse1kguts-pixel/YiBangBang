package com.ybb.mes.tenant.dev.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.integration.webcad.CadPreviewService;
import com.ybb.mes.tenant.dev.model.dto.DevCraftImageSaveReq;
import com.ybb.mes.tenant.dev.model.dto.DevLayoutSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc;
import com.ybb.mes.tenant.dev.model.vo.DevProjectDetailVO;
import com.ybb.mes.tenant.dev.service.DevLayoutService;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "企业端 - 制版设计与 WebCAD 图纸")
@RestController
@RequestMapping("/api/tenant/dev/layout")
@RequiredArgsConstructor
public class DevLayoutDesignController {

    private final DevLayoutService devLayoutService;
    private final DevProjectService devProjectService;
    private final CadPreviewService cadPreviewService;

    @Operation(summary = "查询项目的制版与款式工艺说明")
    @GetMapping("/{projectId}")
    public R<DevLayoutStyleDesc> get(@PathVariable Long projectId) {
        return R.ok(devLayoutService.get(projectId));
    }

    @Operation(summary = "版师工作台 / 审版抽屉一次性取详情（含放码尺寸与图纸相册）")
    @GetMapping("/detail/{projectId}")
    public R<DevProjectDetailVO> detail(@PathVariable Long projectId) {
        return R.ok(devProjectService.detail(projectId));
    }

    @Operation(summary = "保存款式说明与工艺描述")
    @PostMapping("/save")
    public R<DevLayoutStyleDesc> save(@RequestBody DevLayoutSaveReq req) {
        return R.ok(devLayoutService.save(req));
    }

    @Operation(summary = "一键提交审版（review_status -> PENDING）")
    @PostMapping("/submit-review")
    public R<Void> submitReview(@RequestParam Long projectId) {
        devLayoutService.submitReview(projectId);
        return R.ok();
    }

    @Operation(summary = "上传 CAD 图纸并转码为 OCF 矢量预览")
    @PostMapping(value = "/upload-cad", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<DevLayoutStyleDesc> uploadCad(@RequestPart("file") MultipartFile file,
                                           @RequestParam("projectId") Long projectId) {
        return R.ok(cadPreviewService.uploadAndConvert(projectId, file));
    }

    @Operation(summary = "工艺图纸相册列表")
    @GetMapping("/craft-images/{projectId}")
    public R<List<DevLayoutCraftImage>> craftImages(@PathVariable Long projectId) {
        return R.ok(devLayoutService.craftImages(projectId));
    }

    @Operation(summary = "保存单张工艺图纸")
    @PostMapping("/craft-image")
    public R<Long> saveCraftImage(@RequestBody DevCraftImageSaveReq req) {
        return R.ok(devLayoutService.saveCraftImage(req));
    }

    @Operation(summary = "删除工艺图纸")
    @DeleteMapping("/craft-image/{imageId}")
    public R<Void> deleteCraftImage(@PathVariable Long imageId) {
        devLayoutService.deleteCraftImage(imageId);
        return R.ok();
    }
}
