package com.ybb.mes.tenant.system.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TenantStatusReq {

    @NotNull(message = "请选择状态")
    private Integer status;
}
