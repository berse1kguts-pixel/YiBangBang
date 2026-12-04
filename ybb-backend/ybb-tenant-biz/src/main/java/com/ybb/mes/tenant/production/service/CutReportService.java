package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.CutReportSubmitReq;
import com.ybb.mes.tenant.production.model.vo.CutBedTicketVO;
import com.ybb.mes.tenant.production.model.vo.CutReportVO;
import com.ybb.mes.tenant.production.model.vo.ReportSummaryVO;

import java.time.LocalDate;

/**
 * 人员报工服务（当前接入裁剪报工，按报工类型扩展）
 */
public interface CutReportService {

    PageResult<CutReportVO> page(long page, long size, String keyword, String reportType,
                                 LocalDate startDate, LocalDate endDate);

    /** 报工概览：今日/本月报工件数、今日报工单数、今日报工人数 */
    ReportSummaryVO summary(String reportType);

    CutReportVO detail(Long id);

    /** 床次工票：按二维码令牌或床次ID加载 */
    CutBedTicketVO bedTicket(String token, Long bedId);

    /** 提交报工：按颜色尺码累加回写，超报拦截 */
    CutReportVO submit(CutReportSubmitReq req);
}
