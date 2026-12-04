package com.ybb.mes.tenant.system.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TenantRoleSaveReq {

    @NotBlank(message = "请输入角色名称")
    @Size(max = 50, message = "角色名称不能超过 50 个字符")
    private String roleName;

    @NotBlank(message = "请输入角色编码")
    @Size(max = 50, message = "角色编码不能超过 50 个字符")
    private String roleCode;

    private String remark;

    private Integer status;
}
