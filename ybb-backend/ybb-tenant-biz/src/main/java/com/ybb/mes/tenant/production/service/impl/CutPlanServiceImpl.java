package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.bom.entity.MdBomItem;
import com.ybb.mes.common.bom.mapper.MdBomItemMapper;
import com.ybb.mes.common.bom.mapper.MdBomMapper;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.constant.CutPlanStatus;
import com.ybb.mes.common.constant.ScheduleStatus;
import com.ybb.mes.tenant.production.mapper.CutPlanBedMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanItemMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanMapper;
import com.ybb.mes.tenant.production.mapper.CutPlanSizeMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMapper;
import com.ybb.mes.tenant.production.mapper.PsScheduleItemMapper;
import com.ybb.mes.tenant.production.mapper.ScheduleOrderMapper;
import com.ybb.mes.tenant.production.model.dto.CutPlanBedSaveReq;
import com.ybb.mes.tenant.production.model.dto.CutPlanPreviewReq;
import com.ybb.mes.tenant.production.model.dto.CutPlanSaveReq;
import com.ybb.mes.tenant.production.model.dto.CutPlanSizeSaveReq;
import com.ybb.mes.tenant.production.model.entity.CutPlan;
import com.ybb.mes.tenant.production.model.entity.CutPlanBed;
import com.ybb.mes.tenant.production.model.entity.CutPlanItem;
import com.ybb.mes.tenant.production.model.entity.CutPlanSize;
import com.ybb.mes.tenant.production.model.entity.ProductionTeam;
import com.ybb.mes.tenant.production.model.entity.PsSchedule;
import com.ybb.mes.tenant.production.model.entity.PsScheduleItem;
import com.ybb.mes.tenant.production.model.vo.CutPlanBedVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanItemVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanScheduleItemOptionVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanScheduleOptionVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanSizeVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanVO;
import com.ybb.mes.tenant.production.model.vo.MaterialStockVO;
import com.ybb.mes.tenant.production.service.CutPlanService;
import com.ybb.mes.tenant.support.kingdee.KingdeeInventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 裁剪计划与配料服务实现（计划层）
 *
 * <p>裁剪计划以已审核/生产中的排产单为来源，一张计划可拆多个床次；配料由排产锁定的 BOM
 * 自动展开，固定损耗一次性计入。计划只记录计划裁剪数、床次与配料，实裁数量、缸号/匹号、
 * 扎包分别由后续「裁剪报工」「裁片分包与流转」处理。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CutPlanServiceImpl implements CutPlanService {

    private final CutPlanMapper planMapper;
    private final CutPlanBedMapper bedMapper;
    private final CutPlanSizeMapper sizeMapper;
    private final CutPlanItemMapper itemMapper;
    private final ScheduleOrderMapper scheduleMapper;
    private final PsScheduleItemMapper scheduleItemMapper;
    private final ProductionTeamMapper teamMapper;
    private final MdBomMapper bomMapper;
    private final MdBomItemMapper bomItemMapper;
    private final KingdeeInventoryService kingdeeInventoryService;

    private static final DateTimeFormatter NO_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    /** 裁床计划单单号前缀 */
    private static final String CUT_PLAN_NO_PREFIX = "CUT";

    @Override
    public PageResult<CutPlanVO> page(long current, long size, String keyword, String status, LocalDate cutDate) {
        return page(current, size, keyword, status, cutDate, null);
    }

    @Override
    public PageResult<CutPlanVO> pageUnfinished(long current, long size, String status, String teamName) {
        String tenantId = AuthContext.tenantId();
        Page<CutPlan> page = planMapper.selectPage(new Page<>(Math.max(current, 1), Math.max(size, 1)),
                Wrappers.<CutPlan>lambdaQuery()
                        .eq(CutPlan::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(status), CutPlan::getStatus, status)
                        .ne(CutPlan::getStatus, CutPlanStatus.CLOSED)
                        .like(StrUtil.isNotBlank(teamName), CutPlan::getTeamName, teamName)
                        .apply("COALESCE(actual_cut_qty, 0) < COALESCE(plan_cut_qty, 0)")
                        .orderByDesc(CutPlan::getId));
        List<CutPlanVO> rows = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResult<CutPlanVO> page(long current, long size, String keyword, String status, LocalDate cutDate,
                                     String teamName) {
        String tenantId = AuthContext.tenantId();
        Page<CutPlan> page = planMapper.selectPage(new Page<>(Math.max(current, 1), Math.max(size, 1)),
                Wrappers.<CutPlan>lambdaQuery()
                        .eq(CutPlan::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(status), CutPlan::getStatus, status)
                        .eq(cutDate != null, CutPlan::getCutDate, cutDate)
                        .like(StrUtil.isNotBlank(teamName), CutPlan::getTeamName, teamName)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(CutPlan::getCutPlanNo, keyword)
                                .or().like(CutPlan::getScheduleNo, keyword)
                                .or().like(CutPlan::getProductNumber, keyword)
                                .or().like(CutPlan::getProductName, keyword))
                        .orderByDesc(CutPlan::getId));

        List<CutPlan> records = page.getRecords();
        List<CutPlanVO> rows = new ArrayList<>();
        if (records.isEmpty()) {
            return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
        }

        List<Long> planIds = records.stream().map(CutPlan::getId).collect(Collectors.toList());
        Map<Long, Long> bedCountMap = bedMapper.selectList(Wrappers.<CutPlanBed>lambdaQuery()
                        .eq(CutPlanBed::getTenantId, tenantId)
                        .in(CutPlanBed::getCutPlanId, planIds))
                .stream()
                .collect(Collectors.groupingBy(CutPlanBed::getCutPlanId, Collectors.counting()));

        for (CutPlan plan : records) {
            CutPlanVO vo = toVO(plan);
            vo.setBedCount(bedCountMap.getOrDefault(plan.getId(), 0L).intValue());
            rows.add(vo);
        }
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<CutPlanScheduleOptionVO> scheduleOptions(Long excludePlanId) {
        String tenantId = AuthContext.tenantId();
        List<PsSchedule> schedules = scheduleMapper.selectList(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getTenantId, tenantId)
                .in(PsSchedule::getStatus, ScheduleStatus.AUDITED, ScheduleStatus.IN_PROD)
                .orderByDesc(PsSchedule::getId));
        if (schedules.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> scheduleIds = schedules.stream().map(PsSchedule::getId).collect(Collectors.toList());
        List<PsScheduleItem> items = scheduleItemMapper.selectList(Wrappers.<PsScheduleItem>lambdaQuery()
                .eq(PsScheduleItem::getTenantId, tenantId)
                .in(PsScheduleItem::getScheduleId, scheduleIds)
                .orderByAsc(PsScheduleItem::getId));
        if (items.isEmpty()) {
            return new ArrayList<>();
        }

        // 已排入裁剪计划的数量（关闭的计划不占用；编辑时排除本计划）
        List<CutPlan> plans = planMapper.selectList(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getTenantId, tenantId)
                .in(CutPlan::getScheduleId, scheduleIds)
                .ne(CutPlan::getStatus, CutPlanStatus.CLOSED)
                .ne(excludePlanId != null, CutPlan::getId, excludePlanId)
                .select(CutPlan::getId));
        Map<Long, BigDecimal> plannedMap = new HashMap<>();
        if (!plans.isEmpty()) {
            List<Long> planIds = plans.stream().map(CutPlan::getId).collect(Collectors.toList());
            sizeMapper.selectList(Wrappers.<CutPlanSize>lambdaQuery()
                            .eq(CutPlanSize::getTenantId, tenantId)
                            .in(CutPlanSize::getCutPlanId, planIds)
                            .isNotNull(CutPlanSize::getScheduleItemId))
                    .forEach(size -> plannedMap.merge(size.getScheduleItemId(),
                            nullToZero(size.getPlanQty()), BigDecimal::add));
        }

        Map<Long, List<CutPlanScheduleItemOptionVO>> itemGroup = new LinkedHashMap<>();
        for (PsScheduleItem item : items) {
            BigDecimal scheduleQty = nullToZero(item.getScheduleQty());
            BigDecimal plannedQty = plannedMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            BigDecimal remainingQty = scheduleQty.subtract(plannedQty);
            CutPlanScheduleItemOptionVO itemVO = new CutPlanScheduleItemOptionVO();
            itemVO.setId(item.getId());
            itemVO.setProductNumber(item.getProductNumber());
            itemVO.setProductName(item.getProductName());
            itemVO.setColorName(item.getColorName());
            itemVO.setSizeCode(item.getSizeCode());
            itemVO.setScheduleQty(scheduleQty);
            itemVO.setPlannedQty(plannedQty);
            itemVO.setRemainingQty(remainingQty);
            itemVO.setCutQty(nullToZero(item.getCutQty()));
            itemVO.setBomNumber(item.getBomNumber());
            itemGroup.computeIfAbsent(item.getScheduleId(), key -> new ArrayList<>()).add(itemVO);
        }

        List<CutPlanScheduleOptionVO> options = new ArrayList<>();
        for (PsSchedule schedule : schedules) {
            List<CutPlanScheduleItemOptionVO> scheduleItems = itemGroup.get(schedule.getId());
            if (scheduleItems == null || scheduleItems.isEmpty()) {
                continue;
            }
            List<String> productNames = scheduleItems.stream()
                    .map(row -> StrUtil.blankToDefault(row.getProductName(), row.getProductNumber()))
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .collect(Collectors.toList());

            CutPlanScheduleOptionVO option = new CutPlanScheduleOptionVO();
            option.setId(schedule.getId());
            option.setScheduleNo(schedule.getScheduleNo());
            option.setStatus(schedule.getStatus());
            option.setProductSummary(String.join("、", productNames));
            option.setItems(scheduleItems);
            options.add(option);
        }
        return options;
    }

    @Override
    public CutPlanVO detail(Long id) {
        String tenantId = AuthContext.tenantId();
        CutPlan plan = requirePlan(tenantId, id);
        CutPlanVO vo = toVO(plan);
        List<CutPlanBed> beds = listBeds(tenantId, id);
        if (CutPlanStatus.CONFIRMED.equals(plan.getStatus())) {
            ensureBedTokens(tenantId, beds);
        }
        vo.setBedCount(beds.size());
        vo.setBeds(beds.stream().map(this::toBedVO).collect(Collectors.toList()));
        vo.setSizes(listSizes(tenantId, id).stream().map(this::toSizeVO).collect(Collectors.toList()));
        // 详情同样按金蝶物料内码查即时库存并计算齐套状态，与配料分析口径保持一致
        List<CutPlanItemVO> items = listItems(tenantId, id).stream().map(this::toItemVO).collect(Collectors.toList());
        fillBomMaterialInfo(tenantId, items);
        fillKitStock(tenantId, items);
        vo.setItems(items);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CutPlanVO create(CutPlanSaveReq req) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireCuttableSchedule(tenantId, req.getScheduleId());
        List<PsScheduleItem> scheduleItems = loadProductScheduleItems(tenantId, schedule.getId(), req.getProductNumber());
        if (scheduleItems.isEmpty()) {
            throw new BizException("该排产单下没有该商品的排产明细，无法创建裁剪计划");
        }
        Map<Long, PsScheduleItem> itemMap = scheduleItems.stream()
                .collect(Collectors.toMap(PsScheduleItem::getId, item -> item));
        List<BedDraft> drafts = validateStructure(req.getBeds(), itemMap);

        MdBom bom = resolveBom(tenantId, scheduleItems, req.getProductNumber());
        ProductionTeam team = requireCuttingTeam(tenantId, req.getTeamId());
        CutPlan plan = new CutPlan();
        plan.setTenantId(tenantId);
        plan.setScheduleId(schedule.getId());
        plan.setScheduleNo(schedule.getScheduleNo());
        plan.setProductNumber(req.getProductNumber());
        plan.setProductName(StrUtil.blankToDefault(scheduleItems.get(0).getProductName(), req.getProductNumber()));
        plan.setBomId(bom == null ? null : bom.getId());
        plan.setBomNumber(bom == null ? null : bom.getNumber());
        plan.setCutDate(req.getCutDate());
        plan.setTeamId(team.getId());
        plan.setTeamName(team.getTeamName());
        plan.setStatus(CutPlanStatus.DRAFT);
        plan.setPlanCutQty(BigDecimal.ZERO);
        plan.setActualCutQty(BigDecimal.ZERO);
        plan.setRemark(StrUtil.emptyToNull(req.getRemark()));
        plan.setCreatedBy(displayName(AuthContext.get()));
        insertWithNo(tenantId, plan);

        BigDecimal total = persistBedsAndSizes(tenantId, plan, drafts);
        plan.setPlanCutQty(total);
        planMapper.updateById(plan);

        rebuildItems(tenantId, plan, listSizes(tenantId, plan.getId()));
        return detail(plan.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CutPlanSaveReq req) {
        String tenantId = AuthContext.tenantId();
        CutPlan plan = requirePlan(tenantId, id);
        if (!CutPlanStatus.DRAFT.equals(plan.getStatus())) {
            throw new BizException("只有草稿状态的裁剪计划可以编辑");
        }
        PsSchedule schedule = requireCuttableSchedule(tenantId, req.getScheduleId());
        List<PsScheduleItem> scheduleItems = loadProductScheduleItems(tenantId, schedule.getId(), req.getProductNumber());
        if (scheduleItems.isEmpty()) {
            throw new BizException("该排产单下没有该商品的排产明细，无法创建裁剪计划");
        }
        Map<Long, PsScheduleItem> itemMap = scheduleItems.stream()
                .collect(Collectors.toMap(PsScheduleItem::getId, item -> item));
        List<BedDraft> drafts = validateStructure(req.getBeds(), itemMap);

        MdBom bom = resolveBom(tenantId, scheduleItems, req.getProductNumber());
        ProductionTeam team = requireCuttingTeam(tenantId, req.getTeamId());
        plan.setScheduleId(schedule.getId());
        plan.setScheduleNo(schedule.getScheduleNo());
        plan.setProductNumber(req.getProductNumber());
        plan.setProductName(StrUtil.blankToDefault(scheduleItems.get(0).getProductName(), req.getProductNumber()));
        plan.setBomId(bom == null ? null : bom.getId());
        plan.setBomNumber(bom == null ? null : bom.getNumber());
        plan.setCutDate(req.getCutDate());
        plan.setTeamId(team.getId());
        plan.setTeamName(team.getTeamName());
        plan.setRemark(StrUtil.emptyToNull(req.getRemark()));
        plan.setUpdatedBy(displayName(AuthContext.get()));
        planMapper.updateById(plan);

        deleteChildren(tenantId, plan.getId());
        BigDecimal total = persistBedsAndSizes(tenantId, plan, drafts);
        plan.setPlanCutQty(total);
        planMapper.updateById(plan);

        rebuildItems(tenantId, plan, listSizes(tenantId, plan.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long id) {
        String tenantId = AuthContext.tenantId();
        CutPlan plan = requirePlan(tenantId, id);
        List<CutPlanBed> beds = listBeds(tenantId, id);
        if (beds.isEmpty()) {
            throw new BizException("裁剪计划没有床次明细，不能下达");
        }
        if (plan.getTeamId() == null) {
            throw new BizException("请先编辑裁剪计划并选择裁剪班组");
        }
        ensureBedTokens(tenantId, beds);
        updateStatus(tenantId, id, CutPlanStatus.DRAFT, Wrappers.<CutPlan>lambdaUpdate()
                .set(CutPlan::getStatus, CutPlanStatus.CONFIRMED)
                .set(CutPlan::getConfirmedBy, displayName(AuthContext.get()))
                .set(CutPlan::getConfirmedTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void close(Long id, String reason) {
        String tenantId = AuthContext.tenantId();
        CutPlan plan = requirePlan(tenantId, id);
        if (CutPlanStatus.CLOSED.equals(plan.getStatus())) {
            return;
        }
        int updated = planMapper.update(null, Wrappers.<CutPlan>lambdaUpdate()
                .eq(CutPlan::getId, id)
                .eq(CutPlan::getTenantId, tenantId)
                .in(CutPlan::getStatus, List.of(CutPlanStatus.DRAFT, CutPlanStatus.CONFIRMED))
                .set(CutPlan::getStatus, CutPlanStatus.CLOSED)
                .set(CutPlan::getClosedBy, displayName(AuthContext.get()))
                .set(CutPlan::getClosedTime, LocalDateTime.now())
                .set(CutPlan::getCloseReason, StrUtil.maxLength(reason, 250)));
        if (updated == 0) {
            throw new BizException("裁剪计划状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requirePlan(tenantId, id);
        int deleted = planMapper.delete(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getId, id)
                .eq(CutPlan::getTenantId, tenantId)
                .eq(CutPlan::getStatus, CutPlanStatus.DRAFT));
        if (deleted == 0) {
            throw new BizException("只有草稿状态的裁剪计划可以删除");
        }
        deleteChildren(tenantId, id);
    }

    @Override
    public List<CutPlanItemVO> previewBom(CutPlanPreviewReq req) {
        String tenantId = AuthContext.tenantId();
        PsSchedule schedule = requireCuttableSchedule(tenantId, req.getScheduleId());
        List<PsScheduleItem> scheduleItems = loadProductScheduleItems(tenantId, schedule.getId(), req.getProductNumber());
        if (scheduleItems.isEmpty() || req.getSizes() == null || req.getSizes().isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, PsScheduleItem> scheduleItemMap = scheduleItems.stream()
                .collect(Collectors.toMap(PsScheduleItem::getId, Function.identity(), (a, b) -> a));
        List<CutPlanSize> sizes = new ArrayList<>();
        Map<Long, MdBom> bomByScheduleItem = new HashMap<>();
        for (CutPlanPreviewReq.SizeQty row : req.getSizes()) {
            BigDecimal qty = nullToZero(row.getQty());
            if (qty.signum() <= 0 || row.getScheduleItemId() == null) {
                continue;
            }
            CutPlanSize size = new CutPlanSize();
            size.setBedIndex(row.getBedIndex() == null ? 1 : row.getBedIndex());
            size.setScheduleItemId(row.getScheduleItemId());
            size.setColorName(row.getColorName());
            size.setSizeCode(row.getSizeCode());
            size.setPlanQty(qty);
            sizes.add(size);
            MdBom bom = resolveBomForSize(tenantId, scheduleItemMap.get(row.getScheduleItemId()),
                    req.getProductNumber(), row.getColorName(), row.getSizeCode());
            if (bom != null) {
                bomByScheduleItem.put(row.getScheduleItemId(), bom);
            }
        }
        if (sizes.isEmpty()) {
            return new ArrayList<>();
        }
        List<CutPlanItemVO> items = computeItems(tenantId, sizes,
                size -> bomByScheduleItem.get(size.getScheduleItemId())).stream()
                .map(this::toItemVO)
                .collect(Collectors.toList());
        fillKitStock(tenantId, items);
        return items;
    }

    /**
     * 一个颜色/尺码锁定一个 BOM：优先取排产明细上的 lockedBomId，缺失时按商品+颜色+尺码回退。
     */
    private MdBom resolveBomForSize(String tenantId, PsScheduleItem scheduleItem,
                                    String productNumber, String colorName, String sizeCode) {
        if (scheduleItem != null && scheduleItem.getLockedBomId() != null) {
            MdBom bom = loadBomById(tenantId, scheduleItem.getLockedBomId());
            if (bom != null) {
                return bom;
            }
        }
        return bomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getProductNumber, productNumber)
                .eq(StrUtil.isNotBlank(colorName), MdBom::getColorName, colorName)
                .eq(StrUtil.isNotBlank(sizeCode), MdBom::getSizeName, sizeCode)
                .eq(MdBom::getEnable, 1)
                .orderByDesc(MdBom::getIsDefault)
                .orderByDesc(MdBom::getId)
                .last("LIMIT 1"));
    }

    private MdBom loadBomById(String tenantId, Long bomId) {
        return bomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                .eq(MdBom::getId, bomId)
                .eq(MdBom::getTenantId, tenantId)
                .last("LIMIT 1"));
    }

    /**
     * 详情回填金蝶物料内码与规格型号。
     * cut_plan_item 只落库物料编码/名称，内码属于「不落库、只在展开时使用」的字段，
     * 重新打开详情时需要按物料编码从 BOM 子件表回查，否则库存查询拿不到内码会全部标成查询失败。
     */
    private void fillBomMaterialInfo(String tenantId, List<CutPlanItemVO> items) {
        if (items.isEmpty()) {
            return;
        }
        List<String> materialNumbers = items.stream()
                .map(CutPlanItemVO::getMaterialNumber)
                .filter(StrUtil::isNotBlank)
                .map(StrUtil::trim)
                .distinct()
                .collect(Collectors.toList());
        if (materialNumbers.isEmpty()) {
            return;
        }
        Map<String, MdBomItem> bomItemByNumber = new HashMap<>();
        for (MdBomItem bomItem : bomItemMapper.selectList(Wrappers.<MdBomItem>lambdaQuery()
                .eq(MdBomItem::getTenantId, tenantId)
                .in(MdBomItem::getMaterialNumber, materialNumbers))) {
            String key = normalizeMaterialNumber(bomItem.getMaterialNumber());
            if (key.isEmpty()) {
                continue;
            }
            MdBomItem existing = bomItemByNumber.get(key);
            // 同一物料可能出现在多个 BOM 里，优先取带金蝶内码的那一条
            if (existing == null || (StrUtil.isBlank(existing.getMaterialId()) && StrUtil.isNotBlank(bomItem.getMaterialId()))) {
                bomItemByNumber.put(key, bomItem);
            }
        }
        for (CutPlanItemVO item : items) {
            MdBomItem bomItem = bomItemByNumber.get(normalizeMaterialNumber(item.getMaterialNumber()));
            if (bomItem == null) {
                continue;
            }
            item.setMaterialId(bomItem.getMaterialId());
            item.setModel(bomItem.getModel());
        }
    }

    private String normalizeMaterialNumber(String materialNumber) {
        return StrUtil.isBlank(materialNumber) ? "" : StrUtil.trim(materialNumber).toUpperCase(Locale.ROOT);
    }

    /**
     * 配料分析：按 BOM 子件的金蝶物料内码批量查即时库存，按计划需求量判定到货状态。
     * 金蝶不可用时 fail-open，只标记「查询失败」，BOM 展开结果仍正常返回。
     */
    private void fillKitStock(String tenantId, List<CutPlanItemVO> items) {
        if (items.isEmpty()) {
            return;
        }
        List<String> materialIds = items.stream()
                .map(CutPlanItemVO::getMaterialId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        boolean queryFailed = false;
        Map<String, BigDecimal> stockByMaterial = new HashMap<>();
        if (!materialIds.isEmpty()) {
            try {
                for (MaterialStockVO row : kingdeeInventoryService.queryRealtime(tenantId, materialIds, null)) {
                    if (StrUtil.isBlank(row.getMaterialId())) {
                        continue;
                    }
                    stockByMaterial.merge(row.getMaterialId(), nullToZero(row.getQty()), BigDecimal::add);
                }
            } catch (Exception e) {
                queryFailed = true;
                log.warn("[裁剪计划] 租户 [{}] 齐套检查查询金蝶库存失败: {}", tenantId, e.getMessage());
            }
        }
        for (CutPlanItemVO item : items) {
            if (queryFailed || StrUtil.isBlank(item.getMaterialId())) {
                item.setStockStatus("UNKNOWN");
                continue;
            }
            BigDecimal stock = stockByMaterial.getOrDefault(item.getMaterialId(), BigDecimal.ZERO);
            item.setStockQty(stock.setScale(4, RoundingMode.HALF_UP));
            if (stock.signum() <= 0) {
                item.setStockStatus("NONE");
            } else if (stock.compareTo(nullToZero(item.getReqQty())) >= 0) {
                item.setStockStatus("FULL");
            } else {
                item.setStockStatus("PARTIAL");
            }
        }
    }

    // ======================== 校验与落库 ========================

    private List<BedDraft> validateStructure(List<CutPlanBedSaveReq> bedReqs,
                                             Map<Long, PsScheduleItem> itemMap) {
        List<BedDraft> drafts = new ArrayList<>();
        Set<String> bedNos = new HashSet<>();
        for (CutPlanBedSaveReq bedReq : bedReqs) {
            String bedNo = StrUtil.trim(bedReq.getBedNo());
            if (StrUtil.isBlank(bedNo)) {
                throw new BizException("请填写床号");
            }
            if (!bedNos.add(bedNo.toLowerCase(Locale.ROOT))) {
                throw new BizException("床号 [" + bedNo + "] 重复");
            }
            if (bedReq.getLayerCount() == null || bedReq.getLayerCount() < 1) {
                throw new BizException("床次 [" + bedNo + "] 的拉布层数必须大于 0");
            }

            Set<Long> sizeSeen = new HashSet<>();
            List<SizeDraft> sizeDrafts = new ArrayList<>();
            BigDecimal bedTotal = BigDecimal.ZERO;
            if (bedReq.getSizes() != null) {
                for (CutPlanSizeSaveReq sizeReq : bedReq.getSizes()) {
                    if (sizeReq.getScheduleItemId() == null) {
                        throw new BizException("裁剪尺码行缺少来源排产明细");
                    }
                    PsScheduleItem scheduleItem = itemMap.get(sizeReq.getScheduleItemId());
                    if (scheduleItem == null) {
                        throw new BizException("床次 [" + bedNo + "] 的尺码行不属于当前排产单商品");
                    }
                    if (!sizeSeen.add(sizeReq.getScheduleItemId())) {
                        throw new BizException("床次 [" + bedNo + "] 存在重复的颜色/尺码行");
                    }
                    BigDecimal planQty = nullToZero(sizeReq.getPlanQty());
                    if (planQty.signum() < 0) {
                        throw new BizException("计划裁剪数不能为负数");
                    }
                    if (planQty.signum() == 0) {
                        continue;
                    }
                    sizeDrafts.add(new SizeDraft(scheduleItem, planQty));
                    bedTotal = bedTotal.add(planQty);
                }
            }
            if (sizeDrafts.isEmpty()) {
                throw new BizException("床次 [" + bedNo + "] 未分配任何尺码数量");
            }
            drafts.add(new BedDraft(bedNo, bedReq.getLayerCount(), bedTotal, sizeDrafts));
        }
        return drafts;
    }

    private BigDecimal persistBedsAndSizes(String tenantId, CutPlan plan, List<BedDraft> drafts) {
        BigDecimal total = BigDecimal.ZERO;
        for (BedDraft draft : drafts) {
            CutPlanBed bed = new CutPlanBed();
            bed.setTenantId(tenantId);
            bed.setCutPlanId(plan.getId());
            bed.setBedNo(draft.bedNo);
            bed.setLayerCount(draft.layerCount);
            bed.setPlanQty(draft.total);
            bedMapper.insert(bed);

            for (SizeDraft sizeDraft : draft.sizes) {
                PsScheduleItem scheduleItem = sizeDraft.scheduleItem;
                String colorName = StrUtil.blankToDefault(scheduleItem.getColorName(), "默认色");
                String sizeCode = StrUtil.blankToDefault(scheduleItem.getSizeCode(), "均码");
                CutPlanSize size = new CutPlanSize();
                size.setTenantId(tenantId);
                size.setCutPlanId(plan.getId());
                size.setBedId(bed.getId());
                size.setScheduleItemId(scheduleItem.getId());
                size.setProductNumber(scheduleItem.getProductNumber());
                size.setProductName(scheduleItem.getProductName());
                size.setColorCode(colorName);
                size.setColorName(colorName);
                size.setSizeCode(sizeCode);
                size.setScheduleQty(nullToZero(scheduleItem.getScheduleQty()));
                size.setPlanQty(sizeDraft.planQty);
                size.setActualQty(BigDecimal.ZERO);
                sizeMapper.insert(size);
            }
            total = total.add(draft.total);
        }
        return total;
    }

    private void rebuildItems(String tenantId, CutPlan plan, List<CutPlanSize> sizes) {
        itemMapper.delete(Wrappers.<CutPlanItem>lambdaQuery()
                .eq(CutPlanItem::getTenantId, tenantId)
                .eq(CutPlanItem::getCutPlanId, plan.getId()));
        Map<Long, Integer> bedIndexById = new HashMap<>();
        List<CutPlanBed> beds = bedMapper.selectList(Wrappers.<CutPlanBed>lambdaQuery()
                .eq(CutPlanBed::getTenantId, tenantId)
                .eq(CutPlanBed::getCutPlanId, plan.getId())
                .orderByAsc(CutPlanBed::getId));
        for (int i = 0; i < beds.size(); i++) {
            bedIndexById.put(beds.get(i).getId(), i + 1);
        }
        for (CutPlanSize size : sizes) {
            size.setBedIndex(bedIndexById.getOrDefault(size.getBedId(), 1));
        }
        List<Long> scheduleItemIds = sizes.stream()
                .map(CutPlanSize::getScheduleItemId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, PsScheduleItem> scheduleItemMap = scheduleItemIds.isEmpty()
                ? new HashMap<>()
                : scheduleItemMapper.selectBatchIds(scheduleItemIds).stream()
                .filter(item -> tenantId.equals(item.getTenantId()))
                .collect(Collectors.toMap(PsScheduleItem::getId, Function.identity(), (a, b) -> a));
        Map<Long, MdBom> bomByScheduleItem = new HashMap<>();
        for (CutPlanSize size : sizes) {
            Long scheduleItemId = size.getScheduleItemId();
            if (scheduleItemId == null || bomByScheduleItem.containsKey(scheduleItemId)) {
                continue;
            }
            MdBom bom = resolveBomForSize(tenantId, scheduleItemMap.get(scheduleItemId),
                    plan.getProductNumber(), size.getColorName(), size.getSizeCode());
            if (bom != null) {
                bomByScheduleItem.put(scheduleItemId, bom);
            }
        }
        for (CutPlanItem item : computeItems(tenantId, sizes,
                size -> bomByScheduleItem.get(size.getScheduleItemId()))) {
            item.setTenantId(tenantId);
            item.setCutPlanId(plan.getId());
            itemMapper.insert(item);
        }
    }

    /**
     * 按床次颜色/尺码对应的多个 BOM 展开配料：单件定额 = 分子/分母×(1+损耗率)，固定损耗一次性计入
     */
    private List<CutPlanItem> computeItems(String tenantId, List<CutPlanSize> sizes,
                                           Function<CutPlanSize, MdBom> bomResolver) {
        List<CutPlanItem> result = new ArrayList<>();
        List<CutPlanSize> validSizes = new ArrayList<>();
        Map<Long, List<MdBomItem>> bomItemsCache = new HashMap<>();
        for (CutPlanSize size : sizes) {
            MdBom bom = bomResolver.apply(size);
            if (bom == null) {
                continue;
            }
            validSizes.add(size);
            bomItemsCache.computeIfAbsent(bom.getId(), bomId -> bomItemMapper.selectList(
                    Wrappers.<MdBomItem>lambdaQuery()
                            .eq(MdBomItem::getTenantId, tenantId)
                            .eq(MdBomItem::getBomId, bomId)
                            .orderByAsc(MdBomItem::getSeq)
                            .orderByAsc(MdBomItem::getId)));
        }
        if (validSizes.isEmpty()) {
            return result;
        }

        Map<Integer, BigDecimal> bedTotalQty = new HashMap<>();
        for (CutPlanSize size : validSizes) {
            int bedIndex = size.getBedIndex() == null ? 1 : size.getBedIndex();
            bedTotalQty.merge(bedIndex, nullToZero(size.getPlanQty()), BigDecimal::add);
        }
        Map<String, MaterialAgg> aggs = new LinkedHashMap<>();
        Set<String> countedFixedLoss = new HashSet<>();
        for (CutPlanSize size : validSizes) {
            int bedIndex = size.getBedIndex() == null ? 1 : size.getBedIndex();
            MdBom bom = bomResolver.apply(size);
            for (MdBomItem bomItem : bomItemsCache.get(bom.getId())) {
                if (!matches(bomItem, size)) {
                    continue;
                }
                String materialNumber = StrUtil.blankToDefault(bomItem.getMaterialNumber(), "");
                if (StrUtil.isBlank(materialNumber)) {
                    continue;
                }
                BigDecimal perPiece = perPieceDosage(bomItem);
                String key = materialNumber + "|" + StrUtil.blankToDefault(bomItem.getMaterialUnitName(), "");
                String aggKey = bedIndex + "|" + key;
                MaterialAgg agg = aggs.computeIfAbsent(aggKey, k -> new MaterialAgg());
                agg.bedIndex = bedIndex;
                agg.materialNumber = materialNumber;
                if (agg.materialId == null) {
                    agg.materialId = bomItem.getMaterialId();
                }
                if (agg.model == null) {
                    agg.model = bomItem.getModel();
                }
                if (agg.materialName == null) {
                    agg.materialName = StrUtil.blankToDefault(bomItem.getMaterialName(), materialNumber);
                }
                if (agg.unitName == null) {
                    agg.unitName = bomItem.getMaterialUnitName();
                }
                if (StrUtil.isNotBlank(bomItem.getMachinepos())) {
                    agg.positions.add(bomItem.getMachinepos());
                }
                agg.baseQty = agg.baseQty.add(perPiece.multiply(nullToZero(size.getPlanQty())));
                if (countedFixedLoss.add(bom.getId() + "|" + aggKey)) {
                    agg.fixedLoss = agg.fixedLoss.add(nullToZero(bomItem.getFixedLoss()));
                }
            }
        }

        int seq = 1;
        for (MaterialAgg agg : aggs.values()) {
            CutPlanItem item = new CutPlanItem();
            item.setBedIndex(agg.bedIndex);
            item.setSeq(seq++);
            item.setMaterialNumber(agg.materialNumber);
            item.setMaterialName(agg.materialName);
            item.setMaterialId(agg.materialId);
            item.setModel(agg.model);
            item.setUnitName(agg.unitName);
            item.setMachinepos(String.join("/", agg.positions));
            BigDecimal bedQty = bedTotalQty.getOrDefault(agg.bedIndex, BigDecimal.ZERO);
            item.setUnitDosage(bedQty.signum() > 0
                    ? agg.baseQty.divide(bedQty, 6, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            item.setReqQty(agg.baseQty.add(agg.fixedLoss).setScale(4, RoundingMode.HALF_UP));
            item.setActualQty(BigDecimal.ZERO);
            result.add(item);
        }
        return result;
    }

    private BigDecimal perPieceDosage(MdBomItem bomItem) {
        BigDecimal numerator = nullToZero(bomItem.getDosageNumerator());
        BigDecimal denominator = nullToZero(bomItem.getDosageDenominator());
        if (denominator.signum() == 0) {
            denominator = BigDecimal.ONE;
        }
        BigDecimal dosage = numerator.divide(denominator, 6, RoundingMode.HALF_UP);
        BigDecimal scrapRate = nullToZero(bomItem.getScrap()).divide(HUNDRED, 6, RoundingMode.HALF_UP);
        return dosage.multiply(BigDecimal.ONE.add(scrapRate));
    }

    /**
     * BOM 行与尺码行的匹配：颜色/尺码为空表示通用行；预览时尺码行无颜色信息，按全量展开
     */
    private boolean matches(MdBomItem bomItem, CutPlanSize size) {
        boolean unknown = StrUtil.isBlank(size.getColorName()) && StrUtil.isBlank(size.getSizeCode());
        if (unknown) {
            return true;
        }
        boolean colorOk = StrUtil.isBlank(bomItem.getColorName())
                || equalsIgnore(bomItem.getColorName(), size.getColorName())
                || equalsIgnore(bomItem.getColorName(), size.getColorCode());
        boolean sizeOk = StrUtil.isBlank(bomItem.getSizeName())
                || equalsIgnore(bomItem.getSizeName(), size.getSizeCode());
        return colorOk && sizeOk;
    }

    private boolean equalsIgnore(String left, String right) {
        return left != null && right != null && left.trim().equalsIgnoreCase(right.trim());
    }

    // ======================== 通用校验与工具 ========================

    private ProductionTeam requireCuttingTeam(String tenantId, Long teamId) {
        if (teamId == null) {
            throw new BizException("请选择裁剪班组");
        }
        ProductionTeam team = teamMapper.selectOne(Wrappers.<ProductionTeam>lambdaQuery()
                .eq(ProductionTeam::getId, teamId)
                .eq(ProductionTeam::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (team == null) {
            throw new BizException("裁剪班组不存在");
        }
        if (!"ENABLED".equals(team.getStatus())) {
            throw new BizException("裁剪班组已停用，请重新选择");
        }
        if (StrUtil.isBlank(team.getProcessCodes())
                || !List.of(team.getProcessCodes().split(",")).contains("CUTTING")) {
            throw new BizException("所选班组不承担裁剪工序，请重新选择");
        }
        return team;
    }

    /**
     * 为已下达计划的床次补齐工票令牌（兼容历史单据）
     */
    private void ensureBedTokens(String tenantId, List<CutPlanBed> beds) {
        for (CutPlanBed bed : beds) {
            if (StrUtil.isNotBlank(bed.getQrToken())) {
                continue;
            }
            String token = UUID.randomUUID().toString().replace("-", "");
            int updated = bedMapper.update(null, Wrappers.<CutPlanBed>lambdaUpdate()
                    .eq(CutPlanBed::getId, bed.getId())
                    .eq(CutPlanBed::getTenantId, tenantId)
                    .isNull(CutPlanBed::getQrToken)
                    .set(CutPlanBed::getQrToken, token));
            if (updated > 0) {
                bed.setQrToken(token);
            } else {
                CutPlanBed latest = bedMapper.selectById(bed.getId());
                if (latest != null) {
                    bed.setQrToken(latest.getQrToken());
                }
            }
        }
    }

    private PsSchedule requireCuttableSchedule(String tenantId, Long scheduleId) {
        PsSchedule schedule = scheduleMapper.selectOne(Wrappers.<PsSchedule>lambdaQuery()
                .eq(PsSchedule::getId, scheduleId)
                .eq(PsSchedule::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (schedule == null) {
            throw new BizException("排产单不存在");
        }
        if (!ScheduleStatus.AUDITED.equals(schedule.getStatus()) && !ScheduleStatus.IN_PROD.equals(schedule.getStatus())) {
            throw new BizException("只有已审核或生产中的排产单可以创建裁剪计划");
        }
        return schedule;
    }

    private List<PsScheduleItem> loadProductScheduleItems(String tenantId, Long scheduleId,
                                                          String productNumber) {
        if (StrUtil.isBlank(productNumber)) {
            throw new BizException("请选择商品");
        }
        return scheduleItemMapper.selectList(Wrappers.<PsScheduleItem>lambdaQuery()
                .eq(PsScheduleItem::getTenantId, tenantId)
                .eq(PsScheduleItem::getScheduleId, scheduleId)
                .eq(PsScheduleItem::getProductNumber, productNumber)
                .orderByAsc(PsScheduleItem::getId));
    }

    private MdBom resolveBom(String tenantId, List<PsScheduleItem> scheduleItems, String productNumber) {
        for (PsScheduleItem scheduleItem : scheduleItems) {
            if (scheduleItem.getLockedBomId() != null) {
                MdBom bom = bomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                        .eq(MdBom::getId, scheduleItem.getLockedBomId())
                        .eq(MdBom::getTenantId, tenantId)
                        .last("LIMIT 1"));
                if (bom != null) {
                    return bom;
                }
            }
        }
        return bomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getProductNumber, productNumber)
                .eq(MdBom::getEnable, 1)
                .orderByDesc(MdBom::getIsDefault)
                .orderByDesc(MdBom::getId)
                .last("LIMIT 1"));
    }

    private CutPlan requirePlan(String tenantId, Long id) {
        CutPlan plan = planMapper.selectOne(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getId, id)
                .eq(CutPlan::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (plan == null) {
            throw new BizException("裁剪计划不存在");
        }
        return plan;
    }

    private List<CutPlanBed> listBeds(String tenantId, Long planId) {
        return bedMapper.selectList(Wrappers.<CutPlanBed>lambdaQuery()
                .eq(CutPlanBed::getTenantId, tenantId)
                .eq(CutPlanBed::getCutPlanId, planId)
                .orderByAsc(CutPlanBed::getId));
    }

    private List<CutPlanSize> listSizes(String tenantId, Long planId) {
        return sizeMapper.selectList(Wrappers.<CutPlanSize>lambdaQuery()
                .eq(CutPlanSize::getTenantId, tenantId)
                .eq(CutPlanSize::getCutPlanId, planId)
                .orderByAsc(CutPlanSize::getBedId)
                .orderByAsc(CutPlanSize::getId));
    }

    private List<CutPlanItem> listItems(String tenantId, Long planId) {
        return itemMapper.selectList(Wrappers.<CutPlanItem>lambdaQuery()
                .eq(CutPlanItem::getTenantId, tenantId)
                .eq(CutPlanItem::getCutPlanId, planId)
                .orderByAsc(CutPlanItem::getSeq)
                .orderByAsc(CutPlanItem::getId));
    }

    private void deleteChildren(String tenantId, Long planId) {
        sizeMapper.delete(Wrappers.<CutPlanSize>lambdaQuery()
                .eq(CutPlanSize::getTenantId, tenantId)
                .eq(CutPlanSize::getCutPlanId, planId));
        bedMapper.delete(Wrappers.<CutPlanBed>lambdaQuery()
                .eq(CutPlanBed::getTenantId, tenantId)
                .eq(CutPlanBed::getCutPlanId, planId));
        itemMapper.delete(Wrappers.<CutPlanItem>lambdaQuery()
                .eq(CutPlanItem::getTenantId, tenantId)
                .eq(CutPlanItem::getCutPlanId, planId));
    }

    private void updateStatus(String tenantId, Long id, String expectedStatus,
                              LambdaUpdateWrapper<CutPlan> wrapper) {
        int updated = planMapper.update(null, wrapper
                .eq(CutPlan::getId, id)
                .eq(CutPlan::getTenantId, tenantId)
                .eq(CutPlan::getStatus, expectedStatus));
        if (updated == 0) {
            throw new BizException("裁剪计划状态已变化，请刷新后重试");
        }
    }

    private String nextCutPlanNo(String tenantId) {
        String prefix = CUT_PLAN_NO_PREFIX + LocalDate.now().format(NO_DATE_FORMATTER);
        List<CutPlan> todayPlans = planMapper.selectList(Wrappers.<CutPlan>lambdaQuery()
                .eq(CutPlan::getTenantId, tenantId)
                .likeRight(CutPlan::getCutPlanNo, prefix)
                .select(CutPlan::getCutPlanNo));
        int maxSeq = 0;
        for (CutPlan plan : todayPlans) {
            String no = plan.getCutPlanNo();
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

    private void insertWithNo(String tenantId, CutPlan plan) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            plan.setId(null);
            plan.setCutPlanNo(nextCutPlanNo(tenantId));
            try {
                planMapper.insert(plan);
                return;
            } catch (DuplicateKeyException e) {
                if (attempt == 3) {
                    throw new BizException("裁剪单号生成冲突，请稍后重试");
                }
            }
        }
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

    // ======================== VO 转换 ========================

    private CutPlanVO toVO(CutPlan plan) {
        CutPlanVO vo = new CutPlanVO();
        vo.setId(plan.getId());
        vo.setCutPlanNo(plan.getCutPlanNo());
        vo.setScheduleId(plan.getScheduleId());
        vo.setScheduleNo(plan.getScheduleNo());
        vo.setProductNumber(plan.getProductNumber());
        vo.setProductName(plan.getProductName());
        vo.setBomId(plan.getBomId());
        vo.setBomNumber(plan.getBomNumber());
        vo.setPlanCutQty(plan.getPlanCutQty());
        vo.setActualCutQty(plan.getActualCutQty());
        vo.setTeamId(plan.getTeamId());
        vo.setTeamName(plan.getTeamName());
        vo.setCutDate(plan.getCutDate());
        vo.setStatus(plan.getStatus());
        vo.setRemark(plan.getRemark());
        vo.setConfirmedBy(plan.getConfirmedBy());
        vo.setConfirmedTime(plan.getConfirmedTime());
        vo.setClosedBy(plan.getClosedBy());
        vo.setClosedTime(plan.getClosedTime());
        vo.setCloseReason(plan.getCloseReason());
        vo.setCreatedBy(plan.getCreatedBy());
        vo.setCreatedTime(plan.getCreatedTime());
        vo.setUpdatedTime(plan.getUpdatedTime());
        return vo;
    }

    private CutPlanBedVO toBedVO(CutPlanBed bed) {
        CutPlanBedVO vo = new CutPlanBedVO();
        vo.setId(bed.getId());
        vo.setBedNo(bed.getBedNo());
        vo.setLayerCount(bed.getLayerCount());
        vo.setPlanQty(bed.getPlanQty());
        vo.setActualQty(bed.getActualQty());
        vo.setQrToken(bed.getQrToken());
        return vo;
    }

    private CutPlanSizeVO toSizeVO(CutPlanSize size) {
        CutPlanSizeVO vo = new CutPlanSizeVO();
        vo.setId(size.getId());
        vo.setBedId(size.getBedId());
        vo.setScheduleItemId(size.getScheduleItemId());
        vo.setProductNumber(size.getProductNumber());
        vo.setProductName(size.getProductName());
        vo.setColorCode(size.getColorCode());
        vo.setColorName(size.getColorName());
        vo.setSizeCode(size.getSizeCode());
        vo.setScheduleQty(size.getScheduleQty());
        vo.setPlanQty(size.getPlanQty());
        vo.setActualQty(size.getActualQty());
        return vo;
    }

    private CutPlanItemVO toItemVO(CutPlanItem item) {
        CutPlanItemVO vo = new CutPlanItemVO();
        vo.setId(item.getId());
        vo.setSeq(item.getSeq());
        vo.setBedIndex(item.getBedIndex());
        vo.setMaterialNumber(item.getMaterialNumber());
        vo.setMaterialName(item.getMaterialName());
        vo.setMaterialId(item.getMaterialId());
        vo.setModel(item.getModel());
        vo.setUnitName(item.getUnitName());
        vo.setMachinepos(item.getMachinepos());
        vo.setUnitDosage(item.getUnitDosage());
        vo.setReqQty(item.getReqQty());
        vo.setRemark(item.getRemark());
        return vo;
    }

    // ======================== 内部结构 ========================

    private static final class BedDraft {
        private final String bedNo;
        private final Integer layerCount;
        private final BigDecimal total;
        private final List<SizeDraft> sizes;

        private BedDraft(String bedNo, Integer layerCount, BigDecimal total, List<SizeDraft> sizes) {
            this.bedNo = bedNo;
            this.layerCount = layerCount;
            this.total = total;
            this.sizes = sizes;
        }
    }

    private static final class SizeDraft {
        private final PsScheduleItem scheduleItem;
        private final BigDecimal planQty;

        private SizeDraft(PsScheduleItem scheduleItem, BigDecimal planQty) {
            this.scheduleItem = scheduleItem;
            this.planQty = planQty;
        }
    }

    private static final class MaterialAgg {
        private Integer bedIndex;
        private String materialNumber;
        private String materialName;
        private String materialId;
        private String model;
        private String unitName;
        private final Set<String> positions = new LinkedHashSet<>();
        private BigDecimal baseQty = BigDecimal.ZERO;
        private BigDecimal fixedLoss = BigDecimal.ZERO;
    }
}
