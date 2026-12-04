package com.ybb.mes.tenant.basicdata.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.product.entity.MdCategory;
import com.ybb.mes.common.product.entity.MdProduct;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.basicdata.model.vo.MdProductDetailVO;
import com.ybb.mes.tenant.basicdata.model.vo.ProductSyncResult;
import com.ybb.mes.tenant.support.kingdee.KdProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 金蝶商品档案接口控制器 (租户业务端)
 *
 * <p>MES 侧只读同步金蝶商品，不提供新增、修改、删除与回写能力。
 */
@Tag(name = "租户业务 · 商品物料档案", description = "金蝶商品只读同步、商品类别与辅助属性查询")
@RestController
@RequestMapping("/api/kingdee/product")
@RequiredArgsConstructor
public class KdProductController {

    private final KdProductService kdProductService;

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

    @Operation(summary = "查询本地商品类别列表（分类为空时返回空）")
    @GetMapping("/category/list")
    public R<List<MdCategory>> categoryList(@RequestParam(required = false) String tenantId) {
        return R.ok(kdProductService.listCategories(resolveTenantId(tenantId)));
    }

    @Operation(summary = "分页查询本地商品档案")
    @GetMapping("/local/page")
    public R<PageResult<MdProduct>> localPage(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String categoryKdId
    ) {
        return R.ok(kdProductService.pageProducts(resolveTenantId(tenantId), page, pageSize, search, categoryKdId));
    }

    @Operation(summary = "查询本地商品详情（基础信息 + 辅助属性 + 图片附件）")
    @GetMapping("/local/detail")
    public R<MdProductDetailVO> localDetail(
            @RequestParam(required = false) String tenantId,
            @RequestParam String kdId
    ) {
        return R.ok(kdProductService.getProductDetail(resolveTenantId(tenantId), kdId));
    }

    @Operation(summary = "一键同步金蝶商品档案到本地 MES")
    @PostMapping("/sync")
    public R<ProductSyncResult> sync(@RequestBody(required = false) Map<String, String> body) {
        String tenantId = resolveTenantId(body != null ? body.get("tenantId") : null);
        String mode = body != null ? body.get("mode") : null;
        return R.ok(kdProductService.syncProducts(tenantId, mode));
    }

    @Operation(summary = "查询商品同步状态")
    @GetMapping("/sync-status")
    public R<Map<String, Object>> syncStatus(@RequestParam(required = false) String tenantId) {
        return R.ok(kdProductService.getSyncStatus(resolveTenantId(tenantId)));
    }
}
