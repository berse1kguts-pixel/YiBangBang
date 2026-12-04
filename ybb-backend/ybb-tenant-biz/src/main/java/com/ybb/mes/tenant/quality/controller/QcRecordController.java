package com.ybb.mes.tenant.quality.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.quality.model.dto.AiPhotoQcSubmitDTO;
import com.ybb.mes.tenant.quality.model.dto.QcDispositionReq;
import com.ybb.mes.tenant.quality.model.dto.QcRecordSubmitDTO;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.quality.model.vo.QcRecordDetailVO;
import com.ybb.mes.tenant.quality.model.vo.QcRecordSummaryVO;
import com.ybb.mes.tenant.quality.service.QcRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "企业端 - 质检台账")
@RestController
@RequestMapping("/api/tenant/qc/records")
@RequiredArgsConstructor
public class QcRecordController {

    private final QcRecordService qcRecordService;

    @Operation(summary = "台账概览统计")
    @GetMapping("/summary")
    public R<QcRecordSummaryVO> summary(@RequestParam(required = false) String taskNo,
                                        @RequestParam(required = false) String startTime,
                                        @RequestParam(required = false) String endTime,
                                        @RequestParam(required = false) Boolean mine) {
        return R.ok(qcRecordService.summary(taskNo, startTime, endTime, mine));
    }

    @Operation(summary = "质检台账分页")
    @GetMapping
    public R<PageResult<QcRecord>> page(@RequestParam(defaultValue = "1") long pageNo,
                                        @RequestParam(defaultValue = "15") long pageSize,
                                        @RequestParam(required = false) String taskNo,
                                        @RequestParam(required = false) String styleNo,
                                        @RequestParam(required = false) String inspectResult,
                                        @RequestParam(required = false) String inspectType,
                                        @RequestParam(required = false) String startTime,
                                        @RequestParam(required = false) String endTime,
                                        @RequestParam(required = false) Boolean defectOnly,
                                        @RequestParam(required = false) Boolean mine,
                                        @RequestParam(required = false) String aiStatus) {
        return R.ok(qcRecordService.page(pageNo, pageSize, taskNo, styleNo, inspectResult,
                inspectType, startTime, endTime, defectOnly, mine, aiStatus));
    }

    @Operation(summary = "质检台账详情（含不良凭证）")
    @GetMapping("/{id}")
    public R<QcRecordDetailVO> detail(@PathVariable Long id) {
        return R.ok(qcRecordService.detail(id));
    }

    @Operation(summary = "查询质检人员候选列表(质检部门真实用户)")
    @GetMapping("/inspectors")
    public R<java.util.List<java.util.Map<String, Object>>> inspectors() {
        return R.ok(qcRecordService.getInspectors());
    }

    @Operation(summary = "按扎号或单号扫码识别真实生产上下文与BOM")
    @GetMapping("/scan-bundle")
    public R<java.util.Map<String, Object>> scanBundle(@RequestParam String code) {
        return R.ok(qcRecordService.scanBundle(code));
    }

    @Operation(summary = "提交质检记录")
    @PostMapping
    public R<Void> submit(@Valid @RequestBody QcRecordSubmitDTO dto) {
        qcRecordService.submit(dto);
        return R.ok();
    }

    @Operation(summary = "AI 拍照快检极简提交（上传照片即完成，后台异步 AI 识图评估）")
    @PostMapping("/ai-photo")
    public R<String> submitAiPhoto(@Valid @RequestBody AiPhotoQcSubmitDTO dto) {
        return R.ok(qcRecordService.submitAiPhoto(dto));
    }

    @Operation(summary = "录入/更新返修处置结果")
    @PutMapping("/{id}/disposition")
    public R<Void> disposition(@PathVariable Long id, @Valid @RequestBody QcDispositionReq req) {
        qcRecordService.disposition(id, req);
        return R.ok();
    }

    @Operation(summary = "手动触发 AI 视觉质检重新检测（最多3次）")
    @PostMapping("/{id}/retry-ai")
    public R<Void> retryAiInspect(@PathVariable Long id) {
        qcRecordService.retryAiInspect(id);
        return R.ok();
    }
}
