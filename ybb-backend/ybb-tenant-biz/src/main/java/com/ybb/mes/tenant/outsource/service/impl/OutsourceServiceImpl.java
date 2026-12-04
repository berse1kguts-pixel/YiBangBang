package com.ybb.mes.tenant.outsource.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.FlowAction;
import com.ybb.mes.common.enums.BundleStatus;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.basicdata.mapper.FactoryMapper;
import com.ybb.mes.tenant.basicdata.model.entity.Factory;
import com.ybb.mes.tenant.outsource.mapper.OutsourceDispatchMapper;
import com.ybb.mes.tenant.outsource.mapper.OutsourceOrderMapper;
import com.ybb.mes.tenant.outsource.mapper.OutsourceReturnItemMapper;
import com.ybb.mes.tenant.outsource.mapper.OutsourceReturnMapper;
import com.ybb.mes.tenant.outsource.model.dto.OutsourceCreateDTO;
import com.ybb.mes.tenant.outsource.model.dto.OutsourceReturnDTO;
import com.ybb.mes.tenant.outsource.model.entity.OutsourceDispatch;
import com.ybb.mes.tenant.outsource.model.entity.OutsourceOrder;
import com.ybb.mes.tenant.outsource.model.entity.OutsourceReturn;
import com.ybb.mes.tenant.outsource.model.entity.OutsourceReturnItem;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceBoardVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceCreateResultVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceOrderDetailVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceOrderVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceReturnVO;
import com.ybb.mes.tenant.outsource.service.OutsourceService;
import com.ybb.mes.tenant.production.mapper.CutBundleFlowMapper;
import com.ybb.mes.tenant.production.mapper.CutBundleMapper;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.entity.CutBundleFlow;
import com.ybb.mes.tenant.quality.mapper.QcRecordMapper;
import com.ybb.mes.tenant.system.service.CodeSequenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外加工服务实现：委外单头 + 扎包明细 + 回收单 + 回收明细。
 */
@Service
@RequiredArgsConstructor
public class OutsourceServiceImpl implements OutsourceService {

    private static final String ORDER_PREFIX = "WJ";
    private static final String RETURN_PREFIX = "HS";

    private static final String OS_DRAFT = "DRAFT";
    private static final String OS_OUTSOURCING = "OUTSOURCING";
    private static final String OS_PARTIAL_RETURNED = "PARTIAL_RETURNED";
    private static final String OS_RETURNED = "RETURNED";
    private static final String OS_INSPECTED = "INSPECTED";
    private static final String OS_REWORK = "REWORK";
    private static final String OS_SCRAPPED = "SCRAPPED";
    private static final String OS_CLOSED = "CLOSED";
    private static final String OS_CANCELLED = "CANCELLED";

    private static final String IT_DRAFT = "DRAFT";
    private static final String IT_SENT = "SENT";
    private static final String IT_PARTIAL_RETURNED = "PARTIAL_RETURNED";
    private static final String IT_RETURNED = "RETURNED";
    private static final String IT_INSPECTED = "INSPECTED";
    private static final String IT_REWORK = "REWORK";
    private static final String IT_SCRAPPED = "SCRAPPED";
    private static final String IT_CLOSED = "CLOSED";
    private static final String IT_CANCELLED = "CANCELLED";

    private static final String RT_REGISTERED = "REGISTERED";

    /** 占用扎包的明细状态：这些状态下的扎不能再进别的委外单 */
    private static final List<String> ACTIVE_ITEM_STATUSES = List.of(
            IT_DRAFT, IT_SENT, IT_PARTIAL_RETURNED, IT_RETURNED, IT_REWORK);

    private final OutsourceOrderMapper orderMapper;
    private final OutsourceDispatchMapper dispatchMapper;
    private final OutsourceReturnMapper returnMapper;
    private final OutsourceReturnItemMapper returnItemMapper;
    private final CutBundleMapper bundleMapper;
    private final CutBundleFlowMapper flowMapper;
    private final FactoryMapper factoryMapper;
    private final QcRecordMapper qcRecordMapper;
    private final CodeSequenceService codeSequenceService;

    // ==================== 委外单 ====================

