package com.ybb.mes.tenant.support.kingdee;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncCursor;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncLog;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncCursorMapper;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncLogMapper;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomMaterialEntity;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListRow;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value.AuxValueNameDict;
import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.bom.entity.MdBomItem;
import com.ybb.mes.common.bom.mapper.MdBomItemMapper;
import com.ybb.mes.common.bom.mapper.MdBomMapper;
import com.ybb.mes.common.product.entity.MdProduct;
import com.ybb.mes.common.product.mapper.MdProductMapper;
import com.ybb.mes.common.constant.BizMessageType;
import com.ybb.mes.common.constant.BomSyncStatus;
import com.ybb.mes.common.constant.KdSyncConstants;
import com.ybb.mes.common.constant.RoleConstants;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import com.ybb.mes.tenant.basicdata.model.vo.BomSyncResult;
import com.ybb.mes.tenant.basicdata.model.vo.LocalBomDetailVO;
import com.ybb.mes.tenant.basicdata.model.vo.LocalBomPageRowVO;
import com.ybb.mes.tenant.basicdata.model.vo.MultiLevelBomNodeVO;
import com.ybb.mes.tenant.basicdata.model.vo.RoutingDetailVO;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.LinkedHashMap;
import com.ybb.mes.common.routing.entity.MdProcess;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.entity.MdRoutingStep;
import com.ybb.mes.common.routing.mapper.MdRoutingMapper;
import com.ybb.mes.common.routing.mapper.MdRoutingStepMapper;
import com.ybb.mes.tenant.basicdata.service.ProcessConfigService;
import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.service.BizMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 租户 BOM 业务领域服务 (基于 KingdeeConnector 连接器提供开箱即用的高阶接口)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KdBomService {

    private final KingdeeConnector connector;
    private final MdBomMapper mdBomMapper;
    private final MdBomItemMapper mdBomItemMapper;
    private final KdSyncCursorMapper syncCursorMapper;
    private final KdSyncLogMapper syncLogMapper;
    private final KdCredentialProvider credentialProvider;
    private final MdProductMapper mdProductMapper;
    private final MdRoutingMapper mdRoutingMapper;
    private final MdRoutingStepMapper mdRoutingStepMapper;
    private final ProcessConfigService processConfigService;
    private final BizMessageService bizMessageService;

    private static final String SYNC_TYPE = "BOM";
    private static final int PAGE_SIZE = 50;
    private static final int MAX_PAGE = 500;
    private static final DateTimeFormatter DT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 1. 查询金蝶云 BOM 列表 (只读，聚合本地 MES 同步与工艺状态比对)
     */
    public BomListData getBomList(String tenantId, BomListParams params) {
        KingdeeConfig kdConfig = credentialProvider.load(tenantId);
        BomListData listData = connector.bom(kdConfig).list(params);
        if (listData != null && listData.getRows() != null && !listData.getRows().isEmpty()) {
            AuxValueNameDict auxAttrCache = new AuxValueNameDict(null);
            try {
                auxAttrCache = connector.material(kdConfig).getAuxValueNameDict();
            } catch (Exception e) {
                log.warn("[BOM列表] 获取辅助属性字典失败: {}", e.getMessage());
            }

            // 批量查询本地已同步的 BOM
            List<String> kdIds = listData.getRows().stream()
                    .map(BomListRow::getId)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.toList());
            List<String> numbers = listData.getRows().stream()
                    .map(BomListRow::getNumber)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.toList());

            Map<String, MdBom> localBomMap = new HashMap<>();
            if (!kdIds.isEmpty() || !numbers.isEmpty()) {
                LambdaQueryWrapper<MdBom> qw = new LambdaQueryWrapper<MdBom>()
                        .eq(MdBom::getTenantId, tenantId)
                        .and(w -> {
                            if (!kdIds.isEmpty()) w.in(MdBom::getKdId, kdIds);
                            if (!numbers.isEmpty()) w.or().in(MdBom::getNumber, numbers);
                        });
                List<MdBom> localList = mdBomMapper.selectList(qw);
                for (MdBom b : localList) {
                    if (StrUtil.isNotBlank(b.getKdId())) localBomMap.put("ID:" + b.getKdId(), b);
                    if (StrUtil.isNotBlank(b.getNumber())) localBomMap.put("NUM:" + b.getNumber(), b);
                }
            }

            // 批量查工艺路线名称
            Map<Long, MdRouting> routingMap = new HashMap<>();
            Set<Long> rIds = localBomMap.values().stream()
                    .map(MdBom::getRoutingId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            if (!rIds.isEmpty()) {
                List<MdRouting> rList = mdRoutingMapper.selectBatchIds(rIds);
                if (rList != null) {
                    for (MdRouting r : rList) {
                        routingMap.put(r.getId(), r);
                    }
                }
            }

            for (BomListRow row : listData.getRows()) {
                if (row == null) continue;
                String c = StrUtil.isNotBlank(row.getProductAux1Name()) ? row.getProductAux1Name()
                        : (auxAttrCache != null && StrUtil.isNotBlank(row.getProductAux1Id()) ? auxAttrCache.getName(row.getProductAux1Id()) : null);
                String s = StrUtil.isNotBlank(row.getProductAux2Name()) ? row.getProductAux2Name()
                        : (auxAttrCache != null && StrUtil.isNotBlank(row.getProductAux2Id()) ? auxAttrCache.getName(row.getProductAux2Id()) : null);
                row.setColorName(c);
                row.setSizeName(s);

                // 比对本地同步状态
                MdBom localBom = localBomMap.get("ID:" + row.getId());
                if (localBom == null) {
                    localBom = localBomMap.get("NUM:" + row.getNumber());
                }

                if (localBom == null) {
                    row.setSyncStatus(BomSyncStatus.NOT_SYNCED);
                    row.setSyncStatusDesc("未同步");
                    row.setRoutingStatus(BomSyncStatus.ROUTING_UNBOUND);
                } else {
                    row.setLocalBomId(localBom.getId());
                    row.setLocalVersion(localBom.getVersion());
                    row.setLocalSyncTime(localBom.getSyncTime() != null ? localBom.getSyncTime().format(DT_FORMATTER) : null);
                    row.setRoutingId(localBom.getRoutingId());
                    row.setRoutingStatus(StrUtil.isNotBlank(localBom.getRoutingStatus()) ? localBom.getRoutingStatus() : (localBom.getRoutingId() != null ? BomSyncStatus.ROUTING_BOUND : BomSyncStatus.ROUTING_UNBOUND));

                    if (localBom.getRoutingId() != null && routingMap.containsKey(localBom.getRoutingId())) {
                        row.setRoutingName(routingMap.get(localBom.getRoutingId()).getRoutingName());
                    }

                    LocalDateTime kdTime = parseDateTime(row.getModifyTime());
                    LocalDateTime localKdTime = localBom.getKdModifyTime();

                    boolean isOutdated = false;
                    if (kdTime != null && localKdTime != null && kdTime.isAfter(localKdTime)) {
                        isOutdated = true;
                    }
                    if (StrUtil.isNotBlank(row.getVersion()) && !row.getVersion().equalsIgnoreCase(localBom.getVersion())) {
                        isOutdated = true;
                    }

                    if (isOutdated) {
                        row.setSyncStatus(BomSyncStatus.OUTDATED);
                        row.setSyncStatusDesc("待更新 (金蝶有改动)");
                    } else {
                        row.setSyncStatus(BomSyncStatus.UP_TO_DATE);
                        row.setSyncStatusDesc("已同步 (最新)");
                    }
                }
            }
        }
        return listData;
    }

    /**
     * 2. 查询金蝶云 BOM 完整详情 (只读)
     */
    public BomDetailData getBomDetail(String tenantId, String id, String number) {
        KingdeeConfig kdConfig = credentialProvider.load(tenantId);
        BomDetailData detail = connector.bom(kdConfig).getDetail(id, number);
        // 回填计量单位名称及颜色/尺码辅助属性名称，前端明细表可直接展示
        enrichDetailEntities(kdConfig, detail, connector.measureUnit(kdConfig));
        return detail;
    }

    /**
     * 给 BOM 明细分录回填计量单位名称与辅助属性（颜色/尺码）
     */
    private void enrichDetailEntities(KingdeeConfig kdConfig,
                                      BomDetailData detail,
                                      KingdeeConnector.MeasureUnitOperations unitOps) {
        if (detail == null) {
            return;
        }
        Map<String, String> cache = new HashMap<>();
        AuxValueNameDict auxAttrCache = new AuxValueNameDict(null);
        try {
            auxAttrCache = connector.material(kdConfig).getAuxValueNameDict();
        } catch (Exception e) {
            log.warn("[BOM查询] 获取辅助属性字典失败: {}", e.getMessage());
        }

        // 成衣父件自身颜色与尺码解析
        String parentColor = StrUtil.isNotBlank(detail.getColorName()) ? detail.getColorName()
                : StrUtil.isNotBlank(detail.getProductAux1Name()) ? detail.getProductAux1Name()
                : (auxAttrCache != null && StrUtil.isNotBlank(detail.getProductAux1Id()) ? auxAttrCache.getName(detail.getProductAux1Id()) : null);
        String parentSize = StrUtil.isNotBlank(detail.getSizeName()) ? detail.getSizeName()
                : StrUtil.isNotBlank(detail.getProductAux2Name()) ? detail.getProductAux2Name()
                : (auxAttrCache != null && StrUtil.isNotBlank(detail.getProductAux2Id()) ? auxAttrCache.getName(detail.getProductAux2Id()) : null);
        detail.setColorName(parentColor);
        detail.setSizeName(parentSize);

        if (detail.getMaterialEntity() == null || detail.getMaterialEntity().isEmpty()) {
            return;
        }

        for (BomMaterialEntity entity : detail.getMaterialEntity()) {
            if (entity == null) {
                continue;
            }
            UnitInfo unit = resolveUnit(entity, unitOps, cache);
            if (StrUtil.isBlank(entity.getMaterialUnitId())) {
                entity.setMaterialUnitId(unit.id());
            }
            entity.setMaterialUnitName(unit.name());

            String colorName = StrUtil.isNotBlank(entity.getAux1Name()) ? entity.getAux1Name()
                    : (auxAttrCache != null && StrUtil.isNotBlank(entity.getAuxId1()) ? auxAttrCache.getName(entity.getAuxId1()) : null);
            String sizeName = StrUtil.isNotBlank(entity.getAux2Name()) ? entity.getAux2Name()
                    : (auxAttrCache != null && StrUtil.isNotBlank(entity.getAuxId2()) ? auxAttrCache.getName(entity.getAuxId2()) : null);
            entity.setColorName(colorName);
            entity.setSizeName(sizeName);

            if (StrUtil.isBlank(entity.getAuxPropName())) {
                entity.setAuxPropName(formatAuxProp(entity, auxAttrCache));
            }
        }
    }

    /**
     * 3. 按成衣产品反查 BOM (只读)
     */
    public BomQueryData queryByProduct(String tenantId, String materialId) {
        return connector.bom(credentialProvider.load(tenantId)).queryByProduct(materialId);
    }

    /**
     * 4. 同步指定 BOM 到本地 MES 系统 (幂等落盘)
     *
     * @param tenantId 租户编号
     * @param bomId    金蝶 BOM ID
     * @param number   金蝶 BOM 编码 (与 bomId 二选一)
     * @return 落地后的本地 MdBom 记录
     */
    @Transactional(rollbackFor = Exception.class)
    public MdBom syncBomToMes(String tenantId, String bomId, String number) {
        BomDetailData detail = connector.bom(credentialProvider.load(tenantId)).getDetail(bomId, number);
        if (detail == null) {
            throw new BizException("未能从金蝶获取到 BOM 详情数据");
        }
        return persistBom(tenantId, detail);
    }

    /**
     * 5. 批量同步金蝶已审核的 BOM 数据到本地 MES
     *
     * @param tenantId    租户编号
     * @param mode        FULL-全量 / INCREMENTAL-增量 / 空-有游标则增量
     * @param triggerType 触发方式：AUTO/TASK/MANUAL/STARTUP
     */
    public BomSyncResult syncBomBatch(String tenantId, String mode, String triggerType) {
        long start = System.currentTimeMillis();
        LocalDateTime startTime = LocalDateTime.now();
        KdSyncCursor cursor = getOrCreateCursor(tenantId);
        boolean incremental = KdSyncConstants.MODE_INCREMENTAL.equalsIgnoreCase(mode)
                || (StrUtil.isBlank(mode) && cursor.getLastModifyTime() != null);
        String effectiveMode = incremental ? KdSyncConstants.MODE_INCREMENTAL : KdSyncConstants.MODE_FULL;

        // 同步互斥：避免定时与手动并发写入
        int locked = syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                .eq(KdSyncCursor::getId, cursor.getId())
                .and(w -> w.ne(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING).or().isNull(KdSyncCursor::getStatus))
                .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING)
                .set(KdSyncCursor::getLastSyncTime, startTime)
                .set(KdSyncCursor::getErrorMsg, null));
        if (locked == 0) {
            throw new BizException("BOM 同步正在执行中，请稍后再试");
        }

        // 增量窗口：游标前推 1 天作为日期重叠，避免跨天边界数据遗漏
        LocalDateTime windowEnd = startTime;
        LocalDateTime windowStart = incremental && cursor.getLastModifyTime() != null
                ? cursor.getLastModifyTime().minusDays(1)
                : null;

        String resultStatus = KdSyncConstants.STATUS_FAILED;
        BomSyncResult result = null;
        boolean isAuto = KdSyncConstants.TRIGGER_AUTO.equalsIgnoreCase(triggerType);
        List<MdBom> newBoms = new ArrayList<>();
        List<MdBom> changedBoms = new ArrayList<>();
        try {
            int totalCount = 0;
            int successCount = 0;
            int failCount = 0;
            var bomOps = connector.bom(credentialProvider.load(tenantId));
            int page = 1;
            while (page <= MAX_PAGE) {
                BomListParams params = BomListParams.builder()
                        .page(page)
                        .pageSize(PAGE_SIZE)
                        .enable("1")
                        .build();
                if (windowStart != null) {
                    params.setBeginDate(windowStart.toLocalDate().toString());
                    params.setExpireDate(windowEnd.toLocalDate().toString());
                }
                BomListData listData = bomOps.list(params);
                if (listData == null || listData.getRows() == null || listData.getRows().isEmpty()) {
                    break;
                }
                for (BomListRow row : listData.getRows()) {
                    totalCount++;
                    try {
                        BomDetailData detail = bomOps.getDetail(row.getId(), row.getNumber());
                        if (detail != null) {
                            persistBom(tenantId, detail, !isAuto, newBoms, changedBoms);
                            successCount++;
                        }
                    } catch (Exception e) {
                        failCount++;
                        log.warn("[BOM同步] 租户 [{}] 同步金蝶 BOM [{}] 失败: {}",
                                tenantId, row.getNumber(), e.getMessage());
                    }
                }
                int returned = listData.getRows().size();
                int expected = listData.getPageSize() != null && listData.getPageSize() > 0
                        ? Math.min(listData.getPageSize(), PAGE_SIZE)
                        : PAGE_SIZE;
                if (returned < expected) {
                    break;
                }
                page++;
            }

            resultStatus = failCount == 0 ? KdSyncConstants.STATUS_SUCCESS : KdSyncConstants.STATUS_PARTIAL;
            if (failCount == 0) {
                syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                        .eq(KdSyncCursor::getId, cursor.getId())
                        .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_IDLE)
                        .set(KdSyncCursor::getErrorMsg, null)
                        .set(KdSyncCursor::getLastSyncTime, startTime)
                        .set(KdSyncCursor::getLastModifyTime, windowEnd));
            } else {
                syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                        .eq(KdSyncCursor::getId, cursor.getId())
                        .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                        .set(KdSyncCursor::getErrorMsg, "部分 BOM 同步失败，游标未推进"));
            }

            // 定时任务批量同步时：聚合发送 1 条汇总通知，避免每条 BOM 刷屏；单条订阅/手动保持逐条精准通知
            if (isAuto && (!newBoms.isEmpty() || !changedBoms.isEmpty())) {
                notifyBatchBomsSummary(tenantId, newBoms, changedBoms);
            }

            result = BomSyncResult.builder()
                    .mode(effectiveMode)
                    .totalCount(totalCount)
                    .successCount(successCount)
                    .failCount(failCount)
                    .costMs(System.currentTimeMillis() - start)
                    .syncTime(LocalDateTime.now())
                    .build();
            log.info("[BOM同步] 租户 [{}] {} 同步完成: 共 {} 条, 成功 {} 条, 失败 {} 条, 耗时 {}ms",
                    tenantId, effectiveMode, totalCount, successCount, failCount, result.getCostMs());
            return result;
        } catch (Exception e) {
            syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                    .eq(KdSyncCursor::getId, cursor.getId())
                    .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                    .set(KdSyncCursor::getErrorMsg, StrUtil.maxLength(e.getMessage(), 500)));
            log.error("[BOM同步] 租户 [{}] 同步失败: {}", tenantId, e.getMessage(), e);
            throw e instanceof BizException ? (BizException) e : new BizException("BOM 同步失败: " + e.getMessage());
        } finally {
            writeSyncLog(tenantId, triggerType, effectiveMode, resultStatus, result,
                    windowStart, windowEnd, startTime, start);
        }
    }

    /**
     * 单条 BOM 同步并记录执行日志（页面手动触发）
     */
    public MdBom syncBomSingle(String tenantId, String id, String number) {
        long start = System.currentTimeMillis();
        LocalDateTime startTime = LocalDateTime.now();
        BomSyncResult result = null;
        String status = KdSyncConstants.STATUS_FAILED;
        try {
            MdBom bom = syncBomToMes(tenantId, id, number);
            result = BomSyncResult.builder()
                    .mode(KdSyncConstants.MODE_SINGLE)
                    .totalCount(1)
                    .successCount(1)
                    .failCount(0)
                    .costMs(System.currentTimeMillis() - start)
                    .syncTime(LocalDateTime.now())
                    .build();
            status = KdSyncConstants.STATUS_SUCCESS;
            return bom;
        } catch (Exception e) {
            result = BomSyncResult.builder()
                    .mode(KdSyncConstants.MODE_SINGLE)
                    .totalCount(1)
                    .successCount(0)
                    .failCount(1)
                    .costMs(System.currentTimeMillis() - start)
                    .syncTime(LocalDateTime.now())
                    .build();
            throw e;
        } finally {
            writeSyncLog(tenantId, KdSyncConstants.TRIGGER_MANUAL, KdSyncConstants.MODE_SINGLE, status, result, null, null, startTime, start);
        }
    }

    /**
     * 6. 分页查询本地 MES 已同步的 BOM 清单 (聚合工艺路线就绪状态)
     */
    public PageResult<LocalBomPageRowVO> getLocalBomPage(String tenantId, int page, int pageSize, String search) {
        Page<MdBom> p = new Page<>(page, pageSize);
        LambdaQueryWrapper<MdBom> qw = new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .orderByDesc(MdBom::getId);
        if (StrUtil.isNotBlank(search)) {
            String s = search.trim();
            qw.and(w -> w.like(MdBom::getNumber, s)
                    .or().like(MdBom::getProductNumber, s)
                    .or().like(MdBom::getProductName, s)
                    .or().like(MdBom::getColorName, s)
                    .or().like(MdBom::getSizeName, s));
        }
        Page<MdBom> bomPage = mdBomMapper.selectPage(p, qw);
        List<MdBom> records = bomPage.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, page, pageSize);
        }

        // 收集工艺路线 ID 与 BOM ID
        Set<Long> rIds = records.stream()
                .map(MdBom::getRoutingId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> bomIds = records.stream()
                .map(MdBom::getId)
                .collect(Collectors.toSet());

        Map<Long, Integer> bomItemCountMap = new HashMap<>();
        if (!bomIds.isEmpty()) {
            List<MdBomItem> items = mdBomItemMapper.selectList(new LambdaQueryWrapper<MdBomItem>()
                    .eq(MdBomItem::getTenantId, tenantId)
                    .in(MdBomItem::getBomId, bomIds));
            if (items != null) {
                for (MdBomItem it : items) {
                    bomItemCountMap.merge(it.getBomId(), 1, Integer::sum);
                }
            }
        }

        Map<Long, MdRouting> routingMap = new HashMap<>();
        Map<Long, Integer> stepCountMap = new HashMap<>();
        if (!rIds.isEmpty()) {
            List<MdRouting> routings = mdRoutingMapper.selectBatchIds(rIds);
            if (routings != null) {
                for (MdRouting r : routings) {
                    routingMap.put(r.getId(), r);
                }
            }
            // 统计工序道数
            for (Long rid : rIds) {
                Long count = mdRoutingStepMapper.selectCount(new LambdaQueryWrapper<MdRoutingStep>()
                        .eq(MdRoutingStep::getTenantId, tenantId)
                        .eq(MdRoutingStep::getRoutingId, rid));
                stepCountMap.put(rid, count != null ? count.intValue() : 0);
            }
        }

        List<LocalBomPageRowVO> rowVOList = new ArrayList<>();
        for (MdBom b : records) {
            MdRouting r = b.getRoutingId() != null ? routingMap.get(b.getRoutingId()) : null;
            Integer stepCount = b.getRoutingId() != null ? stepCountMap.getOrDefault(b.getRoutingId(), 0) : 0;
            String rStatus = StrUtil.isNotBlank(b.getRoutingStatus()) ? b.getRoutingStatus() : (b.getRoutingId() != null ? BomSyncStatus.ROUTING_BOUND : BomSyncStatus.ROUTING_UNBOUND);

            LocalBomPageRowVO vo = LocalBomPageRowVO.builder()
                    .id(b.getId())
                    .tenantId(b.getTenantId())
                    .kdId(b.getKdId())
                    .number(b.getNumber())
                    .productNumber(b.getProductNumber())
                    .productName(b.getProductName())
                    .colorName(b.getColorName())
                    .sizeName(b.getSizeName())
                    .productUnitName(b.getProductUnitName())
                    .version(b.getVersion())
                    .status(b.getStatus())
                    .enable(b.getEnable())
                    .isDefault(b.getIsDefault())
                    .yield(b.getYield())
                    .kdModifyTime(b.getKdModifyTime())
                    .syncTime(b.getSyncTime())
                    .routingId(b.getRoutingId())
                    .routingCode(r != null ? r.getRoutingCode() : null)
                    .routingName(r != null ? r.getRoutingName() : null)
                    .stepCount(stepCount)
                    .itemCount(bomItemCountMap.getOrDefault(b.getId(), 0))
                    .routingStatus(rStatus)
                    .build();
            rowVOList.add(vo);
        }

        return PageResult.of(rowVOList, bomPage.getTotal(), bomPage.getCurrent(), bomPage.getSize());
    }

    /**
     * 查询本地 BOM 树形结构列表 (顶层成衣 -> 二级半成品/部件 -> 三级裁片)
     */
    public List<LocalBomPageRowVO> getLocalBomTree(String tenantId, String search) {
        // 1. 查询当前租户下全部 BOM
        LambdaQueryWrapper<MdBom> qw = new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .orderByDesc(MdBom::getId);
        if (StrUtil.isNotBlank(search)) {
            String s = search.trim();
            qw.and(w -> w.like(MdBom::getNumber, s)
                    .or().like(MdBom::getProductNumber, s)
                    .or().like(MdBom::getProductName, s));
        }
        List<MdBom> allBoms = mdBomMapper.selectList(qw);
        if (allBoms.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 查询全部子件物料明细，建立物料到母件 BOM 的反向引用关系
        List<MdBomItem> allItems = mdBomItemMapper.selectList(new LambdaQueryWrapper<MdBomItem>()
                .eq(MdBomItem::getTenantId, tenantId));
        Map<String, List<Long>> subMaterialToParentBoms = new HashMap<>();
        for (MdBomItem item : allItems) {
            if (StrUtil.isNotBlank(item.getMaterialNumber())) {
                subMaterialToParentBoms.computeIfAbsent(item.getMaterialNumber(), k -> new ArrayList<>()).add(item.getBomId());
            }
        }

        // 3. 工艺路线预加载
        Set<Long> rIds = allBoms.stream().map(MdBom::getRoutingId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, MdRouting> routingMap = new HashMap<>();
        if (!rIds.isEmpty()) {
            List<MdRouting> routings = mdRoutingMapper.selectBatchIds(rIds);
            if (routings != null) {
                for (MdRouting r : routings) {
                    routingMap.put(r.getId(), r);
                }
            }
        }

        // 4. 将每一个 MdBom 转换为 VO
        Map<Long, LocalBomPageRowVO> voMap = new LinkedHashMap<>();
        for (MdBom b : allBoms) {
            MdRouting r = b.getRoutingId() != null ? routingMap.get(b.getRoutingId()) : null;
            String rStatus = StrUtil.isNotBlank(b.getRoutingStatus()) ? b.getRoutingStatus() : (b.getRoutingId() != null ? BomSyncStatus.ROUTING_BOUND : BomSyncStatus.ROUTING_UNBOUND);

            String pName = (StrUtil.nullToEmpty(b.getProductName()) + " " + StrUtil.nullToEmpty(b.getProductNumber())).toLowerCase();
            String type = "GARMENT";
            if (pName.contains("裁片") || pName.contains("前片") || pName.contains("后片")) {
                type = "CUT_PIECE";
            } else if (pName.contains("半成品") || pName.contains("部件") || subMaterialToParentBoms.containsKey(b.getProductNumber())) {
                type = "SEMI_FINISHED";
            }

            LocalBomPageRowVO vo = LocalBomPageRowVO.builder()
                    .id(b.getId())
                    .tenantId(b.getTenantId())
                    .kdId(b.getKdId())
                    .number(b.getNumber())
                    .productNumber(b.getProductNumber())
                    .productName(b.getProductName())
                    .colorName(b.getColorName())
                    .sizeName(b.getSizeName())
                    .productUnitName(b.getProductUnitName())
                    .version(b.getVersion())
                    .status(b.getStatus())
                    .enable(b.getEnable())
                    .isDefault(b.getIsDefault())
                    .yield(b.getYield())
                    .kdModifyTime(b.getKdModifyTime())
                    .syncTime(b.getSyncTime())
                    .routingId(b.getRoutingId())
                    .routingCode(r != null ? r.getRoutingCode() : null)
                    .routingName(r != null ? r.getRoutingName() : null)
                    .routingStatus(rStatus)
                    .bomType(type)
                    .level(1)
                    .children(new ArrayList<>())
                    .build();
            voMap.put(b.getId(), vo);
        }

        // 5. 构造成父子树：建立母件 BOM -> 子件 BOM 的从属关系
        Map<String, List<LocalBomPageRowVO>> bomsByProductNo = new HashMap<>();
        for (LocalBomPageRowVO vo : voMap.values()) {
            bomsByProductNo.computeIfAbsent(vo.getProductNumber(), k -> new ArrayList<>()).add(vo);
        }

        Set<Long> childBomIds = new HashSet<>();
        for (MdBomItem item : allItems) {
            LocalBomPageRowVO parentVo = voMap.get(item.getBomId());
            if (parentVo != null) {
                List<LocalBomPageRowVO> childVos = bomsByProductNo.get(item.getMaterialNumber());
                if (childVos != null && !childVos.isEmpty()) {
                    for (LocalBomPageRowVO child : childVos) {
                        if (!child.getId().equals(parentVo.getId()) && !parentVo.getChildren().contains(child)) {
                            child.setLevel(parentVo.getLevel() + 1);
                            child.setParentProductNumber(parentVo.getProductNumber());
                            parentVo.getChildren().add(child);
                            childBomIds.add(child.getId());
                        }
                    }
                } else {
                    // 无下级 BOM 的外购原材料/辅料，作为最底层叶子节点挂在所属 BOM 下
                    String numStr = item.getDosageNumerator() != null
                            ? item.getDosageNumerator().stripTrailingZeros().toPlainString() : "1";
                    String denStr = item.getDosageDenominator() != null
                            ? item.getDosageDenominator().stripTrailingZeros().toPlainString() : "1";
                    String dosageLabel = "1".equals(denStr) ? ("用量 " + numStr) : ("用量 " + numStr + "/" + denStr);
                    LocalBomPageRowVO matLeaf = LocalBomPageRowVO.builder()
                            .id(-item.getId())
                            .tenantId(tenantId)
                            .number(dosageLabel)
                            .productNumber(item.getMaterialNumber())
                            .productName(item.getMaterialName())
                            .productUnitName(StrUtil.blankToDefault(item.getMaterialUnitName(), "件"))
                            .enable(1)
                            .bomType("MATERIAL")
                            .level(parentVo.getLevel() + 1)
                            .parentProductNumber(parentVo.getProductNumber())
                            .children(null)
                            .build();
                    parentVo.getChildren().add(matLeaf);
                }
            }
        }

        // 清理空 children，避免无子节点行渲染无效的 "+" 展开图标
        for (LocalBomPageRowVO vo : voMap.values()) {
            if (vo.getChildren() != null && vo.getChildren().isEmpty()) {
                vo.setChildren(null);
            }
        }

        // 6. 顶层根节点是未被任何上级当做子 BOM 挂载的成衣 BOM
        List<LocalBomPageRowVO> rootList = new ArrayList<>();
        for (LocalBomPageRowVO vo : voMap.values()) {
            if (!childBomIds.contains(vo.getId())) {
                rootList.add(vo);
            }
        }
        return rootList;
    }

    /**
     * 查询指定成衣款号或 BOM 的多级递归用料树 (成衣 -> 半成品 -> 裁片 -> 外购面料/辅料)
     */
    public MultiLevelBomNodeVO getMultiLevelBomTree(String tenantId, Long bomId, String productNumber) {
        MdBom rootBom = null;
        if (bomId != null) {
            rootBom = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                    .eq(MdBom::getTenantId, tenantId)
                    .eq(MdBom::getId, bomId));
        } else if (StrUtil.isNotBlank(productNumber)) {
            rootBom = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                    .eq(MdBom::getTenantId, tenantId)
                    .eq(MdBom::getProductNumber, productNumber)
                    .orderByDesc(MdBom::getIsDefault)
                    .orderByDesc(MdBom::getId)
                    .last("LIMIT 1"));
        }
        if (rootBom == null) {
            return null;
        }

        List<MdBom> allBoms = mdBomMapper.selectList(new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId));
        Map<String, List<MdBom>> bomsByProductNumber = allBoms.stream()
                .filter(b -> StrUtil.isNotBlank(b.getProductNumber()))
                .collect(Collectors.groupingBy(MdBom::getProductNumber));

        Set<Long> routingIds = allBoms.stream().map(MdBom::getRoutingId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> routingNameMap = new HashMap<>();
        if (!routingIds.isEmpty()) {
            List<MdRouting> routings = mdRoutingMapper.selectBatchIds(routingIds);
            if (routings != null) {
                for (MdRouting r : routings) {
                    routingNameMap.put(r.getId(), r.getRoutingName());
                }
            }
        }

        Set<String> visited = new HashSet<>();
        return buildBomNodeRecursive(tenantId, rootBom, 1, visited, bomsByProductNumber, routingNameMap);
    }

    private MultiLevelBomNodeVO buildBomNodeRecursive(
            String tenantId, MdBom bom, int level, Set<String> visited,
            Map<String, List<MdBom>> bomsByProductNumber, Map<Long, String> routingNameMap) {

        String key = bom.getId() != null ? String.valueOf(bom.getId()) : bom.getNumber();
        if (visited.contains(key) || level > 10) {
            return null;
        }
        visited.add(key);

        String nodeType = "FINISHED";
        String pName = (StrUtil.nullToEmpty(bom.getProductName()) + " " + StrUtil.nullToEmpty(bom.getProductNumber())).toLowerCase();
        if (pName.contains("裁片") || pName.contains("前片") || pName.contains("后片")) {
            nodeType = "CUT_PIECE";
        } else if (level > 1 || pName.contains("半成品") || pName.contains("部件")) {
            nodeType = "SEMI_FINISHED";
        }

        String routingName = bom.getRoutingId() != null ? routingNameMap.get(bom.getRoutingId()) : null;

        MultiLevelBomNodeVO node = MultiLevelBomNodeVO.builder()
                .level(level)
                .nodeType(nodeType)
                .materialNumber(bom.getProductNumber())
                .materialName(StrUtil.isNotBlank(bom.getProductName()) ? bom.getProductName() : bom.getNumber())
                .colorName(bom.getColorName())
                .sizeName(bom.getSizeName())
                .unitName(bom.getProductUnitName() != null ? bom.getProductUnitName() : "件")
                .dosage(BigDecimal.ONE)
                .scrap(BigDecimal.ZERO)
                .bomId(bom.getId())
                .bomNumber(bom.getNumber())
                .routingName(routingName)
                .children(new ArrayList<>())
                .build();

        List<MdBomItem> items = mdBomItemMapper.selectList(new LambdaQueryWrapper<MdBomItem>()
                .eq(MdBomItem::getTenantId, tenantId)
                .eq(MdBomItem::getBomId, bom.getId())
                .orderByAsc(MdBomItem::getSeq));

        if (items != null) {
            for (MdBomItem item : items) {
                BigDecimal dosage = BigDecimal.ONE;
                if (item.getDosageNumerator() != null && item.getDosageDenominator() != null
                        && item.getDosageDenominator().compareTo(BigDecimal.ZERO) > 0) {
                    dosage = item.getDosageNumerator().divide(item.getDosageDenominator(), 4, RoundingMode.HALF_UP);
                }
                String itemText = (StrUtil.nullToEmpty(item.getMaterialName()) + " " + StrUtil.nullToEmpty(item.getMaterialNumber())).toLowerCase();

                List<MdBom> subBoms = bomsByProductNumber.get(item.getMaterialNumber());
                if (subBoms != null && !subBoms.isEmpty()) {
                    MdBom subBom = subBoms.get(0);
                    Set<String> subVisited = new HashSet<>(visited);
                    MultiLevelBomNodeVO childNode = buildBomNodeRecursive(tenantId, subBom, level + 1, subVisited, bomsByProductNumber, routingNameMap);
                    if (childNode != null) {
                        childNode.setDosage(dosage);
                        childNode.setScrap(item.getScrap() != null ? item.getScrap() : BigDecimal.ZERO);
                        childNode.setMachinepos(item.getMachinepos());
                        node.getChildren().add(childNode);
                    }
                } else {
                    boolean isAcc = itemText.contains("辅料") || itemText.contains("标") || itemText.contains("线")
                            || itemText.contains("纽扣") || itemText.contains("拉链") || itemText.contains("吊牌");
                    MultiLevelBomNodeVO leaf = MultiLevelBomNodeVO.builder()
                            .level(level + 1)
                            .nodeType(isAcc ? "ACCESSORY" : "RAW_MATERIAL")
                            .materialNumber(item.getMaterialNumber())
                            .materialName(item.getMaterialName())
                            .colorName(item.getColorName())
                            .sizeName(item.getSizeName())
                            .unitName(item.getMaterialUnitName() != null ? item.getMaterialUnitName() : "")
                            .dosage(dosage)
                            .scrap(item.getScrap() != null ? item.getScrap() : BigDecimal.ZERO)
                            .machinepos(item.getMachinepos())
                            .children(Collections.emptyList())
                            .build();
                    node.getChildren().add(leaf);
                }
            }
        }
        return node;
    }

    /**
     * 获取指定款号或 BOM 下多级打平的候选投料物料清单 (供工艺路线工作室工序投料选择)
     */
    public List<MultiLevelBomNodeVO> getCandidateMaterials(String tenantId, Long bomId, String productNumber) {
        MultiLevelBomNodeVO root = getMultiLevelBomTree(tenantId, bomId, productNumber);
        if (root == null) {
            return Collections.emptyList();
        }
        List<MultiLevelBomNodeVO> flatList = new ArrayList<>();
        collectFlatMaterials(root, flatList);
        return flatList;
    }

    private void collectFlatMaterials(MultiLevelBomNodeVO node, List<MultiLevelBomNodeVO> flatList) {
        if (node == null) return;
        if (node.getLevel() != null && node.getLevel() > 1) {
            flatList.add(node);
        }
        if (node.getChildren() != null) {
            for (MultiLevelBomNodeVO child : node.getChildren()) {
                collectFlatMaterials(child, flatList);
            }
        }
    }

    /**
     * 查询指定成衣款号的候选工艺路线列表
     */
    public List<MdRouting> getRoutingsByProduct(String tenantId, String productNumber) {
        LambdaQueryWrapper<MdRouting> qw = new LambdaQueryWrapper<MdRouting>()
                .eq(MdRouting::getTenantId, tenantId)
                .orderByDesc(MdRouting::getId);
        if (StrUtil.isNotBlank(productNumber)) {
            qw.and(w -> w.eq(MdRouting::getProductNumber, productNumber).or().isNull(MdRouting::getProductNumber));
        }
        return mdRoutingMapper.selectList(qw);
    }

    /**
     * 查询工艺路线及工序步骤明细
     */
    public RoutingDetailVO getRoutingDetail(String tenantId, Long routingId) {
        MdRouting routing = mdRoutingMapper.selectOne(new LambdaQueryWrapper<MdRouting>()
                .eq(MdRouting::getTenantId, tenantId)
                .eq(MdRouting::getId, routingId));
        if (routing == null) {
            throw new BizException("工艺路线不存在");
        }
        List<MdRoutingStep> steps = mdRoutingStepMapper.selectList(new LambdaQueryWrapper<MdRoutingStep>()
                .eq(MdRoutingStep::getTenantId, tenantId)
                .eq(MdRoutingStep::getRoutingId, routingId)
                .orderByAsc(MdRoutingStep::getStepSeq));
        return RoutingDetailVO.builder()
                .routing(routing)
                .steps(steps != null ? steps : Collections.emptyList())
                .build();
    }

    /**
     * 为 BOM 绑定已有工艺路线
     */
    @Transactional(rollbackFor = Exception.class)
    public void bindRouting(String tenantId, Long bomId, Long routingId) {
        MdBom bom = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getId, bomId));
        if (bom == null) {
            throw new BizException("BOM 不存在");
        }
        MdRouting routing = mdRoutingMapper.selectOne(new LambdaQueryWrapper<MdRouting>()
                .eq(MdRouting::getTenantId, tenantId)
                .eq(MdRouting::getId, routingId));
        if (routing == null) {
            throw new BizException("工艺路线不存在");
        }

        bom.setRoutingId(routingId);
        bom.setRoutingStatus(BomSyncStatus.ROUTING_BOUND);
        mdBomMapper.updateById(bom);

        // 双向写：反向同步更新工艺路线表的 bom_id，确保工序编辑能够正确拉取 BOM 投料物料
        if (routing.getBomId() == null || !routingId.equals(routing.getId())) {
            routing.setBomId(bomId);
            routing.setUpdatedTime(LocalDateTime.now());
            mdRoutingMapper.updateById(routing);
        }
    }

    /**
     * 确认并解除“待核验”状态，使原工艺路线继续生效
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmRoutingReviewed(String tenantId, Long bomId) {
        MdBom bom = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getId, bomId));
        if (bom == null) {
            throw new BizException("BOM 不存在");
        }
        if (bom.getRoutingId() != null) {
            bom.setRoutingStatus(BomSyncStatus.ROUTING_BOUND);
            mdBomMapper.updateById(bom);
        }
    }

    /**
     * 快速为成衣创建服装标准工序工艺路线并关联同款 BOM
     */
    @Transactional(rollbackFor = Exception.class)
    public MdRouting createStandardRoutingAndBind(String tenantId, Long bomId, String productNumber, String routingName) {
        MdBom bom = null;
        if (bomId != null) {
            bom = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                    .eq(MdBom::getTenantId, tenantId)
                    .eq(MdBom::getId, bomId));
        }

        String targetProductNumber = productNumber != null ? productNumber : (bom != null ? bom.getProductNumber() : null);
        if (StrUtil.isBlank(targetProductNumber)) {
            throw new BizException("缺少关联成衣款号");
        }

        // 严格业务规则：只有自制成衣款式才允许创建生产工艺路线，外购面辅料禁止创建
        MdProduct product = mdProductMapper.selectOne(new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getNumber, targetProductNumber));
        if (product != null) {
            if (product.getIsSelfRestraint() != null && product.getIsSelfRestraint() == 0) {
                throw new BizException("商品【" + product.getName() + "】不是自制成衣（自制属性为否），无需创建生产工艺路线");
            }
            String upperNo = targetProductNumber.toUpperCase();
            if (upperNo.startsWith("FL") || upperNo.startsWith("ML") || upperNo.startsWith("LS")) {
                throw new BizException("外购面辅料及服务类商品无需创建生产工艺路线，仅支持自制成衣款式");
            }
        }

        String code = "ROUT_" + System.currentTimeMillis() % 1000000;
        String name = StrUtil.isNotBlank(routingName) ? routingName :
                (bom != null && StrUtil.isNotBlank(bom.getProductName()) ? bom.getProductName() + " 标准缝制流水" : targetProductNumber + " 标准工艺路线");

        MdRouting routing = MdRouting.builder()
                .tenantId(tenantId)
                .routingCode(code)
                .routingName(name)
                .productNumber(targetProductNumber)
                .bomId(bomId)
                .status(1)
                .remark("系统根据成衣生产标准自动初始化")
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
        mdRoutingMapper.insert(routing);

        // 从工序字典动态获取已启用的工序配置 (若租户尚未初始化工序字典，自动幂等初始化)
        List<MdProcess> processes = processConfigService.getProcesses(tenantId, null, false);
        if (processes.isEmpty()) {
            processConfigService.initDefaultProcess(tenantId);
            processes = processConfigService.getProcesses(tenantId, null, false);
        }

        BigDecimal totalHour = BigDecimal.ZERO;
        BigDecimal totalPrice = BigDecimal.ZERO;

        for (int i = 0; i < processes.size(); i++) {
            MdProcess p = processes.get(i);
            BigDecimal hour = p.getStdManHour() != null ? p.getStdManHour() : BigDecimal.ZERO;
            BigDecimal price = p.getPiecePrice() != null ? p.getPiecePrice() : BigDecimal.ZERO;
            totalHour = totalHour.add(hour);
            totalPrice = totalPrice.add(price);

            MdRoutingStep step = MdRoutingStep.builder()
                    .tenantId(tenantId)
                    .routingId(routing.getId())
                    .processId(p.getId())
                    .categoryId(p.getCategoryId())
                    .categoryName(p.getCategoryName())
                    .stepSeq(i + 1)
                    .stepCode(p.getProcessCode())
                    .stepName(p.getProcessName())
                    .stdManHour(hour)
                    .piecePrice(price)
                    .isQcPoint(0)
                    .remark(p.getRemark())
                    .build();
            mdRoutingStepMapper.insert(step);
        }

        routing.setTotalStdHour(totalHour);
        routing.setTotalPiecePrice(totalPrice);
        mdRoutingMapper.updateById(routing);

        // 同步绑定该款号名下的所有 BOM
        mdBomMapper.update(null, new LambdaUpdateWrapper<MdBom>()
                .set(MdBom::getRoutingId, routing.getId())
                .set(MdBom::getRoutingStatus, BomSyncStatus.ROUTING_BOUND)
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getProductNumber, targetProductNumber));

        return routing;
    }

    /**
     * 7. 查询本地 BOM 详情及所有用料明细分录
     */
    public LocalBomDetailVO getLocalBomDetail(String tenantId, Long bomId) {
        MdBom bom = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getId, bomId));
        if (bom == null) {
            throw new BizException("本地 BOM 记录不存在或已删除");
        }
        List<MdBomItem> items = mdBomItemMapper.selectList(new LambdaQueryWrapper<MdBomItem>()
                .eq(MdBomItem::getTenantId, tenantId)
                .eq(MdBomItem::getBomId, bomId)
                .orderByAsc(MdBomItem::getSeq));
        return LocalBomDetailVO.builder()
                .bom(bom)
                .items(items)
                .build();
    }

    /**
     * 8. 删除本地 BOM 及其子分录
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteLocalBom(String tenantId, Long bomId) {
        mdBomMapper.delete(new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getId, bomId));
        mdBomItemMapper.delete(new LambdaQueryWrapper<MdBomItem>()
                .eq(MdBomItem::getTenantId, tenantId)
                .eq(MdBomItem::getBomId, bomId));
    }

    /**
     * 核心幂等落库逻辑 (主档 md_bom + 分录明细 md_bom_item)
     */
    private MdBom persistBom(String tenantId, BomDetailData detail) {
        return persistBom(tenantId, detail, true, null, null);
    }

    private MdBom persistBom(String tenantId, BomDetailData detail, boolean notifySingle,
                             List<MdBom> newBomCollector, List<MdBom> changedBomCollector) {
        String kdId = detail.getId();
        if (StrUtil.isBlank(kdId)) {
            throw new BizException("金蝶 BOM 主键 ID 不能为空");
        }

        // 1. 查询本地是否已存在
        MdBom exist = mdBomMapper.selectOne(new LambdaQueryWrapper<MdBom>()
                .eq(MdBom::getTenantId, tenantId)
                .eq(MdBom::getKdId, kdId)
                .last("LIMIT 1"));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime kdModifyTime = parseDateTime(detail.getModifyTime());

        // 金蝶只返回计量单位 ID，统一换成可读名称（同一单位只调一次）
        KingdeeConfig kdConfig = credentialProvider.load(tenantId);
        KingdeeConnector.MeasureUnitOperations unitOps = connector.measureUnit(kdConfig);
        Map<String, String> unitNameCache = new HashMap<>();

        // 预加载/解析辅助属性字典 (aux_attribute ID -> 名称，如 2609616338661937152 -> 红色)
        AuxValueNameDict auxAttrCache = new AuxValueNameDict(null);
        try {
            auxAttrCache = connector.material(kdConfig).getAuxValueNameDict();
        } catch (Exception e) {
            log.warn("[BOM同步] 获取辅助属性字典失败，将仅使用分录原有名称: {}", e.getMessage());
        }

        MdBom bom = exist != null ? exist : new MdBom();
        bom.setTenantId(tenantId);
        bom.setKdId(kdId);
        bom.setNumber(detail.getNumber());
        bom.setProductNumber(detail.getProductNumber());
        bom.setProductName(detail.getProductName());

        String parentColor = StrUtil.isNotBlank(detail.getColorName()) ? detail.getColorName()
                : StrUtil.isNotBlank(detail.getProductAux1Name()) ? detail.getProductAux1Name()
                : (auxAttrCache != null && StrUtil.isNotBlank(detail.getProductAux1Id()) ? auxAttrCache.getName(detail.getProductAux1Id()) : null);
        String parentSize = StrUtil.isNotBlank(detail.getSizeName()) ? detail.getSizeName()
                : StrUtil.isNotBlank(detail.getProductAux2Name()) ? detail.getProductAux2Name()
                : (auxAttrCache != null && StrUtil.isNotBlank(detail.getProductAux2Id()) ? auxAttrCache.getName(detail.getProductAux2Id()) : null);
        bom.setColorName(parentColor);
        bom.setSizeName(parentSize);

        String productUnitName = detail.getProductUnitName();
        if (StrUtil.isBlank(productUnitName) && StrUtil.isNotBlank(detail.getProductUnitId())) {
            productUnitName = resolveUnitName(detail.getProductUnitId(), unitOps, unitNameCache);
        }
        bom.setProductUnitName(productUnitName);
        bom.setVersion(StrUtil.isNotBlank(detail.getVersion()) ? detail.getVersion() : "1.0");
        bom.setStatus(StrUtil.isNotBlank(detail.getStatus()) ? detail.getStatus() : "C");
        bom.setEnable("1".equals(detail.getEnable()) ? 1 : 0);
        bom.setIsDefault(1);
        bom.setYield(detail.getYield() != null ? new BigDecimal(detail.getYield().toString()) : new BigDecimal("100.0000"));
        bom.setKdModifyTime(kdModifyTime);
        bom.setSyncTime(now);

        List<BomMaterialEntity> materialEntities = detail.getMaterialEntity();

        if (exist == null) {
            bom.setRoutingStatus(BomSyncStatus.ROUTING_UNBOUND);
            mdBomMapper.insert(bom);
            if (notifySingle) {
                notifyNewBomCreated(tenantId, bom);
            } else if (newBomCollector != null) {
                newBomCollector.add(bom);
            }
        } else {
            // 已存在：比对 BOM 版本与用料指纹，真正发生变更时下发变更通知
            boolean changed = false;
            String oldVersion = StrUtil.nullToEmpty(exist.getVersion());
            String newVersion = StrUtil.nullToEmpty(bom.getVersion());
            if (!oldVersion.equalsIgnoreCase(newVersion)) {
                changed = true;
                log.info("[BOM同步差异比对] BOM [{}] 版本发生变更: {} -> {}", bom.getNumber(), oldVersion, newVersion);
            } else {
                List<MdBomItem> oldItems = mdBomItemMapper.selectList(new LambdaQueryWrapper<MdBomItem>()
                        .eq(MdBomItem::getTenantId, tenantId)
                        .eq(MdBomItem::getBomId, exist.getId()));
                String oldFp = computeFingerprintFromDb(oldItems);
                String newFp = computeFingerprintFromEntities(materialEntities, auxAttrCache, unitOps, unitNameCache);
                if (!oldFp.equals(newFp)) {
                    changed = true;
                    log.info("[BOM同步差异比对] BOM [{}] 用料指纹发生变更, 原指纹: {}, 新指纹: {}", bom.getNumber(), oldFp, newFp);
                }
            }
            if (exist.getRoutingId() != null) {
                bom.setRoutingId(exist.getRoutingId());
                bom.setRoutingStatus(changed ? BomSyncStatus.ROUTING_NEED_REVIEW : (exist.getRoutingStatus() != null ? exist.getRoutingStatus() : BomSyncStatus.ROUTING_BOUND));
            } else {
                bom.setRoutingStatus(BomSyncStatus.ROUTING_UNBOUND);
            }
            if (changed) {
                if (notifySingle) {
                    notifyBomChanged(tenantId, bom, oldVersion, newVersion);
                } else if (changedBomCollector != null) {
                    changedBomCollector.add(bom);
                }
            }
            mdBomMapper.updateById(bom);
            // 覆盖旧分录
            mdBomItemMapper.delete(new LambdaQueryWrapper<MdBomItem>()
                    .eq(MdBomItem::getTenantId, tenantId)
                    .eq(MdBomItem::getBomId, bom.getId()));
        }

        // 2. 插入子件物料分录
        if (materialEntities != null && !materialEntities.isEmpty()) {
            List<MdBomItem> items = new ArrayList<>();
            for (BomMaterialEntity entity : materialEntities) {
                UnitInfo unit = resolveUnit(entity, unitOps, unitNameCache);
                String colorName = StrUtil.isNotBlank(entity.getAux1Name()) ? entity.getAux1Name()
                        : (auxAttrCache != null && StrUtil.isNotBlank(entity.getAuxId1()) ? auxAttrCache.getName(entity.getAuxId1()) : null);
                String sizeName = StrUtil.isNotBlank(entity.getAux2Name()) ? entity.getAux2Name()
                        : (auxAttrCache != null && StrUtil.isNotBlank(entity.getAuxId2()) ? auxAttrCache.getName(entity.getAuxId2()) : null);
                String auxPropId = StrUtil.isNotBlank(entity.getAuxPropId()) ? entity.getAuxPropId()
                        : StrUtil.isNotBlank(entity.getAuxId1()) ? entity.getAuxId1() : entity.getAuxId2();
                String auxPropName = formatAuxProp(entity, auxAttrCache);
                log.info("[BOM分录辅助属性解析] 物料: {}, auxId1={}, auxId2={}, color={}, size={}, auxPropName={}",
                        entity.getMaterialNumber(), entity.getAuxId1(), entity.getAuxId2(), colorName, sizeName, auxPropName);
                MdBomItem item = MdBomItem.builder()
                        .tenantId(tenantId)
                        .bomId(bom.getId())
                        .seq(entity.getSeq() != null ? entity.getSeq() : 1)
                        .materialId(entity.getMaterialId())
                        .materialNumber(entity.getMaterialNumber())
                        .materialName(entity.getMaterialName())
                        .materialUnitId(unit.id())
                        .materialUnitName(unit.name())
                        .auxPropId(auxPropId)
                        .auxPropName(auxPropName)
                        .colorName(colorName)
                        .sizeName(sizeName)
                        .dosageNumerator(parseDecimal(entity.getDosageNumerator(), BigDecimal.ONE))
                        .dosageDenominator(parseDecimal(entity.getDosageDenominator(), BigDecimal.ONE))
                        .scrap(entity.getScrap() != null ? entity.getScrap() : BigDecimal.ZERO)
                        .fixedLoss(entity.getFixedLoss() != null ? entity.getFixedLoss() : BigDecimal.ZERO)
                        .machinepos(entity.getMachinepos())
                        .model(entity.getModel())
                        .materialRemark(entity.getMaterialRemark())
                        .syncTime(now)
                        .build();
                mdBomItemMapper.insert(item);
                items.add(item);
            }
        }

        log.info("[BOM同步] 租户 [{}] BOM [{} - {}] 落地成功, 分录数: {}",
                tenantId, bom.getNumber(), bom.getProductNumber(),
                materialEntities != null ? materialEntities.size() : 0);
        return bom;
    }

    private String formatAuxProp(BomMaterialEntity entity) {
        return formatAuxProp(entity, null);
    }

    private String formatAuxProp(BomMaterialEntity entity, AuxValueNameDict auxAttrCache) {
        if (entity == null) {
            return null;
        }
        if (StrUtil.isNotBlank(entity.getAuxPropName())) {
            return entity.getAuxPropName();
        }
        List<String> parts = new ArrayList<>();
        // 辅助属性 1 (颜色)
        String name1 = StrUtil.isNotBlank(entity.getAux1Name()) ? entity.getAux1Name()
                : (auxAttrCache != null && StrUtil.isNotBlank(entity.getAuxId1()) ? auxAttrCache.getName(entity.getAuxId1()) : null);
        if (StrUtil.isNotBlank(name1)) {
            parts.add(name1);
        }

        // 辅助属性 2 (尺码)
        String name2 = StrUtil.isNotBlank(entity.getAux2Name()) ? entity.getAux2Name()
                : (auxAttrCache != null && StrUtil.isNotBlank(entity.getAuxId2()) ? auxAttrCache.getName(entity.getAuxId2()) : null);
        if (StrUtil.isNotBlank(name2)) {
            parts.add(name2);
        }

        if (!parts.isEmpty()) {
            return String.join("/", parts);
        }
        return null;
    }

    /**
     * 解析子件单位：BOM 分录的单位 ID 优先，缺失时回落到商品档案；
     * 名称优先取商品档案（本地已有，零接口开销），再退化到计量单位详情接口。
     */
    private UnitInfo resolveUnit(BomMaterialEntity entity,
                                 KingdeeConnector.MeasureUnitOperations unitOps,
                                 Map<String, String> cache) {
        String unitId = entity.getMaterialUnitId();
        String unitName = null;
        if (StrUtil.isNotBlank(entity.getMaterialId())) {
            MdProduct product = mdProductMapper.selectOne(new LambdaQueryWrapper<MdProduct>()
                    .eq(MdProduct::getKdId, entity.getMaterialId())
                    .last("LIMIT 1"));
            if (product != null) {
                if (StrUtil.isBlank(unitId)) {
                    unitId = product.getBaseUnitId();
                }
                if (StrUtil.isNotBlank(product.getBaseUnitName())
                        && StrUtil.equals(unitId, product.getBaseUnitId())) {
                    unitName = product.getBaseUnitName();
                }
            }
        }
        if (StrUtil.isBlank(unitName) && StrUtil.isNotBlank(unitId)) {
            unitName = resolveUnitName(unitId, unitOps, cache);
        }
        return new UnitInfo(unitId, unitName);
    }

    /**
     * 单位 ID 与名称的简单承载
     */
    private record UnitInfo(String id, String name) {
    }

    /**
     * 单位 ID → 名称（同步内缓存，查询失败返回 null 不阻断落库）
     */
    private String resolveUnitName(String unitId, KingdeeConnector.MeasureUnitOperations unitOps,
                                   Map<String, String> cache) {
        if (StrUtil.isBlank(unitId)) {
            return null;
        }
        if (cache.containsKey(unitId)) {
            return cache.get(unitId);
        }
        String name = unitOps.getName(unitId);
        cache.put(unitId, name);
        return name;
    }

    /**
     * 写 BOM 同步执行日志，失败不影响同步结果
     */
    private void writeSyncLog(String tenantId, String triggerType, String mode, String status,
                              BomSyncResult result, LocalDateTime windowStart, LocalDateTime windowEnd,
                              LocalDateTime startTime, long startMs) {
        try {
            JSONObject params = new JSONObject();
            params.put("windowStart", windowStart);
            params.put("windowEnd", windowEnd);
            KdSyncLog syncLog = KdSyncLog.builder()
                    .tenantId(tenantId)
                    .syncType(SYNC_TYPE)
                    .triggerType(StrUtil.blankToDefault(triggerType, KdSyncConstants.TRIGGER_MANUAL))
                    .syncMode(mode)
                    .status(status)
                    .totalCount(result == null ? 0 : result.getTotalCount())
                    .successCount(result == null ? 0 : result.getSuccessCount())
                    .failCount(result == null ? 0 : result.getFailCount())
                    .requestParams(params.toJSONString())
                    .responseSummary(result == null ? null
                            : "success=" + result.getSuccessCount() + ", fail=" + result.getFailCount())
                    .startTime(startTime)
                    .endTime(LocalDateTime.now())
                    .costMs(System.currentTimeMillis() - startMs)
                    .build();
            syncLogMapper.insert(syncLog);
        } catch (Exception e) {
            log.warn("[BOM同步] 租户 [{}] 执行日志写入失败: {}", tenantId, e.getMessage());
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

    private BigDecimal parseDecimal(String str, BigDecimal defaultVal) {
        if (StrUtil.isBlank(str) || !NumberUtil.isNumber(str)) {
            return defaultVal;
        }
        return new BigDecimal(str.trim());
    }

    private LocalDateTime parseDateTime(String str) {
        if (StrUtil.isBlank(str)) {
            return LocalDateTime.now();
        }
        try {
            if (str.length() == 10) {
                return LocalDateTime.parse(str + " 00:00:00", DT_FORMATTER);
            }
            return LocalDateTime.parse(str.replace("T", " "), DT_FORMATTER);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    private String computeFingerprintFromDb(List<MdBomItem> items) {
        if (items == null || items.isEmpty()) return "";
        return items.stream()
                .map(it -> StrUtil.nullToEmpty(it.getMaterialNumber()) + "|" +
                           StrUtil.nullToEmpty(it.getColorName()) + "|" +
                           StrUtil.nullToEmpty(it.getSizeName()) + "|" +
                           (it.getDosageNumerator() != null ? it.getDosageNumerator().stripTrailingZeros().toPlainString() : "0") + "|" +
                           (it.getDosageDenominator() != null ? it.getDosageDenominator().stripTrailingZeros().toPlainString() : "1") + "|" +
                           StrUtil.nullToEmpty(it.getMaterialUnitName()))
                .sorted()
                .collect(Collectors.joining(";"));
    }

    private String computeFingerprintFromEntities(List<BomMaterialEntity> entities,
                                                 AuxValueNameDict auxAttrCache,
                                                 KingdeeConnector.MeasureUnitOperations unitOps,
                                                 Map<String, String> unitNameCache) {
        if (entities == null || entities.isEmpty()) return "";
        return entities.stream()
                .map(e -> {
                    String color = StrUtil.isNotBlank(e.getAux1Name()) ? e.getAux1Name()
                            : (auxAttrCache != null && StrUtil.isNotBlank(e.getAuxId1()) ? auxAttrCache.getName(e.getAuxId1()) : "");
                    String size = StrUtil.isNotBlank(e.getAux2Name()) ? e.getAux2Name()
                            : (auxAttrCache != null && StrUtil.isNotBlank(e.getAuxId2()) ? auxAttrCache.getName(e.getAuxId2()) : "");
                    String num = StrUtil.isNotBlank(e.getDosageNumerator()) ? e.getDosageNumerator() : "0";
                    String den = StrUtil.isNotBlank(e.getDosageDenominator()) ? e.getDosageDenominator() : "1";
                    UnitInfo u = resolveUnit(e, unitOps, unitNameCache);
                    return StrUtil.nullToEmpty(e.getMaterialNumber()) + "|" +
                           StrUtil.nullToEmpty(color) + "|" +
                           StrUtil.nullToEmpty(size) + "|" +
                           num + "|" + den + "|" +
                           StrUtil.nullToEmpty(u != null ? u.name() : "");
                })
                .sorted()
                .collect(Collectors.joining(";"));
    }

    /**
     * 当 BOM 版本或用料发生变更时，向仓管与计划员角色精准发送预警通知（不骚扰车间工人）
     */
    private void notifyBomChanged(String tenantId, MdBom bom, String oldVersion, String newVersion) {
        try {
            if (bizMessageService == null || bom == null) {
                return;
            }
            String productNumber = StrUtil.isNotBlank(bom.getProductNumber()) ? bom.getProductNumber() : bom.getNumber();
            String verDesc = StrUtil.isNotBlank(oldVersion) && !oldVersion.equalsIgnoreCase(newVersion)
                    ? String.format("（版本由 %s 变更为 %s）", oldVersion, newVersion)
                    : "（用料明细清单指纹变动）";
            String title = "BOM用料清单变更通知";
            String content = String.format("【款号: %s】BOM编号 %s 发生变动%s，已转入待核验状态。请跟单员核对用料与成本，请仓管及排产人员核验发料差异。",
                    productNumber, bom.getNumber(), verDesc);

            BizMessageDTO msg = BizMessageDTO.builder()
                    .tenantId(tenantId)
                    .bizType(BizMessageType.BOM_CHANGE)
                    .bizId(bom.getId() != null ? String.valueOf(bom.getId()) : bom.getNumber())
                    .title(title)
                    .content(content)
                    .routePath(String.format("/app/master/bom?search=%s", productNumber))
                    .build();

            // 精准通知跟单员、配料仓管与计划员（不通知车间一线工人）
            bizMessageService.sendByRole(RoleConstants.MERCHANDISER, "生产跟单", msg);
            bizMessageService.sendByRole(RoleConstants.WAREHOUSE, "配料仓管", msg);
            bizMessageService.sendByRole(RoleConstants.PLANNER, "生产计划员", msg);
            log.info("[BOM变更通知] 成功投递基础信息变更预警至跟单、仓管与计划员: bomNumber={}, productNumber={}", bom.getNumber(), productNumber);
        } catch (Exception e) {
            log.warn("[BOM变更通知] 发送BOM变更通知失败(安全忽略): {}", e.getMessage());
        }
    }

    /**
     * 当金蝶新创建的 BOM 清单首次同步落盘时，精准通知跟单员核对用料并配置工艺路线
     */
    private void notifyNewBomCreated(String tenantId, MdBom bom) {
        try {
            if (bizMessageService == null || bom == null) {
                return;
            }
            String productNumber = StrUtil.isNotBlank(bom.getProductNumber()) ? bom.getProductNumber() : bom.getNumber();
            String title = "新BOM清单就绪通知";
            String content = String.format("【款号: %s】金蝶新创建BOM清单 %s（版本 %s）已同步至本地，待跟单员核对用料清单并维护工艺路线。",
                    productNumber, bom.getNumber(), StrUtil.nullToEmpty(bom.getVersion()));

            BizMessageDTO msg = BizMessageDTO.builder()
                    .tenantId(tenantId)
                    .bizType(BizMessageType.BOM_CHANGE)
                    .bizId(bom.getId() != null ? String.valueOf(bom.getId()) : bom.getNumber())
                    .title(title)
                    .content(content)
                    .routePath(String.format("/app/master/bom?search=%s", productNumber))
                    .build();

            // 精准通知跟单员
            bizMessageService.sendByRole(RoleConstants.MERCHANDISER, "生产跟单", msg);
            log.info("[新BOM通知] 成功投递新BOM就绪通知至生产跟单: bomNumber={}, productNumber={}", bom.getNumber(), productNumber);
        } catch (Exception e) {
            log.warn("[新BOM通知] 发送新BOM就绪通知失败(安全忽略): {}", e.getMessage());
        }
    }

    /**
     * 定时任务批量同步时聚合发送一条通知，避免每个 BOM 生成一条刷屏
     */
    private void notifyBatchBomsSummary(String tenantId, List<MdBom> newBoms, List<MdBom> changedBoms) {
        try {
            if (bizMessageService == null) {
                return;
            }
            int newCount = newBoms != null ? newBoms.size() : 0;
            int changedCount = changedBoms != null ? changedBoms.size() : 0;
            if (newCount == 0 && changedCount == 0) {
                return;
            }
            StringBuilder sb = new StringBuilder("【定时任务】金蝶BOM增量同步完成：");
            if (newCount > 0) {
                String sampleNumbers = newBoms.stream()
                        .map(b -> StrUtil.isNotBlank(b.getProductNumber()) ? b.getProductNumber() : b.getNumber())
                        .distinct()
                        .limit(3)
                        .collect(Collectors.joining("、"));
                String sampleText = newBoms.size() > 3 ? sampleNumbers + " 等" : sampleNumbers;
                sb.append(String.format("本次新增 %d 个BOM清单（涉及款号：%s），待核对用料清单并维护工艺路线。", newCount, sampleText));
            }
            if (changedCount > 0) {
                if (newCount > 0) sb.append(" ");
                sb.append(String.format("检测到 %d 个BOM发生版本/用料变更，请注意核实。", changedCount));
            }

            String title = newCount > 0
                    ? String.format("定时任务：新BOM清单同步（共 %d 个）", newCount)
                    : String.format("定时任务：BOM变更同步（共 %d 个）", changedCount);

            BizMessageDTO msg = BizMessageDTO.builder()
                    .tenantId(tenantId)
                    .bizType(BizMessageType.BOM_CHANGE)
                    .bizId("BATCH_AUTO_BOM_" + System.currentTimeMillis())
                    .title(title)
                    .content(sb.toString())
                    .routePath("/app/master/bom")
                    .build();

            bizMessageService.sendByRole(RoleConstants.MERCHANDISER, "生产跟单", msg);
            log.info("[定时任务批量通知] 成功发送BOM聚合通知至生产跟单: newCount={}, changedCount={}", newCount, changedCount);
        } catch (Exception e) {
            log.warn("[定时任务批量通知] 发送BOM聚合通知失败(安全忽略): {}", e.getMessage());
        }
    }
}
