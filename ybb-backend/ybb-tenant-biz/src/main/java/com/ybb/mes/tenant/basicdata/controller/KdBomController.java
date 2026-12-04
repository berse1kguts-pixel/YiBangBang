package com.ybb.mes.tenant.basicdata.controller;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryData;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.constant.KdSyncConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.basicdata.model.vo.BomSyncResult;
import com.ybb.mes.tenant.basicdata.model.vo.LocalBomDetailVO;
import com.ybb.mes.tenant.basicdata.model.vo.LocalBomPageRowVO;
import com.ybb.mes.tenant.basicdata.model.vo.MultiLevelBomNodeVO;
import com.ybb.mes.tenant.basicdata.model.vo.RoutingDetailVO;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.tenant.support.kingdee.KdBomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 租户端 BOM 接口控制器 (供前端及外部业务系统调用)
 */
@Tag(name = "租户业务 · BOM 管理", description = "基于金蝶云 SDK 连接器提供 BOM 查询、产品反查与增量同步")
@RestController
@RequestMapping("/api/kingdee/bom")
@RequiredArgsConstructor
public class KdBomController {

    private final KdBomService kdBomService;

    private String resolveTenantId(String tenantId) {
        if (tenantId != null && !tenantId.isBlank()) {
            return tenantId;
        }
        try {
            return AuthContext.tenantId();
        } catch (Exception e) {
            return "1001";
        }
    }

    @Operation(summary = "从金蝶查询 BOM 单列表 (只读)")
    @GetMapping("/list")
    public R<BomListData> getList(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String expireDate,
            @RequestParam(required = false) String enable
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        BomListParams params = BomListParams.builder()
                .page(page)
                .pageSize(pageSize)
                .search(search)
                .beginDate(beginDate)
                .expireDate(expireDate)
                .enable(enable)
                .build();
        return R.ok(kdBomService.getBomList(effectiveTenantId, params));
    }

