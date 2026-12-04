package com.ybb.mes.tenant.equipment.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentSaveReq;
import com.ybb.mes.tenant.equipment.model.entity.Equipment;

import java.util.List;

public interface EquipmentService {

    PageResult<Equipment> page(long current, long size, String keyword, String eqType, String status);

    /** 巡检可选设备（排除已报废） */
    List<Equipment> options();

    void create(EquipmentSaveReq req);

    void update(Long id, EquipmentSaveReq req);

    void delete(Long id);
}
