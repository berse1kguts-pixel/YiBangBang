package com.ybb.mes.tenant.support.kingdee;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryPath;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncCursor;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncLog;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncCursorMapper;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncLogMapper;
import com.ybb.mes.tenant.basicdata.model.vo.MdProductDetailVO;
import com.ybb.mes.tenant.basicdata.model.vo.ProductSyncResult;
import com.ybb.mes.common.constant.KdSyncConstants;
import com.ybb.mes.common.constant.BizMessageType;
import com.ybb.mes.common.constant.RoleConstants;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.product.entity.MdAuxType;
import com.ybb.mes.common.product.entity.MdAuxValue;
import com.ybb.mes.common.product.entity.MdCategory;
import com.ybb.mes.common.product.entity.MdProduct;
import com.ybb.mes.common.product.entity.MdProductAuxValue;
import com.ybb.mes.common.product.entity.MdProductFile;
import com.ybb.mes.common.product.mapper.MdAuxTypeMapper;
import com.ybb.mes.common.product.mapper.MdAuxValueMapper;
import com.ybb.mes.common.product.mapper.MdCategoryMapper;
import com.ybb.mes.common.product.mapper.MdProductAuxValueMapper;
import com.ybb.mes.common.product.mapper.MdProductFileMapper;
import com.ybb.mes.common.product.mapper.MdProductMapper;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.storage.StorageResult;
import com.ybb.mes.common.storage.StorageService;
import com.ybb.mes.common.storage.UploadRequest;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskItemMapper;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskMapper;
import com.ybb.mes.tenant.basicdata.model.entity.MoTask;
import com.ybb.mes.tenant.basicdata.model.entity.MoTaskItem;
import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.service.BizMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 金蝶商品档案领域服务
 *
 * <p>MES 仅只读同步金蝶商品：商品列表、商品类别、辅助属性维度/值、辅助属性组合与图片附件。
 * 商品身份统一以金蝶 kd_id 为业务唯一标识，便于与金蝶数据追溯。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KdProductService {

    private final KingdeeConnector kingdeeConnector;
    private final KdCredentialProvider credentialProvider;
    private final MdProductMapper productMapper;
    private final MdCategoryMapper categoryMapper;
    private final MdAuxTypeMapper auxTypeMapper;
    private final MdAuxValueMapper auxValueMapper;
    private final MdProductAuxValueMapper productAuxValueMapper;
    private final MdProductFileMapper productFileMapper;
    private final KdSyncCursorMapper syncCursorMapper;
    private final KdSyncLogMapper syncLogMapper;
    private final StorageService storageService;
    private final BizMessageService bizMessageService;
    private final MoTaskItemMapper moTaskItemMapper;
    private final MoTaskMapper moTaskMapper;

    private static final String SYNC_TYPE = KdSyncConstants.SYNC_TYPE_MATERIAL;
    private static final int PAGE_SIZE = 100;
    private static final int UPSERT_BATCH_SIZE = 200;
    /** 商品图片转存分类 */
    private static final String IMAGE_CATEGORY = "product-image";
    /** 单张图片转存大小上限（10MB） */
    private static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;

    private final HttpClient imageClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final DateTimeFormatter DT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ======================== 查询 ========================

    /**
     * 商品类别列表（平铺，前端自行构建树；分类为空时返回空列表）
     */
    public List<MdCategory> listCategories(String tenantId) {
        return categoryMapper.selectList(new LambdaQueryWrapper<MdCategory>()
                .eq(MdCategory::getTenantId, tenantId)
                .orderByAsc(MdCategory::getLevel)
                .orderByAsc(MdCategory::getNumber));
    }

    /**
     * 本地商品分页（全量展示：普通商品、半成品、服务类商品均来自金蝶商品档案）
     */
    public PageResult<MdProduct> pageProducts(String tenantId, int page, int pageSize,
                                              String search, String categoryKdId) {
        Page<MdProduct> p = new Page<>(page, pageSize);
        LambdaQueryWrapper<MdProduct> qw = new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getKdDeleted, 0)
                .orderByDesc(MdProduct::getSyncTime)
                .orderByDesc(MdProduct::getId);

        if (StrUtil.isNotBlank(categoryKdId)) {
            List<String> categoryIds = collectCategoryIds(tenantId, categoryKdId);
            if (categoryIds.isEmpty()) {
                return PageResult.of(new ArrayList<>(), 0, page, pageSize);
            }
            qw.in(MdProduct::getParentId, categoryIds);
        }
        if (StrUtil.isNotBlank(search)) {
            String s = search.trim();
            qw.and(w -> w.like(MdProduct::getNumber, s)
                    .or().like(MdProduct::getName, s)
                    .or().like(MdProduct::getBarcode, s));
        }
        Page<MdProduct> resultPage = productMapper.selectPage(p, qw);
        List<MdProduct> records = resultPage.getRecords();
        if (records != null && !records.isEmpty()) {
            List<String> kdIds = records.stream()
                    .map(MdProduct::getKdId)
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .toList();
            if (!kdIds.isEmpty()) {
                List<MdProductFile> files = productFileMapper.selectList(
                        new LambdaQueryWrapper<MdProductFile>()
                                .eq(MdProductFile::getTenantId, tenantId)
                                .in(MdProductFile::getProductKdId, kdIds)
                                .and(w -> w.isNull(MdProductFile::getFileType)
                                        .or().eq(MdProductFile::getFileType, "IMAGE")
                                        .or().eq(MdProductFile::getFileType, "SKU_IMAGE"))
                                .orderByAsc(MdProductFile::getSortNo)
                                .orderByAsc(MdProductFile::getId));
                // 商品KD_ID -> 图片URL集合（同颜色只保留1张代表图，去除因尺码重复上传的冗余图片）
                Map<String, List<String>> imageMap = new HashMap<>();
                Map<String, Set<String>> seenColorsMap = new HashMap<>();
                for (MdProductFile f : files) {
                    if (StrUtil.isBlank(f.getUrl())) {
                        continue;
                    }
                    String prodId = f.getProductKdId();
                    String color = StrUtil.trim(f.getAux1ValueName());
                    if ("SKU_IMAGE".equals(f.getFileType()) && StrUtil.isNotBlank(color)) {
                        Set<String> seenColors = seenColorsMap.computeIfAbsent(prodId, k -> new HashSet<>());
                        if (seenColors.contains(color)) {
                            continue; // 同颜色已存在代表图，跳过同色其他尺码的重复图
                        }
                        seenColors.add(color);
                    }
                    imageMap.computeIfAbsent(prodId, k -> new ArrayList<>()).add(f.getUrl());
                }
                for (MdProduct prod : records) {
                    Set<String> set = new LinkedHashSet<>();
                    if (StrUtil.isNotBlank(prod.getImageUrl())) {
                        set.add(prod.getImageUrl());
                    }
                    List<String> fileUrls = imageMap.get(prod.getKdId());
                    if (fileUrls != null) {
                        set.addAll(fileUrls);
                    }
                    prod.setImageUrls(new ArrayList<>(set));
                }
            }
        }
        return PageResult.of(resultPage);
    }

    /**
     * 本地商品详情：基础信息 + 辅助属性 + 图片附件
     */
    public MdProductDetailVO getProductDetail(String tenantId, String kdId) {
        MdProduct product = productMapper.selectOne(new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getKdId, kdId)
                .last("LIMIT 1"));
        if (product == null) {
            throw new BizException("本地商品不存在或尚未同步");
        }
        List<MdProductAuxValue> auxValues = productAuxValueMapper.selectList(
                new LambdaQueryWrapper<MdProductAuxValue>()
                        .eq(MdProductAuxValue::getTenantId, tenantId)
                        .eq(MdProductAuxValue::getProductKdId, kdId)
                        .orderByAsc(MdProductAuxValue::getSortNo));
        List<MdProductFile> files = productFileMapper.selectList(
                new LambdaQueryWrapper<MdProductFile>()
                        .eq(MdProductFile::getTenantId, tenantId)
                        .eq(MdProductFile::getProductKdId, kdId)
                        .orderByAsc(MdProductFile::getSortNo));
        return MdProductDetailVO.builder()
                .product(product)
                .auxValues(auxValues)
                .files(files)
                .build();
    }

    /**
     * 同步状态
     */
    public Map<String, Object> getSyncStatus(String tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();
        KdSyncCursor cursor = findCursor(tenantId);
        result.put("mode", cursor == null ? KdSyncConstants.STATUS_IDLE : cursor.getStatus());
        result.put("lastModifyTime", cursor == null ? null : cursor.getLastModifyTime());
        result.put("lastSyncTime", cursor == null ? null : cursor.getLastSyncTime());
        result.put("productCount", productMapper.selectCount(new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getKdDeleted, 0)));
        result.put("categoryCount", categoryMapper.selectCount(new LambdaQueryWrapper<MdCategory>()
                .eq(MdCategory::getTenantId, tenantId)));
        return result;
    }

    // ======================== 单条精准同步 (Webhook / 实时触发) ========================

    /**
     * 单条商品物料精准同步（主要供金蝶 Webhook 实时回调调用）
     *
     * @param tenantId 租户ID
     * @param id       金蝶物料内码ID
     * @param number   金蝶物料编码
     * @return 同步后的本地商品对象
     */
    public MdProduct syncProductSingle(String tenantId, String id, String number) {
        if (StrUtil.isBlank(tenantId) || (StrUtil.isBlank(id) && StrUtil.isBlank(number))) {
            throw new BizException("缺少物料ID或编码参数");
        }
        MaterialQueryParams params = MaterialQueryParams.builder()
                .id(StrUtil.blankToDefault(id, null))
                .number(StrUtil.blankToDefault(number, null))
                .build();

        JSONObject data = kingdeeConnector.materialQuery(credentialProvider.load(tenantId))
                .get(MaterialQueryPath.MATERIAL_DETAIL, params);
        if (data == null) {
            log.warn("[商品同步] 金蝶未返回物料详情数据: tenantId={}, id={}, number={}", tenantId, id, number);
            return null;
        }

        LocalDateTime now = LocalDateTime.now();
        Map<String, String> categoryNameMap = loadCategoryNameMap(tenantId);
        MdProduct product = buildProduct(tenantId, data, categoryNameMap, now);

        // 检查已有款式关键信息是否发生变更；新款式则触发落盘通知（单条精准通知）
        MdProduct exist = productMapper.selectOne(new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getKdId, product.getKdId())
                .last("LIMIT 1"));
        if (exist != null) {
            checkAndNotifyProductChanged(tenantId, exist, product);
        } else {
            notifyNewProductCreated(tenantId, product);
        }

        // 幂等写入主表
        productMapper.batchUpsert(List.of(product));

        // 辅助属性详情与图片
        Map<String, MdAuxType> auxTypeMap = loadAuxTypeMap(tenantId);
        Map<String, MdAuxValue> auxValueMap = loadAuxValueMap(tenantId);
        if (product.getIsAsstAttr() != null && product.getIsAsstAttr() == 1) {
            try {
                syncProductDetail(tenantId, product.getKdId(), auxTypeMap, auxValueMap, now);
            } catch (Exception e) {
                log.warn("[商品同步] 租户 [{}] 商品 [{}] 辅助属性与图片单条同步异常: {}",
                        tenantId, product.getNumber(), e.getMessage());
            }
        } else {
            productAuxValueMapper.delete(new LambdaQueryWrapper<MdProductAuxValue>()
                    .eq(MdProductAuxValue::getTenantId, tenantId)
                    .eq(MdProductAuxValue::getProductKdId, product.getKdId()));
        }

        log.info("[商品同步] 单条物料同步成功: tenantId={}, kdId={}, number={}, name={}",
                tenantId, product.getKdId(), product.getNumber(), product.getName());
        return product;
    }

    // ======================== 同步 ========================

    /**
     * 同步金蝶商品档案到本地（手动触发）
     */
    public ProductSyncResult syncProducts(String tenantId, String mode) {
        return syncProducts(tenantId, mode, KdSyncConstants.TRIGGER_MANUAL);
    }

    /**
     * 同步金蝶商品档案到本地
     *
     * @param tenantId    租户编号
     * @param mode        FULL-全量 / INCREMENTAL-增量 / 空-有游标则增量
     * @param triggerType MANUAL-手动 / AUTO-定时
     */
    public ProductSyncResult syncProducts(String tenantId, String mode, String triggerType) {
        long start = System.currentTimeMillis();
        LocalDateTime startTime = LocalDateTime.now();
        KdSyncCursor cursor = getOrCreateCursor(tenantId);
        boolean incremental = KdSyncConstants.MODE_INCREMENTAL.equalsIgnoreCase(mode)
                || (StrUtil.isBlank(mode) && cursor.getLastModifyTime() != null);
        String effectiveMode = incremental ? KdSyncConstants.MODE_INCREMENTAL : KdSyncConstants.MODE_FULL;

        // 同步互斥：只有非 RUNNING 状态才能抢占，避免重复点击并发写入
        int locked = syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                .eq(KdSyncCursor::getId, cursor.getId())
                .and(w -> w.ne(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING).or().isNull(KdSyncCursor::getStatus))
                .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING)
                .set(KdSyncCursor::getLastSyncTime, startTime)
                .set(KdSyncCursor::getErrorMsg, null));
        if (locked == 0) {
            throw new BizException("商品同步正在执行中，请稍后再试");
        }

        // 增量窗口：上次游标前推 1 天作为安全重叠，避免因时间差导致增量漏单
        LocalDateTime windowEnd = startTime;
        LocalDateTime windowStart = incremental && cursor.getLastModifyTime() != null
                ? cursor.getLastModifyTime().minusDays(1)
                : null;

        String resultStatus = KdSyncConstants.STATUS_FAILED;
        ProductSyncResult result = null;
        try {
            int categoryCount = syncCategories(tenantId);
            int[] auxCounts = syncAuxAttributes(tenantId);
            SyncProductOutcome outcome = syncProductList(tenantId, windowStart, windowEnd, triggerType);
            int deletedCount = incremental ? 0 : reconcileDeletedProducts(tenantId, outcome.fetchedKdIds);

            boolean success = outcome.failCount == 0;
            resultStatus = success ? KdSyncConstants.STATUS_SUCCESS : KdSyncConstants.STATUS_PARTIAL;
            if (success) {
                // 只有全部成功才推进游标，失败时下次从同一窗口重试，避免漏数
                cursor.setStatus(KdSyncConstants.STATUS_IDLE);
                cursor.setErrorMsg(null);
                cursor.setLastSyncTime(startTime);
                cursor.setLastModifyTime(windowEnd);
                syncCursorMapper.updateById(cursor);
            } else {
                syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                        .eq(KdSyncCursor::getId, cursor.getId())
                        .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                        .set(KdSyncCursor::getErrorMsg, "部分商品同步失败，游标未推进"));
            }

            // 定时任务批量同步时：聚合发送 1 条汇总通知，避免逐条轰炸；单条订阅/手动同步保持逐条精准通知
            if (KdSyncConstants.TRIGGER_AUTO.equalsIgnoreCase(triggerType)) {
                notifyBatchProductsSummary(tenantId, outcome.newProducts, outcome.changedProducts);
            }

            result = ProductSyncResult.builder()
                    .mode(effectiveMode)
                    .productCount(outcome.productCount)
                    .categoryCount(categoryCount)
                    .auxTypeCount(auxCounts[0])
                    .auxValueCount(auxCounts[1])
                    .detailCount(outcome.detailCount)
                    .deletedCount(deletedCount)
                    .failCount(outcome.failCount)
                    .costMs(System.currentTimeMillis() - start)
                    .syncTime(LocalDateTime.now())
                    .build();
            log.info("[商品同步] 租户 [{}] {} 同步完成: 商品 {} 条, 分类 {} 条, 维度 {} 条, 属性值 {} 条, 辅助属性详情 {} 条, 删除标记 {} 条, 失败 {} 条, 耗时 {}ms",
                    tenantId, effectiveMode, result.getProductCount(), result.getCategoryCount(),
                    result.getAuxTypeCount(), result.getAuxValueCount(), result.getDetailCount(),
                    result.getDeletedCount(), result.getFailCount(), result.getCostMs());
            return result;
        } catch (Exception e) {
            syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                    .eq(KdSyncCursor::getId, cursor.getId())
                    .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                    .set(KdSyncCursor::getErrorMsg, StrUtil.maxLength(e.getMessage(), 500)));
            log.error("[商品同步] 租户 [{}] 同步失败: {}", tenantId, e.getMessage(), e);
            throw e instanceof BizException ? (BizException) e : new BizException("商品同步失败: " + e.getMessage());
        } finally {
            writeSyncLog(tenantId, triggerType, effectiveMode, resultStatus, result,
                    windowStart, windowEnd, startTime, start);
        }
    }

    /**
     * 同步商品类别
     */
    private int syncCategories(String tenantId) {
        List<JSONObject> rows = fetchAllRows(tenantId, MaterialQueryPath.MATERIAL_GROUP, new MaterialQueryParams());
        log.info("[商品同步] 租户 [{}] 金蝶商品分类接口返回 {} 条", tenantId, rows.size());
        LocalDateTime now = LocalDateTime.now();
        for (JSONObject row : rows) {
            String kdId = row.getString("id");
            if (StrUtil.isBlank(kdId)) {
                continue;
            }
            MdCategory category = categoryMapper.selectOne(new LambdaQueryWrapper<MdCategory>()
                    .eq(MdCategory::getTenantId, tenantId)
                    .eq(MdCategory::getKdId, kdId)
                    .last("LIMIT 1"));
            boolean insert = category == null;
            if (insert) {
                category = new MdCategory();
                category.setTenantId(tenantId);
                category.setKdId(kdId);
            }
            category.setParentKdId(StrUtil.blankToDefault(row.getString("parent_id"), null));
            category.setNumber(row.getString("number"));
            category.setName(StrUtil.blankToDefault(row.getString("name"), ""));
            category.setLevel(intValue(row, "level", 1));
            category.setIsLeaf(boolInt(row.get("is_leaf"), 1));
            category.setKdModifyTime(parseKdTime(row.get("modify_time")));
            category.setSyncTime(now);
            if (insert) {
                categoryMapper.insert(category);
            } else {
                categoryMapper.updateById(category);
            }
        }
        return rows.size();
    }

    /**
     * 同步辅助属性维度与属性值
     *
     * @return [维度数, 属性值数]
     */
    private int[] syncAuxAttributes(String tenantId) {
        LocalDateTime now = LocalDateTime.now();

        List<JSONObject> typeRows = fetchAllRows(tenantId, MaterialQueryPath.AUX_TYPE, new MaterialQueryParams());
        for (JSONObject row : typeRows) {
            String kdId = row.getString("id");
            if (StrUtil.isBlank(kdId)) {
                continue;
            }
            MdAuxType type = auxTypeMapper.selectOne(new LambdaQueryWrapper<MdAuxType>()
                    .eq(MdAuxType::getTenantId, tenantId)
                    .eq(MdAuxType::getKdId, kdId)
                    .last("LIMIT 1"));
            boolean insert = type == null;
            if (insert) {
                type = new MdAuxType();
                type.setTenantId(tenantId);
                type.setKdId(kdId);
            }
            type.setNumber(row.getString("number"));
            type.setName(StrUtil.blankToDefault(row.getString("name"), ""));
            type.setParentKdId(StrUtil.blankToDefault(row.getString("parent_id"), null));
            type.setEnable(boolInt(row.get("enable"), 1));
            type.setSyncTime(now);
            if (insert) {
                auxTypeMapper.insert(type);
            } else {
                auxTypeMapper.updateById(type);
            }
        }

        List<JSONObject> valueRows = fetchAllRows(tenantId, MaterialQueryPath.AUX_ATTRIBUTE, new MaterialQueryParams());
        for (JSONObject row : valueRows) {
            String kdId = row.getString("id");
            if (StrUtil.isBlank(kdId)) {
                continue;
            }
            String typeKdId = row.getString("group_id");
            if (StrUtil.isBlank(typeKdId)) {
                typeKdId = row.getString("parent");
            }
            MdAuxValue value = auxValueMapper.selectOne(new LambdaQueryWrapper<MdAuxValue>()
                    .eq(MdAuxValue::getTenantId, tenantId)
                    .eq(MdAuxValue::getKdId, kdId)
                    .last("LIMIT 1"));
            boolean insert = value == null;
            if (insert) {
                value = new MdAuxValue();
                value.setTenantId(tenantId);
                value.setKdId(kdId);
            }
            value.setNumber(row.getString("number"));
            value.setName(StrUtil.blankToDefault(row.getString("name"), ""));
            value.setTypeKdId(StrUtil.blankToDefault(typeKdId, null));
            value.setEnable(boolInt(row.get("enable"), 1));
            value.setSyncTime(now);
            if (insert) {
                auxValueMapper.insert(value);
            } else {
                auxValueMapper.updateById(value);
            }
        }
        return new int[]{typeRows.size(), valueRows.size()};
    }

    /**
     * 同步商品列表（批量幂等写入），并按需拉取辅助属性详情
     */
    private SyncProductOutcome syncProductList(String tenantId, LocalDateTime windowStart, LocalDateTime windowEnd, String triggerType) {
        MaterialQueryParams params = MaterialQueryParams.builder()
                .enable(-1)
                .modifyStartTime(windowStart == null ? null : toEpochMilli(windowStart))
                .modifyEndTime(windowEnd == null ? null : toEpochMilli(windowEnd))
                .build();

        List<JSONObject> rows = fetchAllRows(tenantId, MaterialQueryPath.MATERIAL_LIST, params);
        SyncProductOutcome outcome = new SyncProductOutcome();
        if (rows.isEmpty()) {
            return outcome;
        }

        Map<String, String> categoryNameMap = loadCategoryNameMap(tenantId);
        Map<String, MdAuxType> auxTypeMap = loadAuxTypeMap(tenantId);
        Map<String, MdAuxValue> auxValueMap = loadAuxValueMap(tenantId);

        LocalDateTime now = LocalDateTime.now();
        List<MdProduct> products = new ArrayList<>();
        for (JSONObject row : rows) {
            String kdId = row.getString("id");
            if (StrUtil.isBlank(kdId)) {
                continue;
            }
            try {
                products.add(buildProduct(tenantId, row, categoryNameMap, now));
                outcome.fetchedKdIds.add(kdId);
            } catch (Exception e) {
                outcome.failCount++;
                log.warn("[商品同步] 租户 [{}] 商品 [{}] 解析失败: {}",
                        tenantId, row.getString("number"), e.getMessage());
            }
        }

        // 批量比对已有款式变更并向在制款式触发预警
        if (!outcome.fetchedKdIds.isEmpty()) {
            boolean isAuto = KdSyncConstants.TRIGGER_AUTO.equalsIgnoreCase(triggerType);
            Map<String, MdProduct> existMap = productMapper.selectList(new LambdaQueryWrapper<MdProduct>()
                    .eq(MdProduct::getTenantId, tenantId)
                    .in(MdProduct::getKdId, outcome.fetchedKdIds))
                    .stream().collect(Collectors.toMap(MdProduct::getKdId, p -> p, (a, b) -> a));
            for (MdProduct p : products) {
                MdProduct exist = existMap.get(p.getKdId());
                if (exist != null) {
                    checkAndNotifyProductChanged(tenantId, exist, p);
                } else {
                    if (isAuto) {
                        outcome.newProducts.add(p);
                    } else {
                        notifyNewProductCreated(tenantId, p);
                    }
                }
            }
        }

        // 批量幂等写入：按 tenant_id + kd_id 覆盖金蝶字段
        for (int i = 0; i < products.size(); i += UPSERT_BATCH_SIZE) {
            List<MdProduct> chunk = products.subList(i, Math.min(i + UPSERT_BATCH_SIZE, products.size()));
            productMapper.batchUpsert(chunk);
            outcome.productCount += chunk.size();
        }

        // 辅助属性详情
        for (MdProduct product : products) {
            if (product.getIsAsstAttr() != null && product.getIsAsstAttr() == 1) {
                try {
                    syncProductDetail(tenantId, product.getKdId(), auxTypeMap, auxValueMap, now);
                    outcome.detailCount++;
                } catch (Exception e) {
                    outcome.failCount++;
                    log.warn("[商品同步] 租户 [{}] 商品 [{}] 辅助属性详情同步失败: {}",
                            tenantId, product.getNumber(), e.getMessage());
                }
            } else {
                productAuxValueMapper.delete(new LambdaQueryWrapper<MdProductAuxValue>()
                        .eq(MdProductAuxValue::getTenantId, tenantId)
                        .eq(MdProductAuxValue::getProductKdId, product.getKdId()));
            }
        }
        return outcome;
    }

    /**
     * 构建商品主档对象（金蝶字段全量覆盖，MES 自有字段不参与）
     */
    private MdProduct buildProduct(String tenantId, JSONObject row, Map<String, String> categoryNameMap,
                                   LocalDateTime now) {
        String kdId = row.getString("id");
        Integer checkType = intValue(row, "check_type", 1);
        Integer isAsstAttr = boolInt(row.get("is_asst_attr"), 0);
        String parentId = StrUtil.blankToDefault(row.getString("parent_id"), null);
        String parentName = StrUtil.blankToDefault(row.getString("parent_name"), null);
        if (parentName == null && parentId != null) {
            parentName = categoryNameMap.get(parentId);
        }
        String imageUrl = extractImageUrl(row.get("url"));
        // 未启用辅助属性的商品不会拉取详情，列表图片在此直接转存，避免金蝶签名地址过期失效
        if (isAsstAttr != 1 && StrUtil.isNotBlank(imageUrl)) {
            imageUrl = rehostImage(tenantId, kdId, 0, imageUrl);
        }

        return MdProduct.builder()
                .tenantId(tenantId)
                .kdId(kdId)
                .number(row.getString("number"))
                .name(StrUtil.blankToDefault(row.getString("name"), row.getString("number")))
                .shortName(row.getString("short_name"))
                .model(row.getString("model"))
                .barcode(row.getString("barcode"))
                .checkType(checkType)
                .baseUnitId(row.getString("base_unit_id"))
                .baseUnitName(row.getString("base_unit_name"))
                .brandName(row.getString("brand_name"))
                .stockId(row.getString("stock_id"))
                .stockName(row.getString("stock_name"))
                .parentId(parentId)
                .parentName(parentName)
                .parentNumber(row.getString("parent_number"))
                .isBatch(boolInt(row.get("is_batch"), 0))
                .isAsstAttr(isAsstAttr)
                .isPurInspect(boolInt(row.get("is_pur_inspect"), 0))
                .isSubmInspect(boolInt(row.get("is_subm_inspect"), 0))
                .isMoInspect(boolInt(row.get("is_mo_inspect"), 0))
                .isSelfRestraint(boolInt(row.get("is_self_restraint"), 0))
                .isShowAuxBarcode(boolInt(row.get("is_show_aux_barcode"), 0))
                .enable(resolveEnable(row))
                .kdDeleted(0)
                .kdModifyTime(parseKdTime(row.get("modify_time")))
                .syncTime(now)
                .imageUrl(imageUrl)
                .build();
    }

    /**
     * 全量同步后的删除对账：金蝶已不存在的商品只标记 kd_deleted=1，不物理删除
     */
    private int reconcileDeletedProducts(String tenantId, Set<String> fetchedKdIds) {
        if (fetchedKdIds == null || fetchedKdIds.isEmpty()) {
            log.warn("[商品同步] 租户 [{}] 全量结果为空，跳过删除对账，避免误标全部商品", tenantId);
            return 0;
        }
        List<MdProduct> localList = productMapper.selectList(new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getKdDeleted, 0)
                .select(MdProduct::getKdId));
        List<String> missing = new ArrayList<>();
        for (MdProduct product : localList) {
            if (!fetchedKdIds.contains(product.getKdId())) {
                missing.add(product.getKdId());
            }
        }
        int updated = 0;
        for (int i = 0; i < missing.size(); i += UPSERT_BATCH_SIZE) {
            List<String> chunk = missing.subList(i, Math.min(i + UPSERT_BATCH_SIZE, missing.size()));
            updated += productMapper.update(null, new LambdaUpdateWrapper<MdProduct>()
                    .eq(MdProduct::getTenantId, tenantId)
                    .in(MdProduct::getKdId, chunk)
                    .set(MdProduct::getKdDeleted, 1));
        }
        return updated;
    }

    /**
     * 写同步执行日志，失败不影响同步结果
     */
    private void writeSyncLog(String tenantId, String triggerType, String mode, String status,
                              ProductSyncResult result, LocalDateTime windowStart, LocalDateTime windowEnd,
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
                    .totalCount(result == null ? 0 : result.getProductCount())
                    .successCount(result == null ? 0 : result.getProductCount() - result.getFailCount())
                    .failCount(result == null ? 0 : result.getFailCount())
                    .requestParams(params.toJSONString())
                    .responseSummary(result == null ? null
                            : "detail=" + result.getDetailCount() + ", deleted=" + result.getDeletedCount())
                    .startTime(startTime)
                    .endTime(LocalDateTime.now())
                    .costMs(System.currentTimeMillis() - startMs)
                    .build();
            syncLogMapper.insert(syncLog);
        } catch (Exception e) {
            log.warn("[商品同步] 租户 [{}] 同步日志写入失败: {}", tenantId, e.getMessage());
        }
    }

    /**
     * 拉取商品详情，落地辅助属性（维度+值）与图片/附件
     */
    private void syncProductDetail(String tenantId, String productKdId,
                                   Map<String, MdAuxType> auxTypeMap,
                                   Map<String, MdAuxValue> auxValueMap,
                                   LocalDateTime now) {
        MaterialQueryParams params = MaterialQueryParams.builder().id(productKdId).build();
        JSONObject data = kingdeeConnector.materialQuery(credentialProvider.load(tenantId))
                .get(MaterialQueryPath.MATERIAL_DETAIL, params);
        if (data == null) {
            return;
        }

        // 1. 辅助属性（商品-维度-值）
        productAuxValueMapper.delete(new LambdaQueryWrapper<MdProductAuxValue>()
                .eq(MdProductAuxValue::getTenantId, tenantId)
                .eq(MdProductAuxValue::getProductKdId, productKdId));

        JSONArray auxEntities = data.getJSONArray("aux_entity");
        if (auxEntities != null && !auxEntities.isEmpty()) {
            Set<String> seen = new HashSet<>();
            int sortNo = 0;
            for (int i = 0; i < auxEntities.size(); i++) {
                JSONObject entity = auxEntities.getJSONObject(i);
                for (int slot = 1; slot <= 5; slot++) {
                    String valueId = entity.getString("aux_id" + slot);
                    if (StrUtil.isBlank(valueId)) {
                        continue;
                    }
                    String typeId = entity.getString("aux_type_id" + slot);
                    if (StrUtil.isBlank(typeId)) {
                        MdAuxValue value = auxValueMap.get(valueId);
                        typeId = value == null ? null : value.getTypeKdId();
                    }
                    String valueName = entity.getString("aux" + slot + "_name");
                    String typeName = null;
                    if (typeId != null) {
                        MdAuxType type = auxTypeMap.get(typeId);
                        typeName = type == null ? null : type.getName();
                    }
                    if (StrUtil.isBlank(typeName)) {
                        typeName = "属性" + slot;
                    }
                    String key = typeId + ":" + valueId;
                    if (!seen.add(key)) {
                        continue;
                    }
                    MdProductAuxValue auxValue = MdProductAuxValue.builder()
                            .tenantId(tenantId)
                            .productKdId(productKdId)
                            .slotNo(slot)
                            .typeKdId(typeId)
                            .typeName(typeName)
                            .valueKdId(valueId)
                            .valueName(StrUtil.blankToDefault(valueName, valueId))
                            .sortNo(sortNo++)
                            .syncTime(now)
                            .build();
                    productAuxValueMapper.insert(auxValue);
                }
            }
        }

        // 2. 图片与附件
        productFileMapper.delete(new LambdaQueryWrapper<MdProductFile>()
                .eq(MdProductFile::getTenantId, tenantId)
                .eq(MdProductFile::getProductKdId, productKdId));

        String firstImageUrl = null;
        JSONArray images = data.getJSONArray("images");
        if (images != null && !images.isEmpty()) {
            for (int i = 0; i < images.size(); i++) {
                JSONObject image = images.getJSONObject(i);
                String url = image.getString("url");
                if (StrUtil.isBlank(url)) {
                    continue;
                }
                String storedUrl = rehostImage(tenantId, productKdId, i, url);
                if (firstImageUrl == null) {
                    firstImageUrl = storedUrl;
                }
                productFileMapper.insert(MdProductFile.builder()
                        .tenantId(tenantId)
                        .productKdId(productKdId)
                        .fileType("IMAGE")
                        .url(storedUrl)
                        .sortNo(intValue(image, "index", i))
                        .syncTime(now)
                        .build());
            }
        }

        // 2.1 SKU(辅助属性)级图片：金蝶 aux_entity[].picture_url
        //     每件 SKU 一张图，转存后带 sku/颜色标识落库，供前端按颜色展示
        if (auxEntities != null && !auxEntities.isEmpty()) {
            int skuImageIndex = 0;
            for (int i = 0; i < auxEntities.size(); i++) {
                JSONObject entity = auxEntities.getJSONObject(i);
                String pictureUrl = entity.getString("picture_url");
                if (StrUtil.isBlank(pictureUrl)) {
                    continue;
                }
                // 用大 offset 避免与商品级图片对象 key(0.jpg/1.jpg...) 冲突
                String storedUrl = rehostImage(tenantId, productKdId, 100000 + skuImageIndex, pictureUrl);
                // 商品级图片为空时，用第一张 SKU 图作为列表主图
                if (firstImageUrl == null) {
                    firstImageUrl = storedUrl;
                }
                productFileMapper.insert(MdProductFile.builder()
                        .tenantId(tenantId)
                        .productKdId(productKdId)
                        .fileType("SKU_IMAGE")
                        .skuId(entity.getString("sku_id"))
                        .skuNumber(entity.getString("sku_number"))
                        .aux1ValueId(entity.getString("aux_id1"))
                        .aux1ValueName(entity.getString("aux1_name"))
                        .url(storedUrl)
                        .sortNo(i)
                        .syncTime(now)
                        .build());
                skuImageIndex++;
            }
        }

        JSONArray attachments = data.getJSONArray("attachments_url");
        if (attachments != null && !attachments.isEmpty()) {
            for (int i = 0; i < attachments.size(); i++) {
                Object item = attachments.get(i);
                String url = null;
                if (item instanceof String) {
                    url = (String) item;
                } else if (item instanceof JSONObject) {
                    url = ((JSONObject) item).getString("url");
                }
                if (StrUtil.isBlank(url)) {
                    continue;
                }
                productFileMapper.insert(MdProductFile.builder()
                        .tenantId(tenantId)
                        .productKdId(productKdId)
                        .fileType("ATTACHMENT")
                        .url(url)
                        .sortNo(i)
                        .syncTime(now)
                        .build());
            }
        }

        // 3. 详情中的图片作为商品主图，并同步辅助属性条码开关
        MdProduct product = productMapper.selectOne(new LambdaQueryWrapper<MdProduct>()
                .eq(MdProduct::getTenantId, tenantId)
                .eq(MdProduct::getKdId, productKdId)
                .last("LIMIT 1"));
        if (product != null) {
            boolean changed = false;
            if (firstImageUrl != null && !firstImageUrl.equals(product.getImageUrl())) {
                product.setImageUrl(firstImageUrl);
                changed = true;
            }
            Integer showAuxBarcode = intValue(data, "is_show_aux_barcode", null);
            if (showAuxBarcode != null && !showAuxBarcode.equals(product.getIsShowAuxBarcode())) {
                product.setIsShowAuxBarcode(showAuxBarcode);
                changed = true;
            }
            if (changed) {
                productMapper.updateById(product);
            }
        }
    }

    // ======================== 工具方法 ========================

    private List<JSONObject> fetchAllRows(String tenantId, MaterialQueryPath api, MaterialQueryParams baseParams) {
        List<JSONObject> rows = new ArrayList<>();
        int page = 1;
        while (true) {
            MaterialQueryParams params = MaterialQueryParams.builder()
                    .id(baseParams == null ? null : baseParams.getId())
                    .number(baseParams == null ? null : baseParams.getNumber())
                    .enable(baseParams == null ? null : baseParams.getEnable())
                    .modifyStartTime(baseParams == null ? null : baseParams.getModifyStartTime())
                    .modifyEndTime(baseParams == null ? null : baseParams.getModifyEndTime())
                    .page(page)
                    .pageSize(PAGE_SIZE)
                    .build();
            JSONObject data = kingdeeConnector.materialQuery(credentialProvider.load(tenantId)).get(api, params);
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
            if (page > 500) {
                log.warn("[商品同步] 租户 [{}] 接口 [{}] 分页超过保护上限，提前结束", tenantId, api);
                break;
            }
        }
        return rows;
    }

    private long resolveTotal(JSONObject data) {
        Long total = data.getLong("total_count");
        if (total == null) {
            total = data.getLong("total");
        }
        if (total == null) {
            String count = data.getString("count");
            if (StrUtil.isNotBlank(count) && NumberUtil.isNumber(count.trim())) {
                total = Long.parseLong(count.trim());
            }
        }
        return total == null ? 0L : total;
    }

    private Map<String, String> loadCategoryNameMap(String tenantId) {
        Map<String, String> map = new HashMap<>();
        List<MdCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<MdCategory>()
                .eq(MdCategory::getTenantId, tenantId));
        categories.forEach(c -> map.put(c.getKdId(), c.getName()));
        return map;
    }

    private Map<String, MdAuxType> loadAuxTypeMap(String tenantId) {
        Map<String, MdAuxType> map = new HashMap<>();
        List<MdAuxType> types = auxTypeMapper.selectList(new LambdaQueryWrapper<MdAuxType>()
                .eq(MdAuxType::getTenantId, tenantId));
        types.forEach(t -> map.put(t.getKdId(), t));
        return map;
    }

    private Map<String, MdAuxValue> loadAuxValueMap(String tenantId) {
        Map<String, MdAuxValue> map = new HashMap<>();
        List<MdAuxValue> values = auxValueMapper.selectList(new LambdaQueryWrapper<MdAuxValue>()
                .eq(MdAuxValue::getTenantId, tenantId));
        values.forEach(v -> map.put(v.getKdId(), v));
        return map;
    }

    /**
     * 收集分类及其所有子孙分类ID
     */
    private List<String> collectCategoryIds(String tenantId, String rootKdId) {
        List<MdCategory> all = categoryMapper.selectList(new LambdaQueryWrapper<MdCategory>()
                .eq(MdCategory::getTenantId, tenantId));
        Map<String, List<String>> children = new HashMap<>();
        boolean rootExists = false;
        for (MdCategory category : all) {
            if (rootKdId.equals(category.getKdId())) {
                rootExists = true;
            }
            if (category.getParentKdId() != null) {
                children.computeIfAbsent(category.getParentKdId(), k -> new ArrayList<>()).add(category.getKdId());
            }
        }
        if (!rootExists) {
            return new ArrayList<>();
        }
        Set<String> result = new LinkedHashSet<>();
        List<String> queue = new ArrayList<>();
        queue.add(rootKdId);
        while (!queue.isEmpty()) {
            String current = queue.remove(0);
            if (!result.add(current)) {
                continue;
            }
            List<String> childIds = children.get(current);
            if (childIds != null) {
                queue.addAll(childIds);
            }
        }
        return new ArrayList<>(result);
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

    private Integer resolveEnable(JSONObject row) {
        Integer enable = intValue(row, "enable", null);
        if (enable == null) {
            enable = intValue(row, "is_enable", null);
        }
        if (enable == null) {
            enable = intValue(row, "status", null);
        }
        return enable == null ? 1 : enable;
    }

    private Integer intValue(JSONObject row, String key, Integer defaultValue) {
        Object value = row.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value ? 1 : 0;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        try {
            return (int) Double.parseDouble(text);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private Integer boolInt(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value ? 1 : 0;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue() != 0 ? 1 : 0;
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text) || "1".equals(text)) {
            return 1;
        }
        if ("false".equalsIgnoreCase(text) || "0".equals(text)) {
            return 0;
        }
        return defaultValue;
    }

    /**
     * 将金蝶图片转存到 MES 自有存储，避免金蝶 OSS 签名地址过期后图片失效
     *
     * <p>转存失败时回退为金蝶原始地址，不阻断商品同步。
     */
    private String rehostImage(String tenantId, String productKdId, int index, String sourceUrl) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(sourceUrl))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<byte[]> response = imageClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            byte[] bytes = response.body();
            if (response.statusCode() != 200 || bytes == null || bytes.length == 0) {
                log.warn("[商品同步] 租户 [{}] 商品 [{}] 图片下载失败 HTTP {}，保留源地址",
                        tenantId, productKdId, response.statusCode());
                return sourceUrl;
            }
            if (bytes.length > MAX_IMAGE_BYTES) {
                log.warn("[商品同步] 租户 [{}] 商品 [{}] 图片超过 {}MB，保留源地址",
                        tenantId, productKdId, MAX_IMAGE_BYTES / 1024 / 1024);
                return sourceUrl;
            }
            String extension = resolveImageExtension(sourceUrl);
            String objectKey = tenantId + "/" + IMAGE_CATEGORY + "/" + productKdId + "/" + index + extension;
            String contentType = response.headers().firstValue("Content-Type").orElse("image/jpeg");
            StorageResult stored = storageService.upload(UploadRequest.builder()
                    .inputStream(new ByteArrayInputStream(bytes))
                    .objectKey(objectKey)
                    .originalFilename("image" + extension)
                    .contentType(contentType)
                    .size(bytes.length)
                    .tenantId(tenantId)
                    .category(IMAGE_CATEGORY)
                    .build());
            return stored.getFileUrl();
        } catch (Exception e) {
            log.warn("[商品同步] 租户 [{}] 商品 [{}] 图片转存失败，保留源地址: {}",
                    tenantId, productKdId, e.getMessage());
            return sourceUrl;
        }
    }

    private String resolveImageExtension(String url) {
        String path = url == null ? "" : url;
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        int dot = path.lastIndexOf('.');
        if (dot < 0 || dot < path.lastIndexOf('/')) {
            return ".jpg";
        }
        String extension = path.substring(dot).toLowerCase();
        return extension.matches("\\.(jpg|jpeg|png|gif|webp|bmp)") ? extension : ".jpg";
    }

    private String extractImageUrl(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            return StrUtil.blankToDefault((String) value, null);
        }
        if (value instanceof JSONObject) {
            return ((JSONObject) value).getString("url");
        }
        if (value instanceof JSONArray) {
            JSONArray arr = (JSONArray) value;
            for (int i = 0; i < arr.size(); i++) {
                Object item = arr.get(i);
                String url = extractImageUrl(item);
                if (StrUtil.isNotBlank(url)) {
                    return url;
                }
            }
        }
        return null;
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
        text = text.replace('T', ' ');
        if (text.length() > 19) {
            text = text.substring(0, 19);
        }
        try {
            if (text.length() == 10) {
                return LocalDateTime.parse(text + " 00:00:00", DT_FORMATTER);
            }
            return LocalDateTime.parse(text, DT_FORMATTER);
        } catch (Exception e) {
            return null;
        }
    }

    private long toEpochMilli(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 商品同步统计中间结果
     */
    private static class SyncProductOutcome {
        private int productCount;
        private int detailCount;
        private int failCount;
        private final Set<String> fetchedKdIds = new HashSet<>();
        private final List<MdProduct> newProducts = new ArrayList<>();
        private final List<MdProduct> changedProducts = new ArrayList<>();
    }

    /**
     * 校验款式关键信息变动，并对在制款式精准触发流转预警
     */
    private void checkAndNotifyProductChanged(String tenantId, MdProduct exist, MdProduct product) {
        if (exist == null || product == null) {
            return;
        }
        String reason = null;
        if (Integer.valueOf(1).equals(exist.getEnable()) && Integer.valueOf(0).equals(product.getEnable())) {
            reason = "款式主档已被停用";
        } else if (Integer.valueOf(0).equals(exist.getKdDeleted()) && Integer.valueOf(1).equals(product.getKdDeleted())) {
            reason = "款式主档已被删除/作废";
        } else if (exist.getIsAsstAttr() != null && !exist.getIsAsstAttr().equals(product.getIsAsstAttr())) {
            reason = Integer.valueOf(1).equals(product.getIsAsstAttr()) ? "开启了颜色/尺码辅助属性" : "关闭了辅助属性";
        }

        if (reason != null) {
            notifyProductChangedIfInProduction(tenantId, product, reason);
        }
    }

    /**
     * 仅在存在未完工的生产任务时，向车间管理人员及质检主管投递款式变更预警（杜绝无效通知骚扰）
     */
    private void notifyProductChangedIfInProduction(String tenantId, MdProduct product, String reason) {
        try {
            if (bizMessageService == null || product == null) {
                return;
            }
            boolean inProduction = hasActiveProductionTask(tenantId, product.getKdId(), product.getNumber());
            if (!inProduction) {
                log.info("[款式变更] 款式 [{} - {}] 发生变更({}), 但当前无在制生产任务，不发送预警",
                        product.getNumber(), product.getName(), reason);
                return;
            }
            String title = "款式基础信息变更预警";
            String content = String.format("【款号: %s - %s】主档状态/规格发生变更（%s），且当前存在未完工的生产任务，请跟单员核对客户需求，请车间管理与质检核对工艺要求。",
                    product.getNumber(), StrUtil.nullToEmpty(product.getName()), reason);

            BizMessageDTO msg = BizMessageDTO.builder()
                    .tenantId(tenantId)
                    .bizType(BizMessageType.PRODUCT_CHANGE)
                    .bizId(product.getKdId())
                    .title(title)
                    .content(content)
                    .routePath(String.format("/app/master/product?search=%s", product.getNumber()))
                    .build();

            // 精准通知跟单员、车间主管与质检主管（使用常量，严禁魔法值）
            bizMessageService.sendByRole(RoleConstants.MERCHANDISER, "生产跟单", msg);
            bizMessageService.sendByRole(RoleConstants.MANAGER, "车间主管", msg);
            bizMessageService.sendByRole(RoleConstants.QC, "质检主管", msg);
            log.info("[商品变更通知] 成功向跟单员、生产主管与质检主管发送款式变更预警: productNumber={}, reason={}",
                    product.getNumber(), reason);
        } catch (Exception e) {
            log.warn("[商品变更通知] 发送款式变更预警失败(安全忽略): {}", e.getMessage());
        }
    }

    /**
     * 判断指定商品当前是否存在未完工（在制）的生产任务
     */
    private boolean hasActiveProductionTask(String tenantId, String productKdId, String productNumber) {
        if (moTaskItemMapper == null || moTaskMapper == null) {
            return false;
        }
        try {
            List<MoTaskItem> items = moTaskItemMapper.selectList(new LambdaQueryWrapper<MoTaskItem>()
                    .eq(MoTaskItem::getTenantId, tenantId)
                    .and(q -> q.eq(StrUtil.isNotBlank(productKdId), MoTaskItem::getProductId, productKdId)
                            .or().eq(StrUtil.isNotBlank(productNumber), MoTaskItem::getProductNumber, productNumber)));
            if (items.isEmpty()) {
                return false;
            }
            List<Long> taskIds = items.stream().map(MoTaskItem::getTaskId).filter(Objects::nonNull).distinct().toList();
            if (taskIds.isEmpty()) {
                return false;
            }
            Long count = moTaskMapper.selectCount(new LambdaQueryWrapper<MoTask>()
                    .eq(MoTask::getTenantId, tenantId)
                    .in(MoTask::getId, taskIds)
                    .ne(MoTask::getBillCloseState, "S")
                    .ne(MoTask::getBillCloseState, "H"));
            return count != null && count > 0;
        } catch (Exception e) {
            log.warn("[商品变更检测] 检查在制任务异常(安全放行): {}", e.getMessage());
            return false;
        }
    }

    /**
     * 当金蝶新创建的商品档案首次落盘时，通知生产跟单员及时关注用料与BOM维护
     */
    private void notifyNewProductCreated(String tenantId, MdProduct product) {
        try {
            if (bizMessageService == null || product == null) {
                return;
            }
            String title = "新产品档案同步通知";
            String content = String.format("金蝶新创建款式【款号: %s, 品名: %s】已同步至本地，请跟单员及时跟进相关用料清单与BOM维护。",
                    product.getNumber(), StrUtil.nullToEmpty(product.getName()));

            BizMessageDTO msg = BizMessageDTO.builder()
                    .tenantId(tenantId)
                    .bizType(BizMessageType.PRODUCT_CHANGE)
                    .bizId(product.getKdId())
                    .title(title)
                    .content(content)
                    .routePath(String.format("/app/master/product?search=%s", product.getNumber()))
                    .build();

            // 精准通知跟单员
            bizMessageService.sendByRole(RoleConstants.MERCHANDISER, "生产跟单", msg);
            log.info("[新商品通知] 成功向生产跟单发送新建款式同步通知: productNumber={}", product.getNumber());
        } catch (Exception e) {
            log.warn("[新商品通知] 发送新建款式通知失败(安全忽略): {}", e.getMessage());
        }
    }

    /**
     * 定时任务批量同步时聚合发送一条通知，避免每个商品生成一条刷屏
     */
    private void notifyBatchProductsSummary(String tenantId, List<MdProduct> newProducts, List<MdProduct> changedProducts) {
        try {
            if (bizMessageService == null || newProducts == null || newProducts.isEmpty()) {
                return;
            }
            int count = newProducts.size();
            String sampleNumbers = newProducts.stream()
                    .map(MdProduct::getNumber)
                    .filter(StrUtil::isNotBlank)
                    .limit(3)
                    .collect(Collectors.joining("、"));
            String sampleText = count > 3 ? sampleNumbers + " 等" : sampleNumbers;

            String title = String.format("定时任务：新商品档案同步（共 %d 款）", count);
            String content = String.format("【定时任务】金蝶商品增量同步完成，本次共新增 %d 款商品档案（%s），待生产跟单员核对用料清单与BOM维护。",
                    count, sampleText);

            BizMessageDTO msg = BizMessageDTO.builder()
                    .tenantId(tenantId)
                    .bizType(BizMessageType.PRODUCT_CHANGE)
                    .bizId("BATCH_AUTO_PRODUCT_" + System.currentTimeMillis())
                    .title(title)
                    .content(content)
                    .routePath("/app/master/product")
                    .build();

            bizMessageService.sendByRole(RoleConstants.MERCHANDISER, "生产跟单", msg);
            log.info("[定时任务批量通知] 成功发送商品聚合通知至生产跟单: count={}", count);
        } catch (Exception e) {
            log.warn("[定时任务批量通知] 发送商品聚合通知失败(安全忽略): {}", e.getMessage());
        }
    }
}
