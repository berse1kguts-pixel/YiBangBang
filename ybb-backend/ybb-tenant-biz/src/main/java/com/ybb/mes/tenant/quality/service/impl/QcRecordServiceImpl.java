package com.ybb.mes.tenant.quality.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.QcConstants;
import com.ybb.mes.common.enums.QcInspectResult;
import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.bom.entity.MdBomItem;
import com.ybb.mes.common.bom.mapper.MdBomItemMapper;
import com.ybb.mes.common.bom.mapper.MdBomMapper;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.mapper.MdRoutingMapper;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.quality.ai.QcVisionAsyncWorker;
import com.ybb.mes.tenant.quality.ai.VisionQcProviderRouter;
import com.ybb.mes.tenant.quality.ai.VisionQcRequest;
import com.ybb.mes.tenant.quality.ai.VisionQcResult;
import com.ybb.mes.tenant.quality.mapper.QcPlanMapper;
import com.ybb.mes.tenant.quality.mapper.QcRecordDetailMapper;
import com.ybb.mes.tenant.quality.mapper.QcRecordMapper;
import com.ybb.mes.tenant.quality.model.dto.AiPhotoQcSubmitDTO;
import com.ybb.mes.tenant.quality.model.dto.QcDispositionReq;
import com.ybb.mes.tenant.quality.model.dto.QcRecordSubmitDTO;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.quality.model.entity.QcPlan;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.quality.model.entity.QcRecordDetail;
import com.ybb.mes.tenant.quality.model.vo.QcRecordDetailVO;
import com.ybb.mes.tenant.quality.model.vo.QcRecordSummaryVO;
import com.ybb.mes.tenant.system.service.CodeSequenceService;
import com.ybb.mes.tenant.quality.service.QcRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QcRecordServiceImpl implements QcRecordService {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final QcRecordMapper qcRecordMapper;
    private final QcRecordDetailMapper qcRecordDetailMapper;
    private final QcPlanMapper qcPlanMapper;
    private final CodeSequenceService codeSequenceService;
    private final com.ybb.mes.tenant.system.service.TenantDeptService tenantDeptService;
    private final CutBundleMapper cutBundleMapper;
    private final MdBomMapper mdBomMapper;
    private final MdBomItemMapper mdBomItemMapper;
    private final MdRoutingMapper mdRoutingMapper;
    private final VisionQcProviderRouter visionQcProviderRouter;
    private final QcVisionAsyncWorker qcVisionAsyncWorker;

    @Override
    public PageResult<QcRecord> page(long pageNo, long pageSize, String taskNo, String styleNo,
                                     String inspectResult, String inspectType, String startTime, String endTime,
                                     Boolean defectOnly, Boolean mine, String aiStatus) {
        String tenantId = AuthContext.tenantId();
        LocalDateTime start = parseTime(startTime, false);
        LocalDateTime end = parseTime(endTime, true);
        Long inspectorId = Boolean.TRUE.equals(mine) ? currentInspectorId() : null;
        List<String> resultCodes = splitCodes(inspectResult);
        List<String> aiStatusCodes = splitCodes(aiStatus);
        IPage<QcRecord> page = qcRecordMapper.selectPage(new Page<>(pageNo, pageSize),
                Wrappers.<QcRecord>lambdaQuery()
                        .eq(QcRecord::getTenantId, tenantId)
                        .eq(QcRecord::getIsDeleted, 0)
                        .eq(inspectorId != null, QcRecord::getInspectorId, inspectorId)
                        .and(StrUtil.isNotBlank(taskNo), w -> w.like(QcRecord::getTaskNo, taskNo)
                                .or().like(QcRecord::getRecordNo, taskNo))
                        .eq(StrUtil.isNotBlank(styleNo), QcRecord::getProductStyleNo, styleNo)
                        .in(!resultCodes.isEmpty(), QcRecord::getInspectResult, resultCodes)
                        .in(!aiStatusCodes.isEmpty(), QcRecord::getAiStatus, aiStatusCodes)
                        .eq(StrUtil.isNotBlank(inspectType), QcRecord::getInspectType, inspectType)
                        // 看板下钻：仅看存在不良件的单据
                        .gt(Boolean.TRUE.equals(defectOnly), QcRecord::getDefectQty, 0)
                        .ge(start != null, QcRecord::getInspectTime, start)
                        .le(end != null, QcRecord::getInspectTime, end)
                        .orderByDesc(QcRecord::getInspectTime)
                        .orderByDesc(QcRecord::getId));
        return PageResult.of(page);
    }

    @Override
    public QcRecordSummaryVO summary(String taskNo, String startTime, String endTime, Boolean mine) {
        String tenantId = AuthContext.tenantId();
        LocalDateTime start = parseTime(startTime, false);
        LocalDateTime end = parseTime(endTime, true);
        Long inspectorId = Boolean.TRUE.equals(mine) ? currentInspectorId() : null;

        // 1) 检验批次 / 检验总数 / 不良品总数 / AI 待出结果数（全部按筛选时间范围，不再叠加"今日"限制）
        QueryWrapper<QcRecord> sumQuery = new QueryWrapper<>();
        applySummaryFilter(sumQuery, tenantId, taskNo, start, end, inspectorId);
        sumQuery.select("COUNT(*) AS batch_count",
                "COALESCE(SUM(sample_qty),0) AS sample_qty",
                "COALESCE(SUM(defect_qty),0) AS defect_qty",
                "COALESCE(SUM(CASE WHEN defect_qty > 0 THEN 1 ELSE 0 END),0) AS defect_batch",
                "COALESCE(SUM(CASE WHEN defect_qty > 0 AND inspect_result IN ('REWORK','PENDING','SCRAP') THEN 1 ELSE 0 END),0) AS rework_batch",
                "COALESCE(SUM(CASE WHEN ai_status IN ('PENDING','PROCESSING') THEN 1 ELSE 0 END),0) AS ai_pending");
        List<Map<String, Object>> sums = qcRecordMapper.selectMaps(sumQuery);
        Map<String, Object> row = sums.isEmpty() ? null : sums.get(0);
        long batchCount = row == null ? 0L : toLong(row.get("batch_count"));
        long sampleQty = row == null ? 0L : toLong(row.get("sample_qty"));
        long defectQty = row == null ? 0L : toLong(row.get("defect_qty"));
        long defectBatchCount = row == null ? 0L : toLong(row.get("defect_batch"));
        long pendingReworkCount = row == null ? 0L : toLong(row.get("rework_batch"));
        long aiPendingCount = row == null ? 0L : toLong(row.get("ai_pending"));

        // 2) 最易出事阶段：按检验阶段分组，取不良数最多的阶段（且该阶段有实际不良）
        QueryWrapper<QcRecord> stageQuery = new QueryWrapper<>();
        applySummaryFilter(stageQuery, tenantId, taskNo, start, end, inspectorId);
        stageQuery.select("inspect_type",
                        "COALESCE(SUM(sample_qty),0) AS sample_qty",
                        "COALESCE(SUM(defect_qty),0) AS defect_qty")
                .groupBy("inspect_type")
                .orderByDesc("defect_qty");
        QcRecordSummaryVO.StageRisk worstStage = null;
        for (Map<String, Object> m : qcRecordMapper.selectMaps(stageQuery)) {
            long stageDefect = toLong(m.get("defect_qty"));
            if (stageDefect <= 0) {
                continue;
            }
            long stageSample = toLong(m.get("sample_qty"));
            String stage = m.get("inspect_type") == null ? "" : String.valueOf(m.get("inspect_type"));
            worstStage = new QcRecordSummaryVO.StageRisk(
                    stage,
                    stageDefect,
                    stageSample == 0 ? BigDecimal.ZERO
                            : BigDecimal.valueOf(stageDefect * 100.0 / stageSample)
                            .setScale(2, RoundingMode.HALF_UP));
            break;
        }

        // 3) 最易出的问题 + 缺陷Top5：明细表无检验时间，用筛选出的记录ID反查，保证与看板同范围
        List<QcRecordSummaryVO.DefectTop> topDefects = new ArrayList<>();
        QueryWrapper<QcRecord> idQuery = new QueryWrapper<>();
        applySummaryFilter(idQuery, tenantId, taskNo, start, end, inspectorId);
        idQuery.select("id");
        List<Object> recordIds = qcRecordMapper.selectObjs(idQuery);
        if (recordIds != null && !recordIds.isEmpty()) {
            QueryWrapper<QcRecordDetail> topQuery = new QueryWrapper<>();
            topQuery.in("record_id", recordIds)
                    .eq("is_deleted", 0)
                    .select("item_name AS item_name", "SUM(defect_qty) AS defect_qty")
                    .groupBy("item_name")
                    .orderByDesc("defect_qty")
                    .last("LIMIT 5");
            for (Map<String, Object> top : qcRecordDetailMapper.selectMaps(topQuery)) {
                topDefects.add(new QcRecordSummaryVO.DefectTop(
                        String.valueOf(top.get("item_name") == null ? "-" : top.get("item_name")),
                        toLong(top.get("defect_qty"))));
            }
        }

        QcRecordSummaryVO vo = new QcRecordSummaryVO();
        vo.setInspectBatchCount(batchCount);
        vo.setTotalSampleQty(sampleQty);
        vo.setTotalDefectQty(defectQty);
        vo.setDefectBatchCount(defectBatchCount);
        vo.setPendingReworkCount(pendingReworkCount);
        vo.setAiPendingCount(aiPendingCount);
        vo.setQualifiedRate(sampleQty == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf((sampleQty - defectQty) * 100.0 / sampleQty)
                .setScale(2, RoundingMode.HALF_UP));
        vo.setWorstStage(worstStage);
        vo.setTopDefect(topDefects.isEmpty() ? null : topDefects.get(0));
        vo.setTopDefects(topDefects);
        return vo;
    }

    /** 台账统计的公共过滤条件：租户 + 未删除 + 工单号 + 时间范围 + 指定质检员 */
    private void applySummaryFilter(QueryWrapper<QcRecord> q, String tenantId, String taskNo,
                                    LocalDateTime start, LocalDateTime end, Long inspectorId) {
        q.eq("tenant_id", tenantId)
                .eq("is_deleted", 0)
                .eq(inspectorId != null, "inspector_id", inspectorId)
                .and(StrUtil.isNotBlank(taskNo), w -> w.like("task_no", taskNo).or().like("record_no", taskNo))
                .ge(start != null, "inspect_time", start)
                .le(end != null, "inspect_time", end);
    }

    /** 当前登录质检员用户ID（移动端"我的质检进度"必须按人隔离） */
    private Long currentInspectorId() {
        LoginUser user = AuthContext.get();
        if (user == null || user.getUserId() == null) {
            throw new BizException("未获取到当前登录用户，无法查询个人质检进度");
        }
        return user.getUserId();
    }

    /** 逗号分隔的状态码拆分为列表（空值返回空列表，避免误加过滤条件） */
    private List<String> splitCodes(String value) {
        return StrUtil.isBlank(value) ? List.of() : StrUtil.splitTrim(value, ',');
    }

    @Override
    public QcRecordDetailVO detail(Long id) {
        String tenantId = AuthContext.tenantId();
        QcRecord record = requireRecord(tenantId, id);
        QcRecordDetailVO vo = new QcRecordDetailVO();
        BeanUtils.copyProperties(record, vo);
        vo.setDetails(qcRecordDetailMapper.selectList(Wrappers.<QcRecordDetail>lambdaQuery()
                .eq(QcRecordDetail::getTenantId, tenantId)
                .eq(QcRecordDetail::getRecordId, id)
                .eq(QcRecordDetail::getIsDeleted, 0)
                .orderByAsc(QcRecordDetail::getId)));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(QcRecordSubmitDTO dto) {
        String tenantId = AuthContext.tenantId();
        int sampleQty = dto.getSampleQty() != null ? dto.getSampleQty() : 0;

        int defectQty = 0;
        int criticalQty = 0;
        List<QcRecordDetail> details = new ArrayList<>();
        if (dto.getDetails() != null) {
            for (QcRecordSubmitDTO.QcRecordDetailDTO item : dto.getDetails()) {
                int qty = item.getDefectQty() != null ? item.getDefectQty() : 0;
                if (qty <= 0) {
                    continue;
                }
                defectQty += qty;
                if (QcConstants.GRADE_CRITICAL.equalsIgnoreCase(item.getGrade())) {
                    criticalQty += qty;
                }
                QcRecordDetail row = new QcRecordDetail();
                row.setTenantId(tenantId);
                row.setQcItemId(item.getQcItemId());
                row.setItemCode(item.getItemCode());
                row.setItemName(item.getItemName());
                row.setGrade(StrUtil.blankToDefault(item.getGrade(), QcConstants.GRADE_MAJOR));
                row.setDefectQty(qty);
                row.setDefectReason(item.getDefectReason());
                row.setPhotoUrls(item.getPhotoUrls() == null || item.getPhotoUrls().isEmpty()
                        ? null : JSONUtil.toJsonStr(item.getPhotoUrls()));
                row.setReworkStatus(StrUtil.blankToDefault(item.getReworkStatus(), QcConstants.REWORK_NONE));
                row.setIsDeleted(0);
                details.add(row);
            }
        }
        if (defectQty > sampleQty && sampleQty > 0) {
            throw new BizException("不良件数合计不能超过抽检件数");
        }

        String result = StrUtil.blankToDefault(dto.getInspectResult(),
                criticalQty > 0 ? QcInspectResult.SCRAP.code()
                        : (defectQty > 0 ? QcInspectResult.REWORK.code() : QcInspectResult.PASS.code()));

        String planName = "";
        String planStage = "";
        String planInspectType = "";
        if (dto.getPlanId() != null) {
            QcPlan plan = qcPlanMapper.selectOne(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getId, dto.getPlanId())
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getIsDeleted, 0));
            if (plan != null) {
                planName = StrUtil.blankToDefault(plan.getPlanName(), "");
                planStage = StrUtil.blankToDefault(plan.getInspectStage(), "");
                planInspectType = StrUtil.blankToDefault(plan.getInspectType(), "");
            }
        }

        LoginUser user = AuthContext.get();
        QcRecord record = new QcRecord();
        record.setTenantId(tenantId);
        record.setRecordNo(codeSequenceService.nextDateCode(tenantId, "QC_RECORD", "QC", "yyyyMMdd", 3));
        record.setPlanId(dto.getPlanId());
        record.setPlanName(planName);
        record.setTaskId(dto.getTaskId());
        record.setTaskNo(dto.getTaskNo());
        record.setProductStyleNo(dto.getProductStyleNo());
        record.setProductName(dto.getProductName());
        record.setBedNo(dto.getBedNo());
        record.setBundleNo(dto.getBundleNo());
        record.setRoutingStepId(dto.getRoutingStepId());
        record.setStepName(dto.getStepName());
        // 检验阶段(inspect_type)唯一来源于方案的 inspect_stage，不接受前端手选，保证台账来源清晰
        record.setInspectType(StrUtil.isNotBlank(planStage)
                ? planStage
                : StrUtil.blankToDefault(dto.getInspectType(), QcConstants.INSPECT_FIRST));
        // 检验类型（时机）同样唯一来源于方案，作为快照落库，质检员不手选
        record.setPlanInspectType(planInspectType);
        record.setTotalBatchQty(dto.getTotalBatchQty() != null ? dto.getTotalBatchQty() : 0);
        record.setSampleQty(sampleQty);
        record.setQualifiedQty(Math.max(sampleQty - defectQty, 0));
        record.setDefectQty(defectQty);
        record.setDefectRate(sampleQty == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(defectQty * 100.0 / sampleQty).setScale(2, RoundingMode.HALF_UP));
        record.setInspectResult(result);
        record.setInspectorId(user == null ? null : user.getUserId());
        record.setInspectorName(StrUtil.blankToDefault(dto.getInspectorName(),
                user == null ? "" : StrUtil.blankToDefault(user.getRealName(), user.getUsername())));
        record.setInspectTime(LocalDateTime.now());
        record.setDisposition(dto.getDisposition());
        record.setRemark(dto.getRemark());
        record.setIsDeleted(0);
        qcRecordMapper.insert(record);

        for (QcRecordDetail detail : details) {
            detail.setRecordId(record.getId());
            qcRecordDetailMapper.insert(detail);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String submitAiPhoto(AiPhotoQcSubmitDTO dto) {
        String tenantId = AuthContext.tenantId();
        String bundleNo = StrUtil.trimToEmpty(dto.getBundleNo());
        CutBundle bundle = cutBundleMapper.selectOne(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getTenantId, tenantId)
                .eq(CutBundle::getBundleNo, bundleNo));
        if (bundle == null) {
            throw new BizException("未找到对应菲票扎单：" + bundleNo);
        }

        int batchQty = bundle.getQty() == null ? 0 : bundle.getQty().intValue();
        LoginUser user = AuthContext.get();
        String recordNo = codeSequenceService.nextDateCode(tenantId, "QC_RECORD", "QC", "yyyyMMdd", 3);
        String stage = StrUtil.blankToDefault(dto.getInspectStage(), "PACK").trim().toUpperCase();

        // AI 快检同样走配置的质检方案：按扎号带出的款号 + 当前工段，自动匹配启用方案
        // 匹配规则与 QcPlanServiceImpl.match 一致：款号专用方案 > 工段品类通用方案
        QcPlan matchedPlan = matchAiPhotoPlan(tenantId, bundle.getProductNumber(), stage);
        Long planId = matchedPlan == null ? null : matchedPlan.getId();
        String planName = matchedPlan == null ? "AI 视觉拍照快检"
                : StrUtil.blankToDefault(matchedPlan.getPlanName(), "AI 视觉拍照快检");
        // 检验阶段/类型统一来源于方案，和标准检验保持一致；无方案时按工段兜底
        String planStage = matchedPlan == null ? "" : StrUtil.blankToDefault(matchedPlan.getInspectStage(), "");
        String planInspectType = matchedPlan == null ? "" : StrUtil.blankToDefault(matchedPlan.getInspectType(), "");
        String inspectType = StrUtil.isNotBlank(planStage) ? planStage
                : ("SEW".equals(stage) ? QcConstants.INSPECT_PATROL : QcConstants.INSPECT_FINAL);

        // 防重校验：同一扎单在同一质检阶段/类型下仅允许提交一次，防止重复上传
        Long existsCount = qcRecordMapper.selectCount(Wrappers.<QcRecord>lambdaQuery()
                .eq(QcRecord::getTenantId, tenantId)
                .eq(QcRecord::getBundleNo, bundle.getBundleNo())
                .eq(QcRecord::getInspectType, inspectType)
                .eq(QcRecord::getIsDeleted, 0));
        if (existsCount != null && existsCount > 0) {
            throw new BizException("当前阶段已质检，请勿重复上传");
        }

        QcRecord record = new QcRecord();
        record.setTenantId(tenantId);
        record.setRecordNo(recordNo);
        record.setPlanId(planId);
        record.setPlanName(planName);
        record.setTaskNo(StrUtil.blankToDefault(bundle.getCutPlanNo(), ""));
        record.setProductStyleNo(StrUtil.blankToDefault(bundle.getProductNumber(), ""));
        record.setProductName(StrUtil.blankToDefault(bundle.getProductName(), ""));
        record.setBedNo(StrUtil.blankToDefault(bundle.getBedNo(), ""));
        record.setBundleNo(bundle.getBundleNo());
        record.setStepName("AI 拍照终检");
        record.setInspectType(inspectType);
        // 有方案则带出方案的检验类型（时机），台账可正常显示；无方案保留 AI_PHOTO 标识
        record.setPlanInspectType(StrUtil.isNotBlank(planInspectType) ? planInspectType : "AI_PHOTO");
        record.setTotalBatchQty(batchQty);
        record.setSampleQty(batchQty);
        record.setQualifiedQty(batchQty);
        record.setDefectQty(0);
        record.setDefectRate(BigDecimal.ZERO);
        record.setInspectResult(QcInspectResult.PENDING.code());
        record.setAiStatus(QcConstants.AI_STATUS_PENDING);
        record.setInspectorId(dto.getInspectorId() != null ? dto.getInspectorId() : (user == null ? null : user.getUserId()));
        record.setInspectorName(StrUtil.blankToDefault(dto.getInspectorName(),
                user == null ? "" : StrUtil.blankToDefault(user.getRealName(), user.getUsername())));
        record.setInspectTime(LocalDateTime.now());
        record.setRemark("现场质检照片已上传，AI 质检排队平滑分析中...");
        record.setIsDeleted(0);
        qcRecordMapper.insert(record);

        QcRecordDetail detail = new QcRecordDetail();
        detail.setTenantId(tenantId);
        detail.setRecordId(record.getId());
        detail.setItemCode("AI_VISION");
        detail.setItemName("AI 视觉全检拍照凭证");
        detail.setGrade(QcConstants.GRADE_MINOR);
        detail.setDefectQty(0);
        detail.setDefectReason("AI 拍照快检留存现场实拍凭证");
        detail.setPhotoUrls(JSONUtil.toJsonStr(dto.getPhotoUrls()));
        detail.setReworkStatus(QcConstants.REWORK_NONE);
        detail.setIsDeleted(0);
        qcRecordDetailMapper.insert(detail);

        // 投递平滑异步削峰队列（单线程定速平滑调用大模型，彻底避免冲垮网络出口与并发429）
        qcVisionAsyncWorker.enqueue(
                record.getId(),
                tenantId,
                recordNo,
                bundle.getBundleNo(),
                bundle.getProductNumber(),
                bundle.getProductName(),
                stage,
                planId,
                planName,
                dto.getPhotoUrls()
        );

        return recordNo;
    }

    /**
     * AI 快检的质检方案自动匹配（规则对齐 QcPlanServiceImpl.match）：
     * 1. 款号专用方案（STYLE / target_name = 款号）优先；
     * 2. 工段品类通用方案（CATEGORY / inspect_stage = 工段）兜底；
     * 均按 id 倒序取最新启用方案。
     */
    private QcPlan matchAiPhotoPlan(String tenantId, String styleNo, String stage) {
        if (StrUtil.isNotBlank(styleNo)) {
            QcPlan stylePlan = qcPlanMapper.selectOne(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getIsDeleted, 0)
                    .eq(QcPlan::getStatus, 1)
                    .eq(QcPlan::getPlanType, "STYLE")
                    .eq(QcPlan::getTargetName, styleNo)
                    .orderByDesc(QcPlan::getId)
                    .last("LIMIT 1"));
            if (stylePlan != null) {
                return stylePlan;
            }
        }
        if (StrUtil.isNotBlank(stage)) {
            // 兼容旧值域：移动端传 CUT/SEW/PACK，历史方案可能仍是 FABRIC/SEWING/PACK
            String legacyStage = "CUT".equals(stage) ? "FABRIC" : ("SEW".equals(stage) ? "SEWING" : stage);
            return qcPlanMapper.selectOne(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getIsDeleted, 0)
                    .eq(QcPlan::getStatus, 1)
                    .eq(QcPlan::getPlanType, "CATEGORY")
                    .in(QcPlan::getInspectStage, stage, legacyStage)
                    .orderByDesc(QcPlan::getId)
                    .last("LIMIT 1"));
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disposition(Long id, QcDispositionReq req) {
        String tenantId = AuthContext.tenantId();
        QcRecord record = requireRecord(tenantId, id);
        record.setDisposition(req.getDisposition());
        if (StrUtil.isNotBlank(req.getInspectResult())) {
            record.setInspectResult(req.getInspectResult());
        }
        // 人工判定后回写 AI 状态，标记该单已由人工裁决，不再显示"待人工判定"
        if (StrUtil.isNotBlank(req.getAiStatus())) {
            record.setAiStatus(req.getAiStatus());
        }
        qcRecordMapper.updateById(record);

        if (StrUtil.isNotBlank(req.getReworkStatus())) {
            QcRecordDetail patch = new QcRecordDetail();
            patch.setReworkStatus(req.getReworkStatus());
            qcRecordDetailMapper.update(patch, Wrappers.<QcRecordDetail>lambdaUpdate()
                    .eq(QcRecordDetail::getTenantId, tenantId)
                    .eq(QcRecordDetail::getRecordId, id)
                    .eq(QcRecordDetail::getIsDeleted, 0));
        }
    }

    private QcRecord requireRecord(String tenantId, Long id) {
        if (id == null) {
            throw new BizException("质检台账ID不能为空");
        }
        QcRecord record = qcRecordMapper.selectOne(Wrappers.<QcRecord>lambdaQuery()
                .eq(QcRecord::getId, id)
                .eq(QcRecord::getTenantId, tenantId)
                .eq(QcRecord::getIsDeleted, 0));
        if (record == null) {
            throw new BizException("质检记录不存在或已被删除");
        }
        return record;
    }

    private LocalDateTime parseTime(String value, boolean endOfDay) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String text = value.trim().replace('T', ' ');
        try {
            return LocalDateTime.parse(text, DATE_TIME_FMT);
        } catch (Exception ignored) {
            // 继续尝试纯日期格式
        }
        try {
            LocalDate date = LocalDate.parse(text);
            return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
        } catch (Exception ignored) {
            return null;
        }
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignored) {
            return 0L;
        }
    }

    @Override
    public List<Map<String, Object>> getInspectors() {
        return tenantDeptService.getQcInspectors();
    }

    @Override
    public Map<String, Object> scanBundle(String code) {
        if (StrUtil.isBlank(code)) {
            return Map.of("found", false);
        }
        String tenantId = AuthContext.tenantId();
        String trimCode = code.trim();

        // 1. 优先查真实 cut_bundle 扎单
        CutBundle bundle = cutBundleMapper.selectOne(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getTenantId, tenantId)
                .and(w -> w.eq(CutBundle::getBundleNo, trimCode)
                        .or().eq(CutBundle::getCutPlanNo, trimCode))
                .last("LIMIT 1"));

        if (bundle == null) {
            return Map.of("found", false);
        }

        Map<String, Object> res = new HashMap<>();
        res.put("found", true);
        res.put("taskNo", bundle.getBundleNo());
        res.put("cutPlanNo", bundle.getCutPlanNo());
        res.put("bundleNo", bundle.getBundleNo());
        res.put("bedNo", bundle.getBedNo());
        res.put("productNumber", bundle.getProductNumber());
        res.put("productName", bundle.getProductName());
        res.put("colorName", bundle.getColorName());
        res.put("sizeCode", bundle.getSizeCode());
        res.put("totalBatchQty", bundle.getQty() != null ? bundle.getQty().intValue() : 50);

        // 2. 查真实 BOM
        if (StrUtil.isNotBlank(bundle.getProductNumber())) {
            MdBom bom = mdBomMapper.selectOne(Wrappers.<MdBom>lambdaQuery()
                    .eq(MdBom::getTenantId, tenantId)
                    .eq(MdBom::getProductNumber, bundle.getProductNumber())
                    .orderByDesc(MdBom::getIsDefault)
                    .orderByDesc(MdBom::getId)
                    .last("LIMIT 1"));

            if (bom != null) {
                res.put("bomNumber", bom.getNumber());
                List<MdBomItem> items = mdBomItemMapper.selectList(Wrappers.<MdBomItem>lambdaQuery()
                        .eq(MdBomItem::getTenantId, tenantId)
                        .eq(MdBomItem::getBomId, bom.getId())
                        .orderByAsc(MdBomItem::getSeq)
                        .last("LIMIT 3"));

                if (!items.isEmpty()) {
                    String bomName = items.stream()
                            .map(MdBomItem::getMaterialName)
                            .filter(StrUtil::isNotBlank)
                            .collect(Collectors.joining(" + "));
                    res.put("bomName", bomName);
                } else {
                    res.put("bomName", bom.getProductName() != null ? bom.getProductName() + "辅料包" : "面辅料包");
                }

                if (bom.getRoutingId() != null) {
                    MdRouting routing = mdRoutingMapper.selectById(bom.getRoutingId());
                    if (routing != null) {
                        res.put("routingId", routing.getId());
                        res.put("routingName", routing.getRoutingName());
                    }
                }
            }
        }

        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void retryAiInspect(Long id) {
        String tenantId = AuthContext.tenantId();
        QcRecord record = qcRecordMapper.selectOne(Wrappers.<QcRecord>lambdaQuery()
                .eq(QcRecord::getId, id)
                .eq(QcRecord::getTenantId, tenantId)
                .eq(QcRecord::getIsDeleted, 0));
        if (record == null) {
            throw new BizException("质检记录不存在");
        }
        if (QcConstants.AI_STATUS_MANUAL.equals(record.getAiStatus())
                || QcConstants.AI_STATUS_SUCCESS.equals(record.getAiStatus())) {
            throw new BizException("当前质检单已完成或已由人工接管，无需重新检测");
        }
        int retryCount = record.getAiRetryCount() == null ? 0 : record.getAiRetryCount();
        if (retryCount >= QcConstants.MAX_AI_RETRY_COUNT) {
            throw new BizException("该质检单 AI 重试次数已达上限（" + QcConstants.MAX_AI_RETRY_COUNT + "次），请进行人工辅助检查");
        }

        QcRecordDetail detail = qcRecordDetailMapper.selectOne(Wrappers.<QcRecordDetail>lambdaQuery()
                .eq(QcRecordDetail::getRecordId, id)
                .orderByDesc(QcRecordDetail::getId)
                .last("LIMIT 1"));
        List<String> photoUrls = (detail != null && StrUtil.isNotBlank(detail.getPhotoUrls()))
                ? JSONUtil.toList(detail.getPhotoUrls(), String.class)
                : List.of();
        if (photoUrls.isEmpty()) {
            throw new BizException("未找到现场实拍照片，无法重新调用 AI 检测");
        }

        record.setAiRetryCount(retryCount + 1);
        record.setAiStatus(QcConstants.AI_STATUS_PENDING);
        record.setRemark("人工触发第 " + (retryCount + 1) + " 次 AI 重新检测，排队分析中...");
        qcRecordMapper.updateById(record);

        qcVisionAsyncWorker.enqueue(
                record.getId(),
                tenantId,
                record.getRecordNo(),
                record.getBundleNo(),
                record.getProductStyleNo(),
                record.getProductName(),
                QcConstants.STAGE_PACK,
                record.getPlanId(),
                record.getPlanName(),
                photoUrls
        );
    }
}
