package com.ybb.mes.gateway.controller;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.PermanentAuthCodec;
import com.ybb.mes.common.result.R;
import com.ybb.mes.gateway.auth.GatewayOpenContext;
import com.ybb.mes.gateway.model.dto.HangerPushDTO;
import com.ybb.mes.gateway.model.vo.HangerPingVO;
import com.ybb.mes.gateway.model.vo.HangerPushResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 独立吊挂数采网关接收控制器
 * <p>采用本地 AES 自解密永久授权码，0 数据库鉴权开销，直接通过联合唯一键幂等写入 hanger_production_record。
 */
@Slf4j
@Tag(name = "开放网关 - 车间吊挂数采")
@RestController
@RequiredArgsConstructor
public class HangerGatewayController {

    private static final DateTimeFormatter[] TIME_FORMATTERS = new DateTimeFormatter[]{
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME
    };

    private static final String UPSERT_SQL = """
            INSERT INTO hanger_raw_buffer (
                tenant_id, hanger_brand, batch_id, source_record_id,
                mo_no, order_no, style_no, style_desc,
                color_no, color_name, size_name, work_shop, work_line,
                station_no, emp_id, emp_name, operation_code, operation_name,
                qty, fail_qty,
                work_time, begin_time, end_time, cycle_time_seconds,
                rack_card, raw_data, consume_status, created_time
            ) VALUES (
                ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?,
                ?, ?, ?, ?,
                ?, ?, 0, NOW()
            )
            ON DUPLICATE KEY UPDATE
                batch_id = VALUES(batch_id),
                mo_no = VALUES(mo_no),
                order_no = VALUES(order_no),
                style_no = VALUES(style_no),
                style_desc = VALUES(style_desc),
                color_no = VALUES(color_no),
                color_name = VALUES(color_name),
                size_name = VALUES(size_name),
                work_shop = VALUES(work_shop),
                work_line = VALUES(work_line),
                station_no = VALUES(station_no),
                emp_id = VALUES(emp_id),
                emp_name = VALUES(emp_name),
                operation_code = VALUES(operation_code),
                operation_name = VALUES(operation_name),
                qty = VALUES(qty),
                fail_qty = VALUES(fail_qty),
                work_time = VALUES(work_time),
                begin_time = VALUES(begin_time),
                end_time = VALUES(end_time),
                cycle_time_seconds = VALUES(cycle_time_seconds),
                rack_card = VALUES(rack_card),
                raw_data = VALUES(raw_data)
            """;

    private final PermanentAuthCodec permanentAuthCodec;
    private final JdbcTemplate jdbcTemplate;

    @Operation(summary = "网关健康检查")
    @GetMapping("/health")
    public R<String> health() {
        return R.ok("UP");
    }

    @Operation(summary = "验证吊挂永久授权码连通性")
    @GetMapping("/api/open/v1/hanger/ping")
    public R<HangerPingVO> ping(HttpServletRequest request) {
        OpenPrincipal principal = resolvePrincipal(request);
        if (principal == null) {
            return R.fail(401, "无效的自解密永久授权码");
        }
        return R.ok(HangerPingVO.builder()
                .tenantId(principal.getTenantId())
                .clientId(principal.getClientId())
                .scopes(principal.getScopes())
                .gateway("ybb-open-gateway")
                .build());
    }

