package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.enums.BundleStatus;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.constant.CutPlanStatus;
import com.ybb.mes.tenant.production.mapper.CutBundleBatchMapper;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanBedMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanSizeMapper;
import com.ybb.mes.tenant.production.model.dto.CutBundleCreateReq;
import com.ybb.mes.tenant.production.model.dto.CutBundleItemReq;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.entity.CutBundleBatch;
import com.ybb.mes.tenant.production.model.entity.CutPlan;
import com.ybb.mes.tenant.production.model.entity.CutPlanBed;
import com.ybb.mes.tenant.production.model.entity.CutPlanSize;
import com.ybb.mes.tenant.production.model.vo.CutBundleBatchVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleOverviewVO;
import com.ybb.mes.tenant.production.model.vo.CutBundlePendingBedVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleSizeSummaryVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleVO;
import com.ybb.mes.tenant.production.service.CutBundleService;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 裁片分包（扎包）服务实现
 *
 * <p>成套分包：一扎 = 颜色 + 尺码 + N 件成衣。封顶按 (颜色,尺码) 一次计算。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CutBundleServiceImpl implements CutBundleService {

    private final CutBundleMapper bundleMapper;
    private final CutBundleBatchMapper batchMapper;
    private final CutPlanMapper planMapper;
    private final CutPlanBedMapper bedMapper;
    private final CutPlanSizeMapper sizeMapper;

    private static final DateTimeFormatter NO_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String STATUS_NORMAL = BundleStatus.NORMAL.code();
    private static final String STATUS_VOID = BundleStatus.VOID.code();
    private static final String STATUS_WAIT_ISSUE = BundleStatus.WAIT_ISSUE.code();

    @Override
    public PageResult<CutBundleBatchVO> batches(long current, long size, String keyword, String status,
                                                LocalDate startDate, LocalDate endDate) {
        String tenantId = AuthContext.tenantId();
        Page<CutBundleBatch> page = batchMapper.selectPage(new Page<>(Math.max(current, 1), Math.max(size, 1)),
                Wrappers.<CutBundleBatch>lambdaQuery()
                        .eq(CutBundleBatch::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(status), CutBundleBatch::getStatus, status)
                        .ge(startDate != null, CutBundleBatch::getCreatedTime,
                                startDate == null ? null : startDate.atStartOfDay())
                        .lt(endDate != null, CutBundleBatch::getCreatedTime,
                                endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(CutBundleBatch::getBatchNo, keyword)
                                .or().like(CutBundleBatch::getCutPlanNo, keyword)
                                .or().like(CutBundleBatch::getScheduleNo, keyword)
                                .or().like(CutBundleBatch::getBedNo, keyword)
                                .or().like(CutBundleBatch::getProductNumber, keyword)
                                .or().like(CutBundleBatch::getProductName, keyword))
                        .orderByDesc(CutBundleBatch::getId));

        List<CutBundleBatchVO> rows = page.getRecords().stream()
                .map(this::toBatchVO)
                .collect(Collectors.toList());
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<CutBundleVO> batchDetails(Long batchId) {
        String tenantId = AuthContext.tenantId();
        CutBundleBatch batch = batchMapper.selectOne(Wrappers.<CutBundleBatch>lambdaQuery()
                .eq(CutBundleBatch::getId, batchId)
                .eq(CutBundleBatch::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (batch == null) {
            throw new BizException("分包批次不存在");
        }
        return bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .eq(CutBundle::getBatchId, batchId)
                        .orderByAsc(CutBundle::getId))
                .stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<CutBundlePendingBedVO> pendingBeds(long current, long size, String keyword, Boolean includeFinished) {
        String tenantId = AuthContext.tenantId();
        IPage<CutBundlePendingBedVO> page = bundleMapper.selectPendingBeds(
                new Page<>(Math.max(current, 1), Math.max(size, 1)),
                tenantId,
                StrUtil.trimToNull(keyword),
                Boolean.TRUE.equals(includeFinished) ? 1 : 0);
        return PageResult.of(page);
    }

    @Override
    public CutBundleOverviewVO overview() {
        CutBundleOverviewVO overview = bundleMapper.selectOverview(AuthContext.tenantId());
        if (overview == null) {
            overview = new CutBundleOverviewVO();
            overview.setPendingQty(BigDecimal.ZERO);
            overview.setPendingBedCount(0L);
            overview.setTodayBundleCount(0L);
            overview.setTodayQty(BigDecimal.ZERO);
        }
        return overview;
    }

    @Override
    public List<CutBundleSizeSummaryVO> bedSummary(Long cutPlanId, Long bedId) {
        String tenantId = AuthContext.tenantId();
        requirePlan(tenantId, cutPlanId);
        requireBed(tenantId, cutPlanId, bedId);

        List<CutPlanSize> sizes = sizeMapper.selectList(Wrappers.<CutPlanSize>lambdaQuery()
                .eq(CutPlanSize::getTenantId, tenantId)
                .eq(CutPlanSize::getBedId, bedId)
                .orderByAsc(CutPlanSize::getId));
        Map<Long, BigDecimal> bundledMap = bundledQtyBySize(tenantId, bedId);

        List<CutBundleSizeSummaryVO> rows = new ArrayList<>();
        for (CutPlanSize size : sizes) {
            BigDecimal reported = nullToZero(size.getActualQty());
            BigDecimal bundled = bundledMap.getOrDefault(size.getId(), BigDecimal.ZERO);
            CutBundleSizeSummaryVO vo = new CutBundleSizeSummaryVO();
            vo.setCutPlanSizeId(size.getId());
            vo.setColorName(size.getColorName());
            vo.setSizeCode(size.getSizeCode());
            vo.setReportedQty(reported);
            vo.setBundledQty(bundled);
            vo.setRemainingQty(reported.subtract(bundled).max(BigDecimal.ZERO));
            rows.add(vo);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CutBundleBatchVO create(CutBundleCreateReq req) {
        String tenantId = AuthContext.tenantId();
        CutPlan plan = requirePlan(tenantId, req.getCutPlanId());
        if (!CutPlanStatus.CONFIRMED.equals(plan.getStatus())) {
            throw new BizException("只有已下达的裁剪计划可以分包");
        }
        CutPlanBed bed = requireBed(tenantId, plan.getId(), req.getBedId());

        Map<Long, CutPlanSize> sizeMap = sizeMapper.selectList(Wrappers.<CutPlanSize>lambdaQuery()
                        .eq(CutPlanSize::getTenantId, tenantId)
                        .eq(CutPlanSize::getBedId, bed.getId()))
                .stream()
                .collect(Collectors.toMap(CutPlanSize::getId, item -> item, (a, b) -> a));

        // 成套分包：按颜色尺码合并本次申请件数（成衣件数），按颜色尺码一次封顶
        Map<Long, BigDecimal> requestedMap = new LinkedHashMap<>();
        for (CutBundleItemReq item : req.getBundles()) {
            CutPlanSize size = sizeMap.get(item.getCutPlanSizeId());
            if (size == null) {
                throw new BizException("分包颜色尺码不属于当前床次，请刷新后重试");
            }
            BigDecimal qty = nullToZero(item.getQty());
            if (qty.signum() <= 0) {
                throw new BizException("分包件数必须大于 0");
            }
            requestedMap.merge(size.getId(), qty, BigDecimal::add);
        }
        Map<Long, BigDecimal> bundledMap = bundledQtyBySize(tenantId, bed.getId());
        for (Map.Entry<Long, BigDecimal> entry : requestedMap.entrySet()) {
            CutPlanSize size = sizeMap.get(entry.getKey());
            BigDecimal reported = nullToZero(size.getActualQty());
            BigDecimal bundled = bundledMap.getOrDefault(size.getId(), BigDecimal.ZERO);
            BigDecimal remaining = reported.subtract(bundled).max(BigDecimal.ZERO);
            if (entry.getValue().compareTo(remaining) > 0) {
                throw new BizException("颜色 [" + StrUtil.blankToDefault(size.getColorName(), "-")
                        + "] 尺码 [" + StrUtil.blankToDefault(size.getSizeCode(), "-")
                        + "] 待分包仅剩 " + remaining.stripTrailingZeros().toPlainString() + " 件");
            }
        }

        String createdBy = displayName(AuthContext.get());
        BigDecimal totalQty = req.getBundles().stream()
                .map(item -> nullToZero(item.getQty()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CutBundleBatch batch = new CutBundleBatch();
        batch.setTenantId(tenantId);
        batch.setCutPlanId(plan.getId());
        batch.setCutPlanNo(plan.getCutPlanNo());
        batch.setScheduleNo(plan.getScheduleNo());
        batch.setBedId(bed.getId());
        batch.setBedNo(bed.getBedNo());
        batch.setProductNumber(plan.getProductNumber());
        batch.setProductName(plan.getProductName());
        batch.setBundleCount(req.getBundles().size());
        batch.setTotalQty(totalQty);
        batch.setStatus(STATUS_NORMAL);
        batch.setRemark(StrUtil.maxLength(StrUtil.emptyToNull(req.getRemark()), 200));
        batch.setCreatedBy(createdBy);
        insertBatchWithNo(tenantId, batch);

        List<CutBundleVO> details = new ArrayList<>();
        for (CutBundleItemReq item : req.getBundles()) {
            CutPlanSize size = sizeMap.get(item.getCutPlanSizeId());
            CutBundle bundle = new CutBundle();
            bundle.setTenantId(tenantId);
            bundle.setCutPlanId(plan.getId());
            bundle.setCutPlanNo(plan.getCutPlanNo());
            bundle.setBatchId(batch.getId());
            bundle.setBedId(bed.getId());
            bundle.setBedNo(bed.getBedNo());
            bundle.setCutPlanSizeId(size.getId());
            bundle.setProductNumber(size.getProductNumber());
            bundle.setProductName(size.getProductName());
            bundle.setColorName(size.getColorName());
            bundle.setSizeCode(size.getSizeCode());
            bundle.setQty(nullToZero(item.getQty()));
            bundle.setStatus(STATUS_WAIT_ISSUE);
            bundle.setRemark(StrUtil.maxLength(StrUtil.emptyToNull(req.getRemark()), 200));
            bundle.setCreatedBy(createdBy);
            insertWithNo(tenantId, bundle);
            details.add(toVO(bundle));
        }

        log.info("[裁片分包] {} 床次 {} 批次 {} 生成 {} 扎，共 {} 件（成套分包）",
                plan.getCutPlanNo(), bed.getBedNo(), batch.getBatchNo(), details.size(), totalQty);

        CutBundleBatchVO vo = toBatchVO(batch);
        vo.setDetails(details);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBatch(Long batchId, String reason) {
        String tenantId = AuthContext.tenantId();
        CutBundleBatch batch = batchMapper.selectOne(Wrappers.<CutBundleBatch>lambdaQuery()
                .eq(CutBundleBatch::getId, batchId)
                .eq(CutBundleBatch::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (batch == null) {
            throw new BizException("分包批次不存在");
        }
        if (STATUS_VOID.equals(batch.getStatus())) {
            throw new BizException("该分包批次已作废");
        }
        String remark = batch.getRemark();
        if (StrUtil.isNotBlank(reason)) {
            remark = StrUtil.isBlank(remark) ? "作废原因：" + reason : remark + " | 作废原因：" + reason;
        }
        batchMapper.update(null, Wrappers.<CutBundleBatch>lambdaUpdate()
                .eq(CutBundleBatch::getId, batchId)
                .eq(CutBundleBatch::getTenantId, tenantId)
                .set(CutBundleBatch::getStatus, STATUS_VOID)
                .set(CutBundleBatch::getRemark, StrUtil.maxLength(remark, 250)));
        bundleMapper.update(null, Wrappers.<CutBundle>lambdaUpdate()
                .eq(CutBundle::getTenantId, tenantId)
                .eq(CutBundle::getBatchId, batchId)
                .set(CutBundle::getStatus, STATUS_VOID));
        log.info("[裁片分包] 作废批次 {}，原因：{}", batch.getBatchNo(), StrUtil.blankToDefault(reason, "-"));
    }

    // ======================== 内部方法 ========================

    private CutPlan requirePlan(String tenantId, Long cutPlanId) {
        CutPlan plan = planMapper.selectOne(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getId, cutPlanId)
                .eq(CutPlan::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (plan == null) {
            throw new BizException("裁剪计划不存在");
        }
        return plan;
    }

    private CutPlanBed requireBed(String tenantId, Long cutPlanId, Long bedId) {
        CutPlanBed bed = bedMapper.selectOne(Wrappers.<CutPlanBed>lambdaQuery()
                .eq(CutPlanBed::getId, bedId)
                .eq(CutPlanBed::getCutPlanId, cutPlanId)
                .eq(CutPlanBed::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (bed == null) {
            throw new BizException("床次不存在或不属于该裁剪计划");
        }
        return bed;
    }

    private Map<Long, BigDecimal> bundledQtyBySize(String tenantId, Long bedId) {
        Map<Long, BigDecimal> result = new HashMap<>();
        bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .eq(CutBundle::getBedId, bedId)
                        .ne(CutBundle::getStatus, STATUS_VOID))
                .forEach(bundle -> result.merge(bundle.getCutPlanSizeId(),
                        nullToZero(bundle.getQty()), BigDecimal::add));
        return result;
    }

    private void insertBatchWithNo(String tenantId, CutBundleBatch batch) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            batch.setId(null);
            batch.setBatchNo(nextBatchNo(tenantId));
            batch.setCreatedTime(LocalDateTime.now());
            try {
                batchMapper.insert(batch);
                return;
            } catch (DuplicateKeyException e) {
                if (attempt == 3) {
                    throw new BizException("分包批次号生成冲突，请稍后重试");
                }
            }
        }
    }

    private String nextBatchNo(String tenantId) {
        String prefix = "FB" + LocalDate.now().format(NO_DATE_FORMATTER);
        List<CutBundleBatch> batches = batchMapper.selectList(Wrappers.<CutBundleBatch>lambdaQuery()
                .eq(CutBundleBatch::getTenantId, tenantId)
                .likeRight(CutBundleBatch::getBatchNo, prefix)
                .select(CutBundleBatch::getBatchNo));
        int maxSeq = 0;
        for (CutBundleBatch batch : batches) {
            String no = batch.getBatchNo();
            if (no == null || no.length() <= prefix.length()) {
                continue;
            }
            try {
                maxSeq = Math.max(maxSeq, Integer.parseInt(no.substring(prefix.length())));
            } catch (NumberFormatException ignored) {
                // 历史异常单号不参与计算
            }
        }
        return prefix + String.format("%04d", maxSeq + 1);
    }

    private void insertWithNo(String tenantId, CutBundle bundle) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            bundle.setId(null);
            bundle.setBundleNo(nextBundleNo(tenantId));
            bundle.setCreatedTime(LocalDateTime.now());
            try {
                bundleMapper.insert(bundle);
                return;
            } catch (DuplicateKeyException e) {
                if (attempt == 3) {
                    throw new BizException("扎包号生成冲突，请稍后重试");
                }
            }
        }
    }

    private String nextBundleNo(String tenantId) {
        String prefix = "B" + LocalDate.now().format(NO_DATE_FORMATTER);
        List<CutBundle> bundles = bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getTenantId, tenantId)
                .likeRight(CutBundle::getBundleNo, prefix)
                .select(CutBundle::getBundleNo));
        int maxSeq = 0;
        for (CutBundle bundle : bundles) {
            String no = bundle.getBundleNo();
            if (no == null || no.length() <= prefix.length()) {
                continue;
            }
            try {
                maxSeq = Math.max(maxSeq, Integer.parseInt(no.substring(prefix.length())));
            } catch (NumberFormatException ignored) {
                // 历史异常单号不参与计算
            }
        }
        return prefix + String.format("%04d", maxSeq + 1);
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

    private CutBundleBatchVO toBatchVO(CutBundleBatch batch) {
        CutBundleBatchVO vo = new CutBundleBatchVO();
        vo.setId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setCutPlanId(batch.getCutPlanId());
        vo.setCutPlanNo(batch.getCutPlanNo());
        vo.setScheduleNo(batch.getScheduleNo());
        vo.setBedId(batch.getBedId());
        vo.setBedNo(batch.getBedNo());
        vo.setProductNumber(batch.getProductNumber());
        vo.setProductName(batch.getProductName());
        vo.setBundleCount(batch.getBundleCount());
        vo.setTotalQty(batch.getTotalQty());
        vo.setStatus(batch.getStatus());
        vo.setRemark(batch.getRemark());
        vo.setCreatedBy(batch.getCreatedBy());
        vo.setCreatedTime(batch.getCreatedTime());
        return vo;
    }

    private CutBundleVO toVO(CutBundle bundle) {
        CutBundleVO vo = new CutBundleVO();
        vo.setId(bundle.getId());
        vo.setBundleNo(bundle.getBundleNo());
        vo.setCutPlanId(bundle.getCutPlanId());
        vo.setCutPlanNo(bundle.getCutPlanNo());
        vo.setBedId(bundle.getBedId());
        vo.setBedNo(bundle.getBedNo());
        vo.setCutPlanSizeId(bundle.getCutPlanSizeId());
        vo.setProductNumber(bundle.getProductNumber());
        vo.setProductName(bundle.getProductName());
        vo.setColorName(bundle.getColorName());
        vo.setSizeCode(bundle.getSizeCode());
        vo.setQty(bundle.getQty());
        vo.setStatus(bundle.getStatus());
        vo.setRemark(bundle.getRemark());
        vo.setCreatedBy(bundle.getCreatedBy());
        vo.setCreatedTime(bundle.getCreatedTime());
        return vo;
    }
}
