package com.ybb.mes.tenant.quality.model.vo;

import com.ybb.mes.tenant.quality.model.entity.QcPlan;
import com.ybb.mes.tenant.quality.model.entity.QcPlanItem;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 质检方案详情（主表 + 检测项明细）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class QcPlanDetailVO extends QcPlan {

    private List<QcPlanItem> items;
}