    @Operation(summary = "批量上报吊挂产量流水记录")
    @PostMapping({"/api/open/v1/hanger/push", "/api/hanger/push"})
    public R<HangerPushResponse> push(@RequestBody HangerPushDTO pushDTO, HttpServletRequest request) {
        OpenPrincipal principal = resolvePrincipal(request);
        if (principal == null) {
            return R.fail(401, "无效的自解密永久授权码，请在开放平台复制 permanentToken");
        }

        String tenantId = principal.getTenantId();
        String hangerBrand = StrUtil.blankToDefault(pushDTO.getHangerBrand(), "OTHER").toUpperCase();
        String lineName = pushDTO.getLineName();
        String batchId = StrUtil.blankToDefault(pushDTO.getBatchId(), IdUtil.fastSimpleUUID());

        List<HangerPushDTO.HangerRecordDTO> list = pushDTO.getRecords();
        if (list == null || list.isEmpty()) {
            return R.fail(400, "上报记录列表 records 不能为空");
        }

        List<Object[]> batchArgs = new ArrayList<>(list.size());
        for (HangerPushDTO.HangerRecordDTO rec : list) {
            if (rec == null) {
                continue;
            }
            String sourceId = StrUtil.blankToDefault(rec.getSourceRecordId(), IdUtil.fastSimpleUUID());
            String workLine = StrUtil.blankToDefault(rec.getWorkLine(), lineName);
            int qty = rec.getQuantity() != null ? rec.getQuantity() : (rec.getQty() != null ? rec.getQty() : 1);
            int failQty = rec.getFailQty() != null ? rec.getFailQty() : 0;
            BigDecimal payRate = rec.getStandardPrice() != null ? rec.getStandardPrice() : (rec.getPayRate() != null ? rec.getPayRate() : BigDecimal.ZERO);
            BigDecimal totalMoney = rec.getTotalMoney() != null ? rec.getTotalMoney() : payRate.multiply(BigDecimal.valueOf(qty));
            BigDecimal sam = rec.getSam() != null ? rec.getSam() : BigDecimal.ZERO;

            Timestamp workTime = parseTime(rec.getRecordTime(), rec.getWorkTime());
            if (workTime == null) {
                workTime = Timestamp.valueOf(LocalDateTime.now());
            }
            Timestamp beginTime = parseTime(rec.getBeginTime(), null);
            Timestamp endTime = parseTime(rec.getEndTime(), null);
            Integer cycleSec = rec.getCycleTimeSeconds();
            String rawJson = (rec.getRawData() != null && StrUtil.isNotBlank(rec.getRawData().toString())) ? JSON.toJSONString(rec.getRawData()) : "{}";

            String moNo = StrUtil.blankToDefault(rec.getMoCode(), rec.getMoNo());
            String orderNo = StrUtil.blankToDefault(rec.getWorkOrderCode(), rec.getOrderNo());
            String styleNo = StrUtil.blankToDefault(rec.getStyleCode(), rec.getStyleNo());
            String stationNo = StrUtil.blankToDefault(rec.getStationCode(), rec.getStationNo());
            String empId = StrUtil.blankToDefault(rec.getEmployeeCode(), rec.getEmpId());
            String empName = StrUtil.blankToDefault(rec.getEmployeeName(), rec.getEmpName());
            String opCode = StrUtil.blankToDefault(rec.getOperationCode(), null);
            String opName = StrUtil.blankToDefault(rec.getOperationName(), null);

            batchArgs.add(new Object[]{
                    tenantId,
                    hangerBrand,
                    batchId,
                    sourceId,
                    moNo,
                    orderNo,
                    styleNo,
                    rec.getStyleDesc(),
                    rec.getColorNo(),
                    rec.getColorName(),
                    rec.getSizeName(),
                    rec.getWorkShop(),
                    workLine,
                    stationNo,
                    empId,
                    empName,
                    opCode,
                    opName,
                    qty,
                    failQty,
                    workTime,
                    beginTime,
                    endTime,
                    cycleSec,
                    rec.getRackCard(),
                    rawJson
            });
        }

        if (!batchArgs.isEmpty()) {
            jdbcTemplate.batchUpdate(UPSERT_SQL, batchArgs);
        }

        log.info("[HangerGateway] 吊挂数采原始报文写入缓冲收件箱完成: tenantId={}, brand={}, line={}, count={}",
                tenantId, hangerBrand, lineName, batchArgs.size());

        return R.ok(HangerPushResponse.builder()
                .batchId(batchId)
                .totalReceived(list.size())
                .successCount(batchArgs.size())
                .ignoredCount(list.size() - batchArgs.size())
                .build());
    }

    private OpenPrincipal resolvePrincipal(HttpServletRequest request) {
        OpenPrincipal ctx = GatewayOpenContext.get();
        if (ctx != null) {
            return ctx;
        }
        String permToken = request.getHeader("X-Permanent-Token");
        if (StrUtil.isBlank(permToken)) {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                permToken = auth.substring(7).trim();
            }
        }
        return permanentAuthCodec.decode(permToken);
    }

    private Timestamp parseTime(String primary, String fallback) {
        String raw = StrUtil.isNotBlank(primary) ? primary : fallback;
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        for (DateTimeFormatter fmt : TIME_FORMATTERS) {
            try {
                return Timestamp.valueOf(LocalDateTime.parse(raw.trim(), fmt));
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}
