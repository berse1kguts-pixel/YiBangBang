package com.ybb.mes.tenant.open.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ybb.mes.common.enums.QcInspectResult;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.OpenScope;
import com.ybb.mes.common.product.entity.MdProduct;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.open.auth.OpenContext;
import com.ybb.mes.tenant.production.model.vo.BossBoardVO;
import com.ybb.mes.tenant.production.model.vo.ManagerBoardVO;
import com.ybb.mes.tenant.production.model.vo.MaterialStockVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTaskVO;
import com.ybb.mes.tenant.production.service.BoardService;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.quality.mapper.QcRecordMapper;
import com.ybb.mes.tenant.support.kingdee.KdMoTaskService;
import com.ybb.mes.tenant.support.kingdee.KdProductService;
import com.ybb.mes.tenant.support.kingdee.KingdeeInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Supplier;

/**
 * 数据开放中心核心聚合服务（同时服务 OpenAPI 与 MCP Tools）
 */
@Service
@RequiredArgsConstructor
public class OpenDataService {

    private static final int MAX_OPEN_LIMIT = 20;

    private final BoardService boardService;
    private final KdMoTaskService kdMoTaskService;
    private final KdProductService kdProductService;
    private final KingdeeInventoryService kingdeeInventoryService;
    private final QcRecordMapper qcRecordMapper;
    private final OpenAppService openAppService;

    public BossBoardVO getBossBoard(String channel, String action) {
        return executeWithAudit(channel, action, OpenScope.BOARD_READ, null, boardService::bossBoard);
    }

    public ManagerBoardVO getManagerBoard(String channel, String action) {
        return executeWithAudit(channel, action, OpenScope.BOARD_READ, null, boardService::managerBoard);
    }

