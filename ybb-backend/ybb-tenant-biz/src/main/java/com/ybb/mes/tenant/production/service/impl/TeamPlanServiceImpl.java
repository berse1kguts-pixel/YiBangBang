package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.BizMessageType;
import com.ybb.mes.common.constant.TeamPlanConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.model.dto.MessageTarget;
import com.ybb.mes.tenant.message.service.BizMessageProducer;
import com.ybb.mes.tenant.message.service.BizMessageService;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMapper;
import com.ybb.mes.tenant.production.mapper.PsScheduleItemMapper;
import com.ybb.mes.tenant.production.mapper.ScheduleOrderMapper;
import com.ybb.mes.tenant.production.mapper.TeamPlanAssignMapper;
import com.ybb.mes.tenant.production.mapper.TeamPlanBatchMapper;
import com.ybb.mes.tenant.production.mapper.TeamPlanItemMapper;
import com.ybb.mes.tenant.production.model.dto.TeamPlanBatchSaveReq;
import com.ybb.mes.tenant.production.model.entity.PsSchedule;
import com.ybb.mes.tenant.production.model.entity.PsScheduleItem;
import com.ybb.mes.tenant.production.model.entity.ProductionTeam;
import com.ybb.mes.tenant.production.model.entity.TeamPlanAssign;
import com.ybb.mes.tenant.production.model.entity.TeamPlanBatch;
import com.ybb.mes.tenant.production.model.vo.TeamPlanAssignVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanBatchVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanCalendarVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanScheduleItemVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanTeamViewVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanTeamViewItemVO;
import com.ybb.mes.tenant.production.service.TeamPlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 班组计划与分配服务实现
 *
 * <p>核心口径：同一排产明细行（颜色/尺码）对每个班组都是独立的一整批。
 * 例如 1000 件可以分配给裁剪组 1000 件、缝制组再 1000 件，各组各自按 1000 为上限。
 * 一次分配保存为一个批次，明细记录各班组每天分配的件数。不设工序字段，
 * 班组职责由 production_team.process_codes 表达。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TeamPlanServiceImpl implements TeamPlanService, BizMessageProducer {

    private static final int MAX_CALENDAR_DAYS = 92;
    private static final int MAX_ITEMS = 200;
    private static final DateTimeFormatter BATCH_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final TeamPlanAssignMapper assignMapper;
    private final TeamPlanBatchMapper batchMapper;
    private final TeamPlanItemMapper itemMapper;
    private final ProductionTeamMapper teamMapper;
    private final ScheduleOrderMapper scheduleMapper;
    private final PsScheduleItemMapper scheduleItemMapper;
    private final BizMessageService bizMessageService;

    @Override
    public String getBizType() {
        return BizMessageType.TEAM_PLAN;
    }

    @Override
    public void sendBizMessage(MessageTarget target, BizMessageDTO message) {
        bizMessageService.dispatch(message, target);
    }

    @Override
    public TeamPlanCalendarVO calendar(LocalDate startDate, LocalDate endDate) {
        String tenantId = AuthContext.tenantId();
        LocalDate start = startDate != null ? startDate : LocalDate.now();
        LocalDate end = endDate != null ? endDate : start.plusDays(13);
        if (end.isBefore(start)) {
            throw new BizException("结束日期不能早于开始日期");
        }
        if (end.toEpochDay() - start.toEpochDay() + 1 > MAX_CALENDAR_DAYS) {
            throw new BizException("日期范围不能超过 " + MAX_CALENDAR_DAYS + " 天");
        }

        List<String> dates = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            dates.add(d.toString());
        }

        List<ProductionTeam> teams = teamMapper.selectList(Wrappers.<ProductionTeam>lambdaQuery()
                .eq(ProductionTeam::getTenantId, tenantId)
                .eq(ProductionTeam::getStatus, "ENABLED")
                .orderByAsc(ProductionTeam::getId));

        List<TeamPlanAssign> assigns = assignMapper.selectList(Wrappers.<TeamPlanAssign>lambdaQuery()
                .eq(TeamPlanAssign::getTenantId, tenantId)
                .ge(TeamPlanAssign::getWorkDate, start)
                .le(TeamPlanAssign::getWorkDate, end));

        Map<String, BigDecimal> cells = new HashMap<>();
        for (TeamPlanAssign assign : assigns) {
            if (assign.getWorkDate() == null || assign.getAssignedQty() == null) {
                continue;
            }
            cells.merge(assign.getTeamId() + "|" + assign.getWorkDate(), assign.getAssignedQty(), BigDecimal::add);
        }

        List<TeamPlanCalendarVO.TeamRow> rows = teams.stream().map(team -> {
            TeamPlanCalendarVO.TeamRow row = new TeamPlanCalendarVO.TeamRow();
            row.setTeamId(team.getId());
            row.setTeamCode(team.getTeamCode());
            row.setTeamName(team.getTeamName());
            row.setWorkshop(team.getWorkshop());
            row.setProcessCodes(team.getProcessCodes());
            row.setLeaderName(team.getLeaderName());
            return row;
        }).collect(Collectors.toList());

        TeamPlanCalendarVO vo = new TeamPlanCalendarVO();
        vo.setDates(dates);
        vo.setTeams(rows);
        vo.setCells(cells);
        return vo;
    }

    @Override
    public PageResult<TeamPlanAssignVO> dayAssignments(long page, long size, Long teamId, LocalDate workDate) {
        if (workDate == null) {
            throw new BizException("请选择日期");
        }
        String tenantId = AuthContext.tenantId();
        IPage<TeamPlanAssign> p = assignMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<TeamPlanAssign>lambdaQuery()
                        .eq(TeamPlanAssign::getTenantId, tenantId)
                        .eq(TeamPlanAssign::getWorkDate, workDate)
                        .eq(teamId != null, TeamPlanAssign::getTeamId, teamId)
                        .orderByAsc(TeamPlanAssign::getTeamId)
                        .orderByAsc(TeamPlanAssign::getScheduleId)
                        .orderByAsc(TeamPlanAssign::getId));
        List<TeamPlanAssignVO> rows = p.getRecords().stream().map(TeamPlanServiceImpl::toAssignVO)
                .collect(Collectors.toList());
        fillRefs(tenantId, rows);
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<TeamPlanTeamViewVO> teamView(long page, long size, Long teamId,
                                                   LocalDate startDate, LocalDate endDate,
                                                   String scheduleNo, String product) {
        String tenantId = AuthContext.tenantId();
        LocalDate start = startDate != null ? startDate : LocalDate.now();
        LocalDate end = endDate != null ? endDate : start.plusDays(13);
        if (end.isBefore(start)) {
            throw new BizException("结束日期不能早于开始日期");
        }
        if (end.toEpochDay() - start.toEpochDay() + 1 > MAX_CALENDAR_DAYS) {
            throw new BizException("日期范围不能超过 " + MAX_CALENDAR_DAYS + " 天");
        }
        List<TeamPlanAssign> assigns = assignMapper.selectList(Wrappers.<TeamPlanAssign>lambdaQuery()
                .eq(TeamPlanAssign::getTenantId, tenantId)
                .eq(teamId != null, TeamPlanAssign::getTeamId, teamId)
                .ge(TeamPlanAssign::getWorkDate, start)
                .le(TeamPlanAssign::getWorkDate, end)
                .orderByAsc(TeamPlanAssign::getTeamId)
                .orderByAsc(TeamPlanAssign::getScheduleId)
                .orderByAsc(TeamPlanAssign::getScheduleItemId)
                .orderByAsc(TeamPlanAssign::getWorkDate));
        if (assigns.isEmpty()) {
            return PageResult.of(new ArrayList<>(), 0, Math.max(page, 1), Math.max(size, 1));
        }

        // 先按「明细行」聚合颜色尺码维度，再按「生产单」合并为列表行
        Map<String, TeamPlanTeamViewItemVO> itemGrouped = new LinkedHashMap<>();
        Set<Long> itemIds = new HashSet<>();
        for (TeamPlanAssign assign : assigns) {
            String key = assign.getTeamId() + "|" + assign.getScheduleItemId();
            TeamPlanTeamViewItemVO itemRow = itemGrouped.computeIfAbsent(key, k -> {
                TeamPlanTeamViewItemVO vo = new TeamPlanTeamViewItemVO();
                vo.setTeamId(assign.getTeamId());
                vo.setTeamName(assign.getTeamName());
                vo.setScheduleId(assign.getScheduleId());
                vo.setScheduleItemId(assign.getScheduleItemId());
                vo.setProductNumber(assign.getProductNumber());
                vo.setColorName(assign.getColorName());
                vo.setSizeCode(assign.getSizeCode());
                vo.setDailyQty(new LinkedHashMap<>());
                vo.setAssignments(new ArrayList<>());
                vo.setTotalQty(BigDecimal.ZERO);
                return vo;
            });
            BigDecimal qty = nvl(assign.getAssignedQty());
            TeamPlanAssignVO assignVO = toAssignVO(assign);
            itemRow.getAssignments().add(assignVO);
            if (assign.getWorkDate() != null) {
                itemRow.getDailyQty().merge(assign.getWorkDate().toString(), qty, BigDecimal::add);
            }
            itemRow.setTotalQty(itemRow.getTotalQty().add(qty));
            if (assign.getScheduleItemId() != null) {
                itemIds.add(assign.getScheduleItemId());
            }
        }

        Map<Long, PsScheduleItem> items = scheduleItemMapper.selectBatchIds(itemIds).stream()
                .collect(Collectors.toMap(PsScheduleItem::getId, item -> item, (a, b) -> a));
        Set<Long> scheduleIds = assigns.stream().map(TeamPlanAssign::getScheduleId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
        items.values().forEach(item -> {
            if (item.getScheduleId() != null) {
                scheduleIds.add(item.getScheduleId());
            }
        });
        Map<Long, PsSchedule> schedules = scheduleIds.isEmpty() ? Map.of()
                : scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                        .eq(PsSchedule::getTenantId, tenantId)
                        .in(PsSchedule::getId, scheduleIds))
                        .stream().collect(Collectors.toMap(PsSchedule::getId, s -> s, (a, b) -> a));

        Map<String, TeamPlanTeamViewVO> grouped = new LinkedHashMap<>();
        for (TeamPlanTeamViewItemVO itemRow : itemGrouped.values()) {
            PsScheduleItem item = items.get(itemRow.getScheduleItemId());
            if (item != null) {
                itemRow.setProductNumber(item.getProductNumber());
                itemRow.setProductName(item.getProductName());
                itemRow.setColorName(item.getColorName());
                itemRow.setSizeCode(item.getSizeCode());
                itemRow.setPlanQty(nvl(item.getScheduleQty()));
            }
            PsSchedule schedule = schedules.get(itemRow.getScheduleId());
            if (schedule != null) {
                itemRow.setDeliveryDate(schedule.getDeliveryDate());
            }
            List<TeamPlanAssignVO> itemAssigns = itemRow.getAssignments().stream()
                    .sorted((a, b) -> String.valueOf(a.getWorkDate()).compareTo(String.valueOf(b.getWorkDate())))
                    .collect(Collectors.toList());
            itemRow.setAssignments(itemAssigns);
            fillRefs(tenantId, itemAssigns);

            String key = itemRow.getTeamId() + "|" + itemRow.getScheduleId();
            TeamPlanTeamViewVO row = grouped.computeIfAbsent(key, k -> {
                TeamPlanTeamViewVO vo = new TeamPlanTeamViewVO();
                vo.setTeamId(itemRow.getTeamId());
                vo.setTeamName(itemRow.getTeamName());
                vo.setScheduleId(itemRow.getScheduleId());
                vo.setProductNumber(itemRow.getProductNumber());
                vo.setProductName(itemRow.getProductName());
                vo.setDailyQty(new LinkedHashMap<>());
                vo.setItems(new ArrayList<>());
                vo.setAssignments(new ArrayList<>());
                vo.setTotalQty(BigDecimal.ZERO);
                vo.setPlanQty(BigDecimal.ZERO);
                return vo;
            });
            row.getItems().add(itemRow);
            row.getAssignments().addAll(itemAssigns);
            row.setPlanQty(row.getPlanQty().add(nvl(itemRow.getPlanQty())));
            row.setTotalQty(row.getTotalQty().add(nvl(itemRow.getTotalQty())));
            itemRow.getDailyQty().forEach((date, qty) -> row.getDailyQty().merge(date, qty, BigDecimal::add));
            if (schedule != null) {
                row.setScheduleNo(schedule.getScheduleNo());
                row.setDeliveryDate(schedule.getDeliveryDate());
            }
        }
        List<TeamPlanTeamViewVO> result = new ArrayList<>(grouped.values());
        String scheduleKeyword = blankToNull(scheduleNo);
        String productKeyword = blankToNull(product);
        if (scheduleKeyword != null || productKeyword != null) {
            result = result.stream().filter(row ->
                            (scheduleKeyword == null || StrUtil.contains(row.getScheduleNo(), scheduleKeyword))
                                    && (productKeyword == null
                                    || StrUtil.contains(row.getProductName(), productKeyword)
                                    || StrUtil.contains(row.getProductNumber(), productKeyword)))
                    .collect(Collectors.toList());
        }
        long current = Math.max(page, 1);
        long pageSize = Math.max(size, 1);
        long total = result.size();
        int from = (int) Math.min((current - 1) * pageSize, total);
        int to = (int) Math.min(from + pageSize, total);
        return PageResult.of(new ArrayList<>(result.subList(from, to)), total, current, pageSize);
    }

    @Override
    public List<TeamPlanScheduleItemVO> assignableItems(String keyword, Long teamId) {
        String tenantId = AuthContext.tenantId();
        List<TeamPlanScheduleItemVO> items = itemMapper.selectAssignableItems(
                tenantId, blankToNull(keyword), MAX_ITEMS);
        if (items.isEmpty()) {
            return items;
        }
        Map<Long, BigDecimal> assignedMap = assignedQtyByItem(tenantId,
                items.stream().map(TeamPlanScheduleItemVO::getScheduleItemId).collect(Collectors.toList()), teamId);
        for (TeamPlanScheduleItemVO item : items) {
            BigDecimal planQty = nvl(item.getScheduleQty());
            BigDecimal assigned = assignedMap.getOrDefault(item.getScheduleItemId(), BigDecimal.ZERO);
            item.setAssignedQty(assigned);
            item.setAvailableQty(planQty.subtract(assigned).max(BigDecimal.ZERO));
        }
        return items;
    }

    @Override
    public PageResult<TeamPlanBatchVO> batches(long page, long size, String keyword, Long teamId,
                                               LocalDate startDate, LocalDate endDate) {
        String tenantId = AuthContext.tenantId();
        IPage<TeamPlanBatch> p = batchMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<TeamPlanBatch>lambdaQuery()
                        .eq(TeamPlanBatch::getTenantId, tenantId)
                        .eq(teamId != null, TeamPlanBatch::getTeamId, teamId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(TeamPlanBatch::getBatchNo, keyword)
                                .or().like(TeamPlanBatch::getTeamName, keyword)
                                .or().like(TeamPlanBatch::getRemark, keyword))
                        .le(endDate != null, TeamPlanBatch::getStartDate, endDate)
                        .ge(startDate != null, TeamPlanBatch::getEndDate, startDate)
                        .orderByDesc(TeamPlanBatch::getAssignedTime)
                        .orderByDesc(TeamPlanBatch::getId));
        List<TeamPlanBatchVO> rows = p.getRecords().stream().map(TeamPlanServiceImpl::toBatchVO)
                .collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public TeamPlanBatchVO batchDetail(Long id) {
        String tenantId = AuthContext.tenantId();
        TeamPlanBatch batch = requireBatch(tenantId, id);
        TeamPlanBatchVO vo = toBatchVO(batch);
        List<TeamPlanAssignVO> lines = assignMapper.selectList(Wrappers.<TeamPlanAssign>lambdaQuery()
                        .eq(TeamPlanAssign::getTenantId, tenantId)
                        .eq(TeamPlanAssign::getBatchId, id)
                        .orderByAsc(TeamPlanAssign::getWorkDate)
                        .orderByAsc(TeamPlanAssign::getScheduleId)
                        .orderByAsc(TeamPlanAssign::getId))
                .stream().map(TeamPlanServiceImpl::toAssignVO).collect(Collectors.toList());
        fillRefs(tenantId, lines);
        vo.setLines(lines);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createBatch(TeamPlanBatchSaveReq req) {
        String tenantId = AuthContext.tenantId();
        ProductionTeam team = teamMapper.selectById(req.getTeamId());
        if (team == null || !tenantId.equals(team.getTenantId())) {
            throw new BizException("班组不存在");
        }
        if ("DISABLED".equals(team.getStatus())) {
            throw new BizException("班组已停用，不能分配任务");
        }
        LocalDate start = req.getStartDate();
        LocalDate end = req.getEndDate();
        if (start == null || end == null || end.isBefore(start)) {
            throw new BizException("分配日期范围不正确");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BizException("分配日期不能早于今天");
        }
        if (req.getLines() == null || req.getLines().isEmpty()) {
            throw new BizException("请至少选择一个颜色尺码明细");
        }
        String mode = StrUtil.blankToDefault(req.getAssignMode(), TeamPlanConstants.MODE_MANUAL);
        if (!TeamPlanConstants.MODE_AUTO.equals(mode) && !TeamPlanConstants.MODE_MANUAL.equals(mode)) {
            throw new BizException("分配方式不正确");
        }

        // 先整体校验，避免部分写入
        List<PreparedLine> prepared = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        BigDecimal totalQty = BigDecimal.ZERO;
        for (TeamPlanBatchSaveReq.Line line : req.getLines()) {
            PsScheduleItem item = scheduleItemMapper.selectById(line.getScheduleItemId());
            if (item == null || !tenantId.equals(item.getTenantId())) {
                throw new BizException("排产明细行不存在");
            }
            Map<LocalDate, BigDecimal> qtyByDate = new LinkedHashMap<>();
            BigDecimal lineTotal = BigDecimal.ZERO;
            for (Map.Entry<String, BigDecimal> entry : line.getQtyByDate().entrySet()) {
                LocalDate date;
                try {
                    date = LocalDate.parse(entry.getKey());
                } catch (DateTimeParseException e) {
                    throw new BizException("分配日期格式不正确");
                }
                if (date.isBefore(start) || date.isAfter(end)) {
                    throw new BizException("分配日期必须在所选范围内");
                }
                BigDecimal qty = entry.getValue();
                if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                String key = item.getId() + "|" + date;
                if (!seenKeys.add(key)) {
                    throw new BizException("同一明细行同一天不能重复分配");
                }
                qtyByDate.put(date, qty);
                lineTotal = lineTotal.add(qty);
            }
            if (qtyByDate.isEmpty()) {
                continue;
            }
            BigDecimal planQty = nvl(item.getScheduleQty());
            BigDecimal existing = assignedQtyByItem(tenantId, List.of(item.getId()), team.getId())
                    .getOrDefault(item.getId(), BigDecimal.ZERO);
            if (existing.add(lineTotal).compareTo(planQty) > 0) {
                throw new BizException("「" + defaultStr(item.getColorName()) + "/" + defaultStr(item.getSizeCode())
                        + "」该班组可分配余量不足，当前剩余 "
                        + planQty.subtract(existing).stripTrailingZeros().toPlainString());
            }
            prepared.add(new PreparedLine(item, qtyByDate, lineTotal));
            totalQty = totalQty.add(lineTotal);
        }
        if (prepared.isEmpty()) {
            throw new BizException("请至少填写一天的分配数量");
        }

        // 批次起止只取实际有分配数量的日期，避免日历列出现大量空白日期
        Set<LocalDate> qtyDates = prepared.stream()
                .flatMap(line -> line.qtyByDate.keySet().stream())
                .collect(Collectors.toCollection(HashSet::new));
        LocalDate actualStart = qtyDates.stream().min(LocalDate::compareTo).orElse(start);
        LocalDate actualEnd = qtyDates.stream().max(LocalDate::compareTo).orElse(end);

        LoginUser user = AuthContext.require();
        String operator = StrUtil.blankToDefault(user.getRealName(), user.getUsername());
        LocalDateTime now = LocalDateTime.now();
        TeamPlanBatch batch = new TeamPlanBatch();
        batch.setTenantId(tenantId);
        batch.setBatchNo(generateBatchNo(now));
        batch.setTeamId(team.getId());
        batch.setTeamName(team.getTeamName());
        batch.setStartDate(actualStart);
        batch.setEndDate(actualEnd);
        batch.setAssignMode(mode);
        batch.setItemCount(prepared.size());
        batch.setTotalQty(totalQty);
        batch.setAssignedBy(operator);
        batch.setAssignedTime(now);
        batch.setRemark(blankToNull(req.getRemark()));
        batchMapper.insert(batch);

        for (PreparedLine preparedLine : prepared) {
            PsScheduleItem item = preparedLine.item;
            for (Map.Entry<LocalDate, BigDecimal> entry : preparedLine.qtyByDate.entrySet()) {
                // 同一明细行 + 同一班组 + 同一天已分配过则累加（前提是同一个生产任务单）
                TeamPlanAssign exists = assignMapper.selectOne(Wrappers.<TeamPlanAssign>lambdaQuery()
                        .eq(TeamPlanAssign::getTenantId, tenantId)
                        .eq(TeamPlanAssign::getScheduleItemId, item.getId())
                        .eq(TeamPlanAssign::getTeamId, team.getId())
                        .eq(TeamPlanAssign::getWorkDate, entry.getKey())
                        .last("LIMIT 1"));
                if (exists != null) {
                    exists.setAssignedQty(nvl(exists.getAssignedQty()).add(entry.getValue()));
                    exists.setAssignedBy(operator);
                    exists.setAssignedTime(now);
                    exists.setBatchId(batch.getId());
                    exists.setBatchNo(batch.getBatchNo());
                    assignMapper.updateById(exists);
                    continue;
                }
                TeamPlanAssign assign = new TeamPlanAssign();
                assign.setTenantId(tenantId);
                assign.setBatchId(batch.getId());
                assign.setBatchNo(batch.getBatchNo());
                assign.setScheduleId(item.getScheduleId());
                assign.setScheduleItemId(item.getId());
                assign.setProductNumber(item.getProductNumber());
                assign.setColorName(item.getColorName());
                assign.setSizeCode(item.getSizeCode());
                assign.setTeamId(team.getId());
                assign.setTeamName(team.getTeamName());
                assign.setWorkDate(entry.getKey());
                assign.setAssignedQty(entry.getValue());
                assign.setAssignedBy(operator);
                assign.setAssignedTime(now);
                assignMapper.insert(assign);
            }
        }

        // 自动触发生产任务下发消息通知给班组
        try {
            MessageTarget target = MessageTarget.toTeam(team.getId(), team.getTeamName());
            BizMessageDTO msg = BizMessageDTO.builder()
                    .bizType(getBizType())
                    .bizId(String.valueOf(batch.getId()))
                    .title("生产任务下发通知")
                    .content(String.format("【%s】收到新生产任务分配，批次号：%s，共 %s 件（%s ~ %s），请及时开工。",
                            team.getTeamName(), batch.getBatchNo(), batch.getTotalQty(), batch.getStartDate(), batch.getEndDate()))
                    .routePath(String.format("/app/production/team-plan?batchNo=%s", batch.getBatchNo()))
                    .build();
            sendBizMessage(target, msg);
        } catch (Exception e) {
            log.error("[TeamPlan] 发送生产任务下发消息失败: batchNo={}", batch.getBatchNo(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(Long id) {
        String tenantId = AuthContext.tenantId();
        requireBatch(tenantId, id);
        assignMapper.delete(Wrappers.<TeamPlanAssign>lambdaQuery()
                .eq(TeamPlanAssign::getTenantId, tenantId)
                .eq(TeamPlanAssign::getBatchId, id));
        batchMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAssignment(Long id) {
        if (id == null) {
            throw new BizException("分配记录不存在");
        }
        String tenantId = AuthContext.tenantId();
        TeamPlanAssign assign = assignMapper.selectById(id);
        if (assign == null || !tenantId.equals(assign.getTenantId())) {
            throw new BizException("分配记录不存在");
        }
        assignMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTeamPlan(Long teamId, Long scheduleId) {
        if (teamId == null || scheduleId == null) {
            throw new BizException("参数不完整");
        }
        String tenantId = AuthContext.tenantId();
        assignMapper.delete(Wrappers.<TeamPlanAssign>lambdaQuery()
                .eq(TeamPlanAssign::getTenantId, tenantId)
                .eq(TeamPlanAssign::getTeamId, teamId)
                .eq(TeamPlanAssign::getScheduleId, scheduleId));
    }

    private TeamPlanBatch requireBatch(String tenantId, Long id) {
        TeamPlanBatch batch = batchMapper.selectById(id);
        if (batch == null || !tenantId.equals(batch.getTenantId())) {
            throw new BizException("分配批次不存在");
        }
        return batch;
    }

    private static TeamPlanBatchVO toBatchVO(TeamPlanBatch batch) {
        TeamPlanBatchVO vo = new TeamPlanBatchVO();
        vo.setId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setTeamId(batch.getTeamId());
        vo.setTeamName(batch.getTeamName());
        vo.setStartDate(batch.getStartDate());
        vo.setEndDate(batch.getEndDate());
        vo.setAssignMode(batch.getAssignMode());
        vo.setItemCount(batch.getItemCount());
        vo.setTotalQty(batch.getTotalQty());
        vo.setAssignedBy(batch.getAssignedBy());
        vo.setAssignedTime(batch.getAssignedTime());
        vo.setRemark(batch.getRemark());
        vo.setCreatedTime(batch.getCreatedTime());
        return vo;
    }

    private static TeamPlanAssignVO toAssignVO(TeamPlanAssign assign) {
        TeamPlanAssignVO vo = new TeamPlanAssignVO();
        vo.setId(assign.getId());
        vo.setBatchId(assign.getBatchId());
        vo.setBatchNo(assign.getBatchNo());
        vo.setScheduleId(assign.getScheduleId());
        vo.setScheduleItemId(assign.getScheduleItemId());
        vo.setProductNumber(assign.getProductNumber());
        vo.setColorName(assign.getColorName());
        vo.setSizeCode(assign.getSizeCode());
        vo.setTeamId(assign.getTeamId());
        vo.setTeamName(assign.getTeamName());
        vo.setWorkDate(assign.getWorkDate());
        vo.setAssignedQty(assign.getAssignedQty());
        vo.setAssignedBy(assign.getAssignedBy());
        vo.setAssignedTime(assign.getAssignedTime());
        return vo;
    }

    /** 批量补齐排产单号与商品名称，避免逐行查询 */
    private void fillRefs(String tenantId, List<TeamPlanAssignVO> rows) {
        if (rows.isEmpty()) {
            return;
        }
        Set<Long> itemIds = rows.stream().map(TeamPlanAssignVO::getScheduleItemId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PsScheduleItem> items = itemIds.isEmpty() ? Map.of()
                : scheduleItemMapper.selectBatchIds(itemIds).stream()
                        .collect(Collectors.toMap(PsScheduleItem::getId, item -> item, (a, b) -> a));
        Set<Long> scheduleIds = rows.stream().map(TeamPlanAssignVO::getScheduleId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
        items.values().forEach(item -> {
            if (item.getScheduleId() != null) {
                scheduleIds.add(item.getScheduleId());
            }
        });
        Map<Long, String> scheduleNos = scheduleNoMap(tenantId, scheduleIds);
        for (TeamPlanAssignVO row : rows) {
            PsScheduleItem item = items.get(row.getScheduleItemId());
            row.setProductName(item == null ? null : item.getProductName());
            if (row.getScheduleNo() == null) {
                Long scheduleId = row.getScheduleId() != null ? row.getScheduleId()
                        : (item == null ? null : item.getScheduleId());
                row.setScheduleNo(scheduleNos.get(scheduleId));
            }
        }
    }

    private Map<Long, String> scheduleNoMap(String tenantId, Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                        .eq(PsSchedule::getTenantId, tenantId)
                        .in(PsSchedule::getId, ids))
                .stream().collect(Collectors.toMap(PsSchedule::getId, PsSchedule::getScheduleNo, (a, b) -> a));
    }

    private Map<Long, BigDecimal> assignedQtyByItem(String tenantId, Collection<Long> itemIds, Long teamId) {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> result = new HashMap<>();
        assignMapper.selectList(Wrappers.<TeamPlanAssign>lambdaQuery()
                        .eq(TeamPlanAssign::getTenantId, tenantId)
                        .in(TeamPlanAssign::getScheduleItemId, itemIds)
                        .eq(teamId != null, TeamPlanAssign::getTeamId, teamId))
                .forEach(assign -> {
                    if (assign.getScheduleItemId() != null && assign.getAssignedQty() != null) {
                        result.merge(assign.getScheduleItemId(), assign.getAssignedQty(), BigDecimal::add);
                    }
                });
        return result;
    }

    private String generateBatchNo(LocalDateTime now) {
        return "PA" + now.format(BATCH_TIME)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String blankToNull(String value) {
        return StrUtil.isBlank(value) ? null : value.trim();
    }

    private String defaultStr(String value) {
        return StrUtil.blankToDefault(value, "-");
    }

    private static class PreparedLine {
        private final PsScheduleItem item;
        private final Map<LocalDate, BigDecimal> qtyByDate;
        private final BigDecimal total;

        private PreparedLine(PsScheduleItem item, Map<LocalDate, BigDecimal> qtyByDate, BigDecimal total) {
            this.item = item;
            this.qtyByDate = qtyByDate;
            this.total = total;
        }
    }
}
