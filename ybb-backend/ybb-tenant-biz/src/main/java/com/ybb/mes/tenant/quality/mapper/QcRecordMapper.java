package com.ybb.mes.tenant.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 质检台账主表 Mapper
 */
@Mapper
public interface QcRecordMapper extends BaseMapper<QcRecord> {
}
