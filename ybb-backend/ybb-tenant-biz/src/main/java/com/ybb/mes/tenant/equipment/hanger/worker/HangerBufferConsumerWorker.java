package com.ybb.mes.tenant.equipment.hanger.worker;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

/**
 * 吊挂数采缓冲收件箱内网异步消费 Worker
 * <p>将网关写入 hanger_raw_buffer 的原始工位过站打卡报文，异步批量转入核心业务表 hanger_production_record，
 * 集中在此处核算工价与分摊计件金额，核心数据库写入权限严格收拢在内网主服务。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HangerBufferConsumerWorker {

    private static final String SELECT_PENDING_SQL = """
            SELECT
                id, tenant_id, hanger_brand, batch_id, source_record_id,
                mo_no, order_no, style_no, style_desc,
                color_no, color_name, size_name, work_shop, work_line,
                station_no, emp_id, emp_name, operation_code, operation_name,
                qty, fail_qty, work_time, begin_time, end_time, cycle_time_seconds,
                rack_card, raw_data, retry_count
            FROM hanger_raw_buffer
            WHERE consume_status = 0
            ORDER BY id ASC
            LIMIT 200
            """;

    private static final String UPSERT_RECORD_SQL = """
            INSERT INTO hanger_production_record (
                tenant_id, hanger_brand, batch_id, source_record_id,
                mo_no, order_no, style_no, style_desc,
                color_no, color_name, size_name, work_shop, work_line,
                station_no, emp_id, emp_name, operation_code, operation_name,
                qty, fail_qty, pay_rate, total_money, sam,
                work_time, begin_time, end_time, cycle_time_seconds,
                rack_card, raw_data, created_time, updated_time
            ) VALUES (
                ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, NOW(), NOW()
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
                pay_rate = VALUES(pay_rate),
                total_money = VALUES(total_money),
                sam = VALUES(sam),
                work_time = VALUES(work_time),
                begin_time = VALUES(begin_time),
                end_time = VALUES(end_time),
                cycle_time_seconds = VALUES(cycle_time_seconds),
                rack_card = VALUES(rack_card),
                raw_data = VALUES(raw_data),
                updated_time = NOW()
            """;

    private static final String MARK_SUCCESS_SQL = """
            UPDATE hanger_raw_buffer
            SET consume_status = 1, consume_time = NOW(), error_msg = NULL
            WHERE id = ?
            """;

    private static final String MARK_FAIL_SQL = """
            UPDATE hanger_raw_buffer
            SET retry_count = retry_count + 1,
                error_msg = ?,
                consume_status = CASE WHEN retry_count >= 5 THEN 2 ELSE 0 END
            WHERE id = ?
            """;

    private final JdbcTemplate jdbcTemplate;

    @Scheduled(fixedDelay = 3000)
    public void consumePendingBuffer() {
        List<Map<String, Object>> rows;
        try {
            rows = jdbcTemplate.queryForList(SELECT_PENDING_SQL);
        } catch (Exception e) {
            log.warn("[HangerBufferConsumer] 查询待消费吊挂缓冲异常: {}", e.getMessage());
            return;
        }

        if (rows.isEmpty()) {
            return;
        }

        int successCount = 0;
        for (Map<String, Object> r : rows) {
            Long bufferId = ((Number) r.get("id")).longValue();
            try {
                processSingleBuffer(r);
                jdbcTemplate.update(MARK_SUCCESS_SQL, bufferId);
                successCount++;
            } catch (Exception ex) {
                log.error("[HangerBufferConsumer] 消费吊挂记录失败: bufferId={}", bufferId, ex);
                String errMsg = StrUtil.sub(ex.getMessage(), 0, 450);
                jdbcTemplate.update(MARK_FAIL_SQL, errMsg, bufferId);
            }
        }

        if (successCount > 0) {
            log.info("[HangerBufferConsumer] 批量消费吊挂缓冲成功: 批次处理 {}/{} 条", successCount, rows.size());
        }
    }

    private void processSingleBuffer(Map<String, Object> r) {
        String tenantId = (String) r.get("tenant_id");
        String hangerBrand = (String) r.get("hanger_brand");
        String batchId = (String) r.get("batch_id");
        String sourceRecordId = (String) r.get("source_record_id");
        String moNo = (String) r.get("mo_no");
        String orderNo = (String) r.get("order_no");
        String styleNo = (String) r.get("style_no");
        String styleDesc = (String) r.get("style_desc");
        String colorNo = (String) r.get("color_no");
        String colorName = (String) r.get("color_name");
        String sizeName = (String) r.get("size_name");
        String workShop = (String) r.get("work_shop");
        String workLine = (String) r.get("work_line");
        String stationNo = (String) r.get("station_no");
        String empId = (String) r.get("emp_id");
        String empName = (String) r.get("emp_name");
        String operationCode = (String) r.get("operation_code");
        String operationName = (String) r.get("operation_name");
        int qty = r.get("qty") instanceof Number n ? n.intValue() : 1;
        int failQty = r.get("fail_qty") instanceof Number n ? n.intValue() : 0;
        Timestamp workTime = toTimestamp(r.get("work_time"));
        Timestamp beginTime = toTimestamp(r.get("begin_time"));
        Timestamp endTime = toTimestamp(r.get("end_time"));
        Integer cycleSec = r.get("cycle_time_seconds") instanceof Number n ? n.intValue() : null;
        String rackCard = (String) r.get("rack_card");
        String rawData = (String) r.get("raw_data");

        // 从原始报文解析价格/SAM（如果数采工具上报了）；否则按 0 或预设基准工价核算
        BigDecimal payRate = BigDecimal.ZERO;
        BigDecimal sam = BigDecimal.ZERO;
        if (StrUtil.isNotBlank(rawData)) {
            try {
                JSONObject json = JSON.parseObject(rawData);
                if (json != null) {
                    if (json.getBigDecimal("payRate") != null) {
                        payRate = json.getBigDecimal("payRate");
                    } else if (json.getBigDecimal("standardPrice") != null) {
                        payRate = json.getBigDecimal("standardPrice");
                    } else if (json.getBigDecimal("process_price") != null) {
                        payRate = json.getBigDecimal("process_price");
                    }
                    if (json.getBigDecimal("sam") != null) {
                        sam = json.getBigDecimal("sam");
                    }
                }
            } catch (Exception ignored) {
            }
        }
        BigDecimal totalMoney = payRate != null ? payRate.multiply(BigDecimal.valueOf(qty)) : BigDecimal.ZERO;

        jdbcTemplate.update(
                UPSERT_RECORD_SQL,
                tenantId,
                hangerBrand,
                batchId,
                sourceRecordId,
                moNo,
                orderNo,
                styleNo,
                styleDesc,
                colorNo,
                colorName,
                sizeName,
                workShop,
                workLine,
                stationNo,
                empId,
                empName,
                operationCode,
                operationName,
                qty,
                failQty,
                payRate,
                totalMoney,
                sam,
                workTime,
                beginTime,
                endTime,
                cycleSec,
                rackCard,
                rawData
        );
    }

    private Timestamp toTimestamp(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof Timestamp ts) {
            return ts;
        }
        if (val instanceof java.time.LocalDateTime ldt) {
            return Timestamp.valueOf(ldt);
        }
        if (val instanceof java.util.Date d) {
            return new Timestamp(d.getTime());
        }
        return Timestamp.valueOf(String.valueOf(val));
    }
}
