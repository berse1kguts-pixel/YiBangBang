package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.bom.mapper.MdBomMapper;
import com.ybb.mes.common.constant.CutPlanStatus;
import com.ybb.mes.common.constant.ScheduleStatus;
import com.ybb.mes.common.enums.WorkSection;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.entity.MdRoutingStep;
import com.ybb.mes.common.routing.mapper.MdRoutingMapper;
import com.ybb.mes.common.routing.mapper.MdRoutingStepMapper;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.constant.MoTaskAcceptStatus;
import com.ybb.mes.tenant.production.mapper.CutBundleFlowMapper;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanSizeMapper;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.entity.CutBundleFlow;
import com.ybb.mes.tenant.production.model.entity.CutPlan;
import com.ybb.mes.tenant.production.model.entity.CutPlanSize;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskItemMapper;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskMapper;
import com.ybb.mes.tenant.outsource.mapper.OutsourceDispatchMapper;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceScheduleProgressVO;
import com.ybb.mes.tenant.production.mapper.PsScheduleItemMapper;
import com.ybb.mes.tenant.production.mapper.PsScheduleRemarkMapper;
import com.ybb.mes.tenant.production.mapper.ScheduleOrderMapper;
import com.ybb.mes.tenant.production.model.dto.ScheduleItemSaveReq;
import com.ybb.mes.tenant.production.model.dto.ScheduleSaveReq;
import com.ybb.mes.tenant.basicdata.model.entity.MoTask;
import com.ybb.mes.tenant.basicdata.model.entity.MoTaskItem;
import com.ybb.mes.tenant.production.model.entity.PsSchedule;
import com.ybb.mes.tenant.production.model.entity.PsScheduleItem;
import com.ybb.mes.tenant.production.model.entity.PsScheduleRemark;
import com.ybb.mes.tenant.production.model.vo.ScheduleFinishedQtyVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleRemarkVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleSectionProgressVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleItemVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleVO;
import com.ybb.mes.tenant.production.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产排产服务实现
 *
 * <p>排产以已接受的金蝶任务单为来源：一张任务单可分批排产，累计排产数量不得超过任务计划数量。
 * 排产单草稿阶段可调整数量与计划日期，审核后进入生产执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private final ScheduleOrderMapper scheduleMapper;
    private final PsScheduleItemMapper scheduleItemMapper;
    private final PsScheduleRemarkMapper scheduleRemarkMapper;
    private final CutBundleMapper bundleMapper;
    private final MoTaskMapper taskMapper;
    private final MoTaskItemMapper taskItemMapper;
    private final MdBomMapper bomMapper;
    private final MdRoutingMapper routingMapper;
    private final MdRoutingStepMapper routingStepMapper;
    private final CutPlanSizeMapper cutPlanSizeMapper;
    private final CutPlanMapper cutPlanMapper;
    private final CutBundleFlowMapper cutBundleFlowMapper;
    private final OutsourceDispatchMapper outsourceDispatchMapper;

    private static final DateTimeFormatter NO_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 草稿排产单保留天数，超期未处理由定时任务自动作废并释放占用数量 */
    private static final int DRAFT_EXPIRE_DAYS = 7;

    @Override
    public PageResult<ScheduleVO> page(long current, long size, String keyword, String status) {
        String tenantId = AuthContext.tenantId();
        Page<PsSchedule> page = scheduleMapper.selectPage(new Page<>(Math.max(current, 1), Math.max(size, 1)),
                Wrappers.<PsSchedule>lambdaQuery()
                        .eq(PsSchedule::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(status), PsSchedule::getStatus, status)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(PsSchedule::getScheduleNo, keyword)
                                .or().like(PsSchedule::getTaskBillNo, keyword))
                        .orderByDesc(PsSchedule::getId));

        List<PsSchedule> records = page.getRecords();
        List<ScheduleVO> rows = new ArrayList<>();
        if (records.isEmpty()) {
            return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
        }

        List<Long> scheduleIds = records.stream().map(PsSchedule::getId).collect(Collectors.toList());
        List<Long> taskIds = records.stream().map(PsSchedule::getTaskId).distinct().collect(Collectors.toList());

        Map<Long, List<PsScheduleItem>> itemMap = scheduleItemMapper.selectList(
                        Wrappers.<PsScheduleItem>lambdaQuery()
                                .eq(PsScheduleItem::getTenantId, tenantId)
                                .in(PsScheduleItem::getScheduleId, scheduleIds)
                                .orderByAsc(PsScheduleItem::getId))
                .stream().collect(Collectors.groupingBy(PsScheduleItem::getScheduleId));

        Map<Long, BigDecimal> taskQtyMap = new HashMap<>();
        taskItemMapper.selectList(Wrappers.<MoTaskItem>lambdaQuery()
                        .eq(MoTaskItem::getTenantId, tenantId)
                        .in(MoTaskItem::getTaskId, taskIds))
                .forEach(item -> taskQtyMap.merge(item.getTaskId(),
                        item.getPlanQty() == null ? BigDecimal.ZERO : item.getPlanQty(), BigDecimal::add));

        // 成品件数（实时算）：按排产单号批量查询 FINISHED 扎包 qty 之和
        List<String> scheduleNos = records.stream().map(PsSchedule::getScheduleNo)
                .filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        Map<String, BigDecimal> finishedQtyMap = scheduleNos.isEmpty() ? Map.of()
                : bundleMapper.selectFinishedQtyByScheduleNos(tenantId, scheduleNos).stream()
                        .collect(Collectors.toMap(ScheduleFinishedQtyVO::getScheduleNo,
                                ScheduleFinishedQtyVO::getFinishedQty, (a, b) -> a));

        // 委外进度：按排产单号批量汇总委外发出/回收件数，无委外记录的排产单展示"未开启"
        Map<String, OutsourceScheduleProgressVO> outsourceMap = scheduleNos.isEmpty() ? Map.of()
                : outsourceDispatchMapper.selectScheduleProgressByScheduleNos(tenantId, scheduleNos).stream()
                        .collect(Collectors.toMap(OutsourceScheduleProgressVO::getScheduleNo, vo -> vo, (a, b) -> a));

        // 备注条数：一次批量查出本页所有排产单的备注，按 scheduleId 分组计数
        Map<Long, Integer> remarkCountMap = scheduleRemarkMapper.selectList(
                        Wrappers.<PsScheduleRemark>lambdaQuery()
                                .eq(PsScheduleRemark::getTenantId, tenantId)
                                .in(PsScheduleRemark::getScheduleId, scheduleIds))
                .stream().collect(Collectors.groupingBy(PsScheduleRemark::getScheduleId, Collectors.summingInt(e -> 1)));

        // 工段进度：与工段明细抽屉共用取数与口径，按整页批量查询，避免逐行 N+1
        List<PsScheduleItem> pageItems = itemMap.values().stream()
                .flatMap(List::stream).collect(Collectors.toList());
        SectionProgressContext sectionCtx = loadSectionContext(tenantId, records, pageItems);
        Map<Long, Map<String, SectionSummaryAgg>> sectionAggBySchedule = aggregateSectionProgress(pageItems, sectionCtx);

        for (PsSchedule schedule : records) {
            ScheduleVO vo = toVO(schedule);
            List<PsScheduleItem> items = itemMap.getOrDefault(schedule.getId(), List.of());
            vo.setProductSummary(buildProductSummary(items));
            vo.setTaskTotalQty(taskQtyMap.getOrDefault(schedule.getTaskId(), BigDecimal.ZERO));
            BigDecimal finished = finishedQtyMap.getOrDefault(schedule.getScheduleNo(), BigDecimal.ZERO);
            vo.setFinishedQty(finished);
            vo.setProgressPercent(percent(finished, schedule.getTotalPlanQty()));
            OutsourceScheduleProgressVO outsource = outsourceMap.get(schedule.getScheduleNo());
            if (outsource == null) {
                vo.setOutsourceStatus("NOT_STARTED");
                vo.setOutsourceDispatchQty(BigDecimal.ZERO);
                vo.setOutsourceReturnQty(BigDecimal.ZERO);
                vo.setOutsourceProgressPercent(BigDecimal.ZERO.setScale(1));
            } else {
                BigDecimal dispatchQty = outsource.getDispatchQty() == null
                        ? BigDecimal.ZERO : outsource.getDispatchQty();
                BigDecimal returnedQty = outsource.getReturnedQty() == null
                        ? BigDecimal.ZERO : outsource.getReturnedQty();
                vo.setOutsourceStatus(dispatchQty.signum() > 0 && returnedQty.compareTo(dispatchQty) >= 0
                        ? "DONE" : "IN_PROGRESS");
                vo.setOutsourceDispatchQty(dispatchQty);
                vo.setOutsourceReturnQty(returnedQty);
                vo.setOutsourceProgressPercent(percent(returnedQty, dispatchQty));
            }
            vo.setRemarkCount(remarkCountMap.getOrDefault(schedule.getId(), 0));
            vo.setSectionProgresses(buildSectionSummaries(sectionAggBySchedule.get(schedule.getId())));
            rows.add(vo);
        }
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /** 成品进度百分比：finished / plan * 100，保留1位；plan<=0 时为 0 */
    private BigDecimal percent(BigDecimal finished, BigDecimal plan) {
        BigDecimal f = finished == null ? BigDecimal.ZERO : finished;
        BigDecimal p = plan == null ? BigDecimal.ZERO : plan;
        if (p.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return f.multiply(BigDecimal.valueOf(100)).divide(p, 1, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public ScheduleVO detail(Long id) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        ScheduleVO vo = toVO(schedule);
        List<PsScheduleItem> items = listItems(tenantId, id);
        vo.setItems(items.stream().map(this::toItemVO).collect(Collectors.toList()));
        vo.setProductSummary(buildProductSummary(items));

        List<MoTaskItem> taskItems = taskItemMapper.selectList(Wrappers.<MoTaskItem>lambdaQuery()
                .eq(MoTaskItem::getTenantId, tenantId)
                .eq(MoTaskItem::getTaskId, schedule.getTaskId()));
        Map<Long, MoTaskItem> taskItemMap = taskItems.stream()
                .collect(Collectors.toMap(MoTaskItem::getId, item -> item));
        BigDecimal taskTotal = taskItems.stream()
                .map(MoTaskItem::getPlanQty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setTaskTotalQty(taskTotal);

        // 成品件数（实时算）：按明细行查询 FINISHED 扎包 qty 之和
        List<Long> itemIds = vo.getItems().stream().map(ScheduleItemVO::getId)
                .filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, BigDecimal> finishedByItem = itemIds.isEmpty() ? Map.of()
                : bundleMapper.selectFinishedQtyByScheduleItemIds(tenantId, itemIds).stream()
                        .collect(Collectors.toMap(ScheduleFinishedQtyVO::getScheduleItemId,
                                ScheduleFinishedQtyVO::getFinishedQty, (a, b) -> a));
        BigDecimal totalFinished = BigDecimal.ZERO;
        for (ScheduleItemVO itemVO : vo.getItems()) {
            BigDecimal finished = finishedByItem.getOrDefault(itemVO.getId(), BigDecimal.ZERO);
            itemVO.setFinishedQty(finished);
            totalFinished = totalFinished.add(finished);
            MoTaskItem taskItem = taskItemMap.get(itemVO.getTaskItemId());
            if (taskItem == null) {
                continue;
            }
            BigDecimal plan = nullToZero(taskItem.getPlanQty());
            BigDecimal scheduled = nullToZero(taskItem.getScheduledQty());
            itemVO.setTaskPlanQty(plan);
            itemVO.setTaskScheduledQty(scheduled);
            itemVO.setTaskRemainingQty(plan.subtract(scheduled).max(BigDecimal.ZERO));
        }
        vo.setFinishedQty(totalFinished);
        vo.setProgressPercent(percent(totalFinished, schedule.getTotalPlanQty()));
        vo.setRemarkCount(Math.toIntExact(scheduleRemarkMapper.selectCount(Wrappers.<PsScheduleRemark>lambdaQuery()
                .eq(PsScheduleRemark::getTenantId, tenantId)
                .eq(PsScheduleRemark::getScheduleId, id))));
        return vo;
    }

    @Override
    public ScheduleSectionProgressVO sectionProgress(Long id) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        List<PsScheduleItem> items = listItems(tenantId, id);
        ScheduleSectionProgressVO result = new ScheduleSectionProgressVO();
        result.setScheduleId(schedule.getId());
        result.setScheduleNo(schedule.getScheduleNo());
        result.setProducts(new ArrayList<>());
        if (items.isEmpty()) {
            return result;
        }

        SectionProgressContext ctx = loadSectionContext(tenantId, List.of(schedule), items);
        for (PsScheduleItem item : items) {
            result.getProducts().add(buildProductSection(item, ctx));
        }
        return result;
    }

    /** 工段进度批量查询上下文，列表与抽屉共用同一套取数与口径 */
    private static class SectionProgressContext {
        private Map<Long, BigDecimal> finishedByItem = Map.of();
        private Map<Long, BigDecimal> cutPlanQtyByItem = new HashMap<>();
        private Map<Long, BigDecimal> cutScheduleQtyByItem = new HashMap<>();
        private Map<Long, BigDecimal> cutQtyByItem = new HashMap<>();
        private Map<Long, BigDecimal> bundleQtyByItem = new HashMap<>();
        private Map<Long, BigDecimal> reportedByStep = Map.of();
        private Map<String, MdRouting> routingByProduct = new HashMap<>();
        private Map<Long, List<MdRoutingStep>> stepsByRouting = Map.of();
    }

    private SectionProgressContext loadSectionContext(String tenantId, List<PsSchedule> schedules,
                                                      List<PsScheduleItem> items) {
        SectionProgressContext ctx = new SectionProgressContext();
        if (items.isEmpty()) {
            return ctx;
        }
        List<Long> itemIds = items.stream().map(PsScheduleItem::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<String> productNumbers = items.stream().map(PsScheduleItem::getProductNumber)
                .filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        List<Long> scheduleIds = schedules.stream().map(PsSchedule::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<String> scheduleNos = schedules.stream().map(PsSchedule::getScheduleNo)
                .filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());

        // 成品件数：与列表成品进度同口径（FINISHED 扎包 qty 之和）
        ctx.finishedByItem = bundleMapper.selectFinishedQtyByScheduleItemIds(tenantId, itemIds).stream()
                .collect(Collectors.toMap(ScheduleFinishedQtyVO::getScheduleItemId,
                        ScheduleFinishedQtyVO::getFinishedQty, (a, b) -> a));

        // 裁剪尺码明细：只统计未关闭的裁剪单（已关闭裁剪单不参与在制进度）
        List<CutPlan> cutPlans = List.of();
        if (!scheduleIds.isEmpty() || !scheduleNos.isEmpty()) {
            cutPlans = cutPlanMapper.selectList(Wrappers.<CutPlan>lambdaQuery()
                    .eq(CutPlan::getTenantId, tenantId)
                    .and(w -> {
                        if (!scheduleIds.isEmpty()) {
                            w.in(CutPlan::getScheduleId, scheduleIds);
                        }
                        if (!scheduleNos.isEmpty()) {
                            if (!scheduleIds.isEmpty()) {
                                w.or();
                            }
                            w.in(CutPlan::getScheduleNo, scheduleNos);
                        }
                    })
                    .ne(CutPlan::getStatus, CutPlanStatus.CLOSED));
        }
        Set<Long> validCutPlanIds = cutPlans.stream().map(CutPlan::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        List<CutPlanSize> sizeRows = validCutPlanIds.isEmpty() ? List.of()
                : cutPlanSizeMapper.selectList(Wrappers.<CutPlanSize>lambdaQuery()
                        .eq(CutPlanSize::getTenantId, tenantId)
                        .in(CutPlanSize::getScheduleItemId, itemIds)
                        .in(CutPlanSize::getCutPlanId, validCutPlanIds));
        Map<Long, Long> itemIdBySizeId = new HashMap<>();
        for (CutPlanSize size : sizeRows) {
            if (size.getScheduleItemId() == null) {
                continue;
            }
            itemIdBySizeId.put(size.getId(), size.getScheduleItemId());
            ctx.cutPlanQtyByItem.merge(size.getScheduleItemId(), nullToZero(size.getPlanQty()), BigDecimal::add);
            ctx.cutScheduleQtyByItem.merge(size.getScheduleItemId(), nullToZero(size.getScheduleQty()), BigDecimal::add);
            ctx.cutQtyByItem.merge(size.getScheduleItemId(), nullToZero(size.getActualQty()), BigDecimal::add);
        }

        // 扎包件数：按裁剪尺码行关联到排产明细行
        List<CutBundle> bundles = itemIdBySizeId.isEmpty() ? List.of()
                : bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .in(CutBundle::getCutPlanSizeId, itemIdBySizeId.keySet())
                        .ne(CutBundle::getStatus, "VOID"));
        for (CutBundle bundle : bundles) {
            Long itemId = itemIdBySizeId.get(bundle.getCutPlanSizeId());
            if (itemId != null) {
                ctx.bundleQtyByItem.merge(itemId, nullToZero(bundle.getQty()), BigDecimal::add);
            }
        }

        // 报工：按工艺路线工序汇总（cut_bundle_flow.action=REPORT）
        List<Long> bundleIds = bundles.stream().map(CutBundle::getId).collect(Collectors.toList());
        ctx.reportedByStep = bundleIds.isEmpty() ? Map.of()
                : cutBundleFlowMapper.selectList(Wrappers.<CutBundleFlow>lambdaQuery()
                        .eq(CutBundleFlow::getTenantId, tenantId)
                        .eq(CutBundleFlow::getAction, "REPORT")
                        .in(CutBundleFlow::getBundleId, bundleIds)).stream()
                        .filter(flow -> flow.getRoutingStepId() != null)
                        .collect(Collectors.groupingBy(CutBundleFlow::getRoutingStepId,
                                Collectors.reducing(BigDecimal.ZERO,
                                        (CutBundleFlow f) -> nullToZero(f.getQty()), BigDecimal::add)));

        // 工艺路线：优先取生效版本
        List<MdRouting> routings = productNumbers.isEmpty() ? List.of() : routingMapper.selectList(
                Wrappers.<MdRouting>lambdaQuery()
                        .eq(MdRouting::getTenantId, tenantId)
                        .in(MdRouting::getProductNumber, productNumbers)
                        .orderByAsc(MdRouting::getStatus)
                        .orderByDesc(MdRouting::getId));
        Map<String, MdRouting> routingByProduct = new HashMap<>();
        for (MdRouting routing : routings) {
            routingByProduct.putIfAbsent(routing.getProductNumber(), routing);
        }
        ctx.routingByProduct = routingByProduct;
        List<Long> routingIds = routingByProduct.values().stream()
                .map(MdRouting::getId).distinct().collect(Collectors.toList());
        List<MdRoutingStep> allSteps = routingIds.isEmpty() ? List.of() : routingStepMapper.selectList(
                Wrappers.<MdRoutingStep>lambdaQuery()
                        .eq(MdRoutingStep::getTenantId, tenantId)
                        .in(MdRoutingStep::getRoutingId, routingIds)
                        .orderByAsc(MdRoutingStep::getStepSeq)
                        .orderByAsc(MdRoutingStep::getId));
        ctx.stepsByRouting = allSteps.stream()
                .collect(Collectors.groupingBy(MdRoutingStep::getRoutingId));
        return ctx;
    }

    /** 按排产明细行构建工段/工序进度，列表摘要与抽屉明细共用 */
    private ScheduleSectionProgressVO.ProductSection buildProductSection(PsScheduleItem item,
                                                                         SectionProgressContext ctx) {
        ScheduleSectionProgressVO.ProductSection product = new ScheduleSectionProgressVO.ProductSection();
        product.setScheduleItemId(item.getId());
        product.setProductNumber(item.getProductNumber());
        product.setProductName(item.getProductName());
        // 工序/工段进度统一以排产明细行的排产数量为分母，扎包数量仅作展示参考
        BigDecimal scheduleQty = nullToZero(item.getScheduleQty());
        product.setScheduleQty(scheduleQty);
        product.setBundleQty(ctx.bundleQtyByItem.getOrDefault(item.getId(), BigDecimal.ZERO));
        BigDecimal finishedQty = ctx.finishedByItem.getOrDefault(item.getId(), BigDecimal.ZERO);
        product.setFinishedQty(finishedQty);
        product.setFinishedPercent(percent(finishedQty, scheduleQty));

        MdRouting routing = ctx.routingByProduct.get(item.getProductNumber());
        List<MdRoutingStep> itemSteps = routing == null ? List.of()
                : ctx.stepsByRouting.getOrDefault(routing.getId(), List.of());
        // 按工艺路线的大类（裁剪/缝制/整烫/包装）分组，顺序与路线 stepSeq 一致
        Map<String, List<MdRoutingStep>> bySection = new LinkedHashMap<>();
        for (MdRoutingStep step : itemSteps) {
            bySection.computeIfAbsent(sectionNameOfStep(step), key -> new ArrayList<>()).add(step);
        }
        if (bySection.keySet().stream().noneMatch(this::isCutSection)) {
            Map<String, List<MdRoutingStep>> ordered = new LinkedHashMap<>();
            ordered.put("裁剪", List.of());
            ordered.putAll(bySection);
            bySection = ordered;
        }

        List<ScheduleSectionProgressVO.Section> sections = new ArrayList<>();
        for (Map.Entry<String, List<MdRoutingStep>> entry : bySection.entrySet()) {
            String sectionLabel = entry.getKey();
            List<MdRoutingStep> sectionSteps = entry.getValue();
            boolean isCut = isCutSection(sectionLabel);
            ScheduleSectionProgressVO.Section section = new ScheduleSectionProgressVO.Section();
            section.setSectionCode(sectionKeyOf(sectionLabel));
            section.setSectionName(sectionLabel);
            section.setSource(isCut ? "CUT_PLAN" : "BUNDLE");
            List<ScheduleSectionProgressVO.Step> stepVOs = new ArrayList<>();

            if (isCut) {
                BigDecimal planQty = ctx.cutPlanQtyByItem.getOrDefault(item.getId(), BigDecimal.ZERO);
                if (planQty.compareTo(BigDecimal.ZERO) <= 0) {
                    planQty = ctx.cutScheduleQtyByItem.getOrDefault(item.getId(), scheduleQty);
                }
                BigDecimal cutQty = ctx.cutQtyByItem.getOrDefault(item.getId(), BigDecimal.ZERO);
                ScheduleSectionProgressVO.CutPlanProgress cutPlan = new ScheduleSectionProgressVO.CutPlanProgress();
                cutPlan.setPlanQty(planQty);
                cutPlan.setCutQty(cutQty);
                cutPlan.setDone(planQty.compareTo(BigDecimal.ZERO) > 0 && cutQty.compareTo(planQty) >= 0);
                section.setCutPlan(cutPlan);

                ScheduleSectionProgressVO.Step planStep = new ScheduleSectionProgressVO.Step();
                planStep.setStepCode("CUT_PLAN");
                planStep.setStepName("裁剪裁床报工");
                planStep.setShouldQty(scheduleQty);
                planStep.setReportedQty(cutQty);
                planStep.setProgressPercent(percent(cutQty, scheduleQty));
                planStep.setDone(cutPlan.getDone());
                stepVOs.add(planStep);

                // 路线中的裁剪工序按扎单报工流水独立取数，与裁床报工分开统计
                for (MdRoutingStep step : sectionSteps) {
                    stepVOs.add(toStepVO(step, scheduleQty,
                            ctx.reportedByStep.getOrDefault(step.getId(), BigDecimal.ZERO), null));
                }
            } else {
                for (MdRoutingStep step : sectionSteps) {
                    stepVOs.add(toStepVO(step, scheduleQty,
                            ctx.reportedByStep.getOrDefault(step.getId(), BigDecimal.ZERO), null));
                }
            }

            section.setSteps(stepVOs);
            long doneCount = stepVOs.stream().filter(s -> Boolean.TRUE.equals(s.getDone())).count();
            section.setStepTotal(stepVOs.size());
            section.setStepDone((int) doneCount);
            // 工段完成件数 = 各工序已报数量取最小值
            BigDecimal sectionFinished = stepVOs.stream()
                    .map(ScheduleSectionProgressVO.Step::getReportedQty)
                    .filter(Objects::nonNull)
                    .min(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO);
            section.setFinishedQty(sectionFinished);
            section.setSectionQty(scheduleQty);
            section.setDone(scheduleQty.compareTo(BigDecimal.ZERO) > 0
                    && sectionFinished.compareTo(scheduleQty) >= 0);
            section.setProgressPercent(percent(sectionFinished, scheduleQty));
            sections.add(section);
        }

        long doneSections = sections.stream().filter(s -> Boolean.TRUE.equals(s.getDone())).count();
        product.setSections(sections);
        product.setSectionTotal(sections.size());
        product.setSectionDone((int) doneSections);
        product.setSectionPercent(percent(BigDecimal.valueOf(doneSections), BigDecimal.valueOf(sections.size())));
        return product;
    }

    /** 工段名称归一为 CUT/SEW/PACK，列表与抽屉使用相同编码 */
    private String sectionKeyOf(String sectionName) {
        if (StrUtil.isBlank(sectionName)) {
            return "OTHER";
        }
        if (sectionName.contains("裁")) {
            return "CUT";
        }
        if (sectionName.contains("缝")) {
            return "SEW";
        }
        if (sectionName.contains("包") || sectionName.contains("后")) {
            return "PACK";
        }
        return "OTHER";
    }

    /** 工段进度汇总：按排产单 + 工段累加明细行数量 */
    private static class SectionSummaryAgg {
        private BigDecimal finished = BigDecimal.ZERO;
        private BigDecimal qty = BigDecimal.ZERO;
    }

    private Map<Long, Map<String, SectionSummaryAgg>> aggregateSectionProgress(
            List<PsScheduleItem> items, SectionProgressContext ctx) {
        Map<Long, Map<String, SectionSummaryAgg>> result = new HashMap<>();
        for (PsScheduleItem item : items) {
            if (item.getScheduleId() == null) {
                continue;
            }
            Map<String, SectionSummaryAgg> bySection = result.computeIfAbsent(item.getScheduleId(),
                    key -> new HashMap<>());
            for (ScheduleSectionProgressVO.Section section : buildProductSection(item, ctx).getSections()) {
                SectionSummaryAgg agg = bySection.computeIfAbsent(section.getSectionCode(),
                        key -> new SectionSummaryAgg());
                agg.finished = agg.finished.add(nullToZero(section.getFinishedQty()));
                agg.qty = agg.qty.add(nullToZero(section.getSectionQty()));
            }
        }
        return result;
    }

    private List<ScheduleVO.SectionSummary> buildSectionSummaries(Map<String, SectionSummaryAgg> bySection) {
        List<ScheduleVO.SectionSummary> summaries = new ArrayList<>();
        if (bySection == null) {
            return summaries;
        }
        for (String code : List.of("CUT", "SEW", "PACK")) {
            SectionSummaryAgg agg = bySection.get(code);
            if (agg == null) {
                continue;
            }
            ScheduleVO.SectionSummary summary = new ScheduleVO.SectionSummary();
            summary.setSectionCode(code);
            summary.setSectionName(sectionNameOf(code));
            summary.setFinishedQty(agg.finished);
            summary.setSectionQty(agg.qty);
            summary.setProgressPercent(percent(agg.finished, agg.qty));
            summary.setDone(agg.qty.compareTo(BigDecimal.ZERO) > 0 && agg.finished.compareTo(agg.qty) >= 0);
            summaries.add(summary);
        }
        return summaries;
    }

    private ScheduleSectionProgressVO.Step toStepVO(MdRoutingStep step, BigDecimal shouldQty,
                                                     BigDecimal reportedQty, String note) {
        ScheduleSectionProgressVO.Step vo = new ScheduleSectionProgressVO.Step();
        vo.setStepId(step.getId());
        vo.setStepSeq(step.getStepSeq());
        vo.setStepCode(step.getStepCode());
        vo.setStepName(step.getStepName());
        vo.setParallelGroup(step.getParallelGroup());
        vo.setShouldQty(shouldQty);
        vo.setReportedQty(reportedQty);
        vo.setProgressPercent(percent(reportedQty, shouldQty));
        vo.setDone(shouldQty.compareTo(BigDecimal.ZERO) > 0 && reportedQty.compareTo(shouldQty) >= 0);
        vo.setNote(note);
        return vo;
    }

    /** 工段名称取工艺路线的大类快照，未配置大类时按工序编码前缀推断 */
    private String sectionNameOfStep(MdRoutingStep step) {
        String name = StrUtil.blankToDefault(step.getCategoryName(), "").trim();
        if (StrUtil.isNotBlank(name)) {
            return name;
        }
        WorkSection section = WorkSection.ofStepCode(step.getStepCode());
        return section == null ? "其他" : sectionNameOf(section.code());
    }

    private boolean isCutSection(String sectionName) {
        return StrUtil.isNotBlank(sectionName) && sectionName.contains("裁");
    }

    private String sectionNameOf(String code) {
        return switch (code) {
            case "CUT" -> "裁剪";
            case "SEW" -> "缝制";
            case "PACK" -> "包装";
            default -> "其他";
        };
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleVO create(ScheduleSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateDates(req.getPlanStartDate(), req.getPlanEndDate());
        if (req.getTaskId() == null) {
            throw new BizException("请选择生产任务单");
        }
        MoTask task = requireAcceptedTask(tenantId, req.getTaskId());
        Map<Long, MoTaskItem> taskItemMap = loadTaskItemMap(tenantId, task.getId());
        List<ResolvedItem> resolved = resolveItems(tenantId, req.getItems(), taskItemMap);

        PsSchedule schedule = new PsSchedule();
        schedule.setTenantId(tenantId);
        schedule.setTaskId(task.getId());
        schedule.setTaskBillNo(task.getBillNo());
        schedule.setPlanStartDate(req.getPlanStartDate());
        schedule.setPlanEndDate(req.getPlanEndDate());
        schedule.setDeliveryDate(req.getDeliveryDate() != null ? req.getDeliveryDate() : task.getPlanEndDate());
        schedule.setStatus(ScheduleStatus.DRAFT);
        schedule.setTotalPlanQty(totalQty(resolved));
        schedule.setRemark(StrUtil.emptyToNull(req.getRemark()));
        schedule.setCreatedBy(displayName(AuthContext.get()));
        insertWithScheduleNo(tenantId, schedule);

        saveResolvedItems(tenantId, schedule, resolved);
        // 返回实际落库的单号，避免前端展示的编号与真实单号不一致
        return detail(schedule.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ScheduleSaveReq req) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        if (!ScheduleStatus.DRAFT.equals(schedule.getStatus())) {
            throw new BizException("只有草稿状态的排产单可以编辑");
        }
        // 任务单在金蝶被删除或完工后，草稿也不允许继续调整
        requireAcceptedTask(tenantId, schedule.getTaskId());
        validateDates(req.getPlanStartDate(), req.getPlanEndDate());

        // 先释放本单占用的任务数量，再按新明细重新校验与占用
        List<PsScheduleItem> oldItems = listItems(tenantId, id);
        for (PsScheduleItem oldItem : oldItems) {
            releaseTaskQty(tenantId, oldItem.getTaskItemId(), nullToZero(oldItem.getScheduleQty()));
        }
        scheduleItemMapper.delete(Wrappers.<PsScheduleItem>lambdaQuery()
                .eq(PsScheduleItem::getTenantId, tenantId)
                .eq(PsScheduleItem::getScheduleId, id));

        Map<Long, MoTaskItem> taskItemMap = loadTaskItemMap(tenantId, schedule.getTaskId());
        List<ResolvedItem> resolved = resolveItems(tenantId, req.getItems(), taskItemMap);

        schedule.setPlanStartDate(req.getPlanStartDate());
        schedule.setPlanEndDate(req.getPlanEndDate());
        if (req.getDeliveryDate() != null) {
            schedule.setDeliveryDate(req.getDeliveryDate());
        }
        schedule.setTotalPlanQty(totalQty(resolved));
        schedule.setRemark(StrUtil.emptyToNull(req.getRemark()));
        scheduleMapper.updateById(schedule);

        saveResolvedItems(tenantId, schedule, resolved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        if (!ScheduleStatus.DRAFT.equals(schedule.getStatus())) {
            throw new BizException("只有草稿状态的排产单可以审核");
        }
        // 审核前二次校验：任务单必须仍处于已接受、已审核、未完工、未删除状态
        MoTask task = requireAcceptedTask(tenantId, schedule.getTaskId());
        if (!"C".equalsIgnoreCase(task.getBillStatus())) {
            throw new BizException("关联任务单在金蝶已不是审核状态，不能审核排产单");
        }
        List<PsScheduleItem> items = listItems(tenantId, id);
        if (items.isEmpty()) {
            throw new BizException("排产单没有明细，不能审核");
        }
        Map<Long, MoTaskItem> taskItemMap = loadTaskItemMap(tenantId, schedule.getTaskId());
        for (PsScheduleItem item : items) {
            if (!taskItemMap.containsKey(item.getTaskItemId())) {
                throw new BizException("商品 [" + item.getProductNumber() + "] 关联的任务行已不存在，请作废后重新排产");
            }
        }
        updateStatus(tenantId, id, ScheduleStatus.DRAFT, Wrappers.<PsSchedule>lambdaUpdate()
                .set(PsSchedule::getStatus, ScheduleStatus.AUDITED)
                .set(PsSchedule::getAuditedBy, displayName(AuthContext.get()))
                .set(PsSchedule::getAuditedTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        String tenantId = AuthContext.tenantId();
        requireSchedule(tenantId, id);
        // 显式清空审核信息，弃审后退回草稿
        updateStatus(tenantId, id, ScheduleStatus.AUDITED, Wrappers.<PsSchedule>lambdaUpdate()
                .set(PsSchedule::getStatus, ScheduleStatus.DRAFT)
                .set(PsSchedule::getAuditedBy, null)
                .set(PsSchedule::getAuditedTime, null));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void start(Long id) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        if (!ScheduleStatus.AUDITED.equals(schedule.getStatus())) {
            throw new BizException("只有已审核的排产单可以开工");
        }
        MoTask task = taskMapper.selectOne(Wrappers.<MoTask>lambdaQuery()
                .eq(MoTask::getId, schedule.getTaskId())
                .eq(MoTask::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (task == null || (task.getKdDeleted() != null && task.getKdDeleted() == 1)) {
            throw new BizException("关联任务单已在金蝶删除，不能开工");
        }
        updateStatus(tenantId, id, ScheduleStatus.AUDITED, Wrappers.<PsSchedule>lambdaUpdate()
                .set(PsSchedule::getStatus, ScheduleStatus.IN_PROD)
                .set(PsSchedule::getStartedBy, displayName(AuthContext.get()))
                .set(PsSchedule::getStartedTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pause(Long id) {
        String tenantId = AuthContext.tenantId();
        requireSchedule(tenantId, id);
        updateStatus(tenantId, id, ScheduleStatus.IN_PROD, Wrappers.<PsSchedule>lambdaUpdate()
                .set(PsSchedule::getStatus, ScheduleStatus.PAUSED)
                .set(PsSchedule::getPausedBy, displayName(AuthContext.get()))
                .set(PsSchedule::getPausedTime, LocalDateTime.now())
                .set(PsSchedule::getResumedBy, null)
                .set(PsSchedule::getResumedTime, null));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resume(Long id) {
        String tenantId = AuthContext.tenantId();
        requireSchedule(tenantId, id);
        updateStatus(tenantId, id, ScheduleStatus.PAUSED, Wrappers.<PsSchedule>lambdaUpdate()
                .set(PsSchedule::getStatus, ScheduleStatus.IN_PROD)
                .set(PsSchedule::getResumedBy, displayName(AuthContext.get()))
                .set(PsSchedule::getResumedTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long id) {
        String tenantId = AuthContext.tenantId();
        requireSchedule(tenantId, id);
        updateStatus(tenantId, id, ScheduleStatus.IN_PROD, Wrappers.<PsSchedule>lambdaUpdate()
                .set(PsSchedule::getStatus, ScheduleStatus.FINISHED)
                .set(PsSchedule::getFinishedBy, displayName(AuthContext.get()))
                .set(PsSchedule::getFinishedTime, LocalDateTime.now()));
    }

    @Override
    public List<ScheduleRemarkVO> listRemarks(Long id) {
        String tenantId = AuthContext.tenantId();
        requireSchedule(tenantId, id);
        return scheduleRemarkMapper.selectList(Wrappers.<PsScheduleRemark>lambdaQuery()
                        .eq(PsScheduleRemark::getTenantId, tenantId)
                        .eq(PsScheduleRemark::getScheduleId, id)
                        .orderByDesc(PsScheduleRemark::getRemarkTime)
                        .orderByDesc(PsScheduleRemark::getId))
                .stream().map(remark -> {
                    ScheduleRemarkVO vo = new ScheduleRemarkVO();
                    vo.setId(remark.getId());
                    vo.setScheduleId(remark.getScheduleId());
                    vo.setScheduleNo(remark.getScheduleNo());
                    vo.setContent(remark.getContent());
                    vo.setRemarkBy(remark.getRemarkBy());
                    vo.setRemarkTime(remark.getRemarkTime());
                    return vo;
                }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRemark(Long id, String content) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        String text = StrUtil.trim(content);
        if (StrUtil.isBlank(text)) {
            throw new BizException("备注内容不能为空");
        }
        if (text.length() > 500) {
            throw new BizException("备注内容不能超过 500 字");
        }
        LocalDateTime now = LocalDateTime.now();
        PsScheduleRemark remark = new PsScheduleRemark();
        remark.setTenantId(tenantId);
        remark.setScheduleId(id);
        remark.setScheduleNo(schedule.getScheduleNo());
        remark.setContent(text);
        remark.setRemarkBy(displayName(AuthContext.get()));
        remark.setRemarkTime(now);
        remark.setCreatedTime(now);
        scheduleRemarkMapper.insert(remark);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void close(Long id, String reason) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireSchedule(tenantId, id);
        if (ScheduleStatus.FINISHED.equals(schedule.getStatus()) || ScheduleStatus.CLOSED.equals(schedule.getStatus())) {
            throw new BizException("已完工或已关闭的排产单不能关闭");
        }
        if (!closeScheduleRow(tenantId, id, displayName(AuthContext.get()), reason)) {
            throw new BizException("排产单状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireSchedule(tenantId, id);
        List<PsScheduleItem> items = listItems(tenantId, id);
        // 条件删除兜底并发：只有草稿能被删除
        int deleted = scheduleMapper.delete(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getId, id)
                .eq(PsSchedule::getTenantId, tenantId)
                .eq(PsSchedule::getStatus, ScheduleStatus.DRAFT));
        if (deleted == 0) {
            throw new BizException("只有草稿状态的排产单可以删除");
        }
        for (PsScheduleItem item : items) {
            releaseTaskQty(tenantId, item.getTaskItemId(), nullToZero(item.getScheduleQty()));
        }
        scheduleItemMapper.delete(Wrappers.<PsScheduleItem>lambdaQuery()
                .eq(PsScheduleItem::getTenantId, tenantId)
                .eq(PsScheduleItem::getScheduleId, id));
    }

    /**
     * 关闭未被处理的草稿排产单，避免草稿长期占用任务可排数量
     */
    @Scheduled(cron = "0 30 2 * * ?")
    public void autoCloseStaleDrafts() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(DRAFT_EXPIRE_DAYS);
        List<PsSchedule> staleDrafts = scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getStatus, ScheduleStatus.DRAFT)
                .lt(PsSchedule::getCreatedTime, deadline));
        int closed = 0;
        for (PsSchedule draft : staleDrafts) {
            try {
                if (closeScheduleRow(draft.getTenantId(), draft.getId(), "system",
                        "草稿超过 " + DRAFT_EXPIRE_DAYS + " 天未处理，系统自动作废")) {
                    closed++;
                }
            } catch (Exception e) {
                log.warn("[排产单] 自动作废草稿 [{}] 失败: {}", draft.getScheduleNo(), e.getMessage());
            }
        }
        if (closed > 0) {
            log.info("[排产单] 自动作废超期草稿 {} 张", closed);
        }
    }

    /**
     * 条件更新状态，状态不匹配时提示前端刷新，避免并发下重复流转
     */
    private void updateStatus(String tenantId, Long id, String expectedStatus,
                              LambdaUpdateWrapper<PsSchedule> wrapper) {
        int updated = scheduleMapper.update(null, wrapper
                .eq(PsSchedule::getId, id)
                .eq(PsSchedule::getTenantId, tenantId)
                .eq(PsSchedule::getStatus, expectedStatus));
        if (updated == 0) {
            throw new BizException("排产单状态已变化，请刷新后重试");
        }
    }

    /**
     * 关闭排产单并释放其占用的排产数量
     *
     * @return 是否由本次调用完成关闭（并发下只有一次为 true）
     */
    private boolean closeScheduleRow(String tenantId, Long id, String operator, String reason) {
        int updated = scheduleMapper.update(null, Wrappers.<PsSchedule>lambdaUpdate()
                .eq(PsSchedule::getId, id)
                .eq(PsSchedule::getTenantId, tenantId)
                .in(PsSchedule::getStatus, List.of(ScheduleStatus.DRAFT, ScheduleStatus.AUDITED,
                        ScheduleStatus.IN_PROD, ScheduleStatus.PAUSED))
                .set(PsSchedule::getStatus, ScheduleStatus.CLOSED)
                .set(PsSchedule::getClosedBy, operator)
                .set(PsSchedule::getClosedTime, LocalDateTime.now())
                .set(PsSchedule::getCloseReason, StrUtil.maxLength(reason, 250)));
        if (updated == 0) {
            return false;
        }
        for (PsScheduleItem item : listItems(tenantId, id)) {
            releaseTaskQty(tenantId, item.getTaskItemId(), nullToZero(item.getScheduleQty()));
        }
        return true;
    }

    // ======================== 明细处理 ========================

    private List<ResolvedItem> resolveItems(String tenantId, List<ScheduleItemSaveReq> requests,
                                            Map<Long, MoTaskItem> taskItemMap) {
        if (requests == null || requests.isEmpty()) {
            throw new BizException("请至少选择一行排产明细");
        }
        Set<Long> seen = new HashSet<>();
        List<ResolvedItem> resolved = new ArrayList<>();
        for (ScheduleItemSaveReq request : requests) {
            if (!seen.add(request.getTaskItemId())) {
                throw new BizException("排产明细存在重复任务行");
            }
            MoTaskItem taskItem = taskItemMap.get(request.getTaskItemId());
            if (taskItem == null) {
                throw new BizException("排产明细关联的任务行不存在");
            }
            BigDecimal qty = nullToZero(request.getScheduleQty());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException("排产数量必须大于 0");
            }
            BigDecimal plan = nullToZero(taskItem.getPlanQty());
            BigDecimal scheduled = nullToZero(taskItem.getScheduledQty());
            BigDecimal remaining = plan.subtract(scheduled);
            if (qty.compareTo(remaining) > 0) {
                throw new BizException("商品 [" + taskItem.getProductNumber() + "] 排产数量超过可排数量 "
                        + remaining.stripTrailingZeros().toPlainString());
            }
            MdBom bom = resolveBom(tenantId, taskItem);
            resolved.add(new ResolvedItem(taskItem, request, bom));
        }
        return resolved;
    }

    private void saveResolvedItems(String tenantId, PsSchedule schedule, List<ResolvedItem> resolved) {
        for (ResolvedItem resolvedItem : resolved) {
            MoTaskItem taskItem = resolvedItem.taskItem;
            ScheduleItemSaveReq request = resolvedItem.request;
            PsScheduleItem item = new PsScheduleItem();
            item.setTenantId(tenantId);
            item.setScheduleId(schedule.getId());
            item.setTaskItemId(taskItem.getId());
            item.setProductNumber(taskItem.getProductNumber());
            item.setProductName(taskItem.getProductName());
            item.setColorName(StrUtil.blankToDefault(request.getColorName(), taskItem.getColorText()));
            item.setSizeCode(StrUtil.blankToDefault(request.getSizeCode(), taskItem.getSizeText()));
            item.setLockedBomId(resolvedItem.bom == null ? null : resolvedItem.bom.getId());
            item.setBomNumber(resolvedItem.bom == null ? taskItem.getBomNumber() : resolvedItem.bom.getNumber());
            item.setScheduleQty(request.getScheduleQty());
            item.setCutQty(BigDecimal.ZERO);
            item.setReportedQty(BigDecimal.ZERO);
            item.setSewnQty(BigDecimal.ZERO);
            item.setPackedQty(BigDecimal.ZERO);
            item.setRemark(StrUtil.emptyToNull(request.getRemark()));
            scheduleItemMapper.insert(item);

            // 原子占用排产数量：以 SQL 条件更新兜底并发场景，确保累计排产不会超过任务计划量
            BigDecimal qty = nullToZero(request.getScheduleQty());
            int updated = taskItemMapper.update(null, new LambdaUpdateWrapper<MoTaskItem>()
                    .eq(MoTaskItem::getId, taskItem.getId())
                    .eq(MoTaskItem::getTenantId, tenantId)
                    .apply("scheduled_qty + {0} <= plan_qty", qty)
                    .setSql("scheduled_qty = scheduled_qty + " + qty.toPlainString()));
            if (updated == 0) {
                throw new BizException("商品 [" + taskItem.getProductNumber() + "] 可排数量不足，请刷新后重试");
            }
        }
    }

    /**
     * 原子释放排产数量，避免并发下覆盖其他排产单的占用值
     */
    private void releaseTaskQty(String tenantId, Long taskItemId, BigDecimal qty) {
        if (taskItemId == null || qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        taskItemMapper.update(null, new LambdaUpdateWrapper<MoTaskItem>()
                .eq(MoTaskItem::getId, taskItemId)
                .eq(MoTaskItem::getTenantId, tenantId)
                .setSql("scheduled_qty = GREATEST(scheduled_qty - " + qty.toPlainString() + ", 0)"));
    }

    private MdBom resolveBom(String tenantId, MoTaskItem taskItem) {
        if (StrUtil.isNotBlank(taskItem.getBomKdId())) {
            MdBom bom = bomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                    .eq(MdBom::getTenantId, tenantId)
                    .eq(MdBom::getKdId, taskItem.getBomKdId())
                    .last("LIMIT 1"));
            if (bom != null) {
                return bom;
            }
        }
        if (StrUtil.isBlank(taskItem.getProductNumber())) {
            return null;
        }
        return bomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getProductNumber, taskItem.getProductNumber())
                .eq(MdBom::getEnable, 1)
                .orderByDesc(MdBom::getIsDefault)
                .orderByDesc(MdBom::getId)
                .last("LIMIT 1"));
    }

    // ======================== 校验与工具 ========================

    private MoTask requireAcceptedTask(String tenantId, Long taskId) {
        MoTask task = taskMapper.selectOne(Wrappers.<MoTask>lambdaQuery()
                .eq(MoTask::getId, taskId)
                .eq(MoTask::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (task == null) {
            throw new BizException("生产任务单不存在");
        }
        if (!MoTaskAcceptStatus.ACCEPTED.equals(task.getAcceptStatus())) {
            throw new BizException("请先接受该生产任务单后再排产");
        }
        if (task.getKdDeleted() != null && task.getKdDeleted() == 1) {
            throw new BizException("该任务单已在金蝶删除，不能排产");
        }
        if ("S".equalsIgnoreCase(task.getBillCloseState())) {
            throw new BizException("该任务单已在金蝶完工，不能排产");
        }
        return task;
    }

    private Map<Long, MoTaskItem> loadTaskItemMap(String tenantId, Long taskId) {
        return taskItemMapper.selectList(Wrappers.<MoTaskItem>lambdaQuery()
                        .eq(MoTaskItem::getTenantId, tenantId)
                        .eq(MoTaskItem::getTaskId, taskId))
                .stream().collect(Collectors.toMap(MoTaskItem::getId, item -> item));
    }

    private PsSchedule requireSchedule(String tenantId, Long id) {
        PsSchedule schedule = scheduleMapper.selectOne(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getId, id)
                .eq(PsSchedule::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (schedule == null) {
            throw new BizException("排产单不存在");
        }
        return schedule;
    }

    private List<PsScheduleItem> listItems(String tenantId, Long scheduleId) {
        return scheduleItemMapper.selectList(Wrappers.<PsScheduleItem>lambdaQuery()
                .eq(PsScheduleItem::getTenantId, tenantId)
                .eq(PsScheduleItem::getScheduleId, scheduleId)
                .orderByAsc(PsScheduleItem::getId));
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new BizException("请选择计划开工与完工日期");
        }
        if (end.isBefore(start)) {
            throw new BizException("计划完工日期不能早于开工日期");
        }
    }

    /**
     * 取当天已有单号的最大序号 +1，已关闭/已删除释放的号不再复用
     */
    private String nextScheduleNo(String tenantId) {
        String prefix = "SCH" + LocalDate.now().format(NO_DATE_FORMATTER);
        List<PsSchedule> todaySchedules = scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getTenantId, tenantId)
                .likeRight(PsSchedule::getScheduleNo, prefix)
                .select(PsSchedule::getScheduleNo));
        int maxSeq = 0;
        for (PsSchedule schedule : todaySchedules) {
            String no = schedule.getScheduleNo();
            if (no == null || no.length() <= prefix.length()) {
                continue;
            }
            try {
                maxSeq = Math.max(maxSeq, Integer.parseInt(no.substring(prefix.length())));
            } catch (NumberFormatException ignored) {
                // 历史异常单号不参与计算
            }
        }
        return prefix + String.format("%03d", maxSeq + 1);
    }

    /**
     * 生成单号后插入，并发撞号时重新取号重试，避免直接抛出数据库唯一键异常
     */
    private void insertWithScheduleNo(String tenantId, PsSchedule schedule) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            schedule.setId(null);
            schedule.setScheduleNo(nextScheduleNo(tenantId));
            try {
                scheduleMapper.insert(schedule);
                return;
            } catch (DuplicateKeyException e) {
                if (attempt == 3) {
                    throw new BizException("排产单号生成冲突，请稍后重试");
                }
            }
        }
    }

    private BigDecimal totalQty(List<ResolvedItem> resolved) {
        return resolved.stream()
                .map(item -> nullToZero(item.request.getScheduleQty()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String buildProductSummary(List<PsScheduleItem> items) {
        if (items.isEmpty()) {
            return "-";
        }
        PsScheduleItem first = items.get(0);
        String text = StrUtil.blankToDefault(first.getProductNumber(), "") + " "
                + StrUtil.blankToDefault(first.getProductName(), "");
        if (items.size() > 1) {
            text += " 等 " + items.size() + " 项";
        }
        return text.trim();
    }

    private ScheduleVO toVO(PsSchedule schedule) {
        ScheduleVO vo = new ScheduleVO();
        vo.setId(schedule.getId());
        vo.setScheduleNo(schedule.getScheduleNo());
        vo.setTaskId(schedule.getTaskId());
        vo.setTaskBillNo(schedule.getTaskBillNo());
        vo.setPlanStartDate(schedule.getPlanStartDate());
        vo.setPlanEndDate(schedule.getPlanEndDate());
        vo.setDeliveryDate(schedule.getDeliveryDate());
        vo.setStatus(schedule.getStatus());
        vo.setTotalPlanQty(schedule.getTotalPlanQty());
        vo.setAuditedBy(schedule.getAuditedBy());
        vo.setAuditedTime(schedule.getAuditedTime());
        vo.setStartedBy(schedule.getStartedBy());
        vo.setStartedTime(schedule.getStartedTime());
        vo.setPausedBy(schedule.getPausedBy());
        vo.setPausedTime(schedule.getPausedTime());
        vo.setResumedBy(schedule.getResumedBy());
        vo.setResumedTime(schedule.getResumedTime());
        vo.setFinishedBy(schedule.getFinishedBy());
        vo.setFinishedTime(schedule.getFinishedTime());
        vo.setClosedBy(schedule.getClosedBy());
        vo.setClosedTime(schedule.getClosedTime());
        vo.setCloseReason(schedule.getCloseReason());
        vo.setRemark(schedule.getRemark());
        vo.setCreatedBy(schedule.getCreatedBy());
        vo.setCreatedTime(schedule.getCreatedTime());
        vo.setUpdatedTime(schedule.getUpdatedTime());
        return vo;
    }

    private ScheduleItemVO toItemVO(PsScheduleItem item) {
        ScheduleItemVO vo = new ScheduleItemVO();
        vo.setId(item.getId());
        vo.setTaskItemId(item.getTaskItemId());
        vo.setProductNumber(item.getProductNumber());
        vo.setProductName(item.getProductName());
        vo.setColorName(item.getColorName());
        vo.setSizeCode(item.getSizeCode());
        vo.setBomNumber(item.getBomNumber());
        vo.setScheduleQty(item.getScheduleQty());
        vo.setCutQty(item.getCutQty());
        vo.setReportedQty(item.getReportedQty());
        vo.setSewnQty(item.getSewnQty());
        vo.setPackedQty(item.getPackedQty());
        vo.setRemark(item.getRemark());
        return vo;
    }

    private String displayName(LoginUser user) {
        if (user == null) {
            return "system";
        }
        return StrUtil.blankToDefault(user.getRealName(), user.getUsername());
    }

    /**
     * 已校验的排产明细
     */
    private static class ResolvedItem {
        private final MoTaskItem taskItem;
        private final ScheduleItemSaveReq request;
        private final MdBom bom;

        private ResolvedItem(MoTaskItem taskItem, ScheduleItemSaveReq request, MdBom bom) {
            this.taskItem = taskItem;
            this.request = request;
            this.bom = bom;
        }
    }
}
