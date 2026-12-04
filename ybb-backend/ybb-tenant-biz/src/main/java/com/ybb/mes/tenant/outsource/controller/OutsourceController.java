package com.ybb.mes.tenant.outsource.controller;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.outsource.model.dto.OutsourceCreateDTO;
import com.ybb.mes.tenant.outsource.model.dto.OutsourceReturnDTO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceBoardVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceCreateResultVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceOrderDetailVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceOrderVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceReturnVO;
import com.ybb.mes.tenant.outsource.service.OutsourceService;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "企业端 - 委外加工")
@RestController
@RequestMapping("/api/tenant/outsource")
@RequiredArgsConstructor
public class OutsourceController {

    private final OutsourceService outsourceService;

    // -------------------- 委外单 --------------------

    @Operation(summary = "委外单分页（status 支持逗号分隔多状态）")
    @GetMapping("/orders")
    public R<PageResult<OutsourceOrderVO>> pageOrders(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Long factoryId,
                                                      @RequestParam(required = false) String status) {
        return R.ok(outsourceService.pageOrders(page, size, keyword, factoryId, status));
    }

    @Operation(summary = "委外单详情（单头 + 扎包明细 + 回收单）")
    @GetMapping("/orders/{id}")
    public R<OutsourceOrderDetailVO> orderDetail(@PathVariable Long id) {
        return R.ok(outsourceService.orderDetail(id));
    }

    @Operation(summary = "新增委外单（草稿）")
    @PostMapping("/orders")
    public R<OutsourceCreateResultVO> createOrder(@Valid @RequestBody OutsourceCreateDTO dto) {
        return R.ok(outsourceService.createOrder(dto));
    }

    @Operation(summary = "编辑委外单（仅待发出）")
    @PutMapping("/orders/{id}")
    public R<Void> updateOrder(@PathVariable Long id, @Valid @RequestBody OutsourceCreateDTO dto) {
        outsourceService.updateOrder(id, dto);
        return R.ok();
    }

    @Operation(summary = "删除委外单（级联清理回收单并恢复扎包）")
    @DeleteMapping("/orders/{id}")
    public R<Void> deleteOrder(@PathVariable Long id) {
        outsourceService.deleteOrder(id);
        return R.ok();
    }

    @Operation(summary = "发出委外单（DRAFT → OUTSOURCING）")
    @PostMapping("/orders/{id}/send")
    public R<Void> sendOrder(@PathVariable Long id) {
        outsourceService.sendOrder(id);
        return R.ok();
    }

    @Operation(summary = "取消委外单（仅未回收的委外中）")
    @PostMapping("/orders/{id}/cancel")
    public R<Void> cancelOrder(@PathVariable Long id) {
        outsourceService.cancelOrder(id);
        return R.ok();
    }

    @Operation(summary = "返工再发出（REWORK → 已发出）")
    @PostMapping("/orders/{id}/resend")
    public R<Void> resendOrder(@PathVariable Long id) {
        outsourceService.resendOrder(id);
        return R.ok();
    }

    @Operation(summary = "结束委外（返工转内部处理）")
    @PostMapping("/orders/{id}/close")
    public R<Void> closeOrder(@PathVariable Long id) {
        outsourceService.closeOrder(id);
        return R.ok();
    }

    @Operation(summary = "可选扎包（新增/编辑委外单）")
    @GetMapping("/bundles")
    public R<PageResult<CutBundle>> availableBundles(@RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) Long orderId) {
        return R.ok(outsourceService.availableBundles(page, size, keyword, orderId));
    }

    // -------------------- 委外回收 --------------------

    @Operation(summary = "委外回收登记（按回收单，整扎回收，支持部分回收）")
    @PostMapping("/returns")
    public R<OutsourceReturnVO> createReturn(@Valid @RequestBody OutsourceReturnDTO dto) {
        return R.ok(outsourceService.createReturn(dto));
    }

    @Operation(summary = "委外回收单分页")
    @GetMapping("/returns")
    public R<PageResult<OutsourceReturnVO>> pageReturns(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long factoryId,
                                                        @RequestParam(required = false) String status) {
        return R.ok(outsourceService.pageReturns(page, size, keyword, factoryId, status));
    }

    @Operation(summary = "委外回收单详情（含明细）")
    @GetMapping("/returns/{id}")
    public R<OutsourceReturnVO> returnDetail(@PathVariable Long id) {
        return R.ok(outsourceService.returnDetail(id));
    }

    @Operation(summary = "删除委外回收单（回滚回收明细及扎包状态）")
    @DeleteMapping("/returns/{id}")
    public R<Void> deleteReturn(@PathVariable Long id) {
        outsourceService.deleteReturn(id);
        return R.ok();
    }

    // -------------------- 看板 --------------------

    @Operation(summary = "委外看板（按工厂+商品汇总）")
    @GetMapping("/board")
    public R<List<OutsourceBoardVO>> board() {
        return R.ok(outsourceService.board());
    }
}
