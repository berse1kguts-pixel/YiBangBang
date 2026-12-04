package com.ybb.mes.tenant.equipment.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EquipmentInspectionSaveReq {

    @NotNull(message = "请选择设备")
    private Long equipmentId;

    @NotBlank(message = "请选择巡检类型")
    private String inspectType;

    @NotBlank(message = "请输入巡检人")
    private String inspector;

    @NotNull(message = "请选择巡检时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime inspectTime;

    @NotBlank(message = "请选择巡检结果")
    private String result;

    private String problemDesc;

    private String remark;
}
