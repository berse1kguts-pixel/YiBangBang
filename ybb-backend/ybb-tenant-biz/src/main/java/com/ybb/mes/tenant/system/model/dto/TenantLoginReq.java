package com.ybb.mes.tenant.system.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TenantLoginReq {

    @NotBlank(message = "请输入租户编号")
    private String tenantId;

    @NotBlank(message = "请输入账号")
    private String username;

    @NotBlank(message = "请输入密码")
    private String password;
}
