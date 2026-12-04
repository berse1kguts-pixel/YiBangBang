package com.ybb.mes.tenant.outsource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.outsource.model.entity.OutsourceOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 委外加工单头 Mapper
 */
@Mapper
public interface OutsourceOrderMapper extends BaseMapper<OutsourceOrder> {
}
