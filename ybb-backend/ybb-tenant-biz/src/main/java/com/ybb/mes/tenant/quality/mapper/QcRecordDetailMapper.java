package com.ybb.mes.tenant.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.quality.model.entity.QcRecordDetail;
import org.apache.ibatis.annotations.Mapper;

/**
 * 质检不良明细与凭证 Mapper
 */
@Mapper
public interface QcRecordDetailMapper extends BaseMapper<QcRecordDetail> {
}
