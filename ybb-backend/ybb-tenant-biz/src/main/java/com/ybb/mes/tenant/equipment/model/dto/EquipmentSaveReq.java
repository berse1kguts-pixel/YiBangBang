package com.ybb.mes.tenant.equipment.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class EquipmentSaveReq {

    @NotBlank(message = "请输入设备编码")
    @Size(max = 50, message = "设备编码不能超过 50 个字符")
    private String eqCode;

    @NotBlank(message = "请输入设备名称")
    @Size(max = 100, message = "设备名称不能超过 100 个字符")
    private String eqName;

    @NotBlank(message = "请选择设备类型")
    private String eqType;

    private String model;

    private String brand;

    private String workshop;

    private String location;

    private String keeper;

    private String supplier;

    private LocalDate purchaseDate;

    private LocalDate enabledDate;

    private String status;

    private String remark;
}
