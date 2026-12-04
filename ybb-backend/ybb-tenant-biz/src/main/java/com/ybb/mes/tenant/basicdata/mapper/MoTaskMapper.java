package com.ybb.mes.tenant.basicdata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.basicdata.model.entity.MoTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 金蝶生产任务单快照 Mapper
 */
@Mapper
public interface MoTaskMapper extends BaseMapper<MoTask> {
}