    @Operation(summary = "从金蝶查询 BOM 单完整详情 (只读)")
    @GetMapping("/detail")
    public R<BomDetailData> getDetail(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String id,
            @RequestParam(required = false) String number
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getBomDetail(effectiveTenantId, id, number));
    }

    @Operation(summary = "按成衣产品反查金蝶关联 BOM")
    @GetMapping("/by-product")
    public R<BomQueryData> queryByProduct(
            @RequestParam(required = false) String tenantId,
            @RequestParam String materialId
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.queryByProduct(effectiveTenantId, materialId));
    }

    @Operation(summary = "一键同步金蝶指定 BOM 到本地 MES")
    @PostMapping("/sync")
    public R<MdBom> syncBom(@RequestBody Map<String, String> body) {
        String effectiveTenantId = resolveTenantId(body != null ? body.get("tenantId") : null);
        String id = body != null ? body.get("id") : null;
        String number = body != null ? body.get("number") : null;
        MdBom bom = kdBomService.syncBomSingle(effectiveTenantId, id, number);
        return R.ok(bom);
    }

    @Operation(summary = "批量同步金蝶 BOM 数据到本地 MES（全量/增量）")
    @PostMapping("/sync-batch")
    public R<BomSyncResult> syncBatch(
            @RequestParam(required = false) String tenantId,
            @RequestBody(required = false) Map<String, String> body
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        String mode = body != null ? body.get("mode") : null;
        return R.ok(kdBomService.syncBomBatch(effectiveTenantId, mode, KdSyncConstants.TRIGGER_MANUAL));
    }

    @Operation(summary = "分页查询本地 MES 已入库的 BOM 清单 (带工艺路线就绪状态)")
    @GetMapping("/local/page")
    public R<PageResult<LocalBomPageRowVO>> getLocalPage(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String search
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getLocalBomPage(effectiveTenantId, page, pageSize, search));
    }

    @Operation(summary = "查询本地 MES BOM 树形结构列表 (成衣 -> 半成品 -> 裁片)")
    @GetMapping("/local/tree")
    public R<java.util.List<LocalBomPageRowVO>> getLocalTree(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String search
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getLocalBomTree(effectiveTenantId, search));
    }

    @Operation(summary = "查询指定成衣款号或 BOM 的多级递归用料树")
    @GetMapping("/local/multi-level")
    public R<MultiLevelBomNodeVO> getMultiLevelTree(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) Long bomId,
            @RequestParam(required = false) String productNumber
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getMultiLevelBomTree(effectiveTenantId, bomId, productNumber));
    }

    @Operation(summary = "获取指定款号或 BOM 下多级打平的候选投料物料清单 (供工艺路线工作室工序投料选择)")
    @GetMapping("/candidate-materials")
    public R<java.util.List<MultiLevelBomNodeVO>> getCandidateMaterials(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) Long bomId,
            @RequestParam(required = false) String productNumber
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getCandidateMaterials(effectiveTenantId, bomId, productNumber));
    }

    @Operation(summary = "查询指定成衣款号的候选工艺路线列表")
    @GetMapping("/routing/list")
    public R<java.util.List<MdRouting>> getRoutingList(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String productNumber
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getRoutingsByProduct(effectiveTenantId, productNumber));
    }

    @Operation(summary = "查询工艺路线及工序步骤明细")
    @GetMapping("/routing/detail")
    public R<RoutingDetailVO> getRoutingDetail(
            @RequestParam(required = false) String tenantId,
            @RequestParam Long routingId
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getRoutingDetail(effectiveTenantId, routingId));
    }

    @Operation(summary = "为 BOM 绑定工艺路线")
    @PostMapping("/routing/bind")
    public R<Void> bindRouting(
            @RequestParam(required = false) String tenantId,
            @RequestBody Map<String, Object> body
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        Long bomId = Long.valueOf(body.get("bomId").toString());
        Long routingId = Long.valueOf(body.get("routingId").toString());
        kdBomService.bindRouting(effectiveTenantId, bomId, routingId);
        return R.ok();
    }

    @Operation(summary = "解除 BOM 的待核验状态，确认原工艺路线继续有效")
    @PostMapping("/routing/confirm-reviewed")
    public R<Void> confirmReviewed(
            @RequestParam(required = false) String tenantId,
            @RequestBody Map<String, Object> body
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        Long bomId = Long.valueOf(body.get("bomId").toString());
        kdBomService.confirmRoutingReviewed(effectiveTenantId, bomId);
        return R.ok();
    }

    @Operation(summary = "快速创建服装标准工序工艺路线 (支持按款号直接新建)")
    @PostMapping("/routing/create-standard")
    public R<MdRouting> createStandardRouting(
            @RequestParam(required = false) String tenantId,
            @RequestBody(required = false) Map<String, String> body
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        String bomIdStr = body != null ? body.get("bomId") : null;
        Long bomId = StrUtil.isNotBlank(bomIdStr) ? Long.valueOf(bomIdStr) : null;
        String productNumber = body != null ? body.get("productNumber") : null;
        String routingName = body != null ? body.get("routingName") : null;
        return R.ok(kdBomService.createStandardRoutingAndBind(effectiveTenantId, bomId, productNumber, routingName));
    }

    @Operation(summary = "查询本地 MES BOM 详情及用料明细分录")
    @GetMapping("/local/detail")
    public R<LocalBomDetailVO> getLocalDetail(
            @RequestParam(required = false) String tenantId,
            @RequestParam Long id
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        return R.ok(kdBomService.getLocalBomDetail(effectiveTenantId, id));
    }

    @Operation(summary = "删除本地 MES 的 BOM 记录")
    @DeleteMapping("/local/{id}")
    public R<Void> deleteLocal(
            @RequestParam(required = false) String tenantId,
            @PathVariable Long id
    ) {
        String effectiveTenantId = resolveTenantId(tenantId);
        kdBomService.deleteLocalBom(effectiveTenantId, id);
        return R.ok();
    }
}
