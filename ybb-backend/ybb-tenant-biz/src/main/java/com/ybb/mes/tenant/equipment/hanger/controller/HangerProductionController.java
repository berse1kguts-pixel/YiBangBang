package com.ybb.mes.tenant.equipment.hanger.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerYieldQueryReq;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerRankItemVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerSummaryVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerYieldRecordVO;
import com.ybb.mes.tenant.equipment.hanger.service.HangerProductionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * 吊挂产量业务看板与导出控制器
 */
@Tag(name = "企业端 - 吊挂产量与大数据分析")
@RestController
@RequestMapping("/api/tenant/equipment/hanger/yield")
@RequiredArgsConstructor
public class HangerProductionController {

    private final HangerProductionService hangerProductionService;

    @Operation(summary = "吊挂产量流水明细分页")
    @GetMapping("/page")
    public R<PageResult<HangerYieldRecordVO>> pageYield(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            HangerYieldQueryReq query) {
        return R.ok(hangerProductionService.pageYield(page, size, query));
    }

    @Operation(summary = "吊挂生产大盘指标与统计汇总")
    @GetMapping("/summary")
    public R<HangerSummaryVO> getSummary(@RequestParam(required = false) String workLine) {
        return R.ok(hangerProductionService.getSummary(workLine));
    }

    @Operation(summary = "吊挂人员产量排行榜 (日/周/月)")
    @GetMapping("/rankings")
    public R<List<HangerRankItemVO>> getRankings(HangerYieldQueryReq query) {
        return R.ok(hangerProductionService.getWorkerRankings(query));
    }

    @Operation(summary = "导出吊挂产量流水为 CSV / Excel")
    @GetMapping("/export")
    public void exportYieldCsv(HangerYieldQueryReq query, HttpServletResponse response) throws Exception {
        byte[] bytes = hangerProductionService.exportYieldCsv(query);
        String fileName = "吊挂产量报表_" + LocalDate.now() + ".csv";
        response.setContentType("text/csv;charset=utf-8");
        response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        response.setContentLength(bytes.length);
        try (OutputStream os = response.getOutputStream()) {
            os.write(bytes);
            os.flush();
        }
    }
}
