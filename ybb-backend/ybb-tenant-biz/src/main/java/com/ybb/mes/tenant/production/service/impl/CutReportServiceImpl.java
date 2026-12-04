package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.constant.CutPlanStatus;
import com.ybb.mes.common.constant.ReportType;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanBedMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanSizeMapper;
import com.ybb.mes.tenant.production.mapper.CutReportMapper;
import com.ybb.mes.tenant.production.mapper.CutReportSizeMapper;
import com.ybb.mes.tenant.production.mapper.PsScheduleItemMapper;
import com.ybb.mes.tenant.production.model.dto.CutReportSizeReq;
import com.ybb.mes.tenant.production.model.dto.CutReportSubmitReq;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.entity.CutPlan;
import com.ybb.mes.tenant.production.model.entity.CutPlanBed;
import com.ybb.mes.tenant.production.model.entity.CutPlanSize;
import com.ybb.mes.tenant.production.model.entity.CutReport;
import com.ybb.mes.tenant.production.model.entity.CutReportSize;
import com.ybb.mes.tenant.production.model.entity.PsScheduleItem;
import com.ybb.mes.tenant.production.model.vo.CutBedTicketSizeVO;
import com.ybb.mes.tenant.production.model.vo.CutBedTicketVO;
import com.ybb.mes.tenant.production.model.vo.CutReportSizeVO;
import com.ybb.mes.tenant.production.model.vo.CutReportVO;
import com.ybb.mes.tenant.production.model.vo.ReportSummaryVO;
import com.ybb.mes.tenant.production.service.CutReportService;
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
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 裁剪报工服务实现
 *
 * <p>报工按床次提交，扫码（工票令牌）与电脑端（床次ID）共用同一套逻辑：
 * 逐条校验剩余可报数量，累计回写尺码明细、床次、计划与排产明细，超报直接拦截。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CutReportServiceImpl implements CutReportService {

    private final CutReportMapper reportMapper;
    private final CutReportSizeMapper reportSizeMapper;
    private final CutBundleMapper bundleMapper;
    private final CutPlanMapper planMapper;
    private final CutPlanBedMapper bedMapper;
    private final CutPlanSizeMapper sizeMapper;
    private final PsScheduleItemMapper scheduleItemMapper;

    private static final DateTimeFormatter NO_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    public PageResult<CutReportVO> page(long current, long size, String keyword, String reportType,
                                        LocalDate startDate, LocalDate endDate) {
        String tenantId = AuthContext.tenantId();
        Page<CutReport> page = reportMapper.selectPage(new Page<>(Math.max(current, 1), Math.max(size, 1)),
                Wrappers.<CutReport>lambdaQuery()
                        .eq(CutReport::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(reportType), CutReport::getReportType, reportType)
                        .ge(startDate != null, CutReport::getReportTime,
                                startDate == null ? null : startDate.atStartOfDay())
                        .lt(endDate != null, CutReport::getReportTime,
                                endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(CutReport::getReportNo, keyword)
                                .or().like(CutReport::getCutPlanNo, keyword)
                                .or().like(CutReport::getBedNo, keyword)
                                .or().like(CutReport::getProductNumber, keyword)
                                .or().like(CutReport::getProductName, keyword))
                        .orderByDesc(CutReport::getId));

        List<CutReport> records = page.getRecords();
        List<CutReportVO> rows = records.stream().map(this::toVO).collect(Collectors.toList());
        fillColorSize(tenantId, records, rows);
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 列表填充颜色/尺码：
     * 缝制报工——按 bundleId 取该扎的颜色、尺码（一扎=一色一码）；
     * 裁剪报工——按 reportId 取尺码明细，颜色与尺码分别去重合并（一条单含多色多码）。
     */
    private void fillColorSize(String tenantId, List<CutReport> records, List<CutReportVO> rows) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> sewingBundleIds = records.stream()
                .filter(r -> ReportType.SEWING.equals(r.getReportType()) && r.getBundleId() != null)
                .map(CutReport::getBundleId).distinct().collect(Collectors.toList());
        List<Long> cuttingReportIds = records.stream()
                .filter(r -> !ReportType.SEWING.equals(r.getReportType()))
                .map(CutReport::getId).collect(Collectors.toList());

        Map<Long, CutBundle> bundleMap = sewingBundleIds.isEmpty() ? Map.of()
                : bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .in(CutBundle::getId, sewingBundleIds))
                        .stream().collect(Collectors.toMap(CutBundle::getId, Function.identity(), (a, b) -> a));
        Map<Long, List<CutReportSize>> sizesByReport = cuttingReportIds.isEmpty() ? Map.of()
                : reportSizeMapper.selectList(Wrappers.<CutReportSize>lambdaQuery()
                        .eq(CutReportSize::getTenantId, tenantId)
                        .in(CutReportSize::getReportId, cuttingReportIds))
                        .stream().collect(Collectors.groupingBy(CutReportSize::getReportId));

        for (int i = 0; i < records.size(); i++) {
            CutReport r = records.get(i);
            CutReportVO vo = rows.get(i);
            if (ReportType.SEWING.equals(r.getReportType())) {
                CutBundle bundle = bundleMap.get(r.getBundleId());
                if (bundle != null) {
                    vo.setColorName(bundle.getColorName());
                    vo.setSizeCode(bundle.getSizeCode());
                }
            } else {
                List<CutReportSize> sizes = sizesByReport.get(r.getId());
                if (sizes != null) {
                    Set<String> colors = new LinkedHashSet<>();
                    Set<String> sizeCodes = new LinkedHashSet<>();
                    for (CutReportSize s : sizes) {
                        if (StrUtil.isNotBlank(s.getColorName())) colors.add(s.getColorName());
                        if (StrUtil.isNotBlank(s.getSizeCode())) sizeCodes.add(s.getSizeCode());
                    }
                    vo.setColorName(String.join("/", colors));
                    vo.setSizeCode(String.join("/", sizeCodes));
                }
            }
        }
    }

    @Override
    public ReportSummaryVO summary(String reportType) {
        String tenantId = AuthContext.tenantId();
        List<CutReport> rows = reportMapper.selectList(Wrappers.<CutReport>lambdaQuery()
                .eq(CutReport::getTenantId, tenantId)
                .eq(StrUtil.isNotBlank(reportType), CutReport::getReportType, reportType)
                .select(CutReport::getTotalQty, CutReport::getReportTime, CutReport::getReportUser));

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        BigDecimal todayQty = BigDecimal.ZERO;
        BigDecimal monthQty = BigDecimal.ZERO;
        Set<String> users = new HashSet<>();
        int todayReportCount = 0;
        for (CutReport report : rows) {
            LocalDateTime time = report.getReportTime();
            if (time == null) {
                continue;
            }
            BigDecimal qty = nullToZero(report.getTotalQty());
            if (!time.isBefore(monthStart)) {
                monthQty = monthQty.add(qty);
                if (!time.isBefore(todayStart)) {
                    todayQty = todayQty.add(qty);
                    todayReportCount++;
                    if (StrUtil.isNotBlank(report.getReportUser())) {
                        users.add(report.getReportUser());
                    }
                }
            }
        }

        ReportSummaryVO vo = new ReportSummaryVO();
        vo.setTodayQty(todayQty);
        vo.setMonthQty(monthQty);
        vo.setReportCount((long) todayReportCount);
        vo.setUserCount((long) users.size());
        return vo;
    }

    @Override
    public CutReportVO detail(Long id) {
        String tenantId = AuthContext.tenantId();
        CutReport report = reportMapper.selectOne(Wrappers.<CutReport>lambdaQuery()
                .eq(CutReport::getId, id)
                .eq(CutReport::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (report == null) {
            throw new BizException("报工单不存在");
        }
        CutReportVO vo = toVO(report);
        List<CutReportSize> sizes = reportSizeMapper.selectList(Wrappers.<CutReportSize>lambdaQuery()
                .eq(CutReportSize::getTenantId, tenantId)
                .eq(CutReportSize::getReportId, id)
                .orderByAsc(CutReportSize::getId));
        vo.setSizes(sizes.stream().map(this::toSizeVO).collect(Collectors.toList()));

        // 颜色/尺码：缝制取扎包快照（详情的尺码明细表对缝制为空，用单值展示）；裁剪合并各尺码明细
        if (ReportType.SEWING.equals(report.getReportType()) && report.getBundleId() != null) {
            CutBundle bundle = bundleMapper.selectOne(Wrappers.<CutBundle>lambdaQuery()
                    .eq(CutBundle::getId, report.getBundleId())
                    .eq(CutBundle::getTenantId, tenantId)
                    .last("LIMIT 1"));
            if (bundle != null) {
                vo.setColorName(bundle.getColorName());
                vo.setSizeCode(bundle.getSizeCode());
                // 缝制报工不写 cut_report_size，用扎包快照补一条尺码明细，
                // 让详情的"尺码明细"表对缝制报工也有数据（一扎=一色一码，件数=本次报工量）
                CutReportSizeVO sizeVO = new CutReportSizeVO();
                sizeVO.setCutPlanSizeId(bundle.getCutPlanSizeId());
                sizeVO.setColorName(bundle.getColorName());
                sizeVO.setSizeCode(bundle.getSizeCode());
                sizeVO.setReportQty(report.getTotalQty());
                vo.setSizes(java.util.Collections.singletonList(sizeVO));
            }
        } else {
            Set<String> colors = new LinkedHashSet<>();
            Set<String> sizeCodes = new LinkedHashSet<>();
            for (CutReportSize s : sizes) {
                if (StrUtil.isNotBlank(s.getColorName())) colors.add(s.getColorName());
                if (StrUtil.isNotBlank(s.getSizeCode())) sizeCodes.add(s.getSizeCode());
            }
            vo.setColorName(String.join("/", colors));
            vo.setSizeCode(String.join("/", sizeCodes));
        }
        return vo;
    }

    @Override
    public CutBedTicketVO bedTicket(String token, Long bedId) {
        String tenantId = AuthContext.tenantId();
        CutPlanBed bed = findBed(tenantId, token, bedId);
        CutPlan plan = planMapper.selectOne(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getId, bed.getCutPlanId())
                .eq(CutPlan::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (plan == null) {
            throw new BizException("工票对应的裁剪计划不存在");
        }
        List<CutPlanSize> sizes = listBedSizes(tenantId, bed.getId());

        CutBedTicketVO vo = new CutBedTicketVO();
        vo.setCutPlanId(plan.getId());
        vo.setCutPlanNo(plan.getCutPlanNo());
        vo.setScheduleNo(plan.getScheduleNo());
        vo.setProductNumber(plan.getProductNumber());
        vo.setProductName(plan.getProductName());
        vo.setTeamName(plan.getTeamName());
        vo.setCutDate(plan.getCutDate());
        vo.setStatus(plan.getStatus());
        vo.setBedId(bed.getId());
        vo.setBedNo(bed.getBedNo());
        vo.setLayerCount(bed.getLayerCount());
        vo.setPlanQty(nullToZero(bed.getPlanQty()));
        vo.setActualQty(nullToZero(bed.getActualQty()));
        vo.setQrToken(bed.getQrToken());

        List<CutBedTicketSizeVO> sizeVOs = new ArrayList<>();
        boolean anyRemain = false;
        for (CutPlanSize size : sizes) {
            CutBedTicketSizeVO sizeVO = new CutBedTicketSizeVO();
            sizeVO.setCutPlanSizeId(size.getId());
            sizeVO.setColorName(size.getColorName());
            sizeVO.setSizeCode(size.getSizeCode());
            sizeVO.setPlanQty(nullToZero(size.getPlanQty()));
            sizeVO.setActualQty(nullToZero(size.getActualQty()));
            BigDecimal remain = nullToZero(size.getPlanQty()).subtract(nullToZero(size.getActualQty()));
            sizeVO.setRemainQty(remain.max(BigDecimal.ZERO));
            if (remain.signum() > 0) {
                anyRemain = true;
            }
            sizeVOs.add(sizeVO);
        }
        vo.setSizes(sizeVOs);
        vo.setReportable(CutPlanStatus.CONFIRMED.equals(plan.getStatus()) && anyRemain);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CutReportVO submit(CutReportSubmitReq req) {
        String tenantId = AuthContext.tenantId();
        CutPlanBed bed = findBed(tenantId, req.getToken(), req.getBedId());
        if (req.getCutPlanId() != null && !req.getCutPlanId().equals(bed.getCutPlanId())) {
            throw new BizException("床次与裁剪计划不匹配");
        }
        CutPlan plan = planMapper.selectOne(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getId, bed.getCutPlanId())
                .eq(CutPlan::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (plan == null) {
            throw new BizException("裁剪计划不存在");
        }
        if (!CutPlanStatus.CONFIRMED.equals(plan.getStatus())) {
            throw new BizException("只有已下达的裁剪计划可以报工");
        }

        List<CutPlanSize> bedSizes = listBedSizes(tenantId, bed.getId());
        Map<Long, CutPlanSize> sizeMap = bedSizes.stream()
                .collect(Collectors.toMap(CutPlanSize::getId, item -> item));
        Set<Long> seen = new HashSet<>();
        List<CutReportSize> rows = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CutReportSizeReq sizeReq : req.getSizes()) {
            CutPlanSize size = sizeMap.get(sizeReq.getCutPlanSizeId());
            if (size == null) {
                throw new BizException("报工尺码不属于当前床次，请刷新后重试");
            }
            if (!seen.add(size.getId())) {
                throw new BizException("同一颜色尺码不能重复报工");
            }
            BigDecimal qty = nullToZero(sizeReq.getReportQty());
            if (qty.signum() < 0) {
                throw new BizException("报工数量不能为负数");
            }
            if (qty.signum() == 0) {
                continue;
            }
            BigDecimal remain = nullToZero(size.getPlanQty()).subtract(nullToZero(size.getActualQty()));
            if (qty.compareTo(remain) > 0) {
                throw new BizException("颜色 [" + StrUtil.blankToDefault(size.getColorName(), "-")
                        + "] 尺码 [" + StrUtil.blankToDefault(size.getSizeCode(), "-")
                        + "] 剩余可报工 " + remain.stripTrailingZeros().toPlainString() + " 件");
            }
            CutReportSize row = new CutReportSize();
            row.setTenantId(tenantId);
            row.setCutPlanSizeId(size.getId());
            row.setColorName(size.getColorName());
            row.setSizeCode(size.getSizeCode());
            row.setReportQty(qty);
            rows.add(row);
            total = total.add(qty);
        }
        if (rows.isEmpty()) {
            throw new BizException("请填写报工数量");
        }

        CutReport report = new CutReport();
        report.setTenantId(tenantId);
        report.setReportType(ReportType.CUTTING);
        report.setCutPlanId(plan.getId());
        report.setCutPlanNo(plan.getCutPlanNo());
        report.setBedId(bed.getId());
        report.setBedNo(bed.getBedNo());
        report.setTeamId(plan.getTeamId());
        report.setTeamName(plan.getTeamName());
        report.setProductNumber(plan.getProductNumber());
        report.setProductName(plan.getProductName());
        report.setTotalQty(total);
        report.setSource(StrUtil.isNotBlank(req.getToken()) ? "QR" : "PC");
        report.setReportUser(displayName(AuthContext.get()));
        report.setReportTime(LocalDateTime.now());
        report.setRemark(StrUtil.maxLength(StrUtil.emptyToNull(req.getRemark()), 250));
        insertWithNo(tenantId, report);

        for (CutReportSize row : rows) {
            row.setReportId(report.getId());
            reportSizeMapper.insert(row);

            int sizeUpdated = sizeMapper.update(null, Wrappers.<CutPlanSize>lambdaUpdate()
                    .eq(CutPlanSize::getId, row.getCutPlanSizeId())
                    .eq(CutPlanSize::getTenantId, tenantId)
                    .apply("actual_qty + {0} <= plan_qty", row.getReportQty())
                    .setSql("actual_qty = actual_qty + " + row.getReportQty().toPlainString()));
            if (sizeUpdated == 0) {
                throw new BizException("报工数量已超过剩余可裁剪数量，请刷新后重试");
            }

            CutPlanSize size = sizeMap.get(row.getCutPlanSizeId());
            if (size.getScheduleItemId() != null) {
                scheduleItemMapper.update(null, Wrappers.<PsScheduleItem>lambdaUpdate()
                        .eq(PsScheduleItem::getId, size.getScheduleItemId())
                        .eq(PsScheduleItem::getTenantId, tenantId)
                        .setSql("cut_qty = COALESCE(cut_qty, 0) + " + row.getReportQty().toPlainString()));
            }
        }

        int bedUpdated = bedMapper.update(null, Wrappers.<CutPlanBed>lambdaUpdate()
                .eq(CutPlanBed::getId, bed.getId())
                .eq(CutPlanBed::getTenantId, tenantId)
                .apply("actual_qty + {0} <= plan_qty", total)
                .setSql("actual_qty = actual_qty + " + total.toPlainString()));
        if (bedUpdated == 0) {
            throw new BizException("床次报工数量已超过计划数量，请刷新后重试");
        }

        planMapper.update(null, Wrappers.<CutPlan>lambdaUpdate()
                .eq(CutPlan::getId, plan.getId())
                .eq(CutPlan::getTenantId, tenantId)
                .eq(CutPlan::getStatus, CutPlanStatus.CONFIRMED)
                .apply("actual_cut_qty + {0} <= plan_cut_qty", total)
                .setSql("actual_cut_qty = actual_cut_qty + " + total.toPlainString()));

        log.info("[裁剪报工] {} 床次 {} 报工 {} 件，来源 {}", plan.getCutPlanNo(), bed.getBedNo(), total, report.getSource());
        return detail(report.getId());
    }

    // ======================== 内部方法 ========================

    private CutPlanBed findBed(String tenantId, String token, Long bedId) {
        CutPlanBed bed;
        if (StrUtil.isNotBlank(token)) {
            bed = bedMapper.selectOne(Wrappers.<CutPlanBed>lambdaQuery()
                    .eq(CutPlanBed::getTenantId, tenantId)
                    .eq(CutPlanBed::getQrToken, token.trim())
                    .last("LIMIT 1"));
        } else if (bedId != null) {
            bed = bedMapper.selectOne(Wrappers.<CutPlanBed>lambdaQuery()
                    .eq(CutPlanBed::getId, bedId)
                    .eq(CutPlanBed::getTenantId, tenantId)
                    .last("LIMIT 1"));
        } else {
            throw new BizException("缺少工票二维码或床次信息");
        }
        if (bed == null) {
            throw new BizException("工票无效或已失效，请联系计划员重新打印");
        }
        return bed;
    }

    private List<CutPlanSize> listBedSizes(String tenantId, Long bedId) {
        return sizeMapper.selectList(Wrappers.<CutPlanSize>lambdaQuery()
                .eq(CutPlanSize::getTenantId, tenantId)
                .eq(CutPlanSize::getBedId, bedId)
                .orderByAsc(CutPlanSize::getId));
    }

    private void insertWithNo(String tenantId, CutReport report) {
        for (int attempt = 1; attempt <= 3; attempt++) {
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
        String prefix = "RPT" + LocalDate.now().format(NO_DATE_FORMATTER);
        List<CutReport> reports = reportMapper.selectList(Wrappers.<CutReport>lambdaQuery()
                .eq(CutReport::getTenantId, tenantId)
                .likeRight(CutReport::getReportNo, prefix)
                .select(CutReport::getReportNo));
        int maxSeq = 0;
        for (CutReport report : reports) {
            String no = report.getReportNo();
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

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String displayName(LoginUser user) {
        if (user == null) {
            return "system";
        }
        return StrUtil.blankToDefault(user.getRealName(), user.getUsername());
    }

    private CutReportVO toVO(CutReport report) {
        CutReportVO vo = new CutReportVO();
        vo.setId(report.getId());
        vo.setReportNo(report.getReportNo());
        vo.setReportType(report.getReportType());
        vo.setBundleNo(report.getBundleNo());
        vo.setStepCode(report.getStepCode());
        vo.setStepName(report.getStepName());
        vo.setPiecePrice(report.getPiecePrice());
        vo.setWageAmount(report.getWageAmount());
        vo.setWorkerId(report.getWorkerId());
        vo.setCutPlanId(report.getCutPlanId());
        vo.setCutPlanNo(report.getCutPlanNo());
        vo.setBedId(report.getBedId());
        vo.setBedNo(report.getBedNo());
        vo.setTeamId(report.getTeamId());
        vo.setTeamName(report.getTeamName());
        vo.setProductNumber(report.getProductNumber());
        vo.setProductName(report.getProductName());
        vo.setTotalQty(report.getTotalQty());
        vo.setSource(report.getSource());
        vo.setReportUser(report.getReportUser());
        vo.setReportTime(report.getReportTime());
        vo.setRemark(report.getRemark());
        vo.setCreatedTime(report.getCreatedTime());
        return vo;
    }

    private CutReportSizeVO toSizeVO(CutReportSize size) {
        CutReportSizeVO vo = new CutReportSizeVO();
        vo.setId(size.getId());
        vo.setCutPlanSizeId(size.getCutPlanSizeId());
        vo.setColorName(size.getColorName());
        vo.setSizeCode(size.getSizeCode());
        vo.setReportQty(size.getReportQty());
        return vo;
    }
}