    @Override
    public PageResult<OutsourceOrderVO> pageOrders(long page, long size, String keyword, Long factoryId, String status) {
        String tenantId = AuthContext.tenantId();
        List<String> statusList = StrUtil.isBlank(status)
                ? List.of()
                : StrUtil.split(status, ',', true, true);
        IPage<OutsourceOrder> p = orderMapper.selectPage(new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<OutsourceOrder>lambdaQuery()
                        .eq(OutsourceOrder::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(OutsourceOrder::getOrderNo, keyword)
                                .or().like(OutsourceOrder::getFactoryName, keyword)
                                .or().like(OutsourceOrder::getProcessName, keyword))
                        .eq(factoryId != null, OutsourceOrder::getFactoryId, factoryId)
                        .in(!statusList.isEmpty(), OutsourceOrder::getStatus, statusList)
                        .orderByDesc(OutsourceOrder::getId));

        List<OutsourceOrder> records = p.getRecords();
        Map<Long, int[]> counts = countItems(tenantId, records.stream().map(OutsourceOrder::getId).collect(Collectors.toList()));
        List<OutsourceOrderVO> rows = records.stream()
                .map(o -> buildOrderVO(o, counts.getOrDefault(o.getId(), new int[]{0, 0})))
                .collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public OutsourceOrderDetailVO orderDetail(Long orderId) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId())
                .orderByAsc(OutsourceDispatch::getId));
        List<OutsourceReturn> returns = returnMapper.selectList(Wrappers.<OutsourceReturn>lambdaQuery()
                .eq(OutsourceReturn::getTenantId, tenantId)
                .eq(OutsourceReturn::getOrderId, order.getId())
                .orderByDesc(OutsourceReturn::getId));
        Map<Long, Integer> returnCounts = countReturnItems(tenantId,
                returns.stream().map(OutsourceReturn::getId).collect(Collectors.toList()));

        OutsourceOrderDetailVO vo = new OutsourceOrderDetailVO();
        vo.setOrder(buildOrderVO(order, new int[]{items.size(), countReturnedBundles(items)}));
        vo.setItems(items);
        vo.setReturns(returns.stream()
                .map(r -> buildReturnVO(r, returnCounts.getOrDefault(r.getId(), 0), null))
                .collect(Collectors.toList()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OutsourceCreateResultVO createOrder(OutsourceCreateDTO dto) {
        String tenantId = AuthContext.tenantId();
        Factory factory = requireFactory(tenantId, dto.getFactoryId());

        OutsourceCreateResultVO result = new OutsourceCreateResultVO();
        List<Long> bundleIds = normalizeIds(dto.getBundleIds());
        if (bundleIds.isEmpty()) {
            throw new BizException("至少选择一扎");
        }
        Map<Long, CutBundle> bundleMap = loadBundles(tenantId, bundleIds);
        Set<Long> locked = lockedBundleIds(tenantId, bundleIds);

        List<CutBundle> valid = new ArrayList<>();
        for (Long bundleId : bundleIds) {
            CutBundle bundle = bundleMap.get(bundleId);
            if (bundle == null) {
                result.addSkipped(bundleId, null, "扎包不存在");
                continue;
            }
            if (locked.contains(bundleId)) {
                result.addSkipped(bundleId, bundle.getBundleNo(), "已存在未完成的委外单");
                continue;
            }
            if (!canSend(bundle)) {
                result.addSkipped(bundleId, bundle.getBundleNo(), "当前状态不能发外协（" + bundle.getStatus() + "）");
                continue;
            }
            valid.add(bundle);
        }
        if (valid.isEmpty()) {
            return result;
        }

        OutsourceOrder order = new OutsourceOrder();
        order.setTenantId(tenantId);
        order.setOrderNo(codeSequenceService.nextDateCode(tenantId, "OUTSOURCE_ORDER", ORDER_PREFIX, "yyyyMMdd", 3));
        fillOrder(order, dto, factory);
        order.setStatus(OS_DRAFT);
        order.setTotalQty(sumQty(valid));
        order.setReturnedQty(BigDecimal.ZERO);
        order.setInspectedQty(BigDecimal.ZERO);
        order.setCreatedBy(currentUserName());
        orderMapper.insert(order);

        int seq = 0;
        for (CutBundle bundle : valid) {
            seq++;
            dispatchMapper.insert(buildItem(tenantId, order, bundle, seq));
            result.setCreated(result.getCreated() + 1);
        }
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrder(Long orderId, OutsourceCreateDTO dto) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        if (!OS_DRAFT.equals(order.getStatus())) {
            throw new BizException("只有待发出的委外单可以编辑");
        }
        Factory factory = requireFactory(tenantId, dto.getFactoryId());

        // 先清掉本单旧明细，再校验新扎是否被其它委外单占用
        dispatchMapper.delete(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId()));

        List<Long> bundleIds = normalizeIds(dto.getBundleIds());
        if (bundleIds.isEmpty()) {
            throw new BizException("至少选择一扎");
        }
        Map<Long, CutBundle> bundleMap = loadBundles(tenantId, bundleIds);
        Set<Long> locked = lockedBundleIds(tenantId, bundleIds);
        List<CutBundle> valid = new ArrayList<>();
        for (Long bundleId : bundleIds) {
            CutBundle bundle = bundleMap.get(bundleId);
            if (bundle == null) {
                throw new BizException("扎包不存在：" + bundleId);
            }
            if (locked.contains(bundleId)) {
                throw new BizException("扎包 " + bundle.getBundleNo() + " 已存在未完成的委外单");
            }
            if (!canSend(bundle)) {
                throw new BizException("扎包 " + bundle.getBundleNo() + " 当前状态不能发外协（" + bundle.getStatus() + "）");
            }
            valid.add(bundle);
        }

        fillOrder(order, dto, factory);
        order.setTotalQty(sumQty(valid));
        orderMapper.updateById(order);

        int seq = 0;
        for (CutBundle bundle : valid) {
            seq++;
            dispatchMapper.insert(buildItem(tenantId, order, bundle, seq));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long orderId) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        if (!OS_DRAFT.equals(order.getStatus()) && !OS_CANCELLED.equals(order.getStatus())) {
            throw new BizException("只有待发出或已取消的委外单可以删除，请先取消后再删除");
        }

        // 级联删除该委外单下的回收单（回滚回收明细、质检及扎包状态）
        List<OutsourceReturn> returns = returnMapper.selectList(Wrappers.<OutsourceReturn>lambdaQuery()
                .eq(OutsourceReturn::getTenantId, tenantId)
                .eq(OutsourceReturn::getOrderId, order.getId()));
        for (OutsourceReturn ret : returns) {
            deleteReturnInternal(tenantId, ret);
        }

        // 恢复扎包状态（含已报废扎包），并回退发外协流水（最新动作回到发出前）
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId()));
        for (OutsourceDispatch item : items) {
            forceRestoreBundleStatus(tenantId, item);
        }
        rollbackOutsourceSendFlow(tenantId, order.getOrderNo(), items.stream()
                .map(OutsourceDispatch::getBundleId).filter(java.util.Objects::nonNull).collect(Collectors.toList()));

        dispatchMapper.delete(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId()));
        orderMapper.deleteById(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendOrder(Long orderId) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        if (!OS_DRAFT.equals(order.getStatus())) {
            throw new BizException("只有待发出的委外单可以发出");
        }
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId())
                .orderByAsc(OutsourceDispatch::getId));
        if (items.isEmpty()) {
            throw new BizException("委外单没有扎包明细，不能发出");
        }

        // 发出前统一校验，避免部分扎状态已变化导致半单发出
        Map<Long, CutBundle> bundles = new HashMap<>();
        for (OutsourceDispatch item : items) {
            CutBundle bundle = findBundle(tenantId, item.getBundleId());
            if (bundle == null) {
                throw new BizException("扎包 " + item.getBundleNo() + " 不存在，不能发出");
            }
            if (!canSend(bundle)) {
                throw new BizException("扎包 " + bundle.getBundleNo() + " 当前状态不能发外协（" + bundle.getStatus() + "）");
            }
            bundles.put(bundle.getId(), bundle);
        }

        LocalDateTime now = LocalDateTime.now();
        order.setStatus(OS_OUTSOURCING);
        order.setSendTime(now);
        order.setSendBy(currentUserName());
        orderMapper.updateById(order);

        for (OutsourceDispatch item : items) {
            CutBundle bundle = bundles.get(item.getBundleId());
            item.setStatus(IT_SENT);
            item.setSendTime(now);
            item.setExpectReturnTime(order.getExpectReturnTime());
            dispatchMapper.updateById(item);

            bundleMapper.update(null, Wrappers.<CutBundle>lambdaUpdate()
                    .eq(CutBundle::getId, bundle.getId())
                    .eq(CutBundle::getTenantId, tenantId)
                    .set(CutBundle::getStatus, BundleStatus.OUTSOURCE.code()));
            appendFlow(tenantId, bundle, FlowAction.OUTSOURCE_SEND, item.getQty(),
                    "发外协：" + order.getOrderNo() + " / " + order.getFactoryName());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        if (!OS_OUTSOURCING.equals(order.getStatus())) {
            throw new BizException("只有未回收的委外中单据可以取消");
        }
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId()));

        for (OutsourceDispatch item : items) {
            restoreBundleStatus(tenantId, item);
            item.setStatus(IT_CANCELLED);
            dispatchMapper.updateById(item);
        }
        rollbackOutsourceSendFlow(tenantId, order.getOrderNo(), items.stream()
                .map(OutsourceDispatch::getBundleId).filter(java.util.Objects::nonNull).collect(Collectors.toList()));
        order.setStatus(OS_CANCELLED);
        orderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resendOrder(Long orderId) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        if (!OS_REWORK.equals(order.getStatus())) {
            throw new BizException("只有返工中的委外单可以再发出");
        }
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId())
                .orderByAsc(OutsourceDispatch::getId));

        LocalDateTime now = LocalDateTime.now();
        boolean any = false;
        for (OutsourceDispatch item : items) {
            if (!IT_REWORK.equals(item.getStatus())) {
                continue;
            }
            item.setStatus(IT_SENT);
            item.setReturnedQty(BigDecimal.ZERO);
            item.setSendTime(now);
            dispatchMapper.updateById(item);

            CutBundle bundle = findBundle(tenantId, item.getBundleId());
            if (bundle != null) {
                bundleMapper.update(null, Wrappers.<CutBundle>lambdaUpdate()
                        .eq(CutBundle::getId, bundle.getId())
                        .eq(CutBundle::getTenantId, tenantId)
                        .set(CutBundle::getStatus, BundleStatus.OUTSOURCE.code()));
                appendFlow(tenantId, bundle, FlowAction.OUTSOURCE_RESEND, item.getQty(),
                        "返工再发出：" + order.getOrderNo() + " / " + order.getFactoryName());
            }
            any = true;
        }
        if (!any) {
            throw new BizException("没有可再发出的返工扎");
        }
        order.setSendTime(now);
        order.setSendBy(currentUserName());
        recalcOrderStatus(tenantId, order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeOrder(Long orderId) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, orderId);
        if (!OS_REWORK.equals(order.getStatus())) {
            throw new BizException("只有返工中的委外单可以结束");
        }
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId()));

        for (OutsourceDispatch item : items) {
            if (!IT_REWORK.equals(item.getStatus())) {
                continue;
            }
            restoreBundleStatus(tenantId, item);
            item.setStatus(IT_CLOSED);
            dispatchMapper.updateById(item);
            CutBundle bundle = findBundle(tenantId, item.getBundleId());
            if (bundle != null) {
                appendFlow(tenantId, bundle, FlowAction.OUTSOURCE_CLOSE, item.getQty(), "结束委外（返工转内部处理）：" + order.getOrderNo());
            }
        }
        order.setStatus(OS_CLOSED);
        orderMapper.updateById(order);
    }

    // ==================== 可选扎包 ====================

    @Override
    public PageResult<CutBundle> availableBundles(long page, long size, String keyword, Long excludeOrderId) {
        String tenantId = AuthContext.tenantId();
        List<Long> lockedBundleIds = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                        .select(OutsourceDispatch::getBundleId)
                        .eq(OutsourceDispatch::getTenantId, tenantId)
                        .in(OutsourceDispatch::getStatus, ACTIVE_ITEM_STATUSES)
                        .and(excludeOrderId != null, w -> w.isNull(OutsourceDispatch::getOrderId)
                                .or().ne(OutsourceDispatch::getOrderId, excludeOrderId)))
                .stream()
                .map(OutsourceDispatch::getBundleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        IPage<CutBundle> p = bundleMapper.selectPage(new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .in(CutBundle::getStatus,
                                BundleStatus.WAIT_ISSUE.code(), BundleStatus.ISSUED.code(), BundleStatus.IN_PROGRESS.code())
                        .notIn(!lockedBundleIds.isEmpty(), CutBundle::getId, lockedBundleIds)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(CutBundle::getBundleNo, keyword)
                                .or().like(CutBundle::getProductNumber, keyword)
                                .or().like(CutBundle::getProductName, keyword))
                        .orderByAsc(CutBundle::getId));
        return PageResult.of(p);
    }

    // ==================== 委外回收 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OutsourceReturnVO createReturn(OutsourceReturnDTO dto) {
        String tenantId = AuthContext.tenantId();
        OutsourceOrder order = requireOrder(tenantId, dto.getOrderId());
        if (OS_DRAFT.equals(order.getStatus())
                || OS_CANCELLED.equals(order.getStatus())
                || OS_CLOSED.equals(order.getStatus())) {
            throw new BizException("当前委外单状态不能回收（" + order.getStatus() + "）");
        }
        List<Long> dispatchIds = normalizeIds(dto.getDispatchIds());
        if (dispatchIds.isEmpty()) {
            throw new BizException("请选择本次回收的扎");
        }
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId())
                .in(OutsourceDispatch::getId, dispatchIds)
                .orderByAsc(OutsourceDispatch::getId));
        if (items.size() != dispatchIds.size()) {
            throw new BizException("存在不属于该委外单的扎，不能回收");
        }

        LocalDateTime returnTime = dto.getReturnTime() == null ? LocalDateTime.now() : dto.getReturnTime();
        BigDecimal totalQty = BigDecimal.ZERO;
        for (OutsourceDispatch item : items) {
            if (!IT_SENT.equals(item.getStatus())) {
                throw new BizException("扎包 " + item.getBundleNo() + " 已回收或不可回收");
            }
            BigDecimal outstanding = nvl(item.getQty()).subtract(nvl(item.getReturnedQty()));
            if (outstanding.signum() <= 0) {
                throw new BizException("扎包 " + item.getBundleNo() + " 已全部回收");
            }
            totalQty = totalQty.add(outstanding);
        }

        OutsourceReturn ret = new OutsourceReturn();
        ret.setTenantId(tenantId);
        ret.setReturnNo(codeSequenceService.nextDateCode(tenantId, "OUTSOURCE_RETURN", RETURN_PREFIX, "yyyyMMdd", 3));
        ret.setOrderId(order.getId());
        ret.setOrderNo(order.getOrderNo());
        ret.setFactoryId(order.getFactoryId());
        ret.setFactoryName(order.getFactoryName());
        ret.setReturnTime(returnTime);
        ret.setReturnBy(currentUserName());
        ret.setStatus(RT_REGISTERED);
        ret.setTotalQty(totalQty);
        ret.setInspectedQty(BigDecimal.ZERO);
        ret.setRemark(dto.getRemark());
        ret.setCreatedBy(currentUserName());
        returnMapper.insert(ret);

        List<OutsourceReturnItem> returnItems = new ArrayList<>();
        for (OutsourceDispatch item : items) {
            BigDecimal outstanding = nvl(item.getQty()).subtract(nvl(item.getReturnedQty()));

            OutsourceReturnItem ri = new OutsourceReturnItem();
            ri.setTenantId(tenantId);
            ri.setReturnId(ret.getId());
            ri.setDispatchId(item.getId());
            ri.setBundleId(item.getBundleId());
            ri.setBundleNo(item.getBundleNo());
            ri.setProductNumber(item.getProductNumber());
            ri.setProductName(item.getProductName());
            ri.setColorName(item.getColorName());
            ri.setSizeCode(item.getSizeCode());
            ri.setReturnQty(outstanding);
            ri.setDefectQty(0);
            returnItemMapper.insert(ri);
            returnItems.add(ri);

            item.setReturnedQty(nvl(item.getReturnedQty()).add(outstanding));
            item.setReturnQty(outstanding);
            item.setActualReturnTime(returnTime);
            item.setStatus(IT_RETURNED);
            dispatchMapper.updateById(item);

            // 回收即恢复扎包，直接进入后续流转（不再等质检）
            restoreBundleStatus(tenantId, item);
            CutBundle bundle = findBundle(tenantId, item.getBundleId());
            if (bundle != null) {
                appendFlow(tenantId, bundle, FlowAction.OUTSOURCE_RETURN, outstanding,
                        "委外回收：" + ret.getReturnNo());
            }
        }

        order.setLastReturnTime(returnTime);
        recalcOrderStatus(tenantId, order);
        return buildReturnVO(ret, returnItems.size(), returnItems);
    }

    @Override
    public PageResult<OutsourceReturnVO> pageReturns(long page, long size, String keyword, Long factoryId, String status) {
        String tenantId = AuthContext.tenantId();
        List<String> statusList = StrUtil.isBlank(status)
                ? List.of()
                : StrUtil.split(status, ',', true, true);
        IPage<OutsourceReturn> p = returnMapper.selectPage(new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<OutsourceReturn>lambdaQuery()
                        .eq(OutsourceReturn::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(OutsourceReturn::getReturnNo, keyword)
                                .or().like(OutsourceReturn::getOrderNo, keyword)
                                .or().like(OutsourceReturn::getFactoryName, keyword))
                        .eq(factoryId != null, OutsourceReturn::getFactoryId, factoryId)
                        .in(!statusList.isEmpty(), OutsourceReturn::getStatus, statusList)
                        .orderByDesc(OutsourceReturn::getId));
        Map<Long, Integer> counts = countReturnItems(tenantId,
                p.getRecords().stream().map(OutsourceReturn::getId).collect(Collectors.toList()));
        List<OutsourceReturnVO> rows = p.getRecords().stream()
                .map(r -> buildReturnVO(r, counts.getOrDefault(r.getId(), 0), null))
                .collect(Collectors.toList());
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public OutsourceReturnVO returnDetail(Long returnId) {
        String tenantId = AuthContext.tenantId();
        OutsourceReturn ret = requireReturn(tenantId, returnId);
        List<OutsourceReturnItem> items = returnItemMapper.selectList(Wrappers.<OutsourceReturnItem>lambdaQuery()
                .eq(OutsourceReturnItem::getTenantId, tenantId)
                .eq(OutsourceReturnItem::getReturnId, ret.getId())
                .orderByAsc(OutsourceReturnItem::getId));
        return buildReturnVO(ret, items.size(), items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteReturn(Long returnId) {
        String tenantId = AuthContext.tenantId();
        OutsourceReturn ret = requireReturn(tenantId, returnId);
        deleteReturnInternal(tenantId, ret);

        OutsourceOrder order = orderMapper.selectOne(Wrappers.<OutsourceOrder>lambdaQuery()
                .eq(OutsourceOrder::getId, ret.getOrderId())
                .eq(OutsourceOrder::getTenantId, tenantId));
        if (order == null) {
            return;
        }
        OutsourceReturn latest = returnMapper.selectOne(Wrappers.<OutsourceReturn>lambdaQuery()
                .eq(OutsourceReturn::getTenantId, tenantId)
                .eq(OutsourceReturn::getOrderId, order.getId())
                .orderByDesc(OutsourceReturn::getReturnTime)
                .last("LIMIT 1"));
        order.setLastReturnTime(latest == null ? null : latest.getReturnTime());
        recalcOrderStatus(tenantId, order);
    }

    /** 删除回收单并回滚明细/质检/扎包，不重算委外单状态（由调用方决定） */
    private void deleteReturnInternal(String tenantId, OutsourceReturn ret) {
        List<OutsourceReturnItem> returnItems = returnItemMapper.selectList(Wrappers.<OutsourceReturnItem>lambdaQuery()
                .eq(OutsourceReturnItem::getTenantId, tenantId)
                .eq(OutsourceReturnItem::getReturnId, ret.getId())
                .orderByAsc(OutsourceReturnItem::getId));

        for (OutsourceReturnItem ri : returnItems) {
            OutsourceDispatch item = dispatchMapper.selectOne(Wrappers.<OutsourceDispatch>lambdaQuery()
                    .eq(OutsourceDispatch::getId, ri.getDispatchId())
                    .eq(OutsourceDispatch::getTenantId, tenantId));
            if (item == null) {
                continue;
            }
            if (ri.getQcRecordId() != null) {
                qcRecordMapper.deleteById(ri.getQcRecordId());
            }
            // 未质检的扎包仍停在外协中，删除回收单后需一并恢复
            forceRestoreBundleStatus(tenantId, item);
            BigDecimal remain = nvl(item.getReturnedQty()).subtract(nvl(ri.getReturnQty()));
            item.setReturnedQty(remain.signum() < 0 ? BigDecimal.ZERO : remain);
            item.setReturnQty(null);
            item.setActualReturnTime(null);
            item.setQcRecordId(null);
            item.setQcResult(null);
            item.setStatus(IT_SENT);
            dispatchMapper.updateById(item);
        }

        returnItemMapper.delete(Wrappers.<OutsourceReturnItem>lambdaQuery()
                .eq(OutsourceReturnItem::getTenantId, tenantId)
                .eq(OutsourceReturnItem::getReturnId, ret.getId()));
        returnMapper.deleteById(ret.getId());
    }

    // ==================== 在途看板 ====================

    @Override
    public List<OutsourceBoardVO> board() {
        String tenantId = AuthContext.tenantId();
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .in(OutsourceDispatch::getStatus, IT_SENT, IT_RETURNED, IT_REWORK)
                .orderByAsc(OutsourceDispatch::getFactoryId, OutsourceDispatch::getProductNumber));

        LocalDate today = LocalDate.now();
        Map<String, OutsourceBoardVO> grouped = new LinkedHashMap<>();
        for (OutsourceDispatch item : items) {
            String key = item.getFactoryId() + "|" + StrUtil.blankToDefault(item.getProductNumber(), "");
            OutsourceBoardVO vo = grouped.computeIfAbsent(key, k -> {
                OutsourceBoardVO v = new OutsourceBoardVO();
                v.setFactoryId(item.getFactoryId());
                v.setFactoryName(item.getFactoryName());
                v.setProductNumber(item.getProductNumber());
                v.setProductName(item.getProductName());
                v.setQty(BigDecimal.ZERO);
                v.setBundleCount(0);
                v.setReturnedCount(0);
                v.setReworkCount(0);
                v.setOverdueCount(0);
                return v;
            });
            if (IT_RETURNED.equals(item.getStatus())) {
                vo.setReturnedCount(vo.getReturnedCount() + 1);
            } else if (IT_REWORK.equals(item.getStatus())) {
                vo.setReworkCount(vo.getReworkCount() + 1);
            } else if (IT_SENT.equals(item.getStatus())) {
                // 在途口径只统计「已发出未回厂」，与在途件数保持同一批数据
                vo.setBundleCount(vo.getBundleCount() + 1);
                vo.setQty(vo.getQty().add(nvl(item.getQty()).subtract(nvl(item.getReturnedQty()))));
                if (item.getExpectReturnTime() != null && item.getExpectReturnTime().isBefore(today)) {
                    vo.setOverdueCount(vo.getOverdueCount() + 1);
                }
            }
        }
        return new ArrayList<>(grouped.values());
    }

    // ==================== 内部方法 ====================

    private void fillOrder(OutsourceOrder order, OutsourceCreateDTO dto, Factory factory) {
        order.setFactoryId(factory.getId());
        order.setFactoryName(factory.getFactoryName());
        order.setOutsourceType(StrUtil.blankToDefault(dto.getOutsourceType(), "OTHER"));
        order.setProcessName(dto.getProcessName());
        order.setProcessRequire(dto.getProcessRequire());
        order.setContactPerson(StrUtil.blankToDefault(dto.getContactPerson(), factory.getContactPerson()));
        order.setContactPhone(StrUtil.blankToDefault(dto.getContactPhone(), factory.getContactPhone()));
        order.setPriority(StrUtil.blankToDefault(dto.getPriority(), "NORMAL"));
        order.setExpectReturnTime(dto.getExpectReturnTime());
        order.setRemark(dto.getRemark());
    }

    private OutsourceDispatch buildItem(String tenantId, OutsourceOrder order, CutBundle bundle, int seq) {
        OutsourceDispatch row = new OutsourceDispatch();
        row.setTenantId(tenantId);
        row.setOrderId(order.getId());
        row.setDispatchNo(order.getOrderNo() + "-" + String.format("%02d", seq));
        row.setBundleId(bundle.getId());
        row.setBundleNo(bundle.getBundleNo());
        row.setFactoryId(order.getFactoryId());
        row.setFactoryName(order.getFactoryName());
        row.setOutsourceType(order.getOutsourceType());
        row.setProcessName(order.getProcessName());
        row.setProcessRequire(order.getProcessRequire());
        row.setContactPerson(order.getContactPerson());
        row.setContactPhone(order.getContactPhone());
        row.setPriority(order.getPriority());
        row.setProductNumber(bundle.getProductNumber());
        row.setProductName(bundle.getProductName());
        row.setColorName(bundle.getColorName());
        row.setSizeCode(bundle.getSizeCode());
        row.setQty(nvl(bundle.getQty()));
        row.setReturnedQty(BigDecimal.ZERO);
        row.setExpectReturnTime(order.getExpectReturnTime());
        row.setStatus(IT_DRAFT);
        row.setPrevStatus(bundle.getStatus());
        row.setKdSyncStatus("NONE");
        row.setCreatedBy(currentUserName());
        return row;
    }

    private void recalcOrderStatus(String tenantId, OutsourceOrder order) {
        if (order == null || OS_DRAFT.equals(order.getStatus())
                || OS_CANCELLED.equals(order.getStatus()) || OS_CLOSED.equals(order.getStatus())) {
            return;
        }
        List<OutsourceDispatch> items = dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                .eq(OutsourceDispatch::getTenantId, tenantId)
                .eq(OutsourceDispatch::getOrderId, order.getId()));
        if (items.isEmpty()) {
            return;
        }
        BigDecimal returnedQty = BigDecimal.ZERO;
        BigDecimal inspectedQty = BigDecimal.ZERO;
        boolean anyRework = false;
        boolean allQc = true;
        boolean allScrap = true;
        boolean allReturned = true;
        boolean anyReturned = false;
        for (OutsourceDispatch item : items) {
            BigDecimal qty = nvl(item.getQty());
            BigDecimal returned = nvl(item.getReturnedQty());
            returnedQty = returnedQty.add(returned);
            if (IT_INSPECTED.equals(item.getStatus()) || IT_SCRAPPED.equals(item.getStatus())) {
                inspectedQty = inspectedQty.add(qty);
            } else {
                allQc = false;
            }
            if (!IT_SCRAPPED.equals(item.getStatus())) {
                allScrap = false;
            }
            if (IT_REWORK.equals(item.getStatus())) {
                anyRework = true;
            }
            if (returned.compareTo(qty) < 0 || qty.signum() <= 0) {
                allReturned = false;
            }
            if (returned.signum() > 0) {
                anyReturned = true;
            }
        }

        String status;
        if (anyRework) {
            status = OS_REWORK;
        } else if (allQc) {
            status = allScrap ? OS_SCRAPPED : OS_INSPECTED;
        } else if (allReturned) {
            status = OS_RETURNED;
        } else if (anyReturned) {
            status = OS_PARTIAL_RETURNED;
        } else {
            status = OS_OUTSOURCING;
        }
        String qcResult;
        if (anyRework) {
            qcResult = "REWORK";
        } else if (allQc && allScrap) {
            qcResult = "SCRAP";
        } else if (allQc) {
            qcResult = "PASS";
        } else {
            qcResult = null;
        }

        order.setReturnedQty(returnedQty);
        order.setInspectedQty(inspectedQty);
        order.setQcResult(qcResult);
        order.setStatus(status);
        orderMapper.updateById(order);
    }

    private OutsourceOrderVO buildOrderVO(OutsourceOrder order, int[] counts) {
        OutsourceOrderVO vo = new OutsourceOrderVO();
        BeanUtils.copyProperties(order, vo);
        vo.setBundleCount(counts[0]);
        vo.setReturnedBundleCount(counts[1]);
        return vo;
    }

    private OutsourceReturnVO buildReturnVO(OutsourceReturn ret, int itemCount, List<OutsourceReturnItem> items) {
        OutsourceReturnVO vo = new OutsourceReturnVO();
        BeanUtils.copyProperties(ret, vo);
        vo.setItemCount(itemCount);
        vo.setItems(items);
        return vo;
    }

    private int countReturnedBundles(List<OutsourceDispatch> items) {
        int count = 0;
        for (OutsourceDispatch item : items) {
            if (!IT_SENT.equals(item.getStatus()) && !IT_DRAFT.equals(item.getStatus())) {
                count++;
            }
        }
        return count;
    }

    private Map<Long, int[]> countItems(String tenantId, List<Long> orderIds) {
        Map<Long, int[]> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<Map<String, Object>> rows = dispatchMapper.selectMaps(new QueryWrapper<OutsourceDispatch>()
                .select("order_id",
                        "COUNT(*) AS bundle_count",
                        "SUM(CASE WHEN status IN ('RETURNED','INSPECTED','REWORK','SCRAPPED') THEN 1 ELSE 0 END) AS returned_count")
                .eq("tenant_id", tenantId)
                .in("order_id", orderIds)
                .groupBy("order_id"));
        for (Map<String, Object> row : rows) {
            Object oid = row.get("order_id");
            if (oid == null) {
                continue;
            }
            int bundleCount = toIntValue(row.get("bundle_count"));
            int returnedCount = toIntValue(row.get("returned_count"));
            map.put(((Number) oid).longValue(), new int[]{bundleCount, returnedCount});
        }
        return map;
    }

    private Map<Long, Integer> countReturnItems(String tenantId, List<Long> returnIds) {
        Map<Long, Integer> map = new HashMap<>();
        if (returnIds == null || returnIds.isEmpty()) {
            return map;
        }
        List<Map<String, Object>> rows = returnItemMapper.selectMaps(new QueryWrapper<OutsourceReturnItem>()
                .select("return_id", "COUNT(*) AS item_count")
                .eq("tenant_id", tenantId)
                .in("return_id", returnIds)
                .groupBy("return_id"));
        for (Map<String, Object> row : rows) {
            Object rid = row.get("return_id");
            if (rid == null) {
                continue;
            }
            map.put(((Number) rid).longValue(), toIntValue(row.get("item_count")));
        }
        return map;
    }

    private int toIntValue(Object value) {
        return value == null ? 0 : ((Number) value).intValue();
    }

    private OutsourceOrder requireOrder(String tenantId, Long id) {
        if (id == null) {
            throw new BizException("委外单ID不能为空");
        }
        OutsourceOrder order = orderMapper.selectOne(Wrappers.<OutsourceOrder>lambdaQuery()
                .eq(OutsourceOrder::getId, id)
                .eq(OutsourceOrder::getTenantId, tenantId));
        if (order == null) {
            throw new BizException("委外单不存在");
        }
        return order;
    }

    private OutsourceReturn requireReturn(String tenantId, Long id) {
        if (id == null) {
            throw new BizException("回收单ID不能为空");
        }
        OutsourceReturn ret = returnMapper.selectOne(Wrappers.<OutsourceReturn>lambdaQuery()
                .eq(OutsourceReturn::getId, id)
                .eq(OutsourceReturn::getTenantId, tenantId));
        if (ret == null) {
            throw new BizException("回收单不存在");
        }
        return ret;
    }

    private Factory requireFactory(String tenantId, Long factoryId) {
        if (factoryId == null) {
            throw new BizException("请选择外协工厂");
        }
        Factory factory = factoryMapper.selectOne(Wrappers.<Factory>lambdaQuery()
                .eq(Factory::getId, factoryId)
                .eq(Factory::getTenantId, tenantId)
                .eq(Factory::getIsDeleted, 0));
        if (factory == null) {
            throw new BizException("外协工厂不存在或已被删除");
        }
        if (!"ENABLED".equals(factory.getStatus())) {
            throw new BizException("该外协工厂已停用，不能发出");
        }
        return factory;
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    private Map<Long, CutBundle> loadBundles(String tenantId, List<Long> bundleIds) {
        return bundleMapper.selectList(Wrappers.<CutBundle>lambdaQuery()
                        .eq(CutBundle::getTenantId, tenantId)
                        .in(CutBundle::getId, bundleIds))
                .stream()
                .collect(Collectors.toMap(CutBundle::getId, b -> b, (a, b) -> a));
    }

    private Set<Long> lockedBundleIds(String tenantId, List<Long> bundleIds) {
        return dispatchMapper.selectList(Wrappers.<OutsourceDispatch>lambdaQuery()
                        .select(OutsourceDispatch::getBundleId)
                        .eq(OutsourceDispatch::getTenantId, tenantId)
                        .in(OutsourceDispatch::getBundleId, bundleIds)
                        .in(OutsourceDispatch::getStatus, ACTIVE_ITEM_STATUSES))
                .stream()
                .map(OutsourceDispatch::getBundleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private boolean canSend(CutBundle bundle) {
        String status = bundle.getStatus();
        return BundleStatus.WAIT_ISSUE.is(status)
                || BundleStatus.ISSUED.is(status)
                || BundleStatus.IN_PROGRESS.is(status);
    }

    private BigDecimal sumQty(List<CutBundle> bundles) {
        return bundles.stream().map(b -> nvl(b.getQty())).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CutBundle findBundle(String tenantId, Long bundleId) {
        if (bundleId == null) {
            return null;
        }
        return bundleMapper.selectOne(Wrappers.<CutBundle>lambdaQuery()
                .eq(CutBundle::getId, bundleId)
                .eq(CutBundle::getTenantId, tenantId));
    }

    private void restoreBundleStatus(String tenantId, OutsourceDispatch item) {
        if (StrUtil.isBlank(item.getPrevStatus())) {
            return;
        }
        bundleMapper.update(null, Wrappers.<CutBundle>lambdaUpdate()
                .eq(CutBundle::getId, item.getBundleId())
                .eq(CutBundle::getTenantId, tenantId)
                .eq(CutBundle::getStatus, BundleStatus.OUTSOURCE.code())
                .set(CutBundle::getStatus, item.getPrevStatus()));
    }

    /** 删除单据时恢复扎包状态：外协中或已报废的扎恢复到发出前状态 */
    private void forceRestoreBundleStatus(String tenantId, OutsourceDispatch item) {
        if (StrUtil.isBlank(item.getPrevStatus())) {
            return;
        }
        bundleMapper.update(null, Wrappers.<CutBundle>lambdaUpdate()
                .eq(CutBundle::getId, item.getBundleId())
                .eq(CutBundle::getTenantId, tenantId)
                .in(CutBundle::getStatus, BundleStatus.OUTSOURCE.code(), BundleStatus.VOID.code())
                .set(CutBundle::getStatus, item.getPrevStatus()));
    }

    /** 回退该委外单写入的"发外协"流水，使流转台账最新动作回到发出前的动作 */
    private void rollbackOutsourceSendFlow(String tenantId, String orderNo, List<Long> bundleIds) {
        if (bundleIds == null || bundleIds.isEmpty()) {
            return;
        }
        flowMapper.delete(Wrappers.<CutBundleFlow>lambdaQuery()
                .eq(CutBundleFlow::getTenantId, tenantId)
                .in(CutBundleFlow::getBundleId, bundleIds)
                .eq(CutBundleFlow::getAction, FlowAction.OUTSOURCE_SEND)
                .like(CutBundleFlow::getRemark, "发外协：" + orderNo));
    }

    private void appendFlow(String tenantId, CutBundle bundle, String action, BigDecimal qty, String remark) {
        CutBundleFlow flow = new CutBundleFlow();
        flow.setTenantId(tenantId);
        flow.setBundleId(bundle.getId());
        flow.setBundleNo(bundle.getBundleNo());
        flow.setAction(action);
        flow.setQty(qty);
        flow.setStepCode(bundle.getCurrentStepCode());
        flow.setStepName(bundle.getCurrentStepName());
        flow.setTeamId(bundle.getTeamId());
        flow.setTeamName(bundle.getTeamName());
        flow.setOperatorId(AuthContext.get() == null ? null : String.valueOf(AuthContext.get().getUserId()));
        flow.setOperatorName(currentUserName());
        flow.setSource("PC");
        flow.setOccurredTime(LocalDateTime.now());
        flow.setRemark(remark);
        flowMapper.insert(flow);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String userName(LoginUser user) {
        if (user == null) {
            return "";
        }
        return StrUtil.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }

    private String currentUserName() {
        return userName(AuthContext.get());
    }
}
