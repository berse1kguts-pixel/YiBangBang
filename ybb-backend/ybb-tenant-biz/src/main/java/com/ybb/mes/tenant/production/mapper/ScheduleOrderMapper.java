package com.ybb.mes.tenant.production.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.production.model.entity.PsSchedule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 生产排产 Mapper
 */
@Mapper
public interface ScheduleOrderMapper extends BaseMapper<PsSchedule> {
}
