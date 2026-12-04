package com.ybb.mes.tenant.equipment.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentInspectionHandleReq;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentInspectionSaveReq;
import com.ybb.mes.tenant.equipment.model.entity.EquipmentInspection;

public interface EquipmentInspectionService {

    PageResult<EquipmentInspection> page(long current, long size, String keyword, String result, String handleStatus);

    void create(EquipmentInspectionSaveReq req);

    void handle(Long id, EquipmentInspectionHandleReq req);

    void delete(Long id);
}
