package com.ybb.mes.admin.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StatusReq {

    @NotNull(message = "请选择状态")
    private Integer status;
}
