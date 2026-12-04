package com.ybb.mes.tenant.equipment.hanger.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.equipment.hanger.mapper.HangerConfigMapper;
import com.ybb.mes.tenant.equipment.hanger.mapper.HangerProductionRecordMapper;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushRecordDTO;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushRequest;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushResponse;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerYieldQueryReq;
import com.ybb.mes.tenant.equipment.hanger.model.entity.HangerProductionRecord;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerRankItemVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerSummaryVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerYieldRecordVO;
import com.ybb.mes.tenant.equipment.hanger.service.HangerProductionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class HangerProductionServiceImpl implements HangerProductionService {

    private final HangerProductionRecordMapper hangerProductionRecordMapper;
    private final HangerConfigMapper hangerConfigMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final int BATCH_SIZE = 500;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HangerPushResponse ingestPushData(HangerPushRequest request) {
        if (request == null || CollUtil.isEmpty(request.getRecords())) {
            return HangerPushResponse.builder()
                    .ackSuccess(true)
                    .batchId(request != null ? request.getBatchId() : null)
                    .totalReceived(0)
                    .upsertCount(0)
                    .message("上报数据为空")
                    .build();
        }

        String tenantId = request.getTenantId();
        String brand = StrUtil.blankToDefault(request.getHangerBrand(), "OTHER").toUpperCase();
        String batchId = StrUtil.blankToDefault(request.getBatchId(), UUID.randomUUID().toString());

        List<HangerProductionRecord> entityList = new ArrayList<>();
        for (HangerPushRecordDTO dto : request.getRecords()) {
            if (dto == null || StrUtil.isBlank(dto.getSourceRecordId())) {
                continue;
            }
            HangerProductionRecord record = new HangerProductionRecord();
            record.setTenantId(tenantId);
            record.setHangerBrand(brand);
            record.setBatchId(batchId);
            record.setSourceRecordId(dto.getSourceRecordId().trim());
            record.setMoNo(dto.getMoNo());
            record.setOrderNo(dto.getOrderNo());
            record.setStyleNo(dto.getStyleNo());
            record.setStyleDesc(dto.getStyleDesc());
            record.setColorNo(dto.getColorNo());
            record.setColorName(dto.getColorName());
            record.setSizeName(dto.getSizeName());
            record.setWorkShop(dto.getWorkShop());
            record.setWorkLine(StrUtil.blankToDefault(dto.getWorkLine(), request.getLineName()));
            record.setStationNo(dto.getStationNo());
            record.setEmpId(dto.getEmpId());
            record.setEmpName(dto.getEmpName());
            record.setOperationCode(dto.getOperationCode());
            record.setOperationName(dto.getOperationName());
            record.setQty(dto.getQty() != null ? dto.getQty() : 1);
            record.setFailQty(dto.getFailQty() != null ? dto.getFailQty() : 0);
            record.setPayRate(dto.getPayRate() != null ? dto.getPayRate() : BigDecimal.ZERO);

            if (dto.getTotalMoney() != null) {
                record.setTotalMoney(dto.getTotalMoney());
            } else if (record.getPayRate() != null && record.getQty() != null) {
                record.setTotalMoney(record.getPayRate().multiply(BigDecimal.valueOf(record.getQty())));
            } else {
                record.setTotalMoney(BigDecimal.ZERO);
            }

            record.setSam(dto.getSam() != null ? dto.getSam() : BigDecimal.ZERO);
            record.setWorkTime(dto.getWorkTime() != null ? dto.getWorkTime() : LocalDateTime.now());
            record.setBeginTime(dto.getBeginTime());
            record.setEndTime(dto.getEndTime());
            record.setCycleTimeSeconds(dto.getCycleTimeSeconds());
            record.setRackCard(dto.getRackCard());

            if (dto.getRawData() != null && !dto.getRawData().isEmpty()) {
                try {
                    record.setRawData(objectMapper.writeValueAsString(dto.getRawData()));
                } catch (Exception e) {
                    log.warn("[吊挂数采] rawData 序列化异常: {}", e.getMessage());
                }
            }

            entityList.add(record);
        }

        if (entityList.isEmpty()) {
            return HangerPushResponse.builder()
                    .ackSuccess(true)
                    .batchId(batchId)
                    .totalReceived(request.getRecords().size())
                    .upsertCount(0)
                    .message("无有效 sourceRecordId 数据")
                    .build();
        }

        // 分批执行幂等入库
        int totalUpserted = 0;
        List<List<HangerProductionRecord>> batches = CollUtil.split(entityList, BATCH_SIZE);
        for (List<HangerProductionRecord> batch : batches) {
            totalUpserted += hangerProductionRecordMapper.batchUpsert(batch);
        }

        log.info("[吊挂数采接收] 租户: {}, 品牌: {}, 批次: {}, 接收: {}, 入库影响行: {}",
                tenantId, brand, batchId, request.getRecords().size(), totalUpserted);

        return HangerPushResponse.builder()
                .ackSuccess(true)
                .batchId(batchId)
                .totalReceived(request.getRecords().size())
                .upsertCount(entityList.size())
                .message("成功入库 " + entityList.size() + " 条")
                .build();
    }

    @Override
    public PageResult<HangerYieldRecordVO> pageYield(long current, long size, HangerYieldQueryReq query) {
        String tenantId = AuthContext.tenantId();
        if (query == null) {
            query = new HangerYieldQueryReq();
        }
        IPage<HangerYieldRecordVO> page = hangerProductionRecordMapper.selectYieldPage(
                new Page<>(current, size), tenantId, query);
        return PageResult.of(page);
    }

    @Override
    public HangerSummaryVO getSummary(String workLine) {
        String tenantId = AuthContext.tenantId();
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        LocalDate monthStart = today.with(TemporalAdjusters.firstDayOfMonth());
        LocalDate monthEnd = today.with(TemporalAdjusters.lastDayOfMonth());

        // 今日产量
        Long todayQty = hangerProductionRecordMapper.selectCount(Wrappers.<HangerProductionRecord>lambdaQuery()
                .eq(HangerProductionRecord::getTenantId, tenantId)
                .eq(StrUtil.isNotBlank(workLine), HangerProductionRecord::getWorkLine, workLine)
                .ge(HangerProductionRecord::getWorkTime, today.atStartOfDay())
                .le(HangerProductionRecord::getWorkTime, today.atTime(23, 59, 59)));

        // 本周产量
        Long weekQty = hangerProductionRecordMapper.selectCount(Wrappers.<HangerProductionRecord>lambdaQuery()
                .eq(HangerProductionRecord::getTenantId, tenantId)
                .eq(StrUtil.isNotBlank(workLine), HangerProductionRecord::getWorkLine, workLine)
                .ge(HangerProductionRecord::getWorkTime, weekStart.atStartOfDay())
                .le(HangerProductionRecord::getWorkTime, weekEnd.atTime(23, 59, 59)));

        // 本月产量
        Long monthQty = hangerProductionRecordMapper.selectCount(Wrappers.<HangerProductionRecord>lambdaQuery()
                .eq(HangerProductionRecord::getTenantId, tenantId)
                .eq(StrUtil.isNotBlank(workLine), HangerProductionRecord::getWorkLine, workLine)
                .ge(HangerProductionRecord::getWorkTime, monthStart.atStartOfDay())
                .le(HangerProductionRecord::getWorkTime, monthEnd.atTime(23, 59, 59)));

        // 查询今日人员排行 TOP 10
        HangerYieldQueryReq rankQuery = new HangerYieldQueryReq();
        rankQuery.setStartDate(today);
        rankQuery.setEndDate(today);
        rankQuery.setWorkLine(workLine);
        List<HangerRankItemVO> topRankings = getWorkerRankings(rankQuery);
        if (topRankings.size() > 10) {
            topRankings = topRankings.subList(0, 10);
        }

        HangerSummaryVO summary = new HangerSummaryVO();
        summary.setTodayOutputQty(todayQty != null ? todayQty : 0L);
        summary.setWeekOutputQty(weekQty != null ? weekQty : 0L);
        summary.setMonthOutputQty(monthQty != null ? monthQty : 0L);
        summary.setTopWorkerRankings(topRankings);

        return summary;
    }

    @Override
    public List<HangerRankItemVO> getWorkerRankings(HangerYieldQueryReq query) {
        String tenantId = AuthContext.tenantId();
        if (query == null) {
            query = new HangerYieldQueryReq();
        }
        fillPeriodDates(query);

        List<HangerRankItemVO> list = hangerProductionRecordMapper.selectWorkerRankings(tenantId, query, 50);
        int rank = 1;
        for (HangerRankItemVO item : list) {
            item.setRank(rank++);
        }
        return list;
    }

    @Override
    public byte[] exportYieldCsv(HangerYieldQueryReq query) {
        String tenantId = AuthContext.tenantId();
        if (query == null) {
            query = new HangerYieldQueryReq();
        }
        List<HangerYieldRecordVO> list = hangerProductionRecordMapper.selectYieldList(tenantId, query);

        StringBuilder sb = new StringBuilder();
        // UTF-8 BOM 防 Excel 打开中文乱码
        sb.append("\uFEFF");
        sb.append("制单号,销售订单,款号,款式描述,产线,工位号,员工工号,员工姓名,工序代码,工序名称,合格件数,返修件数,单价,小计金额,标准工时SAM,过站作业时间,衣架卡号,吊挂品牌\n");

        for (HangerYieldRecordVO vo : list) {
            sb.append(escapeCsv(vo.getMoNo())).append(",");
            sb.append(escapeCsv(vo.getOrderNo())).append(",");
            sb.append(escapeCsv(vo.getStyleNo())).append(",");
            sb.append(escapeCsv(vo.getStyleDesc())).append(",");
            sb.append(escapeCsv(vo.getWorkLine())).append(",");
            sb.append(escapeCsv(vo.getStationNo())).append(",");
            sb.append(escapeCsv(vo.getEmpId())).append(",");
            sb.append(escapeCsv(vo.getEmpName())).append(",");
            sb.append(escapeCsv(vo.getOperationCode())).append(",");
            sb.append(escapeCsv(vo.getOperationName())).append(",");
            sb.append(vo.getQty() != null ? vo.getQty() : 0).append(",");
            sb.append(vo.getFailQty() != null ? vo.getFailQty() : 0).append(",");
            sb.append(vo.getPayRate() != null ? vo.getPayRate() : BigDecimal.ZERO).append(",");
            sb.append(vo.getTotalMoney() != null ? vo.getTotalMoney() : BigDecimal.ZERO).append(",");
            sb.append(vo.getSam() != null ? vo.getSam() : BigDecimal.ZERO).append(",");
            sb.append(vo.getWorkTime() != null ? vo.getWorkTime().toString() : "").append(",");
            sb.append(escapeCsv(vo.getRackCard())).append(",");
            sb.append(escapeCsv(vo.getHangerBrand())).append("\n");
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void fillPeriodDates(HangerYieldQueryReq query) {
        if (query.getStartDate() != null && query.getEndDate() != null) {
            return;
        }
        LocalDate now = LocalDate.now();
        String period = StrUtil.blankToDefault(query.getPeriodType(), "DAY").toUpperCase();
        switch (period) {
            case "WEEK" -> {
                query.setStartDate(now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
                query.setEndDate(now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));
            }
            case "MONTH" -> {
                query.setStartDate(now.with(TemporalAdjusters.firstDayOfMonth()));
                query.setEndDate(now.with(TemporalAdjusters.lastDayOfMonth()));
            }
            default -> { // DAY
                query.setStartDate(now);
                query.setEndDate(now);
            }
        }
    }

    private String escapeCsv(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}
