package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.BillCloseState;
import com.ybb.mes.common.constant.BoardConstants;
import com.ybb.mes.common.enums.BundleStatus;
import com.ybb.mes.common.enums.QcInspectResult;
import com.ybb.mes.common.constant.RiskTag;
import com.ybb.mes.common.enums.WorkSection;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.entity.MdRoutingStep;
import com.ybb.mes.common.routing.mapper.MdRoutingMapper;
import com.ybb.mes.common.routing.mapper.MdRoutingStepMapper;
import com.ybb.mes.tenant.basicdata.model.entity.MoTask;
import com.ybb.mes.tenant.basicdata.model.entity.MoTaskItem;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskItemMapper;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskMapper;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanMapper;
import com.ybb.mes.tenant.production.mapper.CutReportMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMemberMapper;
import com.ybb.mes.tenant.production.mapper.ScheduleOrderMapper;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.entity.CutPlan;
import com.ybb.mes.tenant.production.model.entity.CutReport;
import com.ybb.mes.tenant.production.model.entity.ProductionTeam;
import com.ybb.mes.tenant.production.model.entity.ProductionTeamMember;
import com.ybb.mes.tenant.production.model.entity.PsSchedule;
import com.ybb.mes.tenant.production.model.vo.BossBoardVO;
import com.ybb.mes.tenant.production.model.vo.LeaderBoardVO;
import com.ybb.mes.tenant.production.model.vo.ManagerBoardVO;
import com.ybb.mes.tenant.production.service.BoardService;
import com.ybb.mes.tenant.quality.mapper.QcRecordMapper;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 移动端看板取数：
 * 订单 = mo_task（交期 = 排产交期或任务计划完工日），
 * 进度 = 该订单链路下扎单（cut_plan → cut_bundle）的完工件数占比。
 */
