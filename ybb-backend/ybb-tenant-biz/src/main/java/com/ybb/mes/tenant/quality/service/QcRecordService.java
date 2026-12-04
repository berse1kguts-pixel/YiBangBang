package com.ybb.mes.tenant.quality.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.quality.model.dto.AiPhotoQcSubmitDTO;
import com.ybb.mes.tenant.quality.model.dto.QcDispositionReq;
import com.ybb.mes.tenant.quality.model.dto.QcRecordSubmitDTO;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.quality.model.vo.QcRecordDetailVO;
import com.ybb.mes.tenant.quality.model.vo.QcRecordSummaryVO;

/**
 * 质检台账服务
 */
public interface QcRecordService {

    /**
     * 质检台账分页。
     *
     * @param inspectResult 检验结果，支持逗号分隔多值（如 REWORK,SCRAP）
     * @param mine          仅看当前登录质检员本人提交的记录
     * @param aiStatus      AI 质检状态，支持逗号分隔多值（如 PENDING,PROCESSING）
     */
    PageResult<QcRecord> page(long pageNo, long pageSize, String taskNo, String styleNo,
                              String inspectResult, String inspectType, String startTime, String endTime,
                              Boolean defectOnly, Boolean mine, String aiStatus);

    /**
     * 台账概览统计。
     *
     * @param mine 仅统计当前登录质检员本人提交的记录
     */
    QcRecordSummaryVO summary(String taskNo, String startTime, String endTime, Boolean mine);

    QcRecordDetailVO detail(Long id);

    void submit(QcRecordSubmitDTO dto);

    String submitAiPhoto(AiPhotoQcSubmitDTO dto);

    void disposition(Long id, QcDispositionReq req);

    java.util.List<java.util.Map<String, Object>> getInspectors();

    java.util.Map<String, Object> scanBundle(String code);

    void retryAiInspect(Long id);
}
