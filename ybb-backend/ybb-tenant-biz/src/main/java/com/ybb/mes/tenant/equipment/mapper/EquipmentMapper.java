package com.ybb.mes.tenant.equipment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.equipment.model.entity.Equipment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 设备台账 Mapper
 */
@Mapper
public interface EquipmentMapper extends BaseMapper<Equipment> {
}
