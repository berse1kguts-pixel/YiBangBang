package com.ybb.mes.tenant.dev.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.dev.model.dto.DevReviewSubmitReq;
import com.ybb.mes.tenant.dev.model.entity.DevDesignReview;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;

import java.util.List;

/**
 * 设计评审 / 审版决断业务
 */
public interface DevReviewService {

    PageResult<DevProductDevelopment> pendingPage(long current, long size,
                                                  String developWave, String keyword);

    void submit(DevReviewSubmitReq req);

    List<DevDesignReview> records(Long projectId);
}