@Service
@RequiredArgsConstructor
public class BoardServiceImpl implements BoardService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;

    private final MoTaskMapper taskMapper;
    private final MoTaskItemMapper taskItemMapper;
    private final ScheduleOrderMapper scheduleMapper;
    private final CutPlanMapper cutPlanMapper;
    private final CutBundleMapper bundleMapper;
    private final CutReportMapper reportMapper;
    private final QcRecordMapper qcRecordMapper;
    private final ProductionTeamMapper teamMapper;
    private final ProductionTeamMemberMapper teamMemberMapper;
    private final MdRoutingMapper routingMapper;
    private final MdRoutingStepMapper routingStepMapper;

    @Override
    public ManagerBoardVO managerBoard() {
        String tenantId = AuthContext.tenantId();
        LocalDate today = LocalDate.now();
        List<OrderAgg> orders = loadOrders(tenantId);

        ManagerBoardVO vo = new ManagerBoardVO();

        // 今日应交 / 已交
        List<OrderAgg> dueToday = orders.stream()
                .filter(o -> o.delivery != null && !o.delivery.isAfter(today))
                .toList();
        long doneToday = dueToday.stream().filter(o -> o.done).count();
        vo.setTodayDueCount((long) dueToday.size());
        vo.setTodayDoneCount(doneToday);

        // 在制订单 / 完成度（按件数加权）
        List<OrderAgg> open = orders.stream().filter(o -> !o.done).toList();
        vo.setOpenOrderCount((long) open.size());
        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal doneQty = BigDecimal.ZERO;
        for (OrderAgg o : orders) {
            totalQty = totalQty.add(o.totalQty);
            doneQty = doneQty.add(o.doneQty);
        }
        vo.setCompletionRate(pct(doneQty, totalQty));

        // 订单压力：未来 7 天需交件数（剩余未完工量），在制量作为副信息
        List<CutBundle> active = bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getTenantId, tenantId)
                .in(CutBundle::getStatus, BundleStatus.WAIT_ISSUE.code(), BundleStatus.ISSUED.code(), BundleStatus.IN_PROGRESS.code()));
        vo.setInProductionQty(active.stream()
                .map(CutBundle::getQty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        List<OrderAgg> dueNext7 = open.stream()
                .filter(o -> o.delivery != null && !o.delivery.isBefore(today) && !o.delivery.isAfter(today.plusDays(BoardConstants.DELIVERY_RISK_DAYS)))
                .toList();
        vo.setDueNext7Count((long) dueNext7.size());
        vo.setDueNext7Qty(dueNext7.stream()
                .map(o -> o.totalQty.subtract(o.doneQty).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 未排产订单（无排产单的任务）
        List<MoTask> allTasks = taskMapper.selectList(Wrappers.<MoTask>lambdaQuery()
                .eq(MoTask::getTenantId, tenantId));
        Set<Long> scheduledTaskIds = scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                        .eq(PsSchedule::getTenantId, tenantId))
                .stream()
                .map(PsSchedule::getTaskId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<MoTask> unscheduled = allTasks.stream()
                .filter(t -> t.getId() == null || !scheduledTaskIds.contains(t.getId()))
                .filter(t -> !BillCloseState.CLOSED.equals(t.getBillCloseState()))
                .toList();
        vo.setUnscheduledCount((long) unscheduled.size());
        vo.setUnscheduledNearestDelivery(unscheduled.stream()
                .map(MoTask::getPlanEndDate)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .map(d -> d.format(DAY))
                .orElse(null));

        // 交付风险明细：只列有风险的（逾期/紧急/关注 = 交期 7 天内或已过期），按交期升序
        Comparator<OrderAgg> byDelivery = Comparator.comparing(o -> o.delivery == null ? LocalDate.MAX : o.delivery);
        vo.setRiskList(open.stream()
                .filter(o -> o.delivery != null && !o.delivery.isAfter(today.plusDays(BoardConstants.DELIVERY_RISK_DAYS)))
                .sorted(byDelivery)
                .map(o -> toRisk(o, today))
                .toList());

        // 全部在制订单（下钻清单）
        vo.setOrderList(open.stream()
                .sorted(byDelivery)
                .map(o -> toRisk(o, today))
                .toList());

        // 各工段在制扎数
        vo.setStageWipList(stageWip(active));
        return vo;
    }

    @Override
    public BossBoardVO bossBoard() {
        String tenantId = AuthContext.tenantId();
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        List<OrderAgg> orders = loadOrders(tenantId);

        BossBoardVO vo = new BossBoardVO();

        // 本月应交 / 已交 / 准时交付率
        List<OrderAgg> dueThisMonth = orders.stream()
                .filter(o -> o.delivery != null && !o.delivery.isBefore(monthStart) && !o.delivery.isAfter(today))
                .toList();
        List<OrderAgg> doneThisMonth = dueThisMonth.stream().filter(o -> o.done).toList();
        long onTime = doneThisMonth.stream()
                .filter(o -> o.lastFinishedTime == null
                        || !o.lastFinishedTime.toLocalDate().isAfter(o.delivery))
                .count();
        vo.setMonthDueCount((long) dueThisMonth.size());
        vo.setMonthDoneCount((long) doneThisMonth.size());
        vo.setOnTimeRate(doneThisMonth.isEmpty() ? null : pct(BigDecimal.valueOf(onTime), BigDecimal.valueOf(doneThisMonth.size())));

        // 在手订单 / 延误
        List<OrderAgg> open = orders.stream().filter(o -> !o.done).toList();
        vo.setOpenOrderCount((long) open.size());
        vo.setDelayedCount(open.stream()
                .filter(o -> o.delivery != null && o.delivery.isBefore(today))
                .count());
        vo.setRiskCount(open.stream()
                .filter(o -> o.delivery != null && !o.delivery.isAfter(today.plusDays(BoardConstants.BOSS_RISK_DAYS)))
                .count());

        // 今日产出件数
        List<CutReport> reports = reportMapper.selectList(Wrappers.<CutReport>lambdaQuery()
                .eq(CutReport::getTenantId, tenantId)
                .ge(CutReport::getReportTime, today.atStartOfDay()));
        vo.setTodayOutputQty(reports.stream()
                .map(CutReport::getTotalQty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 质量合格率（质检结论 PASS 占已出结论比例）
        List<QcRecord> qcRecords = qcRecordMapper.selectList(Wrappers.<QcRecord>lambdaQuery()
                .eq(QcRecord::getTenantId, tenantId));
        long judged = qcRecords.stream()
                .filter(r -> r.getInspectResult() != null && !QcInspectResult.PENDING.is(r.getInspectResult()))
                .count();
        long passed = qcRecords.stream()
                .filter(r -> QcInspectResult.PASS.is(r.getInspectResult()))
                .count();
        vo.setQualityRate(judged == 0 ? null : pct(BigDecimal.valueOf(passed), BigDecimal.valueOf(judged)));

        // 延误风险明细（3 天内到期 + 已逾期）
        vo.setRiskList(open.stream()
                .filter(o -> o.delivery != null && !o.delivery.isAfter(today.plusDays(BoardConstants.BOSS_RISK_DAYS)))
                .sorted(Comparator.comparing(o -> o.delivery))
                .map(o -> toBossRisk(o, today))
                .toList());
        return vo;
    }

    @Override
    public LeaderBoardVO leaderBoard() {
        String tenantId = AuthContext.tenantId();
        LoginUser user = AuthContext.get();
        Long userId = user != null ? user.getUserId() : null;

        LeaderBoardVO vo = new LeaderBoardVO();

        // 我带的工段/班组：班组负责人，或班组成员中被标为组长
        Set<Long> teamIds = new HashSet<>();
        String teamName = null;
        if (userId != null) {
            List<ProductionTeam> leading = teamMapper.selectList(Wrappers.<ProductionTeam>lambdaQuery()
                    .eq(ProductionTeam::getTenantId, tenantId)
                    .eq(ProductionTeam::getLeaderId, userId));
            for (ProductionTeam t : leading) {
                teamIds.add(t.getId());
                if (teamName == null) {
                    teamName = t.getTeamName();
                }
            }
            List<ProductionTeamMember> asLeader = teamMemberMapper.selectList(Wrappers.<ProductionTeamMember>lambdaQuery()
                    .eq(ProductionTeamMember::getTenantId, tenantId)
                    .eq(ProductionTeamMember::getUserId, userId)
                    .eq(ProductionTeamMember::getIsLeader, 1));
            for (ProductionTeamMember m : asLeader) {
                if (teamIds.add(m.getTeamId()) && teamName == null) {
                    ProductionTeam t = teamMapper.selectById(m.getTeamId());
                    if (t != null) {
                        teamName = t.getTeamName();
                    }
                }
            }
        }
        vo.setTeamName(teamName);

        // 本工段下发任务（挂在本班组的扎单）
        List<CutBundle> tasks;
        if (teamIds.isEmpty()) {
            tasks = List.of();
        } else {
            tasks = bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                    .eq(CutBundle::getTenantId, tenantId)
                    .in(CutBundle::getTeamId, teamIds)
                    .orderByAsc(CutBundle::getStatus)
                    .orderByDesc(CutBundle::getId));
        }
        long finished = tasks.stream().filter(b -> BundleStatus.FINISHED.is(b.getStatus())).count();
        vo.setIssuedCount((long) tasks.size());
        vo.setFinishedCount(finished);
        vo.setCompletionRate(tasks.isEmpty() ? 0
                : pct(BigDecimal.valueOf(finished), BigDecimal.valueOf(tasks.size())));
        vo.setInProductionQty(tasks.stream()
                .filter(b -> !BundleStatus.FINISHED.is(b.getStatus()))
                .map(CutBundle::getQty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 任务明细：已报工序数 / 工艺总工序数
        Set<String> bundleNos = tasks.stream()
                .map(CutBundle::getBundleNo)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        Map<String, Integer> doneStepsMap = new HashMap<>();
        if (!bundleNos.isEmpty()) {
            List<CutReport> reports = reportMapper.selectList(Wrappers.<CutReport>lambdaQuery()
                    .eq(CutReport::getTenantId, tenantId)
                    .in(CutReport::getBundleNo, bundleNos));
            for (CutReport r : reports) {
                String key = r.getBundleNo() + "|" + r.getStepCode();
                doneStepsMap.merge(key, 1, (a, b) -> a);
            }
        }
        Map<String, Integer> totalStepsMap = totalStepsByProduct(tenantId, tasks.stream()
                .map(CutBundle::getProductNumber)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet()));

        Map<String, Integer> doneByBundle = new HashMap<>();
        for (Map.Entry<String, Integer> e : doneStepsMap.entrySet()) {
            String bundleNo = e.getKey().split("\\|")[0];
            doneByBundle.merge(bundleNo, 1, Integer::sum);
        }

        List<LeaderBoardVO.TaskItem> items = new ArrayList<>();
        for (CutBundle b : tasks) {
            LeaderBoardVO.TaskItem item = new LeaderBoardVO.TaskItem();
            item.setBundleNo(b.getBundleNo());
            item.setCutPlanNo(b.getCutPlanNo());
            item.setProductName(b.getProductName());
            item.setStepName(StrUtil.blankToDefault(b.getCurrentStepName(),
                    BundleStatus.FINISHED.is(b.getStatus()) ? "已完工" : "待开工"));
            item.setQty(b.getQty());
            item.setDoneSteps(doneByBundle.getOrDefault(b.getBundleNo(), 0));
            item.setTotalSteps(totalStepsMap.getOrDefault(b.getProductNumber(), null));
            item.setStatus(b.getStatus());
            items.add(item);
        }
        vo.setTaskList(items);
        return vo;
    }

    // ---------- 订单聚合 ----------

    private List<OrderAgg> loadOrders(String tenantId) {
        List<MoTask> tasks = taskMapper.selectList(Wrappers.<MoTask>lambdaQuery()
                .eq(MoTask::getTenantId, tenantId));
        if (tasks.isEmpty()) {
            return List.of();
        }
        List<PsSchedule> schedules = scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getTenantId, tenantId));

        // 订单号 → 裁剪计划号 集合（经排产单关联）
        Map<String, List<String>> planNosByBillNo = new HashMap<>();
        Map<String, LocalDate> deliveryByBillNo = new HashMap<>();
        for (PsSchedule s : schedules) {
            if (StrUtil.isNotBlank(s.getTaskBillNo()) && StrUtil.isNotBlank(s.getScheduleNo())) {
                planNosByBillNo.computeIfAbsent(s.getTaskBillNo(), k -> new ArrayList<>()).add(s.getScheduleNo());
            }
            if (StrUtil.isNotBlank(s.getTaskBillNo()) && s.getDeliveryDate() != null) {
                deliveryByBillNo.merge(s.getTaskBillNo(), s.getDeliveryDate(), (a, b) -> a.isBefore(b) ? a : b);
            }
        }
        List<String> allScheduleNos = schedules.stream()
                .map(PsSchedule::getScheduleNo)
                .filter(StrUtil::isNotBlank)
                .toList();
        Map<String, List<String>> cutPlanNosByScheduleNo = new HashMap<>();
        if (!allScheduleNos.isEmpty()) {
            cutPlanMapper.selectList(Wrappers.<CutPlan>lambdaQuery()
                            .eq(CutPlan::getTenantId, tenantId)
                            .in(CutPlan::getScheduleNo, allScheduleNos))
                    .forEach(p -> {
                        if (StrUtil.isNotBlank(p.getScheduleNo()) && StrUtil.isNotBlank(p.getCutPlanNo())) {
                            cutPlanNosByScheduleNo.computeIfAbsent(p.getScheduleNo(), k -> new ArrayList<>()).add(p.getCutPlanNo());
                        }
                    });
        }
        List<String> allCutPlanNos = cutPlanNosByScheduleNo.values().stream()
                .flatMap(List::stream)
                .distinct()
                .toList();
        Map<String, List<CutBundle>> bundlesByPlanNo = new HashMap<>();
        if (!allCutPlanNos.isEmpty()) {
            bundlesByPlanNo = bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                            .eq(CutBundle::getTenantId, tenantId)
                            .in(CutBundle::getCutPlanNo, allCutPlanNos))
                    .stream()
                    .filter(b -> StrUtil.isNotBlank(b.getCutPlanNo()))
                    .collect(Collectors.groupingBy(CutBundle::getCutPlanNo));
        }

        List<OrderAgg> result = new ArrayList<>();
        for (MoTask task : tasks) {
            OrderAgg agg = new OrderAgg();
            agg.billNo = task.getBillNo();
            agg.delivery = deliveryByBillNo.getOrDefault(task.getBillNo(), task.getPlanEndDate());
            agg.totalQty = BigDecimal.ZERO;
            agg.doneQty = BigDecimal.ZERO;

            // 订单链路下的扎单
            List<CutBundle> bundles = new ArrayList<>();
            for (String scheduleNo : planNosByBillNo.getOrDefault(task.getBillNo(), List.of())) {
                for (String planNo : cutPlanNosByScheduleNo.getOrDefault(scheduleNo, List.of())) {
                    bundles.addAll(bundlesByPlanNo.getOrDefault(planNo, List.of()));
                }
            }
            for (CutBundle b : bundles) {
                if (b.getQty() != null) {
                    agg.totalQty = agg.totalQty.add(b.getQty());
                    if (BundleStatus.FINISHED.is(b.getStatus())) {
                        agg.doneQty = agg.doneQty.add(b.getQty());
                        if (b.getFinishedTime() != null
                                && (agg.lastFinishedTime == null || b.getFinishedTime().isAfter(agg.lastFinishedTime))) {
                            agg.lastFinishedTime = b.getFinishedTime();
                        }
                    }
                }
            }
            // 无扎单时退回任务单计划量
            if (agg.totalQty.compareTo(BigDecimal.ZERO) == 0) {
                agg.totalQty = taskItemMapper.selectList(Wrappers.<MoTaskItem>lambdaQuery()
                                .eq(MoTaskItem::getTenantId, tenantId)
                                .eq(MoTaskItem::getTaskId, task.getId()))
                        .stream()
                        .map(MoTaskItem::getPlanQty)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            }
            agg.productName = bundles.stream()
                    .map(CutBundle::getProductName)
                    .filter(StrUtil::isNotBlank)
                    .findFirst()
                    .orElse(task.getBillNo());
            agg.done = agg.totalQty.compareTo(BigDecimal.ZERO) > 0
                    && agg.doneQty.compareTo(agg.totalQty) >= 0;
            if (StrUtil.isBlank(agg.productName)) {
                agg.productName = task.getBillNo();
            }
            result.add(agg);
        }
        return result;
    }

    private ManagerBoardVO.RiskItem toRisk(OrderAgg o, LocalDate today) {
        ManagerBoardVO.RiskItem item = new ManagerBoardVO.RiskItem();
        item.setBillNo(o.billNo);
        item.setProductName(o.productName);
        item.setDelivery(o.delivery == null ? null : o.delivery.format(DAY));
        item.setProgress(pct(o.doneQty, o.totalQty));
        item.setRiskTag(riskTag(o.delivery, today));
        return item;
    }

    private BossBoardVO.RiskItem toBossRisk(OrderAgg o, LocalDate today) {
        BossBoardVO.RiskItem item = new BossBoardVO.RiskItem();
        item.setBillNo(o.billNo);
        item.setProductName(o.productName);
        item.setDelivery(o.delivery == null ? null : o.delivery.format(DAY));
        item.setProgress(pct(o.doneQty, o.totalQty));
        item.setRiskTag(riskTag(o.delivery, today));
        return item;
    }

    private String riskTag(LocalDate delivery, LocalDate today) {
        if (delivery == null) {
            return RiskTag.NORMAL;
        }
        if (delivery.isBefore(today)) {
            return RiskTag.OVERDUE;
        }
        if (!delivery.isAfter(today.plusDays(BoardConstants.RISK_URGENT_DAYS))) {
            return RiskTag.URGENT;
        }
        if (!delivery.isAfter(today.plusDays(BoardConstants.DELIVERY_RISK_DAYS))) {
            return RiskTag.WATCH;
        }
        return RiskTag.NORMAL;
    }

    private List<ManagerBoardVO.StageWip> stageWip(List<CutBundle> active) {
        Map<String, Long> countMap = new LinkedHashMap<>();
        countMap.put(WorkSection.CUT.code(), 0L);
        countMap.put(WorkSection.SEW.code(), 0L);
        countMap.put(WorkSection.PACK.code(), 0L);
        for (CutBundle b : active) {
            String stage = stageOf(b.getCurrentStepCode());
            countMap.merge(stage, 1L, Long::sum);
        }
        Map<String, String> nameMap = Map.of(
                WorkSection.CUT.code(), "裁床",
                WorkSection.SEW.code(), "车缝",
                WorkSection.PACK.code(), "后整");
        List<ManagerBoardVO.StageWip> list = new ArrayList<>();
        countMap.forEach((stage, count) -> {
            ManagerBoardVO.StageWip wip = new ManagerBoardVO.StageWip();
            wip.setStage(stage);
            wip.setStageName(nameMap.get(stage));
            wip.setBundleCount(count);
            list.add(wip);
        });
        return list;
    }

    /** 工序所属工段：CUT-裁床 / SEW-车缝 / PACK-后整（与报工口径一致） */
    private String stageOf(String stepCode) {
        WorkSection section = WorkSection.ofStepCode(stepCode);
        return (section == null ? WorkSection.CUT : section).code();
    }

    private Map<String, Integer> totalStepsByProduct(String tenantId, Set<String> productNumbers) {
        Map<String, Integer> map = new HashMap<>();
        if (productNumbers.isEmpty()) {
            return map;
        }
        List<MdRouting> routings = routingMapper.selectList(Wrappers.<MdRouting>lambdaQuery()
                .eq(MdRouting::getTenantId, tenantId)
                .in(MdRouting::getProductNumber, productNumbers)
                .eq(MdRouting::getStatus, 1)
                .orderByDesc(MdRouting::getId));
        Map<String, Long> routingIdByProduct = new HashMap<>();
        for (MdRouting r : routings) {
            routingIdByProduct.putIfAbsent(r.getProductNumber(), r.getId());
        }
        if (routingIdByProduct.isEmpty()) {
            return map;
        }
        List<MdRoutingStep> steps = routingStepMapper.selectList(Wrappers.<MdRoutingStep>lambdaQuery()
                .eq(MdRoutingStep::getTenantId, tenantId)
                .in(MdRoutingStep::getRoutingId, routingIdByProduct.values().stream().distinct().toList()));
        Map<Long, Long> stepCount = steps.stream()
                .filter(s -> s.getRoutingId() != null)
                .collect(Collectors.groupingBy(MdRoutingStep::getRoutingId, Collectors.counting()));
        routingIdByProduct.forEach((product, routingId) -> {
            Long count = stepCount.get(routingId);
            if (count != null) {
                map.put(product, count.intValue());
            }
        });
        return map;
    }

    private Integer pct(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return part.multiply(BigDecimal.valueOf(BoardConstants.PCT_SCALE))
                .divide(whole, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    /** 订单级聚合 */
    private static class OrderAgg {
        String billNo;
        String productName;
        LocalDate delivery;
        BigDecimal totalQty;
        BigDecimal doneQty;
        boolean done;
        java.time.LocalDateTime lastFinishedTime;
    }
}
