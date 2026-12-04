package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.CutBundleCreateReq;
import com.ybb.mes.tenant.production.model.vo.CutBundleBatchVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleOverviewVO;
import com.ybb.mes.tenant.production.model.vo.CutBundlePendingBedVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleSizeSummaryVO;
import com.ybb.mes.tenant.production.model.vo.CutBundleVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 裁片分包（扎包）服务
 *
 * <p>成套分包：一扎 = 颜色 + 尺码 + N 件成衣。一次分包生成一条批次主记录
 * （cut_bundle_batch），批次下按扎保存明细（cut_bundle）。
 */
public interface CutBundleService {

    /** 分包批次分页（台账主表） */
    PageResult<CutBundleBatchVO> batches(long page, long size, String keyword, String status,
                                         LocalDate startDate, LocalDate endDate);

    /** 批次扎包明细 */
    List<CutBundleVO> batchDetails(Long batchId);

    /** 待分包床次分页 */
    PageResult<CutBundlePendingBedVO> pendingBeds(long page, long size, String keyword, Boolean includeFinished);

    /** 分包概览指标 */
    CutBundleOverviewVO overview();

    /** 床次分包参考：已报工 / 已分包 / 待分包 */
    List<CutBundleSizeSummaryVO> bedSummary(Long cutPlanId, Long bedId);

    /** 新建分包批次，返回批次及其扎包明细（用于打印标签） */
    CutBundleBatchVO create(CutBundleCreateReq req);

    /** 作废整批分包（批次及其明细一并作废） */
    void voidBatch(Long batchId, String reason);
}