    public Map<String, Object> queryTasks(String channel, String action, String keyword, String acceptStatus, Integer limit) {
        int size = normalizeLimit(limit);
        String summary = StrUtil.format("keyword={}, acceptStatus={}, limit={}", keyword, acceptStatus, size);
        return executeWithAudit(channel, action, OpenScope.ORDER_READ, summary, () -> {
            String tenantId = requirePrincipal().getTenantId();
            PageResult<ProductionTaskVO> page = kdMoTaskService.pageTasks(tenantId, 1, size, keyword, acceptStatus, null);
            List<Map<String, Object>> rows = new ArrayList<>();
            for (ProductionTaskVO t : page.getRecords()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("billNo", t.getBillNo());
                row.put("saleOrderNo", t.getSaleOrderNo());
                row.put("productSummary", t.getProductSummary());
                row.put("totalQty", t.getTotalQty());
                row.put("acceptStatus", t.getAcceptStatus());
                row.put("billDate", t.getBillDate());
                row.put("planStartDate", t.getPlanStartDate());
                row.put("planEndDate", t.getPlanEndDate());
                row.put("deptName", t.getDeptName());
                rows.add(row);
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("total", page.getTotal());
            res.put("returnedCount", rows.size());
            res.put("records", rows);
            return res;
        });
    }

    public Map<String, Object> queryProducts(String channel, String action, String keyword, Integer limit) {
        int size = normalizeLimit(limit);
        String summary = StrUtil.format("keyword={}, limit={}", keyword, size);
        return executeWithAudit(channel, action, OpenScope.PRODUCT_READ, summary, () -> {
            String tenantId = requirePrincipal().getTenantId();
            PageResult<MdProduct> page = kdProductService.pageProducts(tenantId, 1, size, keyword, null);
            List<Map<String, Object>> rows = new ArrayList<>();
            for (MdProduct p : page.getRecords()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("number", p.getNumber());
                row.put("name", p.getName());
                row.put("model", p.getModel());
                row.put("parentName", p.getParentName());
                row.put("baseUnitName", p.getBaseUnitName());
                row.put("barcode", p.getBarcode());
                row.put("enable", p.getEnable());
                rows.add(row);
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("total", page.getTotal());
            res.put("returnedCount", rows.size());
            res.put("records", rows);
            return res;
        });
    }

    public Map<String, Object> queryInventory(String channel, String action, String keyword, Integer limit) {
        int size = normalizeLimit(limit);
        String summary = StrUtil.format("keyword={}, limit={}", keyword, size);
        return executeWithAudit(channel, action, OpenScope.INVENTORY_READ, summary, () -> {
            String tenantId = requirePrincipal().getTenantId();
            List<MaterialStockVO> all = kingdeeInventoryService.queryRealtime(tenantId, null, keyword);
            List<MaterialStockVO> sliced = all.size() > size ? all.subList(0, size) : all;
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("total", all.size());
            res.put("returnedCount", sliced.size());
            res.put("records", sliced);
            return res;
        });
    }

    public Map<String, Object> queryQcSummary(String channel, String action, Integer days) {
        int d = (days == null || days <= 0 || days > 90) ? 7 : days;
        String summary = "days=" + d;
        return executeWithAudit(channel, action, OpenScope.QC_READ, summary, () -> {
            String tenantId = requirePrincipal().getTenantId();
            LocalDate since = LocalDate.now().minusDays(d - 1L);
            List<QcRecord> records = qcRecordMapper.selectList(new LambdaQueryWrapper<QcRecord>()
                    .eq(QcRecord::getTenantId, tenantId)
                    .ge(QcRecord::getCreatedTime, since.atStartOfDay())
                    .orderByDesc(QcRecord::getId));
            long total = records.size();
            long pass = records.stream().filter(r -> QcInspectResult.PASS.is(r.getInspectResult())).count();
            long rework = records.stream().filter(r -> QcInspectResult.REWORK.is(r.getInspectResult())).count();
            long scrap = records.stream().filter(r -> QcInspectResult.SCRAP.is(r.getInspectResult())).count();
            long pending = records.stream().filter(r -> r.getInspectResult() == null || QcInspectResult.PENDING.is(r.getInspectResult())).count();

            List<Map<String, Object>> recentIssues = new ArrayList<>();
            for (QcRecord r : records) {
                if (QcInspectResult.REWORK.is(r.getInspectResult()) || QcInspectResult.SCRAP.is(r.getInspectResult())) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("recordNo", r.getRecordNo());
                    item.put("bundleNo", r.getBundleNo());
                    item.put("productName", r.getProductName());
                    item.put("stepName", r.getStepName());
                    item.put("inspectStage", r.getInspectType());
                    item.put("inspectResult", r.getInspectResult());
                    item.put("defectQty", r.getDefectQty());
                    item.put("createdTime", r.getCreatedTime());
                    recentIssues.add(item);
                    if (recentIssues.size() >= 10) {
                        break;
                    }
                }
            }

            long judged = total - pending;
            double passRate = judged == 0 ? 100.0 : Math.round((pass * 1000.0) / judged) / 10.0;

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("days", d);
            res.put("totalCount", total);
            res.put("passCount", pass);
            res.put("reworkCount", rework);
            res.put("scrapCount", scrap);
            res.put("pendingCount", pending);
            res.put("passRatePercent", passRate);
            res.put("recentIssues", recentIssues);
            return res;
        });
    }

    private <T> T executeWithAudit(String channel, String actionName, String requiredScope,
                                   String paramsSummary, Supplier<T> supplier) {
        OpenPrincipal principal = requirePrincipal();
        long start = System.currentTimeMillis();
        try {
            if (!principal.hasScope(requiredScope)) {
                throw new BizException(403, "insufficient_scope: 缺少权限 [" + requiredScope + "]");
            }
            T result = supplier.get();
            openAppService.recordAudit(principal.getTenantId(), principal.getClientId(), channel,
                    actionName, requiredScope, paramsSummary, true,
                    (int) (System.currentTimeMillis() - start), null);
            return result;
        } catch (Exception ex) {
            openAppService.recordAudit(principal.getTenantId(), principal.getClientId(), channel,
                    actionName, requiredScope, paramsSummary, false,
                    (int) (System.currentTimeMillis() - start), ex.getMessage());
            throw ex;
        }
    }

    private OpenPrincipal requirePrincipal() {
        OpenPrincipal principal = OpenContext.get();
        if (principal == null || StrUtil.isBlank(principal.getTenantId())) {
            throw new BizException(401, "未认证的开放接口请求");
        }
        return principal;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return 10;
        }
        return Math.min(limit, MAX_OPEN_LIMIT);
    }
}
