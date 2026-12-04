package com.ybb.mes.tenant.quality.model.vo;

import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.quality.model.entity.QcRecordDetail;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 质检台账详情（主表 + 不良明细凭证）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class QcRecordDetailVO extends QcRecord {

    private List<QcRecordDetail> details;
}
