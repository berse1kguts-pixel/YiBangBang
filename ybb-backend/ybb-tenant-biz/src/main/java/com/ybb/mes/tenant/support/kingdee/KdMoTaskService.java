package com.ybb.mes.tenant.support.kingdee;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.query.MoTaskQueryParams;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.KdSyncConstants;
import com.ybb.mes.common.constant.MoTaskAcceptStatus;
import com.ybb.mes.common.constant.ScheduleProgress;
import com.ybb.mes.common.constant.ScheduleStatus;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncCursorMapper;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncLogMapper;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskItemMapper;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskMapper;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskMaterialMapper;
import com.ybb.mes.tenant.production.mapper.ScheduleOrderMapper;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncCursor;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncLog;
import com.ybb.mes.tenant.basicdata.model.entity.MoTask;
import com.ybb.mes.tenant.basicdata.model.entity.MoTaskItem;
import com.ybb.mes.tenant.basicdata.model.entity.MoTaskMaterial;
import com.ybb.mes.tenant.production.model.entity.PsSchedule;
import com.ybb.mes.tenant.basicdata.model.vo.MoTaskSyncResult;
import com.ybb.mes.tenant.production.model.vo.ProductionTaskItemVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTaskMaterialVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTaskVO;
import com.ybb.mes.tenant.production.model.vo.MaterialStockVO;
import com.ybb.mes.tenant.production.model.vo.KingdeeTaskDetailVO;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 金蝶生产任务单同步与任务接受服务
 *
 * <p>任务单以金蝶 kd_id 作为幂等键落地为本地快照，同步完成后进入「待接受」池。
 * 只有被人工接受的任务单才能进入排产，避免金蝶端临时单据直接流入生产。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KdMoTaskService {

    private final KingdeeConnector kingdeeConnector;
    private final KdCredentialProvider credentialProvider;
    private final MoTaskMapper taskMapper;
    private final MoTaskItemMapper taskItemMapper;
    private final MoTaskMaterialMapper taskMaterialMapper;
    private final ScheduleOrderMapper scheduleMapper;
    private final KdSyncCursorMapper syncCursorMapper;
    private final KdSyncLogMapper syncLogMapper;
    private final KingdeeInventoryService inventoryService;

    private static final String SYNC_TYPE = "MO_TASK";
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGE = 500;
    private static final DateTimeFormatter DT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ======================== 查询 ========================

    public PageResult<ProductionTaskVO> pageTasks(String tenantId, long page, long size, String keyword,
                                                  String acceptStatus, String billStatus) {
        LambdaQueryWrapper<MoTask> qw = new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getTenantId, tenantId)
                .eq(MoTask::getKdDeleted, 0)
                .eq(StrUtil.isNotBlank(acceptStatus), MoTask::getAcceptStatus, acceptStatus)
                .eq(StrUtil.isNotBlank(billStatus), MoTask::getBillStatus, billStatus)
                .orderByDesc(MoTask::getBillDate)
                .orderByDesc(MoTask::getId);

        if (StrUtil.isNotBlank(keyword)) {
            String text = keyword.trim();
            List<Long> matchedTaskIds = taskItemMapper.selectList(new LambdaQueryWrapper<MoTaskItem>()
                            .eq(MoTaskItem::getTenantId, tenantId)
                            .and(w -> w.like(MoTaskItem::getProductNumber, text)
                                    .or().like(MoTaskItem::getProductName, text)))
                    .stream().map(MoTaskItem::getTaskId).distinct().collect(Collectors.toList());
            qw.and(w -> {
                w.like(MoTask::getBillNo, text)
                        .or().like(MoTask::getDeptName, text)
                        .or().like(MoTask::getPlannerName, text);
                if (!matchedTaskIds.isEmpty()) {
                    w.or().in(MoTask::getId, matchedTaskIds);
                }
            });
        }

        Page<MoTask> result = taskMapper.selectPage(new Page<>(Math.max(page, 1), Math.max(size, 1)), qw);
        List<ProductionTaskVO> records = buildTaskVOs(tenantId, result.getRecords(), false);
        fillRealtimeStatus(tenantId, records);
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 列表领料/入库状态实时取金蝶：金蝶列表接口不支持按任务单号过滤，
     * 因此对当前页单据并行查详情，失败时保留本地快照值，不影响列表加载。
     */
    private void fillRealtimeStatus(String tenantId, List<ProductionTaskVO> records) {
        List<ProductionTaskVO> targets = records.stream()
                .filter(vo -> StrUtil.isNotBlank(vo.getKdId()))
                .collect(Collectors.toList());
        if (targets.isEmpty()) {
            return;
        }
        KingdeeConfig config = credentialProvider.load(tenantId);
        targets.parallelStream().forEach(vo -> {
            try {
                JSONObject detail = kingdeeConnector.moTask(config).detail(vo.getKdId());
                if (detail == null) {
                    return;
                }
                String pickStatus = detail.getString("pick_status");
                String realIoStatus = detail.getString("realiostatus");
                if (StrUtil.isNotBlank(pickStatus)) {
                    vo.setPickStatus(pickStatus.trim());
                }
                if (StrUtil.isNotBlank(realIoStatus)) {
                    vo.setRealIoStatus(realIoStatus.trim());
                }
            } catch (Exception e) {
                log.warn("[任务列表] 租户 [{}] 任务 [{}] 实时状态查询失败: {}",
                        tenantId, vo.getBillNo(), e.getMessage());
            }
        });
    }

    public ProductionTaskVO getTaskDetail(String tenantId, Long id) {
        MoTask task = requireTask(tenantId, id);
        ProductionTaskVO vo = buildTaskVOs(tenantId, List.of(task), true).get(0);
        fillMaterialInventory(tenantId, vo);
        return vo;
    }

    /**
     * 实时查询金蝶生产任务单详情：商品/材料分录每次点击都从金蝶取，避免本地快照与金蝶不一致。
     * 本地仅用商品分录的已排数量做排产展示。
     */
    public KingdeeTaskDetailVO getKingdeeDetail(String tenantId, Long id) {
        MoTask task = requireTask(tenantId, id);
        JSONObject detail = fetchDetail(tenantId, task.getKdId());
        if (detail == null) {
            throw new BizException("金蝶任务单详情查询失败，请稍后重试");
        }

        KingdeeTaskDetailVO vo = new KingdeeTaskDetailVO();
        vo.setBillNo(firstNotBlank(detail, "bill_no"));
        vo.setPickStatus(firstNotBlank(detail, "pick_status"));
        vo.setRealIoStatus(firstNotBlank(detail, "realiostatus"));
        vo.setDeptName(firstNotBlank(detail, "dept_name"));
        vo.setPlannerName(firstNotBlank(detail, "emp_name"));
        vo.setRemark(firstNotBlank(detail, "remark"));
        vo.setQueryTime(LocalDateTime.now());

        Map<String, MoTaskItem> localItemMap = listItems(tenantId, id).stream()
                .filter(item -> StrUtil.isNotBlank(item.getKdEntryId()))
                .collect(Collectors.toMap(MoTaskItem::getKdEntryId, item -> item, (a, b) -> a));

        List<KingdeeTaskDetailVO.Product> products = new ArrayList<>();
        List<String> materialIds = new ArrayList<>();
        JSONArray entities = detail.getJSONArray("material_entity");
        if (entities != null) {
            for (int i = 0; i < entities.size(); i++) {
                JSONObject entity = entities.getJSONObject(i);
                if (TRUE.equals(entity.get("is_sub"))) {
                    continue;
                }
                KingdeeTaskDetailVO.Product product = new KingdeeTaskDetailVO.Product();
                product.setEntryId(entity.getString("id"));
                product.setProductNumber(firstNotBlank(entity, "material_number"));
                product.setProductName(firstNotBlank(entity, "material_name"));
                product.setModel(firstNotBlank(entity, "material_model"));
                List<String> auxTexts = extractAuxTexts(entity);
                product.setColorText(auxTexts.isEmpty() ? null : auxTexts.get(0));
                product.setSizeText(auxTexts.size() > 1 ? auxTexts.get(1) : null);
                product.setUnitName(firstNotBlank(entity, "unit_name", "base_unit_name"));
                product.setQty(dec(entity, "qty"));
                product.setStockName(firstNotBlank(entity, "stock_name"));
                product.setInvQty(dec(entity, "inv_qty"));
                product.setCustomerName(firstNotBlank(entity, "customer_name"));
                product.setBomNumber(firstNotBlank(entity, "bom_number"));
                product.setPlanCommitDate(firstNotBlank(entity, "plan_commit_date"));
                product.setPlanFinishDate(firstNotBlank(entity, "plan_finish_date"));
                product.setInQty(dec(entity, "in_qty"));
                product.setRemark(firstNotBlank(entity, "comment"));

                MoTaskItem localItem = localItemMap.get(product.getEntryId());
                if (localItem != null) {
                    if (StrUtil.isBlank(product.getColorText())) {
                        product.setColorText(localItem.getColorText());
                    }
                    if (StrUtil.isBlank(product.getSizeText())) {
                        product.setSizeText(localItem.getSizeText());
                    }
                    BigDecimal plan = localItem.getPlanQty() == null ? BigDecimal.ZERO : localItem.getPlanQty();
                    BigDecimal scheduled = localItem.getScheduledQty() == null ? BigDecimal.ZERO : localItem.getScheduledQty();
                    product.setScheduledQty(scheduled);
                    product.setRemainingQty(plan.subtract(scheduled).max(BigDecimal.ZERO));
                } else {
                    product.setScheduledQty(BigDecimal.ZERO);
                    product.setRemainingQty(product.getQty());
                }

                List<KingdeeTaskDetailVO.Material> materials = new ArrayList<>();
                JSONArray subs = entity.getJSONArray("sub_material_entity");
                if (subs != null) {
                    for (int j = 0; j < subs.size(); j++) {
                        JSONObject sub = subs.getJSONObject(j);
                        KingdeeTaskDetailVO.Material material = new KingdeeTaskDetailVO.Material();
                        material.setEntryId(sub.getString("id"));
                        material.setMaterialNumber(firstNotBlank(sub, "sub_material_number", "material_number"));
                        material.setMaterialName(firstNotBlank(sub, "sub_material_name", "material_name"));
                        material.setModel(firstNotBlank(sub, "sub_material_model", "material_model"));
                        material.setBomNumber(product.getBomNumber());
                        material.setStockName(firstNotBlank(sub, "sub_stock_name", "stock_name"));
                        material.setSource(firstNotBlank(sub, "sub_sp_name", "station", "bom_user_define1"));
                        material.setUnitName(firstNotBlank(sub, "sub_unit_name", "unit_name"));
                        material.setNumerator(dec(sub, "num_qty_scrap"));
                        material.setDenominator(dec(sub, "den_qty_scrap"));
                        material.setLossRate(dec(sub, "fix_loss_scrap"));
                        material.setStdQty(dec(sub, "std_qty_scrap"));
                        material.setLossQty(dec(sub, "qty_loss"));
                        material.setPlanQty(dec(sub, "sub_qty"));
                        material.setMustQty(dec(sub, "must_qty"));
                        material.setIssuePattern(issuePatternText(firstNotBlank(sub, "issue_pattern")));
                        material.setRealOutQty(dec(sub, "sub_real_out_qty"));
                        material.setOutQty(dec(sub, "sub_out_qty"));
                        material.setRemark(firstNotBlank(sub, "material_note"));
                        materials.add(material);

                        String materialId = firstNotBlank(sub, "sub_material_id", "material_id");
                        material.setMaterialId(materialId);
                        if (StrUtil.isNotBlank(materialId)) {
                            materialIds.add(materialId);
                        }
                    }
                }
                product.setMaterials(materials);
                products.add(product);
            }
        }
        vo.setProducts(products);

        // 即时/可用库存实时查询，按物料内码汇总；接口异常不影响详情其他字段展示
        if (!materialIds.isEmpty()) {
            try {
                Map<String, List<MaterialStockVO>> stockMap = inventoryService
                        .queryRealtime(tenantId, materialIds, null).stream()
                        .filter(row -> StrUtil.isNotBlank(row.getMaterialId()))
                        .collect(Collectors.groupingBy(MaterialStockVO::getMaterialId));
                for (KingdeeTaskDetailVO.Product product : products) {
                    for (KingdeeTaskDetailVO.Material material : product.getMaterials()) {
                        List<MaterialStockVO> rows = stockMap.get(material.getMaterialId());
                        if (rows != null) {
                            material.setInstantQty(rows.stream().map(MaterialStockVO::getQty)
                                    .filter(java.util.Objects::nonNull)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add));
                            material.setValidQty(rows.stream().map(MaterialStockVO::getValidQty)
                                    .filter(java.util.Objects::nonNull)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("[任务详情] 租户 [{}] 任务 [{}] 查询原材料实时库存失败: {}",
                        tenantId, task.getBillNo(), e.getMessage());
            }
        }
        return vo;
    }

    private BigDecimal dec(JSONObject json, String key) {
        BigDecimal value = json == null ? null : json.getBigDecimal(key);
        return value == null ? BigDecimal.ZERO : value;
    }

    private String issuePatternText(String code) {
        if ("D".equalsIgnoreCase(code)) {
            return "直接领料";
        }
        if ("A".equalsIgnoreCase(code)) {
            return "倒冲领料";
        }
        if ("B".equalsIgnoreCase(code)) {
            return "不发料";
        }
        return code;
    }

    public Map<String, Object> getSyncStatus(String tenantId) {
        KdSyncCursor cursor = findCursor(tenantId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("lastSyncTime", cursor == null ? null : cursor.getLastSyncTime());
        result.put("lastModifyTime", cursor == null ? null : cursor.getLastModifyTime());
        result.put("status", cursor == null ? KdSyncConstants.STATUS_IDLE : cursor.getStatus());
        result.put("pendingCount", taskMapper.selectCount(new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getTenantId, tenantId)
                .eq(MoTask::getAcceptStatus, MoTaskAcceptStatus.PENDING)
                .eq(MoTask::getKdDeleted, 0)));
        result.put("acceptedCount", taskMapper.selectCount(new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getTenantId, tenantId)
                .eq(MoTask::getAcceptStatus, MoTaskAcceptStatus.ACCEPTED)
                .eq(MoTask::getKdDeleted, 0)));
        return result;
    }

    // ======================== 任务接受 ========================

    public void accept(String tenantId, Long id) {
        MoTask task = requireTask(tenantId, id);
        if (MoTaskAcceptStatus.ACCEPTED.equals(task.getAcceptStatus())) {
            return;
        }
        // 已有完工排产单或仍有排产占用时，说明生产记录已发生，不允许回退后重新接受
        long finishedSchedules = scheduleMapper.selectCount(new LambdaQueryWrapper<PsSchedule>()
                .eq(PsSchedule::getTenantId, tenantId)
                .eq(PsSchedule::getTaskId, id)
                .eq(PsSchedule::getStatus, ScheduleStatus.FINISHED));
        if (finishedSchedules > 0) {
            throw new BizException("该任务单已有完工的排产单，不能重新接受");
        }
        BigDecimal occupiedQty = taskItemMapper.selectList(new LambdaQueryWrapper<MoTaskItem>()
                        .eq(MoTaskItem::getTenantId, tenantId)
                        .eq(MoTaskItem::getTaskId, id))
                .stream()
                .map(item -> item.getScheduledQty() == null ? BigDecimal.ZERO : item.getScheduledQty())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (occupiedQty.compareTo(BigDecimal.ZERO) > 0) {
            throw new BizException("该任务单仍有排产占用数量，请先处理关联排产单后再重新接受");
        }
        if (!"C".equalsIgnoreCase(task.getBillStatus())) {
            throw new BizException("金蝶任务单尚未审核，暂不能接受");
        }
        if ("S".equalsIgnoreCase(task.getBillCloseState())) {
            throw new BizException("任务单已在金蝶完工，不能接受");
        }
        LoginUser user = AuthContext.get();
        taskMapper.update(null, new LambdaUpdateWrapper<MoTask>()
                .eq(MoTask::getId, id)
                .eq(MoTask::getTenantId, tenantId)
                .set(MoTask::getAcceptStatus, MoTaskAcceptStatus.ACCEPTED)
                .set(MoTask::getAcceptedBy, displayName(user))
                .set(MoTask::getAcceptedTime, LocalDateTime.now())
                .set(MoTask::getRejectReason, null)
                .set(MoTask::getClosedBy, null)
                .set(MoTask::getClosedTime, null)
                .set(MoTask::getCloseReason, null));
    }

    public void reject(String tenantId, Long id, String reason) {
        MoTask task = requireTask(tenantId, id);
        if (MoTaskAcceptStatus.ACCEPTED.equals(task.getAcceptStatus())) {
            throw new BizException("任务单已接受，不能拒绝；如需关闭请先处理关联排产单");
        }
        if (MoTaskAcceptStatus.CLOSED.equals(task.getAcceptStatus())) {
            throw new BizException("任务单已关闭，如需继续生产请先重新接受");
        }
        LoginUser user = AuthContext.get();
        taskMapper.update(null, new LambdaUpdateWrapper<MoTask>()
                .eq(MoTask::getId, id)
                .eq(MoTask::getTenantId, tenantId)
                .set(MoTask::getAcceptStatus, MoTaskAcceptStatus.REJECTED)
                .set(MoTask::getAcceptedBy, displayName(user))
                .set(MoTask::getAcceptedTime, LocalDateTime.now())
                .set(MoTask::getRejectReason, StrUtil.maxLength(reason, 250)));
    }

    /**
     * 关闭已接受的任务单，关闭后不再允许排产；存在未完成排产单时必须先处理排产单
     */
    public void close(String tenantId, Long id, String reason) {
        MoTask task = requireTask(tenantId, id);
        if (MoTaskAcceptStatus.CLOSED.equals(task.getAcceptStatus())) {
            return;
        }
        if (!MoTaskAcceptStatus.ACCEPTED.equals(task.getAcceptStatus())) {
            throw new BizException("只有已接受的任务单可以关闭");
        }
        if (task.getKdDeleted() != null && task.getKdDeleted() == 1) {
            throw new BizException("任务单已在金蝶删除，不能关闭");
        }
        if ("S".equalsIgnoreCase(task.getBillCloseState())) {
            throw new BizException("任务单已在金蝶完工，无需关闭");
        }
        long activeSchedules = scheduleMapper.selectCount(new LambdaQueryWrapper<PsSchedule>()
                .eq(PsSchedule::getTenantId, tenantId)
                .eq(PsSchedule::getTaskId, id)
                .in(PsSchedule::getStatus, List.of(ScheduleStatus.DRAFT, ScheduleStatus.AUDITED,
                        ScheduleStatus.IN_PROD, ScheduleStatus.PAUSED)));
        if (activeSchedules > 0) {
            throw new BizException("该任务单还有 " + activeSchedules + " 张未完成的排产单，请先关闭或作废排产单");
        }
        long finishedSchedules = scheduleMapper.selectCount(new LambdaQueryWrapper<PsSchedule>()
                .eq(PsSchedule::getTenantId, tenantId)
                .eq(PsSchedule::getTaskId, id)
                .eq(PsSchedule::getStatus, ScheduleStatus.FINISHED));
        if (finishedSchedules > 0) {
            throw new BizException("该任务单已有完工的排产单，生产已完成，不能关闭");
        }
        taskMapper.update(null, new LambdaUpdateWrapper<MoTask>()
                .eq(MoTask::getId, id)
                .eq(MoTask::getTenantId, tenantId)
                .set(MoTask::getAcceptStatus, MoTaskAcceptStatus.CLOSED)
                .set(MoTask::getClosedBy, displayName(AuthContext.get()))
                .set(MoTask::getClosedTime, LocalDateTime.now())
                .set(MoTask::getCloseReason, StrUtil.maxLength(reason, 250)));
    }

    // ======================== 同步 ========================

    public MoTaskSyncResult syncTasks(String tenantId, String mode, String triggerType) {
        long start = System.currentTimeMillis();
        LocalDateTime startTime = LocalDateTime.now();
        KdSyncCursor cursor = getOrCreateCursor(tenantId);
        boolean incremental = KdSyncConstants.MODE_INCREMENTAL.equalsIgnoreCase(mode)
                || (StrUtil.isBlank(mode) && cursor.getLastModifyTime() != null);
        String effectiveMode = incremental ? KdSyncConstants.MODE_INCREMENTAL : KdSyncConstants.MODE_FULL;

        int locked = syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                .eq(KdSyncCursor::getId, cursor.getId())
                .and(w -> w.ne(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING).or().isNull(KdSyncCursor::getStatus))
                .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING)
                .set(KdSyncCursor::getLastSyncTime, startTime)
                .set(KdSyncCursor::getErrorMsg, null));
        if (locked == 0) {
            throw new BizException("生产任务单同步正在执行中，请稍后再试");
        }

        LocalDateTime windowEnd = startTime;
        LocalDateTime windowStart = incremental && cursor.getLastModifyTime() != null
                ? cursor.getLastModifyTime().minusMinutes(5)
                : null;

        String resultStatus = KdSyncConstants.STATUS_FAILED;
        MoTaskSyncResult result = null;
        try {
            MoTaskQueryParams params = MoTaskQueryParams.builder()
                    .modifyStartTime(windowStart == null ? null : toEpochMilli(windowStart))
                    .modifyEndTime(windowEnd == null ? null : toEpochMilli(windowEnd))
                    .build();
            List<JSONObject> rows = fetchAllRows(tenantId, params);
            log.info("[任务单同步] 租户 [{}] 金蝶返回 {} 条任务单", tenantId, rows.size());

            Set<String> fetchedKdIds = new HashSet<>();
            int taskCount = 0;
            int itemCount = 0;
            int failCount = 0;
            LocalDateTime now = LocalDateTime.now();
            for (JSONObject row : rows) {
                String kdId = row.getString("id");
                if (StrUtil.isBlank(kdId)) {
                    continue;
                }
                fetchedKdIds.add(kdId);
                try {
                    itemCount += syncOneTask(tenantId, row, now);
                    taskCount++;
                } catch (Exception e) {
                    failCount++;
                    log.warn("[任务单同步] 租户 [{}] 任务单 [{}] 同步失败: {}",
                            tenantId, row.getString("bill_no"), e.getMessage());
                }
            }

            int deletedCount = incremental ? 0 : reconcileDeleted(tenantId, fetchedKdIds);
            boolean success = failCount == 0;
            resultStatus = success ? KdSyncConstants.STATUS_SUCCESS : KdSyncConstants.STATUS_PARTIAL;

            if (success) {
                cursor.setStatus(KdSyncConstants.STATUS_IDLE);
                cursor.setErrorMsg(null);
                cursor.setLastSyncTime(startTime);
                cursor.setLastModifyTime(windowEnd);
                syncCursorMapper.updateById(cursor);
            } else {
                syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                        .eq(KdSyncCursor::getId, cursor.getId())
                        .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                        .set(KdSyncCursor::getErrorMsg, "部分任务单同步失败，游标未推进"));
            }

            result = MoTaskSyncResult.builder()
                    .mode(effectiveMode)
                    .taskCount(taskCount)
                    .itemCount(itemCount)
                    .failCount(failCount)
                    .deletedCount(deletedCount)
                    .costMs(System.currentTimeMillis() - start)
                    .syncTime(LocalDateTime.now())
                    .build();
            log.info("[任务单同步] 租户 [{}] {} 同步完成: 任务单 {} 条, 商品行 {} 条, 删除标记 {} 条, 失败 {} 条, 耗时 {}ms",
                    tenantId, effectiveMode, taskCount, itemCount, deletedCount, failCount, result.getCostMs());
            return result;
        } catch (Exception e) {
            syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                    .eq(KdSyncCursor::getId, cursor.getId())
                    .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                    .set(KdSyncCursor::getErrorMsg, StrUtil.maxLength(e.getMessage(), 500)));
            log.error("[任务单同步] 租户 [{}] 同步失败: {}", tenantId, e.getMessage(), e);
            throw e instanceof BizException ? (BizException) e : new BizException("生产任务单同步失败: " + e.getMessage());
        } finally {
            writeSyncLog(tenantId, triggerType, effectiveMode, resultStatus, result, windowStart, windowEnd, startTime, start);
        }
    }

    /**
     * 同步单张任务单（表头 upsert + 商品行幂等写入）
     *
     * @return 本次写入的商品行数量
     */
    private int syncOneTask(String tenantId, JSONObject row, LocalDateTime now) {
        String kdId = row.getString("id");
        MoTask local = taskMapper.selectOne(new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getTenantId, tenantId)
                .eq(MoTask::getKdId, kdId)
                .last("LIMIT 1"));

        JSONObject detail = fetchDetail(tenantId, kdId);
        JSONObject header = detail != null ? detail : row;

        MoTask task = local != null ? local : new MoTask();
        if (local == null) {
            task.setTenantId(tenantId);
            task.setKdId(kdId);
            task.setAcceptStatus(MoTaskAcceptStatus.PENDING);
        }
        task.setBillNo(StrUtil.blankToDefault(header.getString("bill_no"), row.getString("bill_no")));
        task.setBillDate(parseDate(header.get("bill_date")));
        task.setBillStatus(StrUtil.blankToDefault(header.getString("bill_status"), "C"));
        task.setBillCloseState(StrUtil.blankToDefault(header.getString("bill_close_state"), "C").trim());
        task.setDeptId(StrUtil.blankToDefault(header.getString("dept_id"), null));
        task.setDeptName(StrUtil.blankToDefault(header.getString("dept_name"), null));
        task.setPlannerId(StrUtil.blankToDefault(header.getString("emp_id"), null));
        task.setPlannerName(StrUtil.blankToDefault(header.getString("emp_name"), null));
        task.setAuditTime(parseKdTime(header.get("audit_time")));
        task.setAuditorName(StrUtil.blankToDefault(header.getString("auditor_name"), null));
        task.setPickStatus(StrUtil.blankToDefault(header.getString("pick_status"), null));
        task.setIoStatus(StrUtil.blankToDefault(header.getString("io_status"), null));
        task.setRealIoStatus(StrUtil.blankToDefault(header.getString("realiostatus"), null));
        task.setRemark(StrUtil.blankToDefault(header.getString("remark"), null));
        task.setCustomField(header.get("custom_field") == null ? null
                : JSON.toJSONString(header.get("custom_field")));
        task.setKdModifyTime(parseKdTime(header.get("modify_time")));
        task.setSyncTime(now);
        task.setKdDeleted(0);

        LocalDate planStart = null;
        LocalDate planFinish = null;
        JSONArray entities = detail == null ? null : detail.getJSONArray("material_entity");
        if (entities != null) {
            for (int i = 0; i < entities.size(); i++) {
                JSONObject entity = entities.getJSONObject(i);
                if (TRUE.equals(entity.get("is_sub"))) {
                    continue;
                }
                // 官方文档：sale_order_no / src_orderinter_id 在商品分录 MaterialEntity 上
                if (StrUtil.isBlank(task.getSaleOrderNo())) {
                    task.setSaleOrderNo(firstNotBlank(entity, "sale_order_no"));
                }
                if (StrUtil.isBlank(task.getSaleOrderKdId())) {
                    task.setSaleOrderKdId(firstNotBlank(entity, "src_orderinter_id", "src_order_id"));
                }
                LocalDate start = parseDate(entity.get("plan_commit_date"));
                LocalDate finish = parseDate(entity.get("plan_finish_date"));
                if (planStart == null || (start != null && start.isBefore(planStart))) {
                    planStart = start == null ? planStart : start;
                }
                if (planFinish == null || (finish != null && finish.isAfter(planFinish))) {
                    planFinish = finish == null ? planFinish : finish;
                }
            }
        }
        task.setPlanStartDate(planStart != null ? planStart : parseDate(header.get("bill_date")));
        task.setPlanEndDate(planFinish != null ? planFinish : parseDate(header.get("bill_date")));

        if (local == null) {
            taskMapper.insert(task);
        } else {
            taskMapper.updateById(task);
        }

        if (entities == null) {
            return 0;
        }
        return syncItems(tenantId, task.getId(), entities);
    }

    /**
     * 商品行按金蝶分录内码幂等写入，保留本地已排数量与行主键，避免破坏排产明细引用
     */
    private int syncItems(String tenantId, Long taskId, JSONArray entities) {
        List<MoTaskItem> existing = taskItemMapper.selectList(new LambdaQueryWrapper<MoTaskItem>()
                .eq(MoTaskItem::getTenantId, tenantId)
                .eq(MoTaskItem::getTaskId, taskId));
        Map<String, MoTaskItem> existingMap = existing.stream()
                .collect(Collectors.toMap(item -> StrUtil.blankToDefault(item.getKdEntryId(), ""), item -> item,
                        (a, b) -> a));

        Set<String> seen = new HashSet<>();
        int count = 0;
        int seq = 0;
        for (int i = 0; i < entities.size(); i++) {
            JSONObject entity = entities.getJSONObject(i);
            if (TRUE.equals(entity.get("is_sub"))) {
                continue;
            }
            seq++;
            String entryId = StrUtil.blankToDefault(entity.getString("id"), "SEQ_" + seq);
            if (!seen.add(entryId)) {
                continue;
            }
            MoTaskItem item = existingMap.get(entryId);
            boolean insert = item == null;
            if (insert) {
                item = new MoTaskItem();
                item.setTenantId(tenantId);
                item.setTaskId(taskId);
                item.setKdEntryId(entryId);
                item.setScheduledQty(BigDecimal.ZERO);
            }
            item.setSeq(seq);
            item.setProductId(entity.getString("material_id"));
            item.setProductNumber(StrUtil.blankToDefault(entity.getString("material_number"), ""));
            item.setProductName(StrUtil.blankToDefault(entity.getString("material_name"),
                    item.getProductNumber()));
            item.setUnitName(StrUtil.blankToDefault(entity.getString("base_unit_name"),
                    entity.getString("auxunitid_name")));
            item.setPlanQty(resolvePlanQty(entity));
            item.setPlanStartDate(parseDate(entity.get("plan_commit_date")));
            item.setPlanEndDate(parseDate(entity.get("plan_finish_date")));
            List<String> auxTexts = extractAuxTexts(entity);
            item.setColorText(auxTexts.isEmpty() ? null : auxTexts.get(0));
            item.setSizeText(auxTexts.size() > 1 ? auxTexts.get(1) : null);
            item.setBomKdId(StrUtil.blankToDefault(entity.getString("bom_id"), null));
            item.setBomNumber(StrUtil.blankToDefault(entity.getString("bom_number"), null));
            item.setItemCustomField(buildItemCustomField(entity, auxTexts));
            item.setRemark(StrUtil.blankToDefault(entity.getString("comment"), null));

            if (insert) {
                taskItemMapper.insert(item);
            } else {
                taskItemMapper.updateById(item);
            }
            // 材料分录不再同步落库：点击详情时实时调用金蝶 mo_taskbill_detail 查询
            count++;
        }

        // 清理金蝶已删除且尚未排产的行，已排产行保留以维持排产明细引用
        for (MoTaskItem item : existing) {
            if (seen.contains(StrUtil.blankToDefault(item.getKdEntryId(), ""))) {
                continue;
            }
            if (item.getScheduledQty() == null || item.getScheduledQty().compareTo(BigDecimal.ZERO) == 0) {
                taskItemMapper.deleteById(item.getId());
            }
        }
        return count;
    }

    private String firstNotBlank(JSONObject json, String... keys) {
        for (String key : keys) {
            String value = json.getString(key);
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private BigDecimal resolvePlanQty(JSONObject entity) {
        BigDecimal qty = entity.getBigDecimal("qty");
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            qty = entity.getBigDecimal("base_qty");
        }
        return qty == null ? BigDecimal.ZERO : qty;
    }

    private List<String> extractAuxTexts(JSONObject entity) {
        List<String> result = new ArrayList<>();
        for (int slot = 1; slot <= 5; slot++) {
            String text = StrUtil.blankToDefault(entity.getString("aux" + slot + "_name"), null);
            if (StrUtil.isBlank(text)) {
                text = StrUtil.blankToDefault(entity.getString("aux" + slot + "_number"), null);
            }
            if (StrUtil.isNotBlank(text)) {
                result.add(text);
            }
        }
        return result;
    }

    private String buildItemCustomField(JSONObject entity, List<String> auxTexts) {
        JSONObject custom = new JSONObject();
        if (!auxTexts.isEmpty()) {
            custom.put("auxTexts", auxTexts);
        }
        Object entityField = entity.get("custom_entity_field");
        if (entityField != null) {
            custom.put("custom", entityField);
        }
        return custom.isEmpty() ? null : custom.toJSONString();
    }

    private int reconcileDeleted(String tenantId, Set<String> fetchedKdIds) {
        if (fetchedKdIds == null || fetchedKdIds.isEmpty()) {
            log.warn("[任务单同步] 租户 [{}] 全量结果为空，跳过删除对账", tenantId);
            return 0;
        }
        List<MoTask> localTasks = taskMapper.selectList(new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getTenantId, tenantId)
                .eq(MoTask::getKdDeleted, 0)
                .select(MoTask::getKdId));
        List<String> missing = localTasks.stream()
                .map(MoTask::getKdId)
                .filter(kdId -> !fetchedKdIds.contains(kdId))
                .collect(Collectors.toList());
        int updated = 0;
        for (int i = 0; i < missing.size(); i += 200) {
            List<String> chunk = missing.subList(i, Math.min(i + 200, missing.size()));
            updated += taskMapper.update(null, new LambdaUpdateWrapper<MoTask>()
                    .eq(MoTask::getTenantId, tenantId)
                    .in(MoTask::getKdId, chunk)
                    .set(MoTask::getKdDeleted, 1));
        }
        return updated;
    }

    // ======================== VO 组装 ========================

    private List<ProductionTaskVO> buildTaskVOs(String tenantId, List<MoTask> tasks, boolean withItems) {
        if (tasks.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> taskIds = tasks.stream().map(MoTask::getId).collect(Collectors.toList());
        List<MoTaskItem> allItems = taskItemMapper.selectList(new LambdaQueryWrapper<MoTaskItem>()
                .eq(MoTaskItem::getTenantId, tenantId)
                .in(MoTaskItem::getTaskId, taskIds)
                .orderByAsc(MoTaskItem::getSeq)
                .orderByAsc(MoTaskItem::getId));
        Map<Long, List<MoTaskItem>> itemMap = allItems.stream()
                .collect(Collectors.groupingBy(MoTaskItem::getTaskId));

        Map<Long, List<MoTaskMaterial>> materialMap = new HashMap<>();
        if (withItems) {
            List<Long> itemIds = allItems.stream().map(MoTaskItem::getId).collect(Collectors.toList());
            if (!itemIds.isEmpty()) {
                taskMaterialMapper.selectList(new LambdaQueryWrapper<MoTaskMaterial>()
                                .eq(MoTaskMaterial::getTenantId, tenantId)
                                .in(MoTaskMaterial::getTaskItemId, itemIds)
                                .orderByAsc(MoTaskMaterial::getSeq)
                                .orderByAsc(MoTaskMaterial::getId))
                        .forEach(material -> materialMap
                                .computeIfAbsent(material.getTaskItemId(), key -> new ArrayList<>())
                                .add(material));
            }
        }

        List<PsSchedule> schedules = scheduleMapper.selectList(new LambdaQueryWrapper<PsSchedule>()
                .eq(PsSchedule::getTenantId, tenantId)
                .in(PsSchedule::getTaskId, taskIds)
                .ne(PsSchedule::getStatus, ScheduleStatus.CLOSED)
                .orderByDesc(PsSchedule::getId));
        Map<Long, PsSchedule> scheduleMap = new HashMap<>();
        Map<Long, Integer> activeScheduleMap = new HashMap<>();
        Map<Long, Integer> finishedScheduleMap = new HashMap<>();
        for (PsSchedule schedule : schedules) {
            scheduleMap.putIfAbsent(schedule.getTaskId(), schedule);
            if (ScheduleStatus.FINISHED.equals(schedule.getStatus())) {
                finishedScheduleMap.merge(schedule.getTaskId(), 1, Integer::sum);
            } else {
                activeScheduleMap.merge(schedule.getTaskId(), 1, Integer::sum);
            }
        }

        List<ProductionTaskVO> result = new ArrayList<>();
        for (MoTask task : tasks) {
            List<MoTaskItem> items = itemMap.getOrDefault(task.getId(), List.of());
            ProductionTaskVO vo = new ProductionTaskVO();
            vo.setId(task.getId());
            vo.setKdId(task.getKdId());
            vo.setBillNo(task.getBillNo());
            vo.setBillDate(task.getBillDate());
            vo.setPlanStartDate(task.getPlanStartDate());
            vo.setPlanEndDate(task.getPlanEndDate());
            vo.setBillStatus(task.getBillStatus());
            vo.setBillCloseState(task.getBillCloseState());
            vo.setPickStatus(task.getPickStatus());
            vo.setRealIoStatus(task.getRealIoStatus());
            vo.setDeptName(task.getDeptName());
            vo.setPlannerName(task.getPlannerName());
            vo.setAuditorName(task.getAuditorName());
            vo.setRemark(task.getRemark());
            vo.setAcceptStatus(task.getAcceptStatus());
            vo.setAcceptedBy(task.getAcceptedBy());
            vo.setAcceptedTime(task.getAcceptedTime());
            vo.setRejectReason(task.getRejectReason());
            vo.setClosedBy(task.getClosedBy());
            vo.setClosedTime(task.getClosedTime());
            vo.setCloseReason(task.getCloseReason());
            vo.setKdModifyTime(task.getKdModifyTime());
            vo.setSyncTime(task.getSyncTime());
            vo.setKdDeleted(task.getKdDeleted());
            vo.setItemCount(items.size());
            BigDecimal totalQty = items.stream().map(MoTaskItem::getPlanQty)
                    .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal scheduledQty = items.stream().map(MoTaskItem::getScheduledQty)
                    .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            vo.setTotalQty(totalQty);
            vo.setScheduledQty(scheduledQty);
            vo.setScheduleProgress(resolveScheduleStatus(totalQty, scheduledQty));
            vo.setProductSummary(buildProductSummary(items));
            vo.setProductCodes(buildProductCodes(items));
            vo.setSaleOrderNo(resolveSaleOrderNo(task));
            vo.setSaleOrderKdId(task.getSaleOrderKdId());

            PsSchedule schedule = scheduleMap.get(task.getId());
            if (schedule != null) {
                vo.setScheduleId(schedule.getId());
                vo.setScheduleNo(schedule.getScheduleNo());
                vo.setScheduleStatus(schedule.getStatus());
            }
            vo.setActiveScheduleCount(activeScheduleMap.getOrDefault(task.getId(), 0));
            vo.setFinishedScheduleCount(finishedScheduleMap.getOrDefault(task.getId(), 0));
            if (withItems) {
                vo.setItems(items.stream().map(item -> {
                    ProductionTaskItemVO itemVO = toItemVO(item);
                    List<MoTaskMaterial> materials = materialMap.getOrDefault(item.getId(), List.of());
                    itemVO.setMaterialCount(materials.size());
                    itemVO.setMaterials(materials.stream().map(this::toMaterialVO).collect(Collectors.toList()));
                    return itemVO;
                }).collect(Collectors.toList()));
            }
            result.add(vo);
        }
        return result;
    }

    /**
     * 排产进度：全部排完 / 部分排产 / 未排
     */
    private String resolveScheduleStatus(BigDecimal totalQty, BigDecimal scheduledQty) {
        if (scheduledQty.compareTo(BigDecimal.ZERO) <= 0) {
            return ScheduleProgress.NONE;
        }
        if (totalQty.compareTo(BigDecimal.ZERO) > 0 && scheduledQty.compareTo(totalQty) >= 0) {
            return ScheduleProgress.ALL;
        }
        return ScheduleProgress.PARTIAL;
    }

    private ProductionTaskItemVO toItemVO(MoTaskItem item) {
        ProductionTaskItemVO vo = new ProductionTaskItemVO();
        vo.setId(item.getId());
        vo.setSeq(item.getSeq());
        vo.setProductId(item.getProductId());
        vo.setProductNumber(item.getProductNumber());
        vo.setProductName(item.getProductName());
        vo.setUnitName(item.getUnitName());
        vo.setPlanQty(item.getPlanQty());
        vo.setScheduledQty(item.getScheduledQty());
        BigDecimal plan = item.getPlanQty() == null ? BigDecimal.ZERO : item.getPlanQty();
        BigDecimal scheduled = item.getScheduledQty() == null ? BigDecimal.ZERO : item.getScheduledQty();
        vo.setRemainingQty(plan.subtract(scheduled).max(BigDecimal.ZERO));
        vo.setColorText(item.getColorText());
        vo.setSizeText(item.getSizeText());
        vo.setPlanStartDate(item.getPlanStartDate());
        vo.setPlanEndDate(item.getPlanEndDate());
        vo.setBomNumber(item.getBomNumber());
        vo.setRemark(item.getRemark());
        return vo;
    }

    private ProductionTaskMaterialVO toMaterialVO(MoTaskMaterial material) {
        ProductionTaskMaterialVO vo = new ProductionTaskMaterialVO();
        vo.setId(material.getId());
        vo.setSeq(material.getSeq());
        vo.setMaterialId(material.getMaterialId());
        vo.setMaterialNumber(material.getMaterialNumber());
        vo.setMaterialName(material.getMaterialName());
        vo.setUnitName(material.getUnitName());
        vo.setPlanQty(material.getPlanQty());
        vo.setNumerator(material.getNumerator());
        vo.setDenominator(material.getDenominator());
        vo.setLossRate(material.getLossRate());
        vo.setKdInvQty(material.getInvQty());
        vo.setStockName(material.getStockName());
        vo.setRemark(material.getRemark());
        return vo;
    }

    private String buildProductSummary(List<MoTaskItem> items) {
        if (items.isEmpty()) {
            return "-";
        }
        MoTaskItem first = items.get(0);
        String text = StrUtil.blankToDefault(first.getProductNumber(), "")
                + " " + StrUtil.blankToDefault(first.getProductName(), "");
        if (items.size() > 1) {
            text += " 等 " + items.size() + " 项";
        }
        return text.trim();
    }

    /**
     * 商品编码聚合，多个商品用逗号分隔
     */
    private String buildProductCodes(List<MoTaskItem> items) {
        if (items.isEmpty()) {
            return "-";
        }
        return items.stream()
                .map(MoTaskItem::getProductNumber)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    /**
     * 兼容历史数据：销售订单号尚未落库时，尝试从自定义字段中解析
     */
    private String resolveSaleOrderNo(MoTask task) {
        if (StrUtil.isNotBlank(task.getSaleOrderNo())) {
            return task.getSaleOrderNo();
        }
        if (StrUtil.isBlank(task.getCustomField())) {
            return null;
        }
        try {
            JSONObject custom = JSON.parseObject(task.getCustomField());
            return firstNotBlank(custom, "sale_order_no", "order_no", "saleOrderNo", "so_no");
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 批量查询任务原材料在金蝶的即时库存，按物料内码回填到各材料分录
     */
    private void fillMaterialInventory(String tenantId, ProductionTaskVO vo) {
        if (vo.getItems() == null || vo.getItems().isEmpty()) {
            return;
        }
        List<String> materialIds = vo.getItems().stream()
                .filter(item -> item.getMaterials() != null)
                .flatMap(item -> item.getMaterials().stream())
                .map(ProductionTaskMaterialVO::getMaterialId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (materialIds.isEmpty()) {
            return;
        }
        try {
            Map<String, List<MaterialStockVO>> stockMap = inventoryService
                    .queryRealtime(tenantId, materialIds, null)
                    .stream()
                    .collect(Collectors.groupingBy(MaterialStockVO::getMaterialId));
            vo.getItems().stream()
                    .filter(item -> item.getMaterials() != null)
                    .flatMap(item -> item.getMaterials().stream())
                    .forEach(material -> {
                        List<MaterialStockVO> rows = stockMap.get(material.getMaterialId());
                        if (rows == null || rows.isEmpty()) {
                            material.setStockQty(BigDecimal.ZERO);
                            material.setValidStockQty(BigDecimal.ZERO);
                            material.setStockRows(List.of());
                            return;
                        }
                        material.setStockRows(rows);
                        material.setStockQty(rows.stream().map(MaterialStockVO::getQty)
                                .filter(java.util.Objects::nonNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add));
                        material.setValidStockQty(rows.stream().map(MaterialStockVO::getValidQty)
                                .filter(java.util.Objects::nonNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add));
                    });
        } catch (Exception e) {
            log.warn("[任务详情] 租户 [{}] 任务 [{}] 查询原材料即时库存失败: {}",
                    tenantId, vo.getBillNo(), e.getMessage());
        }
    }

    public List<MoTaskItem> listItems(String tenantId, Long taskId) {
        return taskItemMapper.selectList(new LambdaQueryWrapper<MoTaskItem>()
                .eq(MoTaskItem::getTenantId, tenantId)
                .eq(MoTaskItem::getTaskId, taskId)
                .orderByAsc(MoTaskItem::getSeq)
                .orderByAsc(MoTaskItem::getId));
    }

    private MoTask requireTask(String tenantId, Long id) {
        MoTask task = taskMapper.selectOne(new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getId, id)
                .eq(MoTask::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (task == null) {
            throw new BizException("生产任务单不存在");
        }
        return task;
    }

    // ======================== 金蝶接口 ========================

    private JSONObject fetchDetail(String tenantId, String kdId) {
        return kingdeeConnector.moTask(credentialProvider.load(tenantId)).detail(kdId);
    }

    private List<JSONObject> fetchAllRows(String tenantId, MoTaskQueryParams baseParams) {
        List<JSONObject> rows = new ArrayList<>();
        int page = 1;
        while (true) {
            MoTaskQueryParams params = MoTaskQueryParams.builder()
                    .modifyStartTime(baseParams == null ? null : baseParams.getModifyStartTime())
                    .modifyEndTime(baseParams == null ? null : baseParams.getModifyEndTime())
                    .page(page)
                    .pageSize(PAGE_SIZE)
                    .build();
            JSONObject data = kingdeeConnector.moTask(credentialProvider.load(tenantId)).query(params);
            if (data == null) {
                break;
            }
            JSONArray arr = data.getJSONArray("rows");
            if (arr == null || arr.isEmpty()) {
                break;
            }
            for (int i = 0; i < arr.size(); i++) {
                rows.add(arr.getJSONObject(i));
            }
            long total = resolveTotal(data);
            if (arr.size() < PAGE_SIZE || (total > 0 && (long) page * PAGE_SIZE >= total)) {
                break;
            }
            page++;
            if (page > MAX_PAGE) {
                log.warn("[任务单同步] 租户 [{}] 分页超过保护上限，提前结束", tenantId);
                break;
            }
        }
        return rows;
    }

    private long resolveTotal(JSONObject data) {
        Long total = data.getLong("count");
        if (total == null) {
            total = data.getLong("total_count");
        }
        if (total == null) {
            total = data.getLong("total");
        }
        return total == null ? 0L : total;
    }

    // ======================== 日志与游标 ========================

    private void writeSyncLog(String tenantId, String triggerType, String mode, String status,
                              MoTaskSyncResult result, LocalDateTime windowStart, LocalDateTime windowEnd,
                              LocalDateTime startTime, long startMs) {
        try {
            JSONObject params = new JSONObject();
            params.put("mode", mode);
            params.put("windowStart", windowStart);
            params.put("windowEnd", windowEnd);
            KdSyncLog syncLog = KdSyncLog.builder()
                    .tenantId(tenantId)
                    .syncType(SYNC_TYPE)
                    .triggerType(StrUtil.blankToDefault(triggerType, KdSyncConstants.TRIGGER_MANUAL))
                    .syncMode(mode)
                    .status(status)
                    .totalCount(result == null ? 0 : result.getTaskCount())
                    .successCount(result == null ? 0 : result.getTaskCount() - result.getFailCount())
                    .failCount(result == null ? 0 : result.getFailCount())
                    .requestParams(params.toJSONString())
                    .responseSummary(result == null ? null
                            : "items=" + result.getItemCount() + ", deleted=" + result.getDeletedCount())
                    .startTime(startTime)
                    .endTime(LocalDateTime.now())
                    .costMs(System.currentTimeMillis() - startMs)
                    .build();
            syncLogMapper.insert(syncLog);
        } catch (Exception e) {
            log.warn("[任务单同步] 租户 [{}] 同步日志写入失败: {}", tenantId, e.getMessage());
        }
    }

    private KdSyncCursor findCursor(String tenantId) {
        return syncCursorMapper.selectOne(new LambdaQueryWrapper<KdSyncCursor>()
                .eq(KdSyncCursor::getTenantId, tenantId)
                .eq(KdSyncCursor::getSyncType, SYNC_TYPE)
                .last("LIMIT 1"));
    }

    private KdSyncCursor getOrCreateCursor(String tenantId) {
        KdSyncCursor cursor = findCursor(tenantId);
        if (cursor == null) {
            cursor = KdSyncCursor.builder()
                    .tenantId(tenantId)
                    .syncType(SYNC_TYPE)
                    .status(KdSyncConstants.STATUS_IDLE)
                    .lastSyncTime(LocalDateTime.now())
                    .build();
            syncCursorMapper.insert(cursor);
        }
        return cursor;
    }

    // ======================== 工具方法 ========================

    private String displayName(LoginUser user) {
        if (user == null) {
            return "system";
        }
        return StrUtil.blankToDefault(user.getRealName(), user.getUsername());
    }

    private LocalDateTime parseKdTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            long millis = ((Number) value).longValue();
            return millis > 0 ? LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()) : null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        if (NumberUtil.isNumber(text) && text.length() >= 12) {
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(Long.parseLong(text)), ZoneId.systemDefault());
        }
        return parseDateTimeText(text);
    }

    private LocalDate parseDate(Object value) {
        LocalDateTime time = parseKdTime(value);
        if (time != null) {
            return time.toLocalDate();
        }
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.length() > 10 ? text.substring(0, 10) : text);
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDateTime parseDateTimeText(String text) {
        String normalized = text.replace('T', ' ');
        if (normalized.length() > 19) {
            normalized = normalized.substring(0, 19);
        }
        try {
            if (normalized.length() == 10) {
                return LocalDateTime.parse(normalized + " 00:00:00", DT_FORMATTER);
            }
            return LocalDateTime.parse(normalized, DT_FORMATTER);
        } catch (Exception e) {
            return null;
        }
    }

    private long toEpochMilli(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static final Boolean TRUE = Boolean.TRUE;
}
