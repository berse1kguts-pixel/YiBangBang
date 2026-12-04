package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.enums.BundleStatus;
import com.ybb.mes.common.constant.FlowAction;
import com.ybb.mes.common.enums.ProcessStepStatus;
import com.ybb.mes.common.enums.QcInspectResult;
import com.ybb.mes.common.enums.WorkSection;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.entity.MdRoutingStep;
import com.ybb.mes.common.routing.mapper.MdRoutingMapper;
import com.ybb.mes.common.routing.mapper.MdRoutingStepMapper;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.common.constant.ReportType;
import com.ybb.mes.common.constant.MobileView;
import com.ybb.mes.tenant.production.mapper.CutBundleFlowMapper;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.production.mapper.CutReportMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMemberMapper;
import com.ybb.mes.tenant.quality.mapper.QcRecordMapper;
import com.ybb.mes.tenant.production.model.dto.SewIssueReq;
import com.ybb.mes.tenant.production.model.dto.SewReportSubmitReq;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.entity.CutBundleFlow;
import com.ybb.mes.tenant.production.model.entity.CutReport;
import com.ybb.mes.tenant.production.model.entity.ProductionTeamMember;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.production.model.vo.SewFlowSummaryVO;
import com.ybb.mes.tenant.production.model.vo.SewFlowVO;
import com.ybb.mes.tenant.production.model.vo.SewIssueVO;
import com.ybb.mes.tenant.production.model.vo.SewScanVO;
import com.ybb.mes.tenant.production.model.vo.SewStepVO;
import com.ybb.mes.tenant.production.model.vo.TodayWorkStatsVO;
import com.ybb.mes.tenant.production.service.SewReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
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
 * 缝制扫码报工 + 扎单流转服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SewReportServiceImpl implements SewReportService {

    private final CutBundleMapper bundleMapper;
    private final CutBundleFlowMapper flowMapper;
    private final CutReportMapper reportMapper;
    private final MdRoutingMapper routingMapper;
    private final MdRoutingStepMapper routingStepMapper;
    private final QcRecordMapper qcRecordMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final ProductionTeamMemberMapper teamMemberMapper;

    private static final DateTimeFormatter NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final String SOURCE_PC = "PC";
    private static final String ACT_REPORT = FlowAction.REPORT;

    /** 报工单号冲突时的最大重试次数 */
    private static final int REPORT_NO_MAX_RETRY = 3;

    @Override
    public SewScanVO scan(String bundleNo) {
        String tenantId = AuthContext.tenantId();
        CutBundle bundle = findBundle(tenantId, StrUtil.trimToNull(bundleNo));

        SewScanVO vo = toScanVO(bundle);

        // 按商品编码取最新一条工艺路线（仅启用 status=1）。工艺路线现挂商品，靠 product_number 关联，与 bom_id 无关
        MdRouting routing = routingMapper.selectOne(Wrappers.<MdRouting>lambdaQuery()
                .eq(MdRouting::getTenantId, tenantId)
                .eq(MdRouting::getProductNumber, bundle.getProductNumber())
                .eq(MdRouting::getStatus, 1)
                .orderByDesc(MdRouting::getId)
                .last("LIMIT 1"));
        if (routing == null) {
            throw new BizException("该商品未配置工艺路线，请先在工艺路线管理中配置后再报工");
        }
        vo.setRoutingId(routing.getId());
        vo.setRoutingName(routing.getRoutingName());

        List<MdRoutingStep> steps = routingStepMapper.selectList(Wrappers.<MdRoutingStep>lambdaQuery()
                .eq(MdRoutingStep::getTenantId, tenantId)
                .eq(MdRoutingStep::getRoutingId, routing.getId())
                .orderByAsc(MdRoutingStep::getStepSeq));
        if (steps.isEmpty()) {
            throw new BizException("该商品的工艺路线未配置工序，请先配置工序");
        }

        // 汇总本扎每道工序已报数量（只累加 REPORT 流水）
        Map<Long, BigDecimal> reportedByStep = sumReportedByStep(tenantId, bundle.getId());
        BigDecimal bundleQty = bundle.getQty() == null ? BigDecimal.ZERO : bundle.getQty();

        // 划分报工单元：同 parallelGroup 的连续工序归为一个单元；空组各自成单元。单元按下标顺序编号
        Map<String, Integer> groupUnit = new LinkedHashMap<>();
        int unitCounter = 0;
        List<SewStepVO> stepVOs = new ArrayList<>();
        Map<Integer, Integer> unitTotal = new HashMap<>();
        Map<Integer, Integer> unitDone = new HashMap<>();
        for (MdRoutingStep step : steps) {
            String group = StrUtil.trimToNull(step.getParallelGroup());
            int unitIndex;
            if (group == null) {
                unitIndex = unitCounter++;
            } else {
                Integer existing = groupUnit.get(group);
                if (existing == null) {
                    existing = unitCounter++;
                    groupUnit.put(group, existing);
                }
                unitIndex = existing;
            }
            SewStepVO svo = toStepVO(step);
            svo.setParallelGroup(group);
            svo.setUnitIndex(unitIndex);
            BigDecimal reported = reportedByStep.getOrDefault(step.getId(), BigDecimal.ZERO);
            BigDecimal remain = bundleQty.subtract(reported).max(BigDecimal.ZERO);
            svo.setReportedQty(reported);
            svo.setRemainQty(remain);
            svo.setStatus(remain.compareTo(BigDecimal.ZERO) <= 0 ? ProcessStepStatus.DONE.code() : ProcessStepStatus.PENDING.code());
            stepVOs.add(svo);
            unitTotal.merge(unitIndex, 1, Integer::sum);
            if (remain.compareTo(BigDecimal.ZERO) <= 0) {
                unitDone.merge(unitIndex, 1, Integer::sum);
            }
        }

        // 当前可报单元 = 第一个尚未报满的单元
        int activeUnit = -1;
        for (int i = 0; i < unitCounter; i++) {
            if (!iReadyDone(unitDone, unitTotal, i)) {
                activeUnit = i;
                break;
            }
        }
        final int active = activeUnit;
        BigDecimal minRemain = BigDecimal.ZERO;
        for (SewStepVO svo : stepVOs) {
            // 所有未报满工序均可选；顺序由 activeUnitIndex + 前端连续性 + 后端校验共同保证
            if (!ProcessStepStatus.DONE.is(svo.getStatus())) {
                svo.setStatus(ProcessStepStatus.READY.code());
            }
        }
        if (active >= 0) {
            minRemain = stepVOs.stream()
                    .filter(s -> s.getUnitIndex() == active && !ProcessStepStatus.DONE.is(s.getStatus()))
                    .map(SewStepVO::getRemainQty)
                    .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        }
        vo.setSteps(stepVOs);
        vo.setActiveUnitIndex(active >= 0 ? active : unitCounter);
        vo.setReportableQty(minRemain);
        return vo;
    }

    private boolean iReadyDone(Map<Integer, Integer> unitDone, Map<Integer, Integer> unitTotal, int unit) {
        return unitDone.getOrDefault(unit, 0) >= unitTotal.getOrDefault(unit, 0);
    }

    /** 汇总某扎各工序 REPORT 流水数量 */
    private Map<Long, BigDecimal> sumReportedByStep(String tenantId, Long bundleId) {
        List<CutBundleFlow> flows = flowMapper.selectList(Wrappers.<CutBundleFlow>lambdaQuery()
                .eq(CutBundleFlow::getTenantId, tenantId)
                .eq(CutBundleFlow::getBundleId, bundleId)
                .eq(CutBundleFlow::getAction, ACT_REPORT));
        Map<Long, BigDecimal> map = new HashMap<>();
        for (CutBundleFlow f : flows) {
            if (f.getRoutingStepId() == null) continue;
            BigDecimal q = f.getQty() == null ? BigDecimal.ZERO : f.getQty();
            map.merge(f.getRoutingStepId(), q, BigDecimal::add);
        }
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<SewFlowVO> report(SewReportSubmitReq req) {
        String tenantId = AuthContext.tenantId();
        String bundleNo = StrUtil.trimToNull(req.getBundleNo());
        CutBundle bundle = findBundle(tenantId, bundleNo);

        if (BundleStatus.VOID.is(bundle.getStatus())) {
            throw new BizException("该扎包已作废，不能报工");
        }
        if (BundleStatus.FINISHED.is(bundle.getStatus())) {
            throw new BizException("该扎包已完工，不能重复报工");
        }
        if (BundleStatus.OUTSOURCE.is(bundle.getStatus())) {
            throw new BizException("该扎包已发外协，回厂质检合格后才能报工");
        }

        List<Long> stepIds = req.getRoutingStepIds().stream().distinct().collect(Collectors.toList());
        if (stepIds.isEmpty()) {
            throw new BizException("请选择报工工序");
        }
        BigDecimal qty = req.getQty();

        // 取本路线全部工序，建立 工序->单元 映射（与 scan 同一套规则）
        List<MdRoutingStep> allSteps = routingStepMapper.selectList(Wrappers.<MdRoutingStep>lambdaQuery()
                .eq(MdRoutingStep::getTenantId, tenantId)
                .eq(MdRoutingStep::getRoutingId, req.getRoutingId())
                .orderByAsc(MdRoutingStep::getStepSeq));
        if (allSteps.isEmpty()) {
            throw new BizException("工艺路线工序不存在");
        }
        Map<Long, MdRoutingStep> allStepMap = allSteps.stream()
                .collect(Collectors.toMap(MdRoutingStep::getId, s -> s, (a, b) -> a));
        Map<Long, Integer> stepUnitMap = new LinkedHashMap<>();
        Map<String, Integer> groupUnit = new LinkedHashMap<>();
        Map<Integer, Integer> unitTotal = new HashMap<>();
        int unitCounter = 0;
        for (MdRoutingStep s : allSteps) {
            String group = StrUtil.trimToNull(s.getParallelGroup());
            int unitIndex;
            if (group == null) {
                unitIndex = unitCounter++;
            } else {
                Integer existing = groupUnit.get(group);
                if (existing == null) {
                    existing = unitCounter++;
                    groupUnit.put(group, existing);
                }
                unitIndex = existing;
            }
            stepUnitMap.put(s.getId(), unitIndex);
            unitTotal.merge(unitIndex, 1, Integer::sum);
        }

        // 校验所选工序（裁剪工序同样按工艺路线在扎单流水线独立报工，与裁床报工分开统计）
        Map<Integer, List<MdRoutingStep>> selectedByUnit = new LinkedHashMap<>();
        for (Long sid : stepIds) {
            MdRoutingStep s = allStepMap.get(sid);
            if (s == null) {
                throw new BizException("所选工序不属于本商品工艺路线");
            }
            selectedByUnit.computeIfAbsent(stepUnitMap.get(sid), k -> new ArrayList<>()).add(s);
        }

        // 已报数量 + 当前可报单元
        Map<Long, BigDecimal> reportedByStep = sumReportedByStep(tenantId, bundle.getId());
        Map<Integer, Integer> unitDone = new HashMap<>();
        BigDecimal bundleQty = bundle.getQty() == null ? BigDecimal.ZERO : bundle.getQty();
        for (MdRoutingStep s : allSteps) {
            BigDecimal reported = reportedByStep.getOrDefault(s.getId(), BigDecimal.ZERO);
            if (bundleQty.subtract(reported).max(BigDecimal.ZERO).compareTo(BigDecimal.ZERO) <= 0) {
                unitDone.merge(stepUnitMap.get(s.getId()), 1, Integer::sum);
            }
        }
        int activeUnit = -1;
        for (int i = 0; i < unitCounter; i++) {
            if (!iReadyDone(unitDone, unitTotal, i)) {
                activeUnit = i;
                break;
            }
        }
        if (activeUnit < 0) {
            throw new BizException("该扎所有工序已报满，无需重复报工");
        }

        // 顺序校验：必须从当前可报单元开始，连续选取，不能跳单元
        int minSelectedUnit = selectedByUnit.keySet().stream().min(Integer::compareTo).orElse(-1);
        if (minSelectedUnit != activeUnit) {
            if (minSelectedUnit < activeUnit) {
                throw new BizException("不能报已完成的工序，请从当前工序开始报工");
            }
            throw new BizException("不能跳过前面未报的工序，请从当前工序开始连续报工");
        }
        int maxSelectedUnit = selectedByUnit.keySet().stream().max(Integer::compareTo).orElse(-1);
        for (int u = minSelectedUnit; u <= maxSelectedUnit; u++) {
            if (!selectedByUnit.containsKey(u)) {
                throw new BizException("报工工序必须连续，不能跳过中间工序");
            }
        }
        // 并行组必须整组选
        for (Map.Entry<Integer, List<MdRoutingStep>> e : selectedByUnit.entrySet()) {
            int expected = unitTotal.getOrDefault(e.getKey(), 0);
            String group = StrUtil.trimToNull(e.getValue().get(0).getParallelGroup());
            if (group != null && e.getValue().size() != expected) {
                throw new BizException("并行工序必须整组一起报工：" + e.getValue().get(0).getStepName());
            }
        }

        // 数量校验：本次数量 <= 所选工序剩余数的最小值（一个数量用于所有选中工序）
        BigDecimal minRemain = BigDecimal.ZERO;
        boolean first = true;
        for (Long sid : stepIds) {
            BigDecimal remain = bundleQty.subtract(reportedByStep.getOrDefault(sid, BigDecimal.ZERO)).max(BigDecimal.ZERO);
            if (first || remain.compareTo(minRemain) < 0) {
                minRemain = remain;
                first = false;
            }
        }
        if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("报工数量必须大于 0");
        }
        if (qty.compareTo(minRemain) > 0) {
            throw new BizException("报工数量不能超过所选工序剩余数 " + minRemain.stripTrailingZeros().toPlainString() + " 件");
        }

        LoginUser user = AuthContext.get();
        LocalDateTime now = LocalDateTime.now();
        // 记账人：未指定或指定本人时记当前登录人；代报工仅限组长/主管
        String[] operator = resolveOperator(req, user, tenantId);
        String operatorId = operator[0];
        String operatorName = operator[1];

        // 班组从属合法性校验：订单/扎单派发给指定班组后，严格仅限该班组成员（工人）报工
        if (bundle.getTeamId() != null && StrUtil.isNotBlank(operatorId)) {
            try {
                Long workerUserId = Long.parseLong(operatorId);
                boolean isMember = teamMemberMapper.selectCount(Wrappers.<ProductionTeamMember>lambdaQuery()
                        .eq(ProductionTeamMember::getTenantId, tenantId)
                        .eq(ProductionTeamMember::getTeamId, bundle.getTeamId())
                        .eq(ProductionTeamMember::getUserId, workerUserId)) > 0;
                if (!isMember && (user == null || !user.isAdmin())) {
                    String teamName = StrUtil.isNotBlank(bundle.getTeamName()) ? bundle.getTeamName() : "指定班组";
                    throw new BizException("该扎单已派发给【" + teamName + "】，仅限本班组成员报工！报工人员【" + operatorName + "】不属于该班组");
                }
            } catch (NumberFormatException ignored) {}
        }

        boolean proxy = req.getOperatorId() != null && user != null && !req.getOperatorId().equals(user.getUserId());
        String remark = StrUtil.maxLength(StrUtil.emptyToNull(req.getRemark()), 180);
        if (proxy) {
            String note = "代报人：" + displayName(user);
            remark = StrUtil.isBlank(remark) ? note : remark + "（" + note + "）";
        }

        String reportSource = StrUtil.isNotBlank(req.getSource()) ? req.getSource().trim().toUpperCase() : "APP";
        // 逐工序写报工单 + 流转流水（每个工序一条，数量均为本次 qty）
        List<SewFlowVO> result = new ArrayList<>();
        for (Long sid : stepIds) {
            MdRoutingStep step = allStepMap.get(sid);
            CutReport report = new CutReport();
            report.setTenantId(tenantId);
            report.setReportNo(nextReportNo(tenantId));
            report.setReportType(ReportType.SEWING);
            report.setBundleId(bundle.getId());
            report.setBundleNo(bundle.getBundleNo());
            report.setRoutingId(step.getRoutingId());
            report.setRoutingStepId(step.getId());
            report.setStepCode(step.getStepCode());
            report.setStepName(step.getStepName());
            report.setPiecePrice(step.getPiecePrice());
            report.setWageAmount(step.getPiecePrice() == null ? null : step.getPiecePrice().multiply(qty));
            report.setWorkerId(operatorId);
            report.setCutPlanId(bundle.getCutPlanId());
            report.setCutPlanNo(bundle.getCutPlanNo());
            report.setBedId(bundle.getBedId());
            report.setBedNo(bundle.getBedNo());
            report.setTeamId(bundle.getTeamId());
            report.setTeamName(bundle.getTeamName());
            report.setProductNumber(bundle.getProductNumber());
            report.setProductName(bundle.getProductName());
            report.setTotalQty(qty);
            report.setSource(reportSource);
            report.setReportUser(operatorName);
            report.setReportTime(now);
            report.setRemark(remark);
            report.setCreatedTime(now);
            insertReportWithRetry(tenantId, report);

            CutBundleFlow flow = new CutBundleFlow();
            flow.setTenantId(tenantId);
            flow.setBundleId(bundle.getId());
            flow.setBundleNo(bundle.getBundleNo());
            flow.setAction(ACT_REPORT);
            flow.setRoutingId(step.getRoutingId());
            flow.setRoutingStepId(step.getId());
            flow.setStepSeq(step.getStepSeq());
            flow.setStepCode(step.getStepCode());
            flow.setStepName(step.getStepName());
            flow.setTeamId(bundle.getTeamId());
            flow.setTeamName(bundle.getTeamName());
            flow.setQty(qty);
            flow.setQualifiedQty(qty);
            flow.setDefectQty(BigDecimal.ZERO);
            flow.setReportId(report.getId());
            flow.setOperatorId(operatorId);
            flow.setOperatorName(operatorName);
            flow.setSource(reportSource);
            flow.setOccurredTime(now);
            flow.setRemark(remark);
            flowMapper.insert(flow);
            result.add(toFlowVO(flow));
        }

        // 完工判断：所有工序累计已报 >= 本扎件数则自动完工
        boolean allDone = true;
        for (MdRoutingStep s : allSteps) {
            BigDecimal reported = reportedByStep.getOrDefault(s.getId(), BigDecimal.ZERO);
            if (stepIds.contains(s.getId())) {
                reported = reported.add(qty);
            }
            if (bundleQty.subtract(reported).max(BigDecimal.ZERO).compareTo(BigDecimal.ZERO) > 0) {
                allDone = false;
            }
        }
        MdRoutingStep lastReported = allStepMap.get(stepIds.get(stepIds.size() - 1));
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<CutBundle> uw =
                Wrappers.<CutBundle>lambdaUpdate()
                        .eq(CutBundle::getId, bundle.getId())
                        .eq(CutBundle::getTenantId, tenantId)
                        .set(CutBundle::getCurrentStepSeq, lastReported == null ? null : lastReported.getStepSeq())
                        .set(CutBundle::getCurrentStepCode, lastReported == null ? null : lastReported.getStepCode())
                        .set(CutBundle::getCurrentStepName, lastReported == null ? null : lastReported.getStepName())
                        .set(bundle.getStatus() == null
                                        || BundleStatus.WAIT_ISSUE.is(bundle.getStatus())
                                        || BundleStatus.ISSUED.is(bundle.getStatus()),
                                CutBundle::getStatus, BundleStatus.IN_PROGRESS.code());
        if (allDone) {
            uw.set(CutBundle::getStatus, BundleStatus.FINISHED.code()).set(CutBundle::getFinishedTime, now);
        }
        bundleMapper.update(null, uw);

        log.info("[缝制报工] 扎 {} 报工 {} 道工序共 {} 次每次 {} 件，操作人 {}", bundleNo, stepIds.size(), result.size(), qty, operatorName);
        return result;
    }

    @Override
    public PageResult<SewFlowVO> flows(long page, long size, String keyword, String stepCode,
                                       LocalDate startDate, LocalDate endDate) {
        String tenantId = AuthContext.tenantId();
        IPage<CutBundleFlow> p = flowMapper.selectPage(new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<CutBundleFlow>lambdaQuery()
                        .eq(CutBundleFlow::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(stepCode), CutBundleFlow::getStepCode, stepCode)
                        .ge(startDate != null, CutBundleFlow::getOccurredTime,
                                startDate == null ? null : startDate.atStartOfDay())
                        .lt(endDate != null, CutBundleFlow::getOccurredTime,
                                endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(CutBundleFlow::getBundleNo, keyword)
                                .or().like(CutBundleFlow::getStepName, keyword)
                                .or().like(CutBundleFlow::getOperatorName, keyword))
                        .orderByDesc(CutBundleFlow::getId));
        List<SewFlowVO> rows = p.getRecords().stream().map(this::toFlowVO).collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<SewFlowSummaryVO> flowSummary(long page, long size, String keyword, String stepCode,
                                                    LocalDate startDate, LocalDate endDate) {
        String tenantId = AuthContext.tenantId();
        // 取符合筛选条件的全部流水（按 id 倒序），按扎号分组，第一条即最新动作
        List<CutBundleFlow> flows = flowMapper.selectList(Wrappers.<CutBundleFlow>lambdaQuery()
                .eq(CutBundleFlow::getTenantId, tenantId)
                .eq(StrUtil.isNotBlank(stepCode), CutBundleFlow::getStepCode, stepCode)
                .ge(startDate != null, CutBundleFlow::getOccurredTime,
                        startDate == null ? null : startDate.atStartOfDay())
                .lt(endDate != null, CutBundleFlow::getOccurredTime,
                        endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                .and(StrUtil.isNotBlank(keyword), w -> w.like(CutBundleFlow::getBundleNo, keyword)
                        .or().like(CutBundleFlow::getStepName, keyword)
                        .or().like(CutBundleFlow::getOperatorName, keyword))
                .orderByDesc(CutBundleFlow::getId));

        Map<String, CutBundleFlow> latestByBundle = new LinkedHashMap<>();
        Map<String, Integer> countByBundle = new HashMap<>();
        for (CutBundleFlow f : flows) {
            String no = f.getBundleNo();
            if (no == null) continue;
            latestByBundle.putIfAbsent(no, f);
            countByBundle.merge(no, 1, Integer::sum);
        }
        List<CutBundleFlow> latest = new ArrayList<>(latestByBundle.values());

        // 批量取扎包信息（颜色尺码/件数/状态）
        List<Long> bundleIds = latest.stream().map(CutBundleFlow::getBundleId)
                .filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, CutBundle> bundleMap = bundleIds.isEmpty() ? Map.of()
                : bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .in(CutBundle::getId, bundleIds))
                        .stream().collect(Collectors.toMap(CutBundle::getId, b -> b, (a, b) -> a));

        List<SewFlowSummaryVO> all = latest.stream().map(f -> {
            SewFlowSummaryVO vo = new SewFlowSummaryVO();
            vo.setBundleId(f.getBundleId());
            vo.setBundleNo(f.getBundleNo());
            vo.setLastAction(f.getAction());
            vo.setLastActionLabel(actionLabel(f.getAction()));
            vo.setLastStepName(f.getStepName());
            vo.setLastStepCode(f.getStepCode());
            vo.setLastOperatorName(f.getOperatorName());
            vo.setLastOccurredTime(f.getOccurredTime());
            vo.setFlowCount(countByBundle.getOrDefault(f.getBundleNo(), 0));
            CutBundle b = bundleMap.get(f.getBundleId());
            if (b != null) {
                vo.setProductName(b.getProductName());
                vo.setColorName(b.getColorName());
                vo.setSizeCode(b.getSizeCode());
                vo.setQty(b.getQty());
                vo.setStatus(b.getStatus());
            }
            return vo;
        }).collect(Collectors.toList());

        // 内存分页（latest 已按 id 倒序，即最新动作优先）
        long p = Math.max(page, 1);
        long s = Math.max(size, 1);
        int from = (int) Math.min((p - 1) * s, all.size());
        int to = (int) Math.min(from + s, all.size());
        return PageResult.of(new ArrayList<>(all.subList(from, to)), all.size(), p, s);
    }

    @Override
    public List<SewFlowVO> trace(String bundleNo) {
        String tenantId = AuthContext.tenantId();
        String no = StrUtil.trimToNull(bundleNo);
        if (no == null) {
            return new ArrayList<>();
        }
        return flowMapper.selectList(Wrappers.<CutBundleFlow>lambdaQuery()
                        .eq(CutBundleFlow::getTenantId, tenantId)
                        .eq(CutBundleFlow::getBundleNo, no)
                        .orderByAsc(CutBundleFlow::getId))
                .stream().map(this::toFlowVO).collect(Collectors.toList());
    }

    @Override
    public PageResult<SewScanVO> board(long page, long size, String productNumber, String stepCode) {
        String tenantId = AuthContext.tenantId();
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CutBundle> p =
                bundleMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                                Math.max(page, 1), Math.max(size, 1)),
                        Wrappers.<CutBundle>lambdaQuery()
                                .eq(CutBundle::getTenantId, tenantId)
                                .eq(StrUtil.isNotBlank(productNumber), CutBundle::getProductNumber, productNumber)
                                .eq(StrUtil.isNotBlank(stepCode), CutBundle::getCurrentStepCode, stepCode)
                                .in(CutBundle::getStatus, BundleStatus.WAIT_ISSUE.code(), BundleStatus.IN_PROGRESS.code(),
                                        BundleStatus.ISSUED.code(), BundleStatus.OUTSOURCE.code())
                                .orderByAsc(CutBundle::getCurrentStepSeq, CutBundle::getId));
        List<SewScanVO> rows = p.getRecords().stream().map(bundle -> {
            SewScanVO vo = toScanVO(bundle);
            vo.setSteps(new ArrayList<>());
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<SewScanVO> issued(long page, long size, String teamName, String productNumber) {
        String tenantId = AuthContext.tenantId();
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CutBundle> p =
                bundleMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                                Math.max(page, 1), Math.max(size, 1)),
                        Wrappers.<CutBundle>lambdaQuery()
                                .eq(CutBundle::getTenantId, tenantId)
                                .eq(StrUtil.isNotBlank(productNumber), CutBundle::getProductNumber, productNumber)
                                .like(StrUtil.isNotBlank(teamName), CutBundle::getTeamName, teamName)
                                .in(CutBundle::getStatus, BundleStatus.ISSUED.code(), BundleStatus.IN_PROGRESS.code())
                                .orderByDesc(CutBundle::getIssuedTime));
        List<SewScanVO> rows = p.getRecords().stream().map(bundle -> {
            SewScanVO vo = toScanVO(bundle);
            vo.setSteps(new ArrayList<>());
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<SewScanVO> issuable(long page, long size, String productNumber) {
        String tenantId = AuthContext.tenantId();
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CutBundle> p =
                bundleMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                                Math.max(page, 1), Math.max(size, 1)),
                        Wrappers.<CutBundle>lambdaQuery()
                                .eq(CutBundle::getTenantId, tenantId)
                                .eq(StrUtil.isNotBlank(productNumber), CutBundle::getProductNumber, productNumber)
                                .eq(CutBundle::getStatus, BundleStatus.WAIT_ISSUE.code())
                                .orderByAsc(CutBundle::getId));
        List<SewScanVO> rows = p.getRecords().stream().map(bundle -> {
            SewScanVO vo = toScanVO(bundle);
            vo.setSteps(new ArrayList<>());
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SewIssueVO issue(SewIssueReq req) {
        String tenantId = AuthContext.tenantId();
        LoginUser user = AuthContext.get();
        String operatorName = displayName(user);
        LocalDateTime now = LocalDateTime.now();
        int issued = 0;
        int skipped = 0;

        for (Long bundleId : req.getBundleIds()) {
            CutBundle bundle = bundleMapper.selectOne(Wrappers.<CutBundle>lambdaQuery()
                    .eq(CutBundle::getId, bundleId)
                    .eq(CutBundle::getTenantId, tenantId)
                    .last("LIMIT 1"));
            if (bundle == null || !BundleStatus.WAIT_ISSUE.is(bundle.getStatus())) {
                skipped++;
                continue;
            }
            // 更新扎包：已发扎 + 班组快照
            bundleMapper.update(null, Wrappers.<CutBundle>lambdaUpdate()
                    .eq(CutBundle::getId, bundle.getId())
                    .eq(CutBundle::getTenantId, tenantId)
                    .set(CutBundle::getStatus, BundleStatus.ISSUED.code())
                    .set(CutBundle::getTeamId, req.getTeamId())
                    .set(CutBundle::getTeamName, req.getTeamName())
                    .set(CutBundle::getIssuedBy, operatorName)
                    .set(CutBundle::getIssuedTime, now));

            // 写流转轨迹（发扎动作）
            CutBundleFlow flow = new CutBundleFlow();
            flow.setTenantId(tenantId);
            flow.setBundleId(bundle.getId());
            flow.setBundleNo(bundle.getBundleNo());
            flow.setAction(FlowAction.ISSUE);
            flow.setTeamId(req.getTeamId());
            flow.setTeamName(req.getTeamName());
            flow.setQty(bundle.getQty());
            flow.setOperatorName(operatorName);
            flow.setSource(SOURCE_PC);
            flow.setOccurredTime(now);
            flow.setRemark(StrUtil.maxLength(StrUtil.emptyToNull(req.getRemark()), 200));
            flowMapper.insert(flow);
            issued++;
        }
        log.info("[发扎] 成功 {} 扎，跳过 {} 扎，班组 {}", issued, skipped, req.getTeamName());
        SewIssueVO vo = new SewIssueVO();
        vo.setIssuedCount(issued);
        vo.setSkippedCount(skipped);
        return vo;
    }

    // ======================== 内部方法 ========================

    private CutBundle findBundle(String tenantId, String bundleNo) {
        if (bundleNo == null) {
            throw new BizException("请扫描扎号");
        }
        CutBundle bundle = bundleMapper.selectOne(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getTenantId, tenantId)
                .eq(CutBundle::getBundleNo, bundleNo)
                .last("LIMIT 1"));
        if (bundle == null) {
            throw new BizException("扎号不存在：" + bundleNo);
        }
        return bundle;
    }

    private SewScanVO toScanVO(CutBundle bundle) {
        SewScanVO vo = new SewScanVO();
        vo.setBundleId(bundle.getId());
        vo.setBundleNo(bundle.getBundleNo());
        vo.setCutPlanNo(bundle.getCutPlanNo());
        vo.setBedNo(bundle.getBedNo());
        vo.setProductNumber(bundle.getProductNumber());
        vo.setProductName(bundle.getProductName());
        vo.setColorName(bundle.getColorName());
        vo.setSizeCode(bundle.getSizeCode());
        vo.setQty(bundle.getQty());
        vo.setStatus(bundle.getStatus());
        vo.setTeamName(bundle.getTeamName());
        vo.setCurrentStepName(bundle.getCurrentStepName());
        vo.setSteps(new ArrayList<>());
        return vo;
    }

    private SewStepVO toStepVO(MdRoutingStep step) {
        SewStepVO vo = new SewStepVO();
        vo.setStepId(step.getId());
        vo.setStepSeq(step.getStepSeq());
        vo.setStepCode(step.getStepCode());
        vo.setStepName(step.getStepName());
        vo.setCategoryName(step.getCategoryName());
        vo.setPiecePrice(step.getPiecePrice());
        vo.setIsQcPoint(step.getIsQcPoint());
        return vo;
    }

    private SewFlowVO toFlowVO(CutBundleFlow flow) {
        SewFlowVO vo = new SewFlowVO();
        vo.setId(flow.getId());
        vo.setBundleId(flow.getBundleId());
        vo.setBundleNo(flow.getBundleNo());
        vo.setAction(flow.getAction());
        vo.setActionLabel(actionLabel(flow.getAction()));
        vo.setRoutingStepId(flow.getRoutingStepId());
        vo.setStepSeq(flow.getStepSeq());
        vo.setStepCode(flow.getStepCode());
        vo.setStepName(flow.getStepName());
        vo.setTeamId(flow.getTeamId());
        vo.setTeamName(flow.getTeamName());
        vo.setQty(flow.getQty());
        vo.setQualifiedQty(flow.getQualifiedQty());
        vo.setDefectQty(flow.getDefectQty());
        vo.setReportId(flow.getReportId());
        vo.setOperatorName(flow.getOperatorName());
        vo.setSource(flow.getSource());
        vo.setOccurredTime(flow.getOccurredTime());
        vo.setRemark(flow.getRemark());
        return vo;
    }

    private String actionLabel(String action) {
        if (FlowAction.ISSUE.equals(action)) return "发扎";
        if (FlowAction.REPORT.equals(action)) return "工序报工";
        if (FlowAction.QC.equals(action)) return "质检";
        if (FlowAction.VOID.equals(action)) return "作废";
        if (FlowAction.OUTSOURCE_SEND.equals(action)) return "委外发出";
        if (FlowAction.OUTSOURCE_RETURN.equals(action)) return "委外回收";
        if (FlowAction.OUTSOURCE_INSPECT.equals(action)) return "外协回厂质检";
        if (FlowAction.OUTSOURCE_RESEND.equals(action)) return "返工再发出";
        if (FlowAction.OUTSOURCE_CANCEL.equals(action)) return "已取消";
        if (FlowAction.OUTSOURCE_CLOSE.equals(action)) return "结束委外";
        return action;
    }

    private void insertReportWithRetry(String tenantId, CutReport report) {
        for (int attempt = 1; attempt <= REPORT_NO_MAX_RETRY; attempt++) {
            report.setId(null);
            report.setReportNo(nextReportNo(tenantId));
            try {
                reportMapper.insert(report);
                return;
            } catch (DuplicateKeyException e) {
                if (attempt == 3) {
                    throw new BizException("报工单号生成冲突，请稍后重试");
                }
            }
        }
    }

    private String nextReportNo(String tenantId) {
        String prefix = "RPT" + LocalDate.now().format(NO_DATE);
        List<CutReport> list = reportMapper.selectList(Wrappers.<CutReport>lambdaQuery()
                .eq(CutReport::getTenantId, tenantId)
                .likeRight(CutReport::getReportNo, prefix)
                .select(CutReport::getReportNo));
        int max = 0;
        for (CutReport r : list) {
            String no = r.getReportNo();
            if (no == null || no.length() <= prefix.length()) continue;
            try {
                max = Math.max(max, Integer.parseInt(no.substring(prefix.length())));
            } catch (NumberFormatException ignored) {
            }
        }
        return prefix + String.format("%03d", max + 1);
    }

    /**
     * 今日工况统计：任务池 + 今日报工 + 计件口径 + 质检工作量
     *
     * <p>计件口径：报工金额 = 数量 × 工序金额；所在工段最后一道工序带质检点时，
     * 需该扎该工段质检 PASS 后才计入「可结算」，否则报工即计入；其余进「待质检」。</p>
     */
    @Override
    public TodayWorkStatsVO todayStats() {
        String tenantId = AuthContext.tenantId();
        LoginUser user = AuthContext.get();
        String workerId = user != null && user.getUserId() != null ? String.valueOf(user.getUserId()) : null;
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();

        TodayWorkStatsVO vo = new TodayWorkStatsVO();

        // 1. 待加工任务池（待发扎/已发扎/在制）
        List<CutBundle> tasks = bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getTenantId, tenantId)
                .in(CutBundle::getStatus, BundleStatus.WAIT_ISSUE.code(), BundleStatus.ISSUED.code(), BundleStatus.IN_PROGRESS.code()));
        vo.setTaskBundleCount((long) tasks.size());
        vo.setTaskPieceCount(tasks.stream()
                .map(CutBundle::getQty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 任务池涉及的订单（含已完工扎）：有哪些订单 · 需多少 · 已制多少
        List<String> planNos = tasks.stream()
                .map(CutBundle::getCutPlanNo)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        List<CutBundle> orderBundles = planNos.isEmpty() ? tasks
                : bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .in(CutBundle::getCutPlanNo, planNos)
                        .orderByAsc(CutBundle::getId));
        Map<String, TodayWorkStatsVO.OrderItem> orderMap = new LinkedHashMap<>();
        for (CutBundle b : orderBundles) {
            String key = StrUtil.blankToDefault(b.getCutPlanNo(),
                    StrUtil.blankToDefault(b.getProductNumber(), "其他"));
            TodayWorkStatsVO.OrderItem item = orderMap.computeIfAbsent(key, k -> {
                TodayWorkStatsVO.OrderItem o = new TodayWorkStatsVO.OrderItem();
                o.setCutPlanNo(b.getCutPlanNo());
                o.setProductNumber(b.getProductNumber());
                o.setProductName(b.getProductName());
                o.setBundleCount(0L);
                o.setNeedQty(BigDecimal.ZERO);
                o.setDoneQty(BigDecimal.ZERO);
                o.setMyTodayQty(BigDecimal.ZERO);
                return o;
            });
            item.setBundleCount(item.getBundleCount() + 1);
            if (b.getQty() != null) {
                item.setNeedQty(item.getNeedQty().add(b.getQty()));
                if (BundleStatus.FINISHED.is(b.getStatus())) {
                    item.setDoneQty(item.getDoneQty().add(b.getQty()));
                }
            }
        }
        vo.setOrderList(new ArrayList<>(orderMap.values()));

        // 2. 今日报工（当前登录人）
        List<CutReport> reports = reportMapper.selectList(Wrappers.<CutReport>lambdaQuery()
                .eq(CutReport::getTenantId, tenantId)
                .eq(workerId != null, CutReport::getWorkerId, workerId)
                .ge(CutReport::getReportTime, dayStart)
                .orderByAsc(CutReport::getId));
        vo.setReportBundleCount(reports.stream()
                .map(CutReport::getBundleNo)
                .filter(Objects::nonNull)
                .distinct()
                .count());
        vo.setReportQty(reports.stream()
                .map(CutReport::getTotalQty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 我给每个订单今日报了多少
        for (CutReport r : reports) {
            String key = StrUtil.blankToDefault(r.getCutPlanNo(),
                    StrUtil.blankToDefault(r.getProductNumber(), "其他"));
            TodayWorkStatsVO.OrderItem item = orderMap.get(key);
            if (item != null && r.getTotalQty() != null) {
                item.setMyTodayQty(item.getMyTodayQty().add(r.getTotalQty()));
            }
        }

        // 3. 计件口径：工段最后一道工序的质检点决定该工段是否需质检合格才计酬
        List<Long> routingIds = reports.stream()
                .map(CutReport::getRoutingId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<String, Boolean> qcGateByStage = new HashMap<>();
        if (!routingIds.isEmpty()) {
            List<MdRoutingStep> allSteps = routingStepMapper.selectList(Wrappers.<MdRoutingStep>lambdaQuery()
                    .eq(MdRoutingStep::getTenantId, tenantId)
                    .in(MdRoutingStep::getRoutingId, routingIds));
            Map<String, MdRoutingStep> lastStepByStage = new LinkedHashMap<>();
            for (MdRoutingStep s : allSteps) {
                String key = s.getRoutingId() + "|" + stageOf(s.getStepCode());
                MdRoutingStep cur = lastStepByStage.get(key);
                if (cur == null || (s.getStepSeq() != null && cur.getStepSeq() != null && s.getStepSeq() > cur.getStepSeq())) {
                    lastStepByStage.put(key, s);
                }
            }
            lastStepByStage.forEach((key, step) ->
                    qcGateByStage.put(key, step.getIsQcPoint() != null && step.getIsQcPoint() == 1));
        }

        Set<String> qcPassed = new HashSet<>();
        Set<String> bundleNos = reports.stream()
                .map(CutReport::getBundleNo)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (!bundleNos.isEmpty()) {
            qcRecordMapper.selectList(Wrappers.<QcRecord>lambdaQuery()
                            .eq(QcRecord::getTenantId, tenantId)
                            .in(QcRecord::getBundleNo, bundleNos)
                            .eq(QcRecord::getInspectResult, QcInspectResult.PASS.code()))
                    .forEach(q -> qcPassed.add(q.getBundleNo() + "|" + q.getInspectType()));
        }

        BigDecimal qualified = BigDecimal.ZERO;
        BigDecimal pending = BigDecimal.ZERO;
        List<TodayWorkStatsVO.WageItem> items = new ArrayList<>();
        for (CutReport r : reports) {
            String stage = stageOf(r.getStepCode());
            boolean needQc = qcGateByStage.getOrDefault(r.getRoutingId() + "|" + stage, false);
            boolean ok = !needQc || qcPassed.contains(r.getBundleNo() + "|" + stage);
            BigDecimal amount = r.getWageAmount() != null ? r.getWageAmount() : BigDecimal.ZERO;
            if (ok) {
                qualified = qualified.add(amount);
            } else {
                pending = pending.add(amount);
            }
            TodayWorkStatsVO.WageItem item = new TodayWorkStatsVO.WageItem();
            item.setBundleNo(r.getBundleNo());
            item.setStepName(r.getStepName());
            item.setQty(r.getTotalQty());
            item.setPiecePrice(r.getPiecePrice());
            item.setAmount(amount);
            item.setQualified(ok);
            items.add(item);
        }
        vo.setWageQualified(qualified);
        vo.setWagePending(pending);
        vo.setWageItems(items);

        // 4. 今日质检工作量（当前登录人作为检验员；代报记录按姓名归属）
        String userName = user == null ? null : displayName(user);
        List<QcRecord> qcList = qcRecordMapper.selectList(Wrappers.<QcRecord>lambdaQuery()
                .eq(QcRecord::getTenantId, tenantId)
                .ge(QcRecord::getInspectTime, dayStart)
                .and(workerId != null || userName != null, w -> {
                    if (workerId != null) {
                        w.eq(QcRecord::getInspectorId, Long.parseLong(workerId));
                    }
                    if (userName != null) {
                        w.or().eq(QcRecord::getInspectorName, userName);
                    }
                }));
        vo.setInspectionCount((long) qcList.size());
        vo.setInspectionPieces(qcList.stream()
                .map(QcRecord::getTotalBatchQty)
                .filter(Objects::nonNull)
                .reduce(0, Integer::sum));
        return vo;
    }

    /** 报工工序所属工段：CUT-裁剪 / SEW-缝制 / PACK-后道（整烫/包装） */
    private String stageOf(String stepCode) {
        WorkSection section = WorkSection.ofStepCode(stepCode);
        return (section == null ? WorkSection.PACK : section).code();
    }

    /**
     * 解析报工记账人：未指定或指定本人时记当前登录人；
     * 代报工仅限组长/主管，且代报对象必须是本租户在职员工
     */
    private String[] resolveOperator(SewReportSubmitReq req, LoginUser caller, String tenantId) {
        Long callerId = caller != null ? caller.getUserId() : null;
        Long reqOperatorId = req.getOperatorId();
        if (reqOperatorId == null || reqOperatorId.equals(callerId)) {
            return new String[]{callerId == null ? null : String.valueOf(callerId), displayName(caller)};
        }
        if (!isLeaderOrAdmin(caller, tenantId)) {
            throw new BizException("仅组长/主管可以代报工");
        }
        SysUser operator = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getId, reqOperatorId)
                .eq(SysUser::getTenantId, tenantId));
        if (operator == null || operator.getStatus() == null || operator.getStatus() != 1) {
            throw new BizException("代报员工不存在或已停用");
        }
        String name = StrUtil.isNotBlank(operator.getRealName()) ? operator.getRealName() : operator.getUsername();
        return new String[]{String.valueOf(operator.getId()), name};
    }

    /**
     * 组长/主管判定：优先按用户级移动端工位视角（LEADER 组长 / MANAGER 车间主任 / BOSS 老板），
     * 未配置视角的旧账号兼容按角色编码（ADMIN / PROD_MANAGER / CUT_LEADER / TEAM_LEADER）判定
     */
    private boolean isLeaderOrAdmin(LoginUser caller, String tenantId) {
        if (caller == null) {
            return false;
        }
        if (caller.isAdmin()) {
            return true;
        }
        if (caller.getUserId() == null) {
            return false;
        }
        SysUser callerUser = userMapper.selectById(caller.getUserId());
        if (callerUser != null && StrUtil.isNotBlank(callerUser.getMobileView())) {
            return MobileView.LEADER.equals(callerUser.getMobileView())
                    || MobileView.MANAGER.equals(callerUser.getMobileView())
                    || MobileView.BOSS.equals(callerUser.getMobileView());
        }
        List<SysUserRole> relations = userRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getUserId, caller.getUserId())
                .eq(SysUserRole::getTenantId, tenantId));
        if (relations == null || relations.isEmpty()) {
            return false;
        }
        List<Long> roleIds = relations.stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (roleIds.isEmpty()) {
            return false;
        }
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        return roles != null && roles.stream()
                .filter(r -> r.getStatus() == null || r.getStatus() == 1)
                .map(SysRole::getRoleCode)
                .filter(StrUtil::isNotBlank)
                .anyMatch(code -> "ADMIN".equals(code) || "PROD_MANAGER".equals(code)
                        || "CUT_LEADER".equals(code) || "TEAM_LEADER".equals(code));
    }

    private String displayName(LoginUser user) {
        if (user == null) return "system";
        return StrUtil.blankToDefault(user.getRealName(), user.getUsername());
    }
}
