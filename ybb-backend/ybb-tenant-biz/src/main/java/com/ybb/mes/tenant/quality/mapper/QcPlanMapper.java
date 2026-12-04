package com.ybb.mes.tenant.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.quality.model.entity.QcPlan;
import org.apache.ibatis.annotations.Mapper;

/**
 * 质检方案主表 Mapper
 */
@Mapper
public interface QcPlanMapper extends BaseMapper<QcPlan> {
}
