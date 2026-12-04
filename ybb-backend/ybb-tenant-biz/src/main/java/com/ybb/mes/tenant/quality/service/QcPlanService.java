package com.ybb.mes.tenant.quality.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.quality.model.dto.QcPlanSaveDTO;
import com.ybb.mes.tenant.quality.model.entity.QcPlan;
import com.ybb.mes.tenant.quality.model.vo.QcPlanDetailVO;

import java.util.List;

/**
 * 质检方案服务
 */
public interface QcPlanService {

    PageResult<QcPlan> page(long pageNo, long pageSize, String keyword, String planType, String inspectStage, Integer status);

    QcPlanDetailVO detail(Long id);

    void create(QcPlanSaveDTO dto);

    void update(Long id, QcPlanSaveDTO dto);

    void toggleStatus(Long id, Integer status);

    void delete(Long id);

    /** 按款号/工序/阶段匹配可用方案 */
    List<QcPlan> match(String styleNo, Long stepId, String stage);

    /** 供工艺路线挂载下拉使用的轻量方案列表（启用状态，可按检验阶段过滤） */
    List<QcPlan> options(String inspectStage);
}
