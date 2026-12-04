package com.ybb.mes.tenant.equipment.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EquipmentInspectionHandleReq {

    @NotBlank(message = "请输入处理人")
    private String handler;

    private String handleRemark;
}
