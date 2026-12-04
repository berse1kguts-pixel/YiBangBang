package com.ybb.mes.tenant.production.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.production.model.entity.PsScheduleItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 生产排产明细 Mapper
 */
@Mapper
public interface PsScheduleItemMapper extends BaseMapper<PsScheduleItem> {
}
