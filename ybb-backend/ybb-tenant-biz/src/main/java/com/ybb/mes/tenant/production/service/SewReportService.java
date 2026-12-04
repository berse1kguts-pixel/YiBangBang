package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.SewIssueReq;
import com.ybb.mes.tenant.production.model.dto.SewReportSubmitReq;
import com.ybb.mes.tenant.production.model.vo.SewFlowSummaryVO;
import com.ybb.mes.tenant.production.model.vo.SewFlowVO;
import com.ybb.mes.tenant.production.model.vo.SewIssueVO;
import com.ybb.mes.tenant.production.model.vo.SewScanVO;
import com.ybb.mes.tenant.production.model.vo.TodayWorkStatsVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 缝制扫码报工 + 扎单流转服务
 *
 * <p>报工即流转：扫扎号→选工序→报工，一次操作同时写报工、写流转轨迹、更新扎状态。
 */
public interface SewReportService {

    /** 扫码解析：扎信息 + 该商品工艺路线工序 */
    SewScanVO scan(String bundleNo);

    /** 今日工况统计（任务/报工/计件口径/质检工作量，按当前登录人） */
    TodayWorkStatsVO todayStats();

    /** 提交工序报工（一次可报多道连续工序，返回各工序流水） */
    List<SewFlowVO> report(SewReportSubmitReq req);

    /** 流转台账分页（动作级流水） */
    PageResult<SewFlowVO> flows(long page, long size, String keyword, String stepCode,
                                LocalDate startDate, LocalDate endDate);

    /** 流转台账按扎聚合分页（一扎一条，展示最新动作/工序） */
    PageResult<SewFlowSummaryVO> flowSummary(long page, long size, String keyword, String stepCode,
                                             LocalDate startDate, LocalDate endDate);

    /** 单扎追溯时间轴 */
    List<SewFlowVO> trace(String bundleNo);

    /** 在制看板（按当前工序分组的扎包，分页） */
    PageResult<SewScanVO> board(long page, long size, String productNumber, String stepCode);

    /** 已发扎列表（ISSUED/IN_PROGRESS/FINISHED，按班组，工作台用） */
    PageResult<SewScanVO> issued(long page, long size, String teamName, String productNumber);

    /** 待发扎列表（WAIT_ISSUE 状态的扎包，分页） */
    PageResult<SewScanVO> issuable(long page, long size, String productNumber);

    /** 批量发扎：更新扎包状态为 ISSUED 并指定班组 */
    SewIssueVO issue(SewIssueReq req);
}
