package com.ybb.mes.tenant.outsource.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.outsource.model.dto.OutsourceCreateDTO;
import com.ybb.mes.tenant.outsource.model.dto.OutsourceReturnDTO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceBoardVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceCreateResultVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceOrderDetailVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceOrderVO;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceReturnVO;
import com.ybb.mes.tenant.production.model.entity.CutBundle;

import java.util.List;

/**
 * 委外加工服务（委外单 + 回收单）。
 *
 * <p>委外单状态：DRAFT-待发出 → OUTSOURCING-委外中 → PARTIAL_RETURNED-部分回收 →
 * RETURNED-全部回收 → INSPECTED-已检合格 / REWORK-返工中 / SCRAPPED-已报废；
 * 另有 CLOSED-已结束、CANCELLED-已取消。</p>
 *
 * <p>回收按「委外回收单」登记，勾选本次回厂的扎（整扎回收），支持部分回收。</p>
 */
public interface OutsourceService {

    /** 委外单分页（status 支持逗号分隔多状态） */
    PageResult<OutsourceOrderVO> pageOrders(long page, long size, String keyword, Long factoryId, String status);

    /** 委外单详情（单头 + 扎包明细 + 回收单） */
    OutsourceOrderDetailVO orderDetail(Long orderId);

    /** 新增委外单（草稿，可编辑） */
    OutsourceCreateResultVO createOrder(OutsourceCreateDTO dto);

    /** 编辑委外单（仅待发出状态） */
    void updateOrder(Long orderId, OutsourceCreateDTO dto);

    /** 删除委外单（仅待发出状态） */
    void deleteOrder(Long orderId);

    /** 发出委外单（DRAFT → OUTSOURCING） */
    void sendOrder(Long orderId);

    /** 取消委外单（仅未回收的委外中） */
    void cancelOrder(Long orderId);

    /** 返工再发出（REWORK 明细 → 已发出，继续在工厂加工） */
    void resendOrder(Long orderId);

    /** 结束委外（返工不再外协，恢复扎包转内部处理） */
    void closeOrder(Long orderId);

    /** 可选扎包（排除已存在未完成委外单的扎；excludeOrderId 用于编辑时放行本单已选扎） */
    PageResult<CutBundle> availableBundles(long page, long size, String keyword, Long excludeOrderId);

    /** 按委外回收单回收（整扎回收，支持部分回收） */
    OutsourceReturnVO createReturn(OutsourceReturnDTO dto);

    /** 回收单分页 */
    PageResult<OutsourceReturnVO> pageReturns(long page, long size, String keyword, Long factoryId, String status);

    /** 回收单详情（含明细） */
    OutsourceReturnVO returnDetail(Long returnId);

    /** 删除回收单（回滚回收明细及扎包状态） */
    void deleteReturn(Long returnId);

    /** 在途看板（按工厂+商品汇总） */
    List<OutsourceBoardVO> board();
}
